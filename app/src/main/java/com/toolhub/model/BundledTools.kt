package com.toolhub.model

data class BundledToolSpec(
    val name: String,
    val owner: String,
    val repo: String,
    val category: ToolCategory,
    val language: String,
    val runCommand: String,
    val description: String
)

object BundledTools {
    val specs: List<BundledToolSpec> = listOf(
        BundledToolSpec("ripgrep", "BurntSushi", "ripgrep", ToolCategory.DEVELOPMENT, "Rust", "rg", "Fast recursive code search tool (grep alternative)."),
        BundledToolSpec("fd", "sharkdp", "fd", ToolCategory.DEVELOPMENT, "Rust", "fd", "Simple, fast and user-friendly file search (find alternative)."),
        BundledToolSpec("bat", "sharkdp", "bat", ToolCategory.SYSTEM, "Rust", "bat", "Modern cat clone with syntax highlighting and git integration."),
        BundledToolSpec("hyperfine", "sharkdp", "hyperfine", ToolCategory.DEVELOPMENT, "Rust", "hyperfine", "Command-line benchmarking tool for measuring commands."),
        BundledToolSpec("fzf", "junegunn", "fzf", ToolCategory.DEVELOPMENT, "Go", "fzf", "Interactive fuzzy finder for the terminal."),
        BundledToolSpec("jq", "jqlang", "jq", ToolCategory.DEVELOPMENT, "C", "jq", "Lightweight command-line JSON processor."),
        BundledToolSpec("yt-dlp", "yt-dlp", "yt-dlp", ToolCategory.NETWORK, "Python", "yt-dlp", "Feature-rich command-line media downloader."),
        BundledToolSpec("tldr", "tldr-pages", "tldr", ToolCategory.OTHER, "Shell", "tldr", "Community-driven simplified man pages for common commands."),
        BundledToolSpec("httpie", "httpie", "httpie", ToolCategory.NETWORK, "Python", "http", "User-friendly command-line HTTP client for APIs and web."),
        BundledToolSpec("curl", "curl", "curl", ToolCategory.NETWORK, "C", "curl", "Tool to transfer data with URLs over many protocols."),
        BundledToolSpec("wget2", "rockdaboot", "wget2", ToolCategory.NETWORK, "C", "wget2", "Fast file and website downloader."),
        BundledToolSpec("lazygit", "jesseduffield", "lazygit", ToolCategory.DEVELOPMENT, "Go", "lazygit", "Simple terminal UI for git commands."),
        BundledToolSpec("gh", "cli", "cli", ToolCategory.DEVELOPMENT, "Go", "gh", "GitHub official command-line tool."),
        BundledToolSpec("uv", "astral-sh", "uv", ToolCategory.DEVELOPMENT, "Rust", "uv", "Very fast Python package and project manager."),
        BundledToolSpec("ruff", "astral-sh", "ruff", ToolCategory.DEVELOPMENT, "Rust", "ruff", "Fast Python linter and code formatter."),
        BundledToolSpec("pre-commit", "pre-commit", "pre-commit", ToolCategory.DEVELOPMENT, "Python", "pre-commit", "Framework for managing multi-language git hooks."),
        BundledToolSpec("oh-my-posh", "JanDeDobbeleer", "oh-my-posh", ToolCategory.SYSTEM, "Go", "oh-my-posh", "Prompt theme engine for any shell."),
        BundledToolSpec("starship", "starship", "starship", ToolCategory.SYSTEM, "Rust", "starship", "Minimal, fast and customizable cross-shell prompt."),
        BundledToolSpec("zellij", "zellij-org", "zellij", ToolCategory.SYSTEM, "Rust", "zellij", "Terminal workspace and multiplexer."),
        BundledToolSpec("tmux", "tmux", "tmux", ToolCategory.SYSTEM, "C", "tmux", "Terminal multiplexer for managing sessions and panes."),
        BundledToolSpec("neovim", "neovim", "neovim", ToolCategory.DEVELOPMENT, "C", "nvim", "Extensible terminal-based text editor."),
        BundledToolSpec("lazydocker", "jesseduffield", "lazydocker", ToolCategory.SYSTEM, "Go", "lazydocker", "Terminal UI for managing Docker containers and images."),
        BundledToolSpec("compose", "docker", "compose", ToolCategory.SYSTEM, "Go", "docker-compose", "Define and run multi-container Docker applications."),
        BundledToolSpec("kubectl", "kubernetes", "kubectl", ToolCategory.SYSTEM, "Go", "kubectl", "Command-line tool for Kubernetes clusters."),
        BundledToolSpec("helm", "helm", "helm", ToolCategory.SYSTEM, "Go", "helm", "Package manager for Kubernetes applications."),
        BundledToolSpec("vegeta", "tsenart", "vegeta", ToolCategory.NETWORK, "Go", "vegeta", "HTTP load testing tool and library."),
        BundledToolSpec("hey", "rakyll", "hey", ToolCategory.NETWORK, "Go", "hey", "HTTP load generator for benchmarking web services."),
        BundledToolSpec("speedtest-cli", "sivel", "speedtest-cli", ToolCategory.NETWORK, "Python", "speedtest-cli", "Command-line internet bandwidth speed test."),
        BundledToolSpec("iperf", "esnet", "iperf", ToolCategory.NETWORK, "C", "iperf3", "Active network bandwidth measurement tool."),
        BundledToolSpec("nmap", "nmap", "nmap", ToolCategory.NETWORK, "C", "nmap", "Network exploration and port scanner."),
        BundledToolSpec("gping", "orf", "gping", ToolCategory.NETWORK, "Rust", "gping", "Ping tool with a live latency graph."),
        BundledToolSpec("prettyping", "denilsonsa", "prettyping", ToolCategory.NETWORK, "Shell", "prettyping", "Colorful and friendlier ping wrapper."),
        BundledToolSpec("dog", "ogham", "dog", ToolCategory.NETWORK, "Rust", "dog", "Modern command-line DNS client."),
        BundledToolSpec("zoxide", "ajeetdsouza", "zoxide", ToolCategory.SYSTEM, "Rust", "zoxide", "Smarter cd command that remembers frequent directories."),
        BundledToolSpec("rclone", "rclone", "rclone", ToolCategory.SYSTEM, "Go", "rclone", "Sync and manage files across cloud storage providers."),
        BundledToolSpec("restic", "restic", "restic", ToolCategory.SYSTEM, "Go", "restic", "Fast, secure and efficient backup program."),
        BundledToolSpec("syncthing", "syncthing", "syncthing", ToolCategory.SYSTEM, "Go", "syncthing", "Continuous decentralized file synchronization."),
        BundledToolSpec("aria2", "aria2", "aria2", ToolCategory.NETWORK, "C++", "aria2c", "Lightweight multi-protocol command-line downloader."),
        BundledToolSpec("visidata", "saulpw", "visidata", ToolCategory.DEVELOPMENT, "Python", "vd", "Terminal tool for exploring and analyzing tabular data."),
        BundledToolSpec("glow", "charmbracelet", "glow", ToolCategory.OTHER, "Go", "glow", "Render and read markdown files in the terminal."),
        BundledToolSpec("gum", "charmbracelet", "gum", ToolCategory.DEVELOPMENT, "Go", "gum", "Toolkit for building glamorous shell scripts and prompts."),
        BundledToolSpec("fastfetch", "fastfetch-cli", "fastfetch", ToolCategory.SYSTEM, "C", "fastfetch", "Fast system information tool."),
        BundledToolSpec("eza", "eza-community", "eza", ToolCategory.SYSTEM, "Rust", "eza", "Modern, feature-rich ls replacement."),
        BundledToolSpec("dust", "bootandy", "dust", ToolCategory.SYSTEM, "Rust", "dust", "Intuitive disk usage viewer (du alternative)."),
        BundledToolSpec("bandwhich", "imsnif", "bandwhich", ToolCategory.NETWORK, "Rust", "bandwhich", "Terminal bandwidth utilization monitor by process."),
        BundledToolSpec("tig", "jonas", "tig", ToolCategory.DEVELOPMENT, "C", "tig", "Text-mode interface for git repositories."),
        BundledToolSpec("delta", "dandavison", "delta", ToolCategory.DEVELOPMENT, "Rust", "delta", "Syntax-highlighting pager for git and diff output."),
        BundledToolSpec("procs", "dalance", "procs", ToolCategory.SYSTEM, "Rust", "procs", "Modern replacement for ps with additional features."),
        BundledToolSpec("bottom", "ClementTsang", "bottom", ToolCategory.SYSTEM, "Rust", "btm", "Cross-platform process and system monitor in the terminal."),
        BundledToolSpec("gitui", "extrawurst", "gitui", ToolCategory.DEVELOPMENT, "Rust", "gitui", "Fast terminal UI for git.")
    )

    fun toTools(): List<Tool> = specs.map { spec ->
        Tool(
            id = "bundled_${spec.repo}",
            name = spec.name,
            description = spec.description,
            githubUrl = "https://github.com/${spec.owner}/${spec.repo}",
            repoOwner = spec.owner,
            repoName = spec.repo,
            category = spec.category,
            requiresRoot = false,
            installCommand = "git clone https://github.com/${spec.owner}/${spec.repo}.git",
            runCommand = spec.runCommand,
            language = spec.language,
            stars = 0,
            lastUpdated = "",
            tags = listOf("bundled", spec.category.name.lowercase(), spec.language.lowercase()),
            isInstalled = false,
            installPath = "",
            isDownloaded = false,
            isFavorite = false
        )
    }
}
