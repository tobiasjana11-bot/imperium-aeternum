package main

import (
	"context"
	"embed"
	"encoding/json"
	"fmt"
	"io/fs"
	"net"
	"net/http"
	"os"
	"os/signal"
	"sync/atomic"
	"syscall"
	"time"
)

//go:embed ui/*
var uiFS embed.FS

type ramRequest struct {
	RAM string `json:"ram"`
}

func main() {
	iconPNG, _ := uiFS.ReadFile("ui/icon.png")
	tracker := NewProgressTracker()
	installer := NewInstaller(DefaultInstallerConfig(iconPNG), tracker)

	uiSub, err := fs.Sub(uiFS, "ui")
	if err != nil {
		fmt.Fprintf(os.Stderr, "ui embed error: %v\n", err)
		os.Exit(1)
	}

	ctx, cancel := context.WithCancel(context.Background())
	defer cancel()

	var lastHeartbeat atomic.Int64
	var seenClient atomic.Bool
	lastHeartbeat.Store(time.Now().Unix())

	mux := http.NewServeMux()
	mux.Handle("/", http.FileServer(http.FS(uiSub)))

	mux.HandleFunc("/api/status", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		lastHeartbeat.Store(time.Now().Unix())
		seenClient.Store(true)
		status := installer.GetStatus(r.Context())
		writeJSON(w, http.StatusOK, status)
	})

	mux.HandleFunc("/api/progress", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		lastHeartbeat.Store(time.Now().Unix())
		seenClient.Store(true)
		writeJSON(w, http.StatusOK, tracker.Snapshot())
	})

	mux.HandleFunc("/api/progress/stream", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		flusher, ok := w.(http.Flusher)
		if !ok {
			http.Error(w, "streaming unsupported", http.StatusInternalServerError)
			return
		}
		w.Header().Set("Content-Type", "text/event-stream")
		w.Header().Set("Cache-Control", "no-cache")
		w.Header().Set("Connection", "keep-alive")

		ch, unsub := tracker.Subscribe()
		defer unsub()

		ticker := time.NewTicker(10 * time.Second)
		defer ticker.Stop()

		for {
			select {
			case <-r.Context().Done():
				return
			case <-ctx.Done():
				return
			case <-ticker.C:
				lastHeartbeat.Store(time.Now().Unix())
				fmt.Fprint(w, ": ping\n\n")
				flusher.Flush()
			case snap, ok := <-ch:
				if !ok {
					return
				}
				lastHeartbeat.Store(time.Now().Unix())
				data, err := json.Marshal(snap)
				if err == nil {
					fmt.Fprintf(w, "data: %s\n\n", data)
					flusher.Flush()
				}
			}
		}
	})

	mux.HandleFunc("/api/install", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		lastHeartbeat.Store(time.Now().Unix())
		var body ramRequest
		_ = json.NewDecoder(r.Body).Decode(&body)
		ram := normalizeRAM(body.RAM)

		go func() {
			_ = installer.Install(ctx, ram)
		}()

		writeJSON(w, http.StatusAccepted, map[string]any{
			"started": true,
			"ram":     ram,
		})
	})

	mux.HandleFunc("/api/play", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		lastHeartbeat.Store(time.Now().Unix())
		var body ramRequest
		_ = json.NewDecoder(r.Body).Decode(&body)
		ram := normalizeRAM(body.RAM)

		status := installer.GetStatus(r.Context())
		if !status.ReadyToPlay {
			if err := installer.Install(r.Context(), ram); err != nil {
				writeJSON(w, http.StatusInternalServerError, map[string]any{
					"ok":    false,
					"error": err.Error(),
				})
				return
			}
		} else {
			// Ensure selected RAM & lastUsed timestamp are freshly updated before launching
			_ = UpsertMinecraftProfile(installer.cfg.MinecraftDir, installer.cfg.GameDir, ram, installer.cfg.IconPNG)
		}

		launchedVia, err := launchMinecraft()
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]any{
				"ok":    false,
				"error": err.Error(),
			})
			return
		}
		writeJSON(w, http.StatusOK, map[string]any{
			"ok":          true,
			"launchedVia": launchedVia,
			"ram":         ram,
		})
	})

	mux.HandleFunc("/api/open-folder", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		if err := openFolder(installer.cfg.GameDir); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]any{
				"ok":    false,
				"error": err.Error(),
			})
			return
		}
		writeJSON(w, http.StatusOK, map[string]any{
			"ok":   true,
			"path": installer.cfg.GameDir,
		})
	})

	mux.HandleFunc("/api/heartbeat", func(w http.ResponseWriter, r *http.Request) {
		lastHeartbeat.Store(time.Now().Unix())
		seenClient.Store(true)
		w.WriteHeader(http.StatusNoContent)
	})

	shutdownCh := make(chan struct{}, 1)
	triggerShutdown := func() {
		select {
		case shutdownCh <- struct{}{}:
		default:
		}
	}

	mux.HandleFunc("/api/shutdown", func(w http.ResponseWriter, r *http.Request) {
		w.WriteHeader(http.StatusNoContent)
		go func() {
			time.Sleep(150 * time.Millisecond)
			triggerShutdown()
		}()
	})

	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		fmt.Fprintf(os.Stderr, "listen error: %v\n", err)
		os.Exit(1)
	}
	port := ln.Addr().(*net.TCPAddr).Port
	appURL := fmt.Sprintf("http://127.0.0.1:%d/", port)

	srv := &http.Server{
		Handler:           mux,
		ReadHeaderTimeout: 10 * time.Second,
	}

	go func() {
		_ = srv.Serve(ln)
	}()

	// Open frameless native Windows app window
	_ = openAppWindow(appURL)

	// Heartbeat watchdog: exit cleanly if window was closed without sendBeacon
	go func() {
		ticker := time.NewTicker(3 * time.Second)
		defer ticker.Stop()
		startTime := time.Now()
		for {
			select {
			case <-ctx.Done():
				return
			case <-ticker.C:
				// Don't auto-exit while an installation is actively downloading
				if tracker.Snapshot().Running {
					lastHeartbeat.Store(time.Now().Unix())
					continue
				}
				idle := time.Since(time.Unix(lastHeartbeat.Load(), 0))
				if seenClient.Load() && idle > 20*time.Second {
					triggerShutdown()
					return
				}
				if !seenClient.Load() && time.Since(startTime) > 90*time.Second {
					triggerShutdown()
					return
				}
			}
		}
	}()

	sigCh := make(chan os.Signal, 1)
	signal.Notify(sigCh, os.Interrupt, syscall.SIGTERM)

	select {
	case <-shutdownCh:
	case <-sigCh:
	}

	cancel()
	shutdownCtx, shutdownCancel := context.WithTimeout(context.Background(), 2*time.Second)
	defer shutdownCancel()
	_ = srv.Shutdown(shutdownCtx)
}

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.Header().Set("Cache-Control", "no-store")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(v)
}
