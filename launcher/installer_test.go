package main

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestUpsertMinecraftProfileLosslessAndBackup(t *testing.T) {
	tmp := t.TempDir()
	mcDir := filepath.Join(tmp, ".minecraft")
	gameDir := filepath.Join(tmp, ".imperium-aeternum")
	if err := os.MkdirAll(mcDir, 0o755); err != nil {
		t.Fatal(err)
	}

	original := `{
  "profiles": {
    "existing-survival": {
      "name": "Meine Survival Welt",
      "type": "custom",
      "lastVersionId": "1.21.4",
      "gameDir": "C:\\Users\\Test\\Survival",
      "customExtraField": 42
    }
  },
  "settings": {
    "crashAssistance": true,
    "enableReleases": true
  },
  "version": 3
}`
	profilesPath := filepath.Join(mcDir, "launcher_profiles.json")
	if err := os.WriteFile(profilesPath, []byte(original), 0o644); err != nil {
		t.Fatal(err)
	}

	fakePNG := []byte{0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a}
	if err := UpsertMinecraftProfile(mcDir, gameDir, "6G", fakePNG); err != nil {
		t.Fatalf("UpsertMinecraftProfile failed: %v", err)
	}

	// Verify backup was created with exact original bytes
	backupBytes, err := os.ReadFile(filepath.Join(mcDir, "launcher_profiles.json.imperium.bak"))
	if err != nil {
		t.Fatalf("backup not created: %v", err)
	}
	if string(backupBytes) != original {
		t.Fatalf("backup content mismatch")
	}

	// Verify merged JSON preserves existing profile & settings and inserts imperium profile
	mergedBytes, err := os.ReadFile(profilesPath)
	if err != nil {
		t.Fatal(err)
	}
	var doc map[string]any
	if err := json.Unmarshal(mergedBytes, &doc); err != nil {
		t.Fatalf("merged JSON invalid: %v", err)
	}

	settings, ok := doc["settings"].(map[string]any)
	if !ok || settings["crashAssistance"] != true {
		t.Fatalf("existing settings were lost: %#v", doc["settings"])
	}

	profiles, ok := doc["profiles"].(map[string]any)
	if !ok {
		t.Fatalf("profiles map missing")
	}
	existing, ok := profiles["existing-survival"].(map[string]any)
	if !ok || existing["name"] != "Meine Survival Welt" || existing["customExtraField"] != float64(42) {
		t.Fatalf("existing user profile was altered or deleted: %#v", existing)
	}

	imp, ok := profiles[ProfileKey].(map[string]any)
	if !ok {
		t.Fatalf("imperium profile %q missing", ProfileKey)
	}
	if imp["name"] != ProfileDisplayName {
		t.Errorf("unexpected profile name: %v", imp["name"])
	}
	if imp["lastVersionId"] != FabricVersionID {
		t.Errorf("unexpected lastVersionId: %v", imp["lastVersionId"])
	}
	if imp["gameDir"] != gameDir {
		t.Errorf("unexpected gameDir: %v", imp["gameDir"])
	}
	if javaArgs, _ := imp["javaArgs"].(string); !strings.Contains(javaArgs, "-Xmx6G") {
		t.Errorf("expected -Xmx6G in javaArgs, got %q", javaArgs)
	}
	if icon, _ := imp["icon"].(string); !strings.HasPrefix(icon, "data:image/png;base64,") {
		t.Errorf("expected base64 PNG data URI icon, got %q", icon)
	}
	if lastUsed, _ := imp["lastUsed"].(string); lastUsed == "" {
		t.Errorf("expected non-empty lastUsed timestamp")
	}
}

func TestWriteIrisConfigAndLabPBR(t *testing.T) {
	gameDir := t.TempDir()
	shaderZip := "ComplementaryUnbound_r5.4.zip"

	// Pre-seed a custom user shader setting to ensure it's preserved
	shadersDir := filepath.Join(gameDir, "shaderpacks")
	if err := os.MkdirAll(shadersDir, 0o755); err != nil {
		t.Fatal(err)
	}
	if err := os.WriteFile(filepath.Join(shadersDir, shaderZip+".txt"), []byte("SHADOW_QUALITY=3\nRP_MODE=0\n"), 0o644); err != nil {
		t.Fatal(err)
	}

	if err := WriteIrisConfig(gameDir, shaderZip); err != nil {
		t.Fatalf("WriteIrisConfig failed: %v", err)
	}

	irisBytes, err := os.ReadFile(filepath.Join(gameDir, "config", "iris.properties"))
	if err != nil {
		t.Fatalf("iris.properties missing: %v", err)
	}
	irisStr := string(irisBytes)
	if !strings.Contains(irisStr, "shaderPack="+shaderZip) {
		t.Errorf("iris.properties missing shaderPack=%s:\n%s", shaderZip, irisStr)
	}
	if !strings.Contains(irisStr, "enableShaders=true") {
		t.Errorf("iris.properties missing enableShaders=true:\n%s", irisStr)
	}

	txtBytes, err := os.ReadFile(filepath.Join(shadersDir, shaderZip+".txt"))
	if err != nil {
		t.Fatalf("shader txt missing: %v", err)
	}
	txtStr := string(txtBytes)
	for _, want := range []string{"RP_MODE=3", "WATER_STYLE=2", "SHADOW_QUALITY=3"} {
		if !strings.Contains(txtStr, want) {
			t.Errorf("shader txt missing %q:\n%s", want, txtStr)
		}
	}
}

func TestModrinthURLAndFallbackResolution(t *testing.T) {
	u := BuildModrinthVersionsURL(ModrinthAPIBase, "P7dR8mSH", "fabric", "1.21.4")
	if !strings.HasPrefix(u, "https://api.modrinth.com/v2/project/P7dR8mSH/version?") {
		t.Fatalf("unexpected URL prefix: %s", u)
	}
	if !strings.Contains(u, "loaders=%5B%22fabric%22%5D") || !strings.Contains(u, "game_versions=%5B%221.21.4%22%5D") {
		t.Fatalf("unexpected query encoding: %s", u)
	}

	var gotUA string
	var calls int
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		calls++
		gotUA = r.Header.Get("User-Agent")
		w.Header().Set("Content-Type", "application/json")
		// First call with game_versions returns empty array -> triggers fallback
		if r.URL.Query().Get("game_versions") != "" {
			_, _ = w.Write([]byte(`[]`))
			return
		}
		_, _ = w.Write([]byte(`[{"version_number":"r5.4","files":[{"url":"https://cdn.modrinth.com/ComplementaryUnbound_r5.4.zip","filename":"ComplementaryUnbound_r5.4.zip","primary":true}]}]`))
	}))
	defer srv.Close()

	fname, dlURL, err := ResolveModrinthFile(context.Background(), srv.Client(), srv.URL, "R6NEzAwj", "iris", "1.21.4", true)
	if err != nil {
		t.Fatalf("ResolveModrinthFile fallback failed: %v", err)
	}
	if calls != 2 {
		t.Errorf("expected 2 API calls (with fallback), got %d", calls)
	}
	if gotUA != UserAgent {
		t.Errorf("expected User-Agent %q, got %q", UserAgent, gotUA)
	}
	if fname != "ComplementaryUnbound_r5.4.zip" || !strings.HasSuffix(dlURL, ".zip") {
		t.Errorf("unexpected resolved file: %s (%s)", fname, dlURL)
	}
}

func TestFullInstallPipelineMocked(t *testing.T) {
	tmp := t.TempDir()
	mcDir := filepath.Join(tmp, ".minecraft")
	gameDir := filepath.Join(tmp, ".imperium-aeternum")

	var srv *httptest.Server
	srv = httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch {
		case r.URL.Path == "/fabric-profile.json":
			w.Header().Set("Content-Type", "application/json")
			_, _ = w.Write([]byte(`{"id":"fabric-loader-0.16.10-1.21.4","inheritsFrom":"1.21.4"}`))
		case r.URL.Path == "/imperium.jar":
			if r.Method == http.MethodHead {
				w.WriteHeader(http.StatusOK)
				return
			}
			_, _ = w.Write([]byte("PK-fake-imperium-jar"))
		case strings.HasPrefix(r.URL.Path, "/v2/project/"):
			parts := strings.Split(strings.TrimPrefix(r.URL.Path, "/v2/project/"), "/")
			projID := parts[0]
			fname := projID + "-1.21.4.jar"
			switch projID {
			case "P7dR8mSH":
				fname = "fabric-api-0.119.2+1.21.4.jar"
			case "8BmcQJ2H":
				fname = "geckolib-fabric-1.21.4-4.8.2.jar"
			case "AANobbMI":
				fname = "sodium-fabric-0.6.13+mc1.21.4.jar"
			case "YL57xq9U":
				fname = "iris-fabric-1.8.8+mc1.21.4.jar"
			case "mOgUt4GM":
				fname = "modmenu-13.0.3.jar"
			case "R6NEzAwj":
				fname = "ComplementaryUnbound_r5.4.zip"
			}
			w.Header().Set("Content-Type", "application/json")
			_ = json.NewEncoder(w).Encode([]map[string]any{
				{
					"version_number": "1.0.0",
					"files": []map[string]any{
						{
							"url":      srv.URL + "/dl/" + fname,
							"filename": fname,
							"primary":  true,
						},
					},
				},
			})
		case strings.HasPrefix(r.URL.Path, "/dl/"):
			_, _ = w.Write([]byte("PK-fake-binary"))
		case r.URL.Path == "/latest":
			w.Header().Set("Content-Type", "application/json")
			_, _ = w.Write([]byte(`{"tag_name":"v2.1.0","assets":[]}`))
		default:
			http.NotFound(w, r)
		}
	}))
	defer srv.Close()

	cfg := InstallerConfig{
		MinecraftDir:    mcDir,
		GameDir:         gameDir,
		IconPNG:         []byte{0x89, 0x50, 0x4e, 0x47},
		HTTPClient:      srv.Client(),
		ModrinthAPIBase: srv.URL + "/v2",
		FabricMetaURL:   srv.URL + "/fabric-profile.json",
		ImperiumRawURL:  srv.URL + "/imperium.jar",
		GitHubLatestAPI: srv.URL + "/latest",
	}

	tracker := NewProgressTracker()
	inst := NewInstaller(cfg, tracker)

	if err := inst.Install(context.Background(), "8G"); err != nil {
		t.Fatalf("Install failed: %v", err)
	}

	snap := tracker.Snapshot()
	if !snap.Done || snap.Percent != 100 || snap.Error != "" {
		t.Fatalf("unexpected progress snapshot: %+v", snap)
	}

	st := inst.GetStatus(context.Background())
	if !st.ReadyToPlay {
		t.Fatalf("expected ReadyToPlay=true, got status: %+v", st)
	}
	if st.RAM != "8G" {
		t.Errorf("expected RAM=8G, got %s", st.RAM)
	}
	if len(st.InstalledMods) != 6 {
		t.Errorf("expected 6 installed mods, got %d: %v", len(st.InstalledMods), st.InstalledMods)
	}
	if !st.LabPBRConfigured || !st.IrisConfigured {
		t.Errorf("expected Iris & LabPBR configured: %+v", st)
	}
}
