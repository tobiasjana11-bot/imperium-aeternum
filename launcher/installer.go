package main

import (
	"bufio"
	"context"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"os"
	"path/filepath"
	"regexp"
	"runtime"
	"sort"
	"strings"
	"sync"
	"time"
)

const (
	ModVersion          = "2.1.0"
	MinecraftVersion    = "1.21.4"
	FabricLoaderVersion = "0.16.10"
	FabricVersionID     = "fabric-loader-" + FabricLoaderVersion + "-" + MinecraftVersion
	ProfileKey          = "imperium_aeternum_1_21_4"
	ProfileDisplayName  = "IMPERIUM: AETERNUM (1.21.4 + Iris Shaders)"
	UserAgent           = "ImperiumAeternumLauncher/2.1.0"

	FabricProfileMetaURL     = "https://meta.fabricmc.net/v2/versions/loader/1.21.4/0.16.10/profile/json"
	ImperiumJarRawURL        = "https://raw.githubusercontent.com/tobiasjana11-bot/imperium-aeternum/main/releases/imperium-aeternum-2.1.0%2B1.21.4.jar"
	ImperiumJarFilename      = "imperium-aeternum-2.1.0+1.21.4.jar"
	ImperiumLatestReleaseAPI = "https://api.github.com/repos/tobiasjana11-bot/imperium-aeternum/releases/latest"
	ModrinthAPIBase          = "https://api.modrinth.com/v2"
)

type ModrinthProjectSpec struct {
	ID          string
	Name        string
	Loader      string
	GameVersion string
	PrefixMatch string // lowercase prefix for cleaning up older jars of the same mod
}

var RequiredFabricMods = []ModrinthProjectSpec{
	{ID: "P7dR8mSH", Name: "Fabric API", Loader: "fabric", GameVersion: MinecraftVersion, PrefixMatch: "fabric-api"},
	{ID: "8BmcQJ2H", Name: "GeckoLib 4", Loader: "fabric", GameVersion: MinecraftVersion, PrefixMatch: "geckolib"},
	{ID: "AANobbMI", Name: "Sodium", Loader: "fabric", GameVersion: MinecraftVersion, PrefixMatch: "sodium-fabric"},
	{ID: "YL57xq9U", Name: "Iris Shaders", Loader: "fabric", GameVersion: MinecraftVersion, PrefixMatch: "iris-fabric"},
	{ID: "mOgUt4GM", Name: "ModMenu", Loader: "fabric", GameVersion: MinecraftVersion, PrefixMatch: "modmenu"},
}

var DefaultShaderSpec = ModrinthProjectSpec{
	ID:          "R6NEzAwj",
	Name:        "Complementary Shaders — Unbound",
	Loader:      "iris",
	GameVersion: MinecraftVersion,
	PrefixMatch: "complementaryunbound",
}

type InstallerConfig struct {
	MinecraftDir    string
	GameDir         string
	IconPNG         []byte
	HTTPClient      *http.Client
	ModrinthAPIBase string
	FabricMetaURL   string
	ImperiumRawURL  string
	GitHubLatestAPI string
}

func DefaultInstallerConfig(iconPNG []byte) InstallerConfig {
	var baseDir string
	if runtime.GOOS == "windows" {
		baseDir = os.Getenv("APPDATA")
		if baseDir == "" {
			if home, err := os.UserHomeDir(); err == nil {
				baseDir = filepath.Join(home, "AppData", "Roaming")
			}
		}
	} else {
		baseDir, _ = os.UserHomeDir()
	}

	return InstallerConfig{
		MinecraftDir: filepath.Join(baseDir, ".minecraft"),
		GameDir:      filepath.Join(baseDir, ".imperium-aeternum"),
		IconPNG:      iconPNG,
		HTTPClient: &http.Client{
			Timeout: 120 * time.Second,
		},
		ModrinthAPIBase: ModrinthAPIBase,
		FabricMetaURL:   FabricProfileMetaURL,
		ImperiumRawURL:  ImperiumJarRawURL,
		GitHubLatestAPI: ImperiumLatestReleaseAPI,
	}
}

type LogEntry struct {
	Time    string `json:"time"`
	Level   string `json:"level"`
	Message string `json:"message"`
}

type ProgressSnapshot struct {
	Running bool       `json:"running"`
	Done    bool       `json:"done"`
	Error   string     `json:"error,omitempty"`
	Percent int        `json:"percent"`
	Step    string     `json:"step"`
	Logs    []LogEntry `json:"logs"`
}

type ProgressTracker struct {
	mu          sync.RWMutex
	state       ProgressSnapshot
	subscribers map[chan ProgressSnapshot]struct{}
}

func NewProgressTracker() *ProgressTracker {
	return &ProgressTracker{
		state: ProgressSnapshot{
			Logs: make([]LogEntry, 0, 32),
		},
		subscribers: make(map[chan ProgressSnapshot]struct{}),
	}
}

func (p *ProgressTracker) Reset(step string) {
	p.mu.Lock()
	p.state = ProgressSnapshot{
		Running: true,
		Done:    false,
		Error:   "",
		Percent: 0,
		Step:    step,
		Logs:    make([]LogEntry, 0, 32),
	}
	snap := p.cloneLocked()
	p.broadcastLocked(snap)
	p.mu.Unlock()
}

func (p *ProgressTracker) Update(percent int, step, level, msg string) {
	p.mu.Lock()
	if percent >= 0 {
		p.state.Percent = percent
	}
	if step != "" {
		p.state.Step = step
	}
	if msg != "" {
		if level == "" {
			level = "info"
		}
		p.state.Logs = append(p.state.Logs, LogEntry{
			Time:    time.Now().Format("15:04:05"),
			Level:   level,
			Message: msg,
		})
	}
	snap := p.cloneLocked()
	p.broadcastLocked(snap)
	p.mu.Unlock()
}

func (p *ProgressTracker) Finish(err error) {
	p.mu.Lock()
	p.state.Running = false
	if err != nil {
		p.state.Done = false
		p.state.Error = err.Error()
		p.state.Step = "Fehler bei der Installation"
		p.state.Logs = append(p.state.Logs, LogEntry{
			Time:    time.Now().Format("15:04:05"),
			Level:   "error",
			Message: err.Error(),
		})
	} else {
		p.state.Done = true
		p.state.Error = ""
		p.state.Percent = 100
		p.state.Step = "Bereit für das Imperium!"
		p.state.Logs = append(p.state.Logs, LogEntry{
			Time:    time.Now().Format("15:04:05"),
			Level:   "success",
			Message: "Alle Mods, Fabric 1.21.4, Iris Shaders & LabPBR 1.3 erfolgreich eingerichtet.",
		})
	}
	snap := p.cloneLocked()
	p.broadcastLocked(snap)
	p.mu.Unlock()
}

func (p *ProgressTracker) Snapshot() ProgressSnapshot {
	p.mu.RLock()
	defer p.mu.RUnlock()
	return p.cloneLocked()
}

func (p *ProgressTracker) Subscribe() (chan ProgressSnapshot, func()) {
	ch := make(chan ProgressSnapshot, 16)
	p.mu.Lock()
	p.subscribers[ch] = struct{}{}
	snap := p.cloneLocked()
	p.mu.Unlock()

	ch <- snap
	unsub := func() {
		p.mu.Lock()
		delete(p.subscribers, ch)
		close(ch)
		p.mu.Unlock()
	}
	return ch, unsub
}

func (p *ProgressTracker) cloneLocked() ProgressSnapshot {
	logsCopy := make([]LogEntry, len(p.state.Logs))
	copy(logsCopy, p.state.Logs)
	s := p.state
	s.Logs = logsCopy
	return s
}

func (p *ProgressTracker) broadcastLocked(snap ProgressSnapshot) {
	for ch := range p.subscribers {
		select {
		case ch <- snap:
		default:
			// drop if slow consumer; next update will sync full snapshot
		}
	}
}

type StatusResponse struct {
	MinecraftDir     string   `json:"minecraftDir"`
	MinecraftExists  bool     `json:"minecraftExists"`
	GameDir          string   `json:"gameDir"`
	GameDirExists    bool     `json:"gameDirExists"`
	FabricInstalled  bool     `json:"fabricInstalled"`
	ProfileInstalled bool     `json:"profileInstalled"`
	ImperiumInstalled bool    `json:"imperiumInstalled"`
	IrisInstalled    bool     `json:"irisInstalled"`
	SodiumInstalled  bool     `json:"sodiumInstalled"`
	ShaderInstalled  bool     `json:"shaderInstalled"`
	IrisConfigured   bool     `json:"irisConfigured"`
	LabPBRConfigured bool     `json:"labPbrConfigured"`
	ReadyToPlay      bool     `json:"readyToPlay"`
	RAM              string   `json:"ram"`
	InstalledMods    []string `json:"installedMods"`
	InstalledShaders []string `json:"installedShaders"`
	CurrentVersion   string   `json:"currentVersion"`
	LatestVersion    string   `json:"latestVersion"`
	UpdateAvailable  bool     `json:"updateAvailable"`
}

type Installer struct {
	cfg       InstallerConfig
	progress  *ProgressTracker
	installMu sync.Mutex

	latestMu      sync.Mutex
	latestChecked time.Time
	latestVersion string
}

func NewInstaller(cfg InstallerConfig, tracker *ProgressTracker) *Installer {
	if cfg.HTTPClient == nil {
		cfg.HTTPClient = &http.Client{Timeout: 120 * time.Second}
	}
	if cfg.ModrinthAPIBase == "" {
		cfg.ModrinthAPIBase = ModrinthAPIBase
	}
	if cfg.FabricMetaURL == "" {
		cfg.FabricMetaURL = FabricProfileMetaURL
	}
	if cfg.ImperiumRawURL == "" {
		cfg.ImperiumRawURL = ImperiumJarRawURL
	}
	if cfg.GitHubLatestAPI == "" {
		cfg.GitHubLatestAPI = ImperiumLatestReleaseAPI
	}
	if tracker == nil {
		tracker = NewProgressTracker()
	}
	return &Installer{
		cfg:      cfg,
		progress: tracker,
	}
}

func normalizeRAM(ram string) string {
	switch strings.ToUpper(strings.TrimSpace(ram)) {
	case "4G", "4", "4GB":
		return "4G"
	case "6G", "6", "6GB":
		return "6G"
	case "8G", "8", "8GB":
		return "8G"
	default:
		return "4G"
	}
}

var xmxPattern = regexp.MustCompile(`-Xmx(\d+[Gg])`)

func (inst *Installer) GetStatus(ctx context.Context) StatusResponse {
	res := StatusResponse{
		MinecraftDir:     inst.cfg.MinecraftDir,
		GameDir:          inst.cfg.GameDir,
		RAM:              "4G",
		InstalledMods:    []string{},
		InstalledShaders: []string{},
		CurrentVersion:   ModVersion,
		LatestVersion:    ModVersion,
	}

	if fi, err := os.Stat(inst.cfg.MinecraftDir); err == nil && fi.IsDir() {
		res.MinecraftExists = true
	}
	if fi, err := os.Stat(inst.cfg.GameDir); err == nil && fi.IsDir() {
		res.GameDirExists = true
	}

	fabricJSON := filepath.Join(inst.cfg.MinecraftDir, "versions", FabricVersionID, FabricVersionID+".json")
	if _, err := os.Stat(fabricJSON); err == nil {
		res.FabricInstalled = true
	}

	// Inspect launcher_profiles.json for our profile & RAM setting
	profilesPath := filepath.Join(inst.cfg.MinecraftDir, "launcher_profiles.json")
	if raw, err := os.ReadFile(profilesPath); err == nil {
		var doc map[string]any
		if json.Unmarshal(raw, &doc) == nil {
			if profiles, ok := doc["profiles"].(map[string]any); ok {
				if prof, ok := profiles[ProfileKey].(map[string]any); ok {
					res.ProfileInstalled = true
					if args, ok := prof["javaArgs"].(string); ok {
						if m := xmxPattern.FindStringSubmatch(args); len(m) == 2 {
							res.RAM = normalizeRAM(m[1])
						}
					}
				}
			}
		}
	}

	// Inspect mods/
	modsDir := filepath.Join(inst.cfg.GameDir, "mods")
	if entries, err := os.ReadDir(modsDir); err == nil {
		for _, e := range entries {
			if e.IsDir() || !strings.HasSuffix(strings.ToLower(e.Name()), ".jar") {
				continue
			}
			name := e.Name()
			res.InstalledMods = append(res.InstalledMods, name)
			low := strings.ToLower(name)
			if strings.Contains(low, "imperium-aeternum") {
				res.ImperiumInstalled = true
			}
			if strings.Contains(low, "iris") {
				res.IrisInstalled = true
			}
			if strings.Contains(low, "sodium") {
				res.SodiumInstalled = true
			}
		}
		sort.Strings(res.InstalledMods)
	}

	// Inspect shaderpacks/
	shadersDir := filepath.Join(inst.cfg.GameDir, "shaderpacks")
	if entries, err := os.ReadDir(shadersDir); err == nil {
		for _, e := range entries {
			if e.IsDir() || !strings.HasSuffix(strings.ToLower(e.Name()), ".zip") {
				continue
			}
			res.InstalledShaders = append(res.InstalledShaders, e.Name())
			res.ShaderInstalled = true
			txtPath := filepath.Join(shadersDir, e.Name()+".txt")
			if b, err := os.ReadFile(txtPath); err == nil && strings.Contains(string(b), "RP_MODE=3") {
				res.LabPBRConfigured = true
			}
		}
		sort.Strings(res.InstalledShaders)
	}

	// Inspect config/iris.properties
	irisProps := filepath.Join(inst.cfg.GameDir, "config", "iris.properties")
	if b, err := os.ReadFile(irisProps); err == nil {
		content := string(b)
		if strings.Contains(content, "enableShaders=true") && strings.Contains(content, "shaderPack=") {
			res.IrisConfigured = true
		}
	}

	res.ReadyToPlay = res.FabricInstalled &&
		res.ProfileInstalled &&
		res.ImperiumInstalled &&
		res.IrisInstalled &&
		res.SodiumInstalled &&
		res.ShaderInstalled &&
		res.IrisConfigured

	// Non-blocking / quick check for newer GitHub release
	if latest := inst.checkLatestVersion(ctx); latest != "" {
		res.LatestVersion = latest
		if compareSemver(latest, ModVersion) > 0 {
			res.UpdateAvailable = true
		}
	}

	return res
}

func (inst *Installer) checkLatestVersion(ctx context.Context) string {
	inst.latestMu.Lock()
	if time.Since(inst.latestChecked) < 10*time.Minute && inst.latestVersion != "" {
		v := inst.latestVersion
		inst.latestMu.Unlock()
		return v
	}
	inst.latestMu.Unlock()

	checkCtx, cancel := context.WithTimeout(ctx, 2500*time.Millisecond)
	defer cancel()

	req, err := http.NewRequestWithContext(checkCtx, http.MethodGet, inst.cfg.GitHubLatestAPI, nil)
	if err != nil {
		return ""
	}
	req.Header.Set("User-Agent", UserAgent)
	req.Header.Set("Accept", "application/vnd.github+json")

	resp, err := inst.cfg.HTTPClient.Do(req)
	if err != nil {
		return ""
	}
	defer resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		return ""
	}

	var rel struct {
		TagName string `json:"tag_name"`
	}
	if err := json.NewDecoder(resp.Body).Decode(&rel); err != nil {
		return ""
	}
	v := strings.TrimPrefix(strings.TrimSpace(rel.TagName), "v")
	if v == "" {
		return ""
	}

	inst.latestMu.Lock()
	inst.latestVersion = v
	inst.latestChecked = time.Now()
	inst.latestMu.Unlock()
	return v
}

func compareSemver(a, b string) int {
	aParts := strings.Split(strings.Split(a, "+")[0], ".")
	bParts := strings.Split(strings.Split(b, "+")[0], ".")
	maxLen := len(aParts)
	if len(bParts) > maxLen {
		maxLen = len(bParts)
	}
	for i := 0; i < maxLen; i++ {
		var ai, bi int
		if i < len(aParts) {
			fmt.Sscanf(aParts[i], "%d", &ai)
		}
		if i < len(bParts) {
			fmt.Sscanf(bParts[i], "%d", &bi)
		}
		if ai > bi {
			return 1
		}
		if ai < bi {
			return -1
		}
	}
	return 0
}

// Install runs the full 5-stage One-Click installation pipeline.
func (inst *Installer) Install(ctx context.Context, ram string) error {
	if !inst.installMu.TryLock() {
		return errors.New("eine Installation läuft bereits")
	}
	defer inst.installMu.Unlock()

	ram = normalizeRAM(ram)
	inst.progress.Reset("Initialisiere IMPERIUM: AETERNUM Setup...")
	inst.progress.Update(2, "Starte One-Click Setup", "info", fmt.Sprintf("Ziel-RAM: %s | Minecraft %s + Fabric %s", ram, MinecraftVersion, FabricLoaderVersion))

	// Step 1: Fabric Loader 0.16.10 for Minecraft 1.21.4
	inst.progress.Update(8, "Installiere Fabric Loader 0.16.10 (1.21.4)...", "info", "Lade Fabric-Loader-Profil von meta.fabricmc.net...")
	if err := InstallFabricProfile(ctx, inst.cfg.HTTPClient, inst.cfg.FabricMetaURL, inst.cfg.MinecraftDir); err != nil {
		inst.progress.Finish(err)
		return err
	}
	inst.progress.Update(18, "Fabric Loader 0.16.10 installiert", "success", "Fabric-Profil gespeichert: "+FabricVersionID+".json")

	// Step 2: Isolated game directory %APPDATA%\.imperium-aeternum
	inst.progress.Update(22, "Erstelle isoliertes Spielverzeichnis...", "info", "Prüfe Verzeichnisstruktur: "+inst.cfg.GameDir)
	for _, sub := range []string{"mods", "shaderpacks", "config"} {
		if err := os.MkdirAll(filepath.Join(inst.cfg.GameDir, sub), 0o755); err != nil {
			err = fmt.Errorf("konnte Unterordner %s nicht erstellen: %w", sub, err)
			inst.progress.Finish(err)
			return err
		}
	}
	inst.progress.Update(26, "Spielverzeichnis bereit", "success", "Deine bestehenden Welten & Mods in .minecraft bleiben 100 % unberührt.")

	// Step 3a: Download IMPERIUM: AETERNUM mod jar
	inst.progress.Update(30, "Lade IMPERIUM: AETERNUM v2.1.0...", "info", "Suche IMPERIUM: AETERNUM 2.1.0+1.21.4.jar auf GitHub...")
	impFile, impURL, err := ResolveImperiumJar(ctx, inst.cfg.HTTPClient, inst.cfg.ImperiumRawURL, inst.cfg.GitHubLatestAPI)
	if err != nil {
		inst.progress.Finish(err)
		return err
	}
	modsDir := filepath.Join(inst.cfg.GameDir, "mods")
	removeMatchingFiles(modsDir, "imperium-aeternum", ".jar", impFile)
	if err := DownloadFile(ctx, inst.cfg.HTTPClient, impURL, filepath.Join(modsDir, impFile)); err != nil {
		err = fmt.Errorf("IMPERIUM: AETERNUM Download fehlgeschlagen: %w", err)
		inst.progress.Finish(err)
		return err
	}
	inst.progress.Update(44, "IMPERIUM: AETERNUM geladen", "success", "Installiert: "+impFile)

	// Step 3b: Download Fabric dependencies from Modrinth API v2
	basePct := 46
	stepPct := 7 // 5 mods -> 46..81%
	for idx, mod := range RequiredFabricMods {
		pct := basePct + idx*stepPct
		inst.progress.Update(pct, fmt.Sprintf("Lade %s (1.21.4 Fabric)...", mod.Name), "info", fmt.Sprintf("Frage Modrinth API v2 für %s (%s) ab...", mod.Name, mod.ID))
		fname, dlURL, err := ResolveModrinthFile(ctx, inst.cfg.HTTPClient, inst.cfg.ModrinthAPIBase, mod.ID, mod.Loader, mod.GameVersion, false)
		if err != nil {
			err = fmt.Errorf("Modrinth-Auflösung für %s fehlgeschlagen: %w", mod.Name, err)
			inst.progress.Finish(err)
			return err
		}
		removeMatchingFiles(modsDir, mod.PrefixMatch, ".jar", fname)
		if err := DownloadFile(ctx, inst.cfg.HTTPClient, dlURL, filepath.Join(modsDir, fname)); err != nil {
			err = fmt.Errorf("Download von %s fehlgeschlagen: %w", mod.Name, err)
			inst.progress.Finish(err)
			return err
		}
		inst.progress.Update(pct+stepPct-1, fmt.Sprintf("%s installiert", mod.Name), "success", "Installiert: "+fname)
	}

	// Step 4: Complementary Shaders — Unbound + Iris + LabPBR 1.3
	inst.progress.Update(83, "Lade Complementary Shaders — Unbound...", "info", "Frage Modrinth API v2 für Complementary Shaders (R6NEzAwj) ab...")
	shaderFile, shaderURL, err := ResolveModrinthFile(ctx, inst.cfg.HTTPClient, inst.cfg.ModrinthAPIBase, DefaultShaderSpec.ID, DefaultShaderSpec.Loader, DefaultShaderSpec.GameVersion, true)
	if err != nil {
		err = fmt.Errorf("Complementary Shaders Auflösung fehlgeschlagen: %w", err)
		inst.progress.Finish(err)
		return err
	}
	shadersDir := filepath.Join(inst.cfg.GameDir, "shaderpacks")
	removeMatchingFiles(shadersDir, DefaultShaderSpec.PrefixMatch, ".zip", shaderFile)
	if err := DownloadFile(ctx, inst.cfg.HTTPClient, shaderURL, filepath.Join(shadersDir, shaderFile)); err != nil {
		err = fmt.Errorf("Complementary Shaders Download fehlgeschlagen: %w", err)
		inst.progress.Finish(err)
		return err
	}
	inst.progress.Update(91, "Konfiguriere Iris Shaders & LabPBR 1.3...", "info", "Aktiviere "+shaderFile+" mit RP_MODE=3 (LabPBR 1.3) & WATER_STYLE=2...")
	if err := WriteIrisConfig(inst.cfg.GameDir, shaderFile); err != nil {
		err = fmt.Errorf("Iris/LabPBR Konfiguration fehlgeschlagen: %w", err)
		inst.progress.Finish(err)
		return err
	}
	inst.progress.Update(94, "LabPBR 1.3 vorkonfiguriert", "success", "64×64 Marmor- & Gold-Reflexionen sofort aktiv (iris.properties & Shader-Preset geschrieben).")

	// Step 5: Upsert official Minecraft Launcher profile (lossless + backup)
	inst.progress.Update(96, "Verbinde mit offiziellem Minecraft Launcher...", "info", "Erstelle Backup & trage Profil in launcher_profiles.json ein...")
	if err := UpsertMinecraftProfile(inst.cfg.MinecraftDir, inst.cfg.GameDir, ram, inst.cfg.IconPNG); err != nil {
		err = fmt.Errorf("Profil-Eintrag in launcher_profiles.json fehlgeschlagen: %w", err)
		inst.progress.Finish(err)
		return err
	}
	inst.progress.Update(99, "Minecraft-Profil aktiviert", "success", "Profil „"+ProfileDisplayName+"“ mit "+ram+" RAM eingetragen.")

	inst.progress.Finish(nil)
	return nil
}

// BuildModrinthVersionsURL builds the canonical Modrinth v2 project versions query URL.
func BuildModrinthVersionsURL(apiBase, projectID, loader, gameVersion string) string {
	base := strings.TrimRight(apiBase, "/")
	q := url.Values{}
	if loader != "" {
		q.Set("loaders", fmt.Sprintf(`["%s"]`, loader))
	}
	if gameVersion != "" {
		q.Set("game_versions", fmt.Sprintf(`["%s"]`, gameVersion))
	}
	if len(q) == 0 {
		return fmt.Sprintf("%s/project/%s/version", base, projectID)
	}
	return fmt.Sprintf("%s/project/%s/version?%s", base, projectID, q.Encode())
}

type modrinthVersion struct {
	VersionNumber string `json:"version_number"`
	Files         []struct {
		URL      string `json:"url"`
		Filename string `json:"filename"`
		Primary  bool   `json:"primary"`
	} `json:"files"`
}

// ResolveModrinthFile resolves the latest matching file from Modrinth API v2.
// If fallbackWithoutGameVersion is true and no version matches the specific gameVersion,
// it retries without the game_versions filter (useful for shaders like Complementary).
func ResolveModrinthFile(ctx context.Context, client *http.Client, apiBase, projectID, loader, gameVersion string, fallbackWithoutGameVersion bool) (string, string, error) {
	u := BuildModrinthVersionsURL(apiBase, projectID, loader, gameVersion)
	fname, dlURL, err := fetchFirstModrinthFile(ctx, client, u)
	if err == nil {
		return fname, dlURL, nil
	}
	if fallbackWithoutGameVersion && gameVersion != "" {
		uFallback := BuildModrinthVersionsURL(apiBase, projectID, loader, "")
		return fetchFirstModrinthFile(ctx, client, uFallback)
	}
	return "", "", err
}

func fetchFirstModrinthFile(ctx context.Context, client *http.Client, reqURL string) (string, string, error) {
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, reqURL, nil)
	if err != nil {
		return "", "", err
	}
	req.Header.Set("User-Agent", UserAgent)

	resp, err := client.Do(req)
	if err != nil {
		return "", "", err
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return "", "", fmt.Errorf("Modrinth API HTTP %d für %s", resp.StatusCode, reqURL)
	}

	var versions []modrinthVersion
	if err := json.NewDecoder(resp.Body).Decode(&versions); err != nil {
		return "", "", fmt.Errorf("ungültige Modrinth JSON-Antwort: %w", err)
	}
	if len(versions) == 0 {
		return "", "", fmt.Errorf("keine passende Version auf Modrinth gefunden (%s)", reqURL)
	}

	for _, v := range versions {
		for _, f := range v.Files {
			if f.Primary && f.URL != "" && f.Filename != "" {
				return f.Filename, f.URL, nil
			}
		}
		if len(v.Files) > 0 && v.Files[0].URL != "" && v.Files[0].Filename != "" {
			return v.Files[0].Filename, v.Files[0].URL, nil
		}
	}
	return "", "", errors.New("keine herunterladbare Datei in der Modrinth-Version gefunden")
}

// ResolveImperiumJar checks the direct raw GitHub URL for v2.1.0+1.21.4.jar
// and falls back to the GitHub Releases `latest` API if not found.
func ResolveImperiumJar(ctx context.Context, client *http.Client, rawURL, latestReleaseAPI string) (string, string, error) {
	headReq, err := http.NewRequestWithContext(ctx, http.MethodHead, rawURL, nil)
	if err == nil {
		headReq.Header.Set("User-Agent", UserAgent)
		if resp, err := client.Do(headReq); err == nil {
			resp.Body.Close()
			if resp.StatusCode == http.StatusOK {
				return ImperiumJarFilename, rawURL, nil
			}
		}
	}

	// Fallback: GitHub Releases latest API
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, latestReleaseAPI, nil)
	if err != nil {
		return "", "", err
	}
	req.Header.Set("User-Agent", UserAgent)
	req.Header.Set("Accept", "application/vnd.github+json")

	resp, err := client.Do(req)
	if err != nil {
		return "", "", fmt.Errorf("GitHub Releases Fallback fehlgeschlagen: %w", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return "", "", fmt.Errorf("GitHub Releases API HTTP %d", resp.StatusCode)
	}

	var rel struct {
		Assets []struct {
			Name               string `json:"name"`
			BrowserDownloadURL string `json:"browser_download_url"`
		} `json:"assets"`
	}
	if err := json.NewDecoder(resp.Body).Decode(&rel); err != nil {
		return "", "", fmt.Errorf("GitHub Releases JSON ungültig: %w", err)
	}
	for _, asset := range rel.Assets {
		low := strings.ToLower(asset.Name)
		if strings.HasSuffix(low, ".jar") && !strings.Contains(low, "sources") && asset.BrowserDownloadURL != "" {
			return asset.Name, asset.BrowserDownloadURL, nil
		}
	}
	return "", "", errors.New("keine IMPERIUM: AETERNUM .jar im GitHub Release gefunden")
}

// InstallFabricProfile downloads the Fabric Loader 0.16.10 profile JSON for Minecraft 1.21.4
// directly into <minecraftDir>/versions/fabric-loader-0.16.10-1.21.4/fabric-loader-0.16.10-1.21.4.json.
func InstallFabricProfile(ctx context.Context, client *http.Client, metaURL, minecraftDir string) error {
	versionDir := filepath.Join(minecraftDir, "versions", FabricVersionID)
	if err := os.MkdirAll(versionDir, 0o755); err != nil {
		return fmt.Errorf("konnte Fabric-Versionsordner nicht erstellen: %w", err)
	}
	dest := filepath.Join(versionDir, FabricVersionID+".json")
	if err := DownloadFile(ctx, client, metaURL, dest); err != nil {
		return fmt.Errorf("Fabric-Profil Download fehlgeschlagen: %w", err)
	}
	// Quick JSON sanity check
	raw, err := os.ReadFile(dest)
	if err != nil {
		return err
	}
	var parsed map[string]any
	if err := json.Unmarshal(raw, &parsed); err != nil {
		return fmt.Errorf("heruntergeladenes Fabric-Profil ist kein gültiges JSON: %w", err)
	}
	return nil
}

// WriteIrisConfig writes <gameDir>/config/iris.properties and <gameDir>/shaderpacks/<shaderZip>.txt
// with LabPBR 1.3 (RP_MODE=3) and WATER_STYLE=2 pre-enabled.
func WriteIrisConfig(gameDir, shaderZipName string) error {
	configDir := filepath.Join(gameDir, "config")
	shadersDir := filepath.Join(gameDir, "shaderpacks")
	if err := os.MkdirAll(configDir, 0o755); err != nil {
		return err
	}
	if err := os.MkdirAll(shadersDir, 0o755); err != nil {
		return err
	}

	irisPropsPath := filepath.Join(configDir, "iris.properties")
	irisContent := strings.Join([]string{
		"# Auto-configured by IMPERIUM: AETERNUM Launcher v" + ModVersion,
		"shaderPack=" + shaderZipName,
		"enableShaders=true",
		"enableDebugOptions=false",
		"disableUpdateMessage=false",
		"allowUnknownShaders=false",
		"",
	}, "\n")
	if err := os.WriteFile(irisPropsPath, []byte(irisContent), 0o644); err != nil {
		return err
	}

	shaderTxtPath := filepath.Join(shadersDir, shaderZipName+".txt")
	existingProps := readSimpleProperties(shaderTxtPath)
	existingProps["RP_MODE"] = "3"
	existingProps["WATER_STYLE"] = "2"

	keys := make([]string, 0, len(existingProps))
	for k := range existingProps {
		keys = append(keys, k)
	}
	sort.Strings(keys)

	var sb strings.Builder
	sb.WriteString("# Auto-configured by IMPERIUM: AETERNUM Launcher v" + ModVersion + " (LabPBR 1.3)\n")
	for _, k := range keys {
		sb.WriteString(k + "=" + existingProps[k] + "\n")
	}
	return os.WriteFile(shaderTxtPath, []byte(sb.String()), 0o644)
}

func readSimpleProperties(path string) map[string]string {
	out := make(map[string]string)
	f, err := os.Open(path)
	if err != nil {
		return out
	}
	defer f.Close()
	sc := bufio.NewScanner(f)
	for sc.Scan() {
		line := strings.TrimSpace(sc.Text())
		if line == "" || strings.HasPrefix(line, "#") {
			continue
		}
		if idx := strings.IndexByte(line, '='); idx > 0 {
			out[strings.TrimSpace(line[:idx])] = strings.TrimSpace(line[idx+1:])
		}
	}
	return out
}

// UpsertMinecraftProfile losslessly reads <minecraftDir>/launcher_profiles.json,
// writes a backup launcher_profiles.json.imperium.bak, and inserts or updates
// the "imperium_aeternum_1_21_4" profile without touching any existing profiles.
func UpsertMinecraftProfile(minecraftDir, gameDir, ram string, iconPNG []byte) error {
	if err := os.MkdirAll(minecraftDir, 0o755); err != nil {
		return err
	}
	profilesPath := filepath.Join(minecraftDir, "launcher_profiles.json")
	backupPath := filepath.Join(minecraftDir, "launcher_profiles.json.imperium.bak")

	doc := make(map[string]any)
	if raw, err := os.ReadFile(profilesPath); err == nil {
		// Always create a backup of the original file before mutating
		if err := os.WriteFile(backupPath, raw, 0o644); err != nil {
			return fmt.Errorf("konnte Backup nicht erstellen: %w", err)
		}
		if len(strings.TrimSpace(string(raw))) > 0 {
			if err := json.Unmarshal(raw, &doc); err != nil {
				return fmt.Errorf("bestehende launcher_profiles.json ist beschädigt: %w", err)
			}
		}
	} else if !errors.Is(err, os.ErrNotExist) {
		return err
	}

	profiles, ok := doc["profiles"].(map[string]any)
	if !ok || profiles == nil {
		profiles = make(map[string]any)
		doc["profiles"] = profiles
	}
	if _, hasVer := doc["version"]; !hasVer {
		doc["version"] = 3
	}

	nowISO := time.Now().UTC().Format("2006-01-02T15:04:05.000Z")
	createdISO := nowISO
	if existing, ok := profiles[ProfileKey].(map[string]any); ok {
		if c, ok := existing["created"].(string); ok && c != "" {
			createdISO = c
		}
	}

	iconDataURI := "Furnace"
	if len(iconPNG) > 0 {
		iconDataURI = "data:image/png;base64," + base64.StdEncoding.EncodeToString(iconPNG)
	}

	profiles[ProfileKey] = map[string]any{
		"created":       createdISO,
		"gameDir":       gameDir,
		"icon":          iconDataURI,
		"javaArgs":      fmt.Sprintf("-Xmx%s -XX:+UnlockExperimentalVMOptions -XX:+UseG1GC", normalizeRAM(ram)),
		"lastUsed":      nowISO,
		"lastVersionId": FabricVersionID,
		"name":          ProfileDisplayName,
		"type":          "custom",
	}

	encoded, err := json.MarshalIndent(doc, "", "  ")
	if err != nil {
		return err
	}
	encoded = append(encoded, '\n')

	tmpPath := profilesPath + ".tmp"
	if err := os.WriteFile(tmpPath, encoded, 0o644); err != nil {
		return err
	}
	return os.Rename(tmpPath, profilesPath)
}

func DownloadFile(ctx context.Context, client *http.Client, rawURL, destPath string) error {
	if err := os.MkdirAll(filepath.Dir(destPath), 0o755); err != nil {
		return err
	}

	req, err := http.NewRequestWithContext(ctx, http.MethodGet, rawURL, nil)
	if err != nil {
		return err
	}
	req.Header.Set("User-Agent", UserAgent)

	resp, err := client.Do(req)
	if err != nil {
		return err
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return fmt.Errorf("HTTP %d beim Laden von %s", resp.StatusCode, rawURL)
	}

	tmpPath := destPath + ".part"
	f, err := os.Create(tmpPath)
	if err != nil {
		return err
	}
	if _, err := io.Copy(f, resp.Body); err != nil {
		f.Close()
		os.Remove(tmpPath)
		return err
	}
	if err := f.Close(); err != nil {
		os.Remove(tmpPath)
		return err
	}
	return os.Rename(tmpPath, destPath)
}

func removeMatchingFiles(dir, prefix, ext, keepFilename string) {
	if prefix == "" {
		return
	}
	entries, err := os.ReadDir(dir)
	if err != nil {
		return
	}
	lowPrefix := strings.ToLower(prefix)
	lowExt := strings.ToLower(ext)
	for _, e := range entries {
		if e.IsDir() {
			continue
		}
		name := e.Name()
		if name == keepFilename {
			continue
		}
		low := strings.ToLower(name)
		if strings.HasPrefix(low, lowPrefix) && strings.HasSuffix(low, lowExt) {
			_ = os.Remove(filepath.Join(dir, name))
		}
	}
}
