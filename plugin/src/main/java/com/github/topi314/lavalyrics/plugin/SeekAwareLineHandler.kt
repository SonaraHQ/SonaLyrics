package com.github.topi314.lavalyrics.plugin

import com.github.topi314.lavalyrics.api.LyricsPluginInfoModifier
import com.github.topi314.lavalyrics.lyrics.AudioLyrics
import com.sedmelluq.discord.lavaplayer.track.AudioTrack
import com.sedmelluq.discord.lavaplayer.track.SeekAwareTrackMarkerHandler
import dev.arbjerg.lavalink.api.ISocketContext

// Kept out of LineHandler so that this class is only loaded when SeekAwareTrackMarkerHandler exists.
fun seekAwareLineHandler(
    context: ISocketContext,
    pluginInfoModifiers: List<LyricsPluginInfoModifier>,
    guildId: Long,
    track: AudioTrack,
    lines: List<AudioLyrics.Line>,
): LineHandler = SeekAwareLineHandler(context, pluginInfoModifiers, guildId, track, lines)

/**
 * A [LineHandler] that goes back to the right line when the track is seeked backwards. Seeking forward needs nothing
 * extra: the markers the seek passes are triggered and send their lines as skipped.
 */
class SeekAwareLineHandler(
    context: ISocketContext,
    pluginInfoModifiers: List<LyricsPluginInfoModifier>,
    guildId: Long,
    track: AudioTrack,
    lines: List<AudioLyrics.Line>,
) : LineHandler(context, pluginInfoModifiers, guildId, track, lines), SeekAwareTrackMarkerHandler {

    override fun addMarker() {
        if (currentLine < lines.size) {
            super.addMarker()
        } else {
            // keep a marker after the last line, or a seek back from there would never reach this handler
            addMarker(Long.MAX_VALUE)
        }
    }

    @Synchronized
    override fun handleSeek(position: Long) {
        if (stopped) {
            return
        }
        val line = lines.indexOfFirst { it.timestamp.toMillis() > position }.let { if (it == -1) lines.size else it }
        if (line >= currentLine) {
            return
        }

        marker?.let {
            marker = null
            track.removeMarker(it)
        }
        // the line playing at the new position
        if (line > 0) {
            sendLine(line - 1, true)
        }
        currentLine = line
        addMarker()
    }
}
