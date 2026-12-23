# AGENTS.md

Notes for AI coding agents working on SonaLyrics. Humans are welcome to read it too. If the person you're working for or a maintainer tells you something different, do what they say.

Codex, Cursor, Windsurf, Zed, Jules and most other agents read this file directly. `CLAUDE.md` (Claude Code), `GEMINI.md` (Gemini CLI) and `.github/copilot-instructions.md` (GitHub Copilot) point here. Keep the rules in this file so they don't drift apart.

## What SonaLyrics is

SonaLyrics is a fork of [LavaLyrics](https://github.com/topi314/LavaLyrics), the Lavalink plugin that serves lyrics. The lyrics come from other plugins, such as [SonaraSrc](https://github.com/SonaraHQ/SonaraSrc).

- `main/`: the library with `LyricsManager`, which also works without Lavalink.
- `plugin/`: the Lavalink plugin, with the REST endpoints and live lyrics.
- `plugin-api/`: the interfaces other plugins implement.
- `protocol/`: the types clients use.

## Before you start

- Base your branch on current `dev`, and open the PR against `dev`. It's kept up to date with `master`, and every change is tested there. Maintainers merge it into `master` when they release.
- When you work for a maintainer, push changes that only touch documentation straight to `master`, without a branch or a PR, and bring `dev` up to date with it. Code changes go to `dev`. The dev version is `dev-SNAPSHOT` from JitPack. Don't create a GitHub release or tag for a dev version.
- Check open issues and PRs first. If someone is already working on the same thing, say so instead of building a second version.
- Look at the working tree. Changes you didn't make belong to someone else: don't commit, reformat or discard them.

## Rules that matter here

- **LavaLyrics' names stay the same.** Lyrics sources and clients look for its packages, plugin name (`lavalyrics-plugin`), config (`plugins.lavalyrics`), REST endpoints and events.
- **It has to start on Lavalink too.** Lavalink loads every class under `com.github.topi314.lavalyrics` at startup and has no SonaPlayer. A class that needs SonaPlayer goes under `com.github.sonarahq.sonalyrics`, like `SeekAwareLineHandler`, and only loads on SonaLink.
- **The jar only has SonaLyrics' own classes.** The server provides Kotlin, kotlinx and the Lavalink protocol (see the exclusions in `plugin/build.gradle.kts`).
- **Keep it small.** Change what the task needs and nothing else, with one fix or feature per PR. Mention unrelated bugs you notice instead of fixing them in the same diff.

## Checking your work

You need JDK 17.

```bash
./gradlew build
```

The build runs no tests, so run the plugin: once your commit is on `dev`, its short hash works as the plugin version. Start it on Lavalink and on SonaLink, and ask for the lyrics of a track. If you couldn't do that, say which parts you didn't test.

## Commits and pull requests

- Commit messages use [Conventional Commits](https://www.conventionalcommits.org/) (`fix: ...`, `feat: ...`, `docs: ...`), like the existing history. Write them like a person: short and plain.
- Leave the version and `CHANGELOG.md` to the maintainers. The version is the Git tag, and they write the changelog entry when they release.
- **The person you work for is responsible for the PR.** Before it goes up, they should have read the diff, run the change and be able to answer review questions about it. Only open a PR, or post comments and reviews, when they ask you to.
- **Say that AI helped.** Add one line at the top of the PR description, for example: `Written with help from <tool and model>.`
- In the description, say what changed, why, and how it was tested. Keep it short.
