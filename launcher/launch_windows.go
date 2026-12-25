//go:build windows

package main

import (
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"syscall"
)

func hideWindow(cmd *exec.Cmd) {
	cmd.SysProcAttr = &syscall.SysProcAttr{
		HideWindow: true,
	}
}

func findExecutable(candidates []string) string {
	for _, c := range candidates {
		if c == "" {
			continue
		}
		if filepath.IsAbs(c) {
			if _, err := os.Stat(c); err == nil {
				return c
			}
			continue
		}
		if p, err := exec.LookPath(c); err == nil {
			return p
		}
	}
	return ""
}

// openAppWindow launches a frameless standalone desktop app window using
// Microsoft Edge App Mode (preinstalled on Windows 10/11), falling back to
// Chrome App Mode and finally the default Windows URL handler.
func openAppWindow(url string) error {
	pf86 := os.Getenv("ProgramFiles(x86)")
	pf := os.Getenv("ProgramFiles")
	localAppData := os.Getenv("LOCALAPPDATA")

	edgePath := findExecutable([]string{
		filepath.Join(pf86, "Microsoft", "Edge", "Application", "msedge.exe"),
		filepath.Join(pf, "Microsoft", "Edge", "Application", "msedge.exe"),
		"msedge.exe",
	})
	if edgePath != "" {
		cmd := exec.Command(edgePath,
			"--app="+url,
			"--window-size=1140,700",
			"--disable-features=msEdgeSidebarV2",
		)
		hideWindow(cmd)
		if err := cmd.Start(); err == nil {
			return nil
		}
	}

	chromePath := findExecutable([]string{
		filepath.Join(pf, "Google", "Chrome", "Application", "chrome.exe"),
		filepath.Join(pf86, "Google", "Chrome", "Application", "chrome.exe"),
		filepath.Join(localAppData, "Google", "Chrome", "Application", "chrome.exe"),
		"chrome.exe",
	})
	if chromePath != "" {
		cmd := exec.Command(chromePath,
			"--app="+url,
			"--window-size=1140,700",
		)
		hideWindow(cmd)
		if err := cmd.Start(); err == nil {
			return nil
		}
	}

	cmd := exec.Command("rundll32", "url.dll,FileProtocolHandler", url)
	hideWindow(cmd)
	return cmd.Start()
}

// launchMinecraft starts the official Minecraft Launcher in priority order:
// 1. Microsoft Store / Xbox App (UWP)
// 2. Classic Program Files (x86) Launcher
// 3. Classic Program Files Launcher
// 4. minecraft:// URI protocol fallback
func launchMinecraft() (string, error) {
	localAppData := os.Getenv("LOCALAPPDATA")
	uwpPkgDir := filepath.Join(localAppData, "Packages", "Microsoft.4297127D64EC6_8wekyb3d8bbwe")
	if _, err := os.Stat(uwpPkgDir); err == nil {
		cmd := exec.Command("explorer.exe", `shell:AppsFolder\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft`)
		hideWindow(cmd)
		if err := cmd.Start(); err == nil {
			return "Microsoft Store Minecraft Launcher", nil
		}
	}

	classicPaths := []string{
		`C:\Program Files (x86)\Minecraft Launcher\MinecraftLauncher.exe`,
		`C:\Program Files\Minecraft Launcher\MinecraftLauncher.exe`,
	}
	for _, exe := range classicPaths {
		if _, err := os.Stat(exe); err == nil {
			cmd := exec.Command(exe)
			if err := cmd.Start(); err == nil {
				return exe, nil
			}
		}
	}

	// Try Store AppID even if package folder check didn't match (e.g. non-standard path)
	if cmd := exec.Command("explorer.exe", `shell:AppsFolder\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft`); cmd.Start() == nil {
		return "Microsoft Store Minecraft Launcher (AppsFolder)", nil
	}

	// Final fallback: minecraft:// protocol
	cmd := exec.Command("rundll32", "url.dll,FileProtocolHandler", "minecraft://")
	hideWindow(cmd)
	if err := cmd.Start(); err != nil {
		return "", fmt.Errorf("konnte den offiziellen Minecraft Launcher nicht starten: %w", err)
	}
	return "minecraft://", nil
}

// openFolder opens the given directory in Windows Explorer.
func openFolder(path string) error {
	if err := os.MkdirAll(path, 0o755); err != nil {
		return err
	}
	cmd := exec.Command("explorer.exe", path)
	return cmd.Start()
}
