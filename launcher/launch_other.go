//go:build !windows

package main

import (
	"fmt"
	"os"
	"os/exec"
	"runtime"
)

func openAppWindow(url string) error {
	var cmd *exec.Cmd
	if runtime.GOOS == "darwin" {
		cmd = exec.Command("open", url)
	} else {
		cmd = exec.Command("xdg-open", url)
	}
	return cmd.Start()
}

func launchMinecraft() (string, error) {
	candidates := []string{"minecraft-launcher"}
	for _, bin := range candidates {
		if p, err := exec.LookPath(bin); err == nil {
			cmd := exec.Command(p)
			if err := cmd.Start(); err == nil {
				return p, nil
			}
		}
	}
	return "", fmt.Errorf("offizieller Minecraft Launcher wurde auf %s nicht gefunden", runtime.GOOS)
}

func openFolder(path string) error {
	if err := os.MkdirAll(path, 0o755); err != nil {
		return err
	}
	var cmd *exec.Cmd
	if runtime.GOOS == "darwin" {
		cmd = exec.Command("open", path)
	} else {
		cmd = exec.Command("xdg-open", path)
	}
	return cmd.Start()
}
