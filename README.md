# SonaLyrics

[![JitPack](https://jitpack.io/v/SonaraHQ/SonaLyrics.svg)](https://jitpack.io/#SonaraHQ/SonaLyrics)

SonaLyrics is a plugin for [SonaLink](https://github.com/SonaraHQ/SonaLink) and Lavalink that serves lyrics to your bot, whole or live line by line. It is a fork of [LavaLyrics](https://github.com/topi314/LavaLyrics) by topi314.

It replaces LavaLyrics, so don't install both. The plugin name (`lavalyrics-plugin`), the settings, the REST endpoints and the events are the same, and clients made for LavaLyrics keep working.

Full documentation: **[docs.sonarahq.dev](https://docs.sonarahq.dev/sonalyrics/install.html)**

## Install

You need SonaLink, or Lavalink 4.0.8 or newer. SonaLyrics has no lyrics of its own: another plugin brings the sources, such as [SonaraSrc](https://github.com/SonaraHQ/SonaraSrc).

In `application.yml`:

```yaml
lavalink:
  plugins:
    - dependency: "com.github.SonaraHQ.SonaLyrics:lavalyrics-plugin:1.1.0"
      repository: "https://jitpack.io"

plugins:
  lavalyrics:
    sources: # asked in this order
      - spotify
      - deezer
      - lrclib
```

`dev-SNAPSHOT` as the version gives you the latest build of the `dev` branch.

## API

| Route | Role |
| --- | --- |
| `GET /v4/sessions/{sessionId}/players/{guildId}/track/lyrics` | Lyrics of the current track |
| `GET /v4/lyrics?track={encodedTrack}` | Lyrics of any track |
| `POST /v4/sessions/{sessionId}/players/{guildId}/lyrics/subscribe` | Start live lyrics |
| `DELETE /v4/sessions/{sessionId}/players/{guildId}/lyrics/subscribe` | Stop live lyrics |

The [API page](https://docs.sonarahq.dev/sonalyrics/api.html) has the responses, the events and the `skipTrackSource` parameter. To use SonaLyrics in a JVM bot, see [Without Lavalink](https://docs.sonarahq.dev/sonalyrics/install.html#without-lavalink).

## Changes from LavaLyrics

SonaLyrics is based on LavaLyrics 1.1.0.

- Sources are asked in the configured order ([LavaLyrics#15](https://github.com/topi314/LavaLyrics/pull/15)).
- When a source fails, the next one is asked. The lookup only fails when every source failed ([LavaLyrics#14](https://github.com/topi314/LavaLyrics/pull/14)).
- Live lyrics report `LyricsNotFoundEvent` when every source failed, instead of nothing.
- A live lyrics subscription ends with its player, and survives a session resume.
- Each line is sent once, also after subscribing twice.
- On SonaLink, live lyrics follow a seek backwards ([LavaLyrics#12](https://github.com/topi314/LavaLyrics/issues/12)).
- Lyrics load without delaying the start of the track.
- A guild ID that isn't a number gets a `400`, and an unknown session a `404`.

The [changelog](CHANGELOG.md) covers each release.

## Contributing

Start from the `dev` branch and open your pull request against it.

## License

[Apache License 2.0](LICENSE). SonaLyrics is a modified version of LavaLyrics by topi314 and contributors, see [NOTICE](NOTICE).
