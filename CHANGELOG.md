# Change Log

## SonaLyrics 1.1.0 -- 2026-12-11
* Fixed live lyrics being sent twice after subscribing again during a track, and lines that kept coming after
  unsubscribing until the track ended. Each guild now has one line handler, which is stopped on unsubscribe and when the
  player or session is destroyed.
* Fixed lyrics subscriptions being lost when a session resumes
* Lyrics for a new track now load off the player thread. Before, the request that started the track waited for every
  lyrics source, and playback started only after that.
* The subscription maps are thread-safe now
* A guild ID that isn't a number gets a 400 instead of a 500, and subscribing on an unknown session a 404 instead of a 204
* The plugin jar no longer bundles Kotlin, kotlinx and the Lavalink protocol, which the server provides: 80 KB instead
  of 3.3 MB

## SonaLyrics 1.0.1 -- 2026-12-10
* Fixed Lavalink failing to start with SonaLyrics installed (`ClassNotFoundException: SeekAwareTrackMarkerHandler`).
  Lavalink loads every class of the plugin at startup, and the backwards-seek handler from 1.0.0 needs SonaPlayer. It
  now only loads on SonaLink. SonaLink was not affected.

## SonaLyrics 1.0.0 -- 2026-12-06
First SonaLyrics release, based on LavaLyrics 1.1.0 plus https://github.com/topi314/LavaLyrics/pull/15. The packages,
the plugin name (`lavalyrics-plugin`), the config, the REST endpoints and the events are unchanged, and it is published
on JitPack as `com.github.SonaraHQ.SonaLyrics:lavalyrics-plugin:1.0.0`.

* When a lyrics source throws, the next source is tried instead of failing the whole lookup, and a track no source has
  lyrics for gets a 204 instead of a 500, from https://github.com/topi314/LavaLyrics/pull/14
* On SonaLink, live lyrics follow a backwards seek, using SonaPlayer's `SeekAwareTrackMarkerHandler`
  (https://github.com/topi314/LavaLyrics/issues/12). On Lavalink they behave as before.
* Live lyrics send a `LyricsNotFoundEvent` when every source failed, instead of nothing
* A live lyrics subscription is removed when its player is destroyed, so a new player in the same guild no longer gets
  live lyrics without subscribing
