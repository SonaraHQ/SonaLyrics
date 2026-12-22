# Copilot instructions

The full instructions for coding agents are in [AGENTS.md](../AGENTS.md) at the repository root. Read it before you change anything. The rules that matter most:

- Base your branch on `dev` and open the PR against `dev`: every change is tested there before a release.
- LavaLyrics' packages, plugin name, config, REST endpoints and events stay the same.
- It has to start on Lavalink too: a class that needs SonaPlayer goes under `com.github.sonarahq.sonalyrics`.
- Build with JDK 17: `./gradlew build`. Then start the plugin on Lavalink and on SonaLink.
- Commits use Conventional Commits (`fix: ...`, `feat: ...`). Leave the version and `CHANGELOG.md` to the maintainers.
- Change only what the task needs. A person reviews and runs the change before a PR goes up, and the PR description says that AI helped.
