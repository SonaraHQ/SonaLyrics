package com.github.topi314.lavalyrics.plugin

import com.github.sonarahq.sonalyrics.seek.seekAwareLineHandler
import com.github.topi314.lavalyrics.api.LyricsPluginInfoModifier
import com.github.topi314.lavalyrics.lyrics.AudioLyrics
import com.github.topi314.lavalyrics.protocol.LyricsLineEvent
import com.sedmelluq.discord.lavaplayer.track.AudioTrack
import com.sedmelluq.discord.lavaplayer.track.TrackMarker
import com.sedmelluq.discord.lavaplayer.track.TrackMarkerHandler
import com.sedmelluq.discord.lavaplayer.track.TrackMarkerHandler.MarkerState
import dev.arbjerg.lavalink.api.ISocketContext

open class LineHandler(
    private val context: ISocketContext,
    private val pluginInfoModifiers: List<LyricsPluginInfoModifier>,
    private val guildId: Long,
    protected val track: AudioTrack,
    protected val lines: List<AudioLyrics.Line>,
) : TrackMarkerHandler {
    protected var currentLine = 0
    protected var marker: TrackMarker? = null

    companion object {
        // Only SonaPlayer (used by SonaLink) has this interface. Lavaplayer doesn't tell handlers about seeks that don't
        // pass their marker, so on Lavalink live lyrics don't follow a backwards seek.
        private val seekAware = try {
            Class.forName("com.sedmelluq.discord.lavaplayer.track.SeekAwareTrackMarkerHandler")
            true
        } catch (e: ClassNotFoundException) {
            false
        }

        fun start(
            context: ISocketContext,
            pluginInfoModifiers: List<LyricsPluginInfoModifier>,
            guildId: Long,
            track: AudioTrack,
            lines: List<AudioLyrics.Line>,
        ) {
            val handler = if (seekAware) {
                seekAwareLineHandler(context, pluginInfoModifiers, guildId, track, lines)
            } else {
                LineHandler(context, pluginInfoModifiers, guildId, track, lines)
            }
            handler.addMarker()
        }
    }

    override fun handle(state: MarkerState) {
        if (!(state == MarkerState.REACHED || state == MarkerState.LATE || state == MarkerState.BYPASSED)) {
            return
        }
        if (currentLine >= lines.size) {
            return
        }

        val skipped = state == MarkerState.BYPASSED || state == MarkerState.LATE
        sendLine(currentLine, skipped)

        currentLine++
        addMarker()
    }

    protected fun sendLine(index: Int, skipped: Boolean) {
        context.sendMessage(LyricsLineEvent.serializer(), LyricsLineEvent(guildId.toString(), index, lines[index].toLine(pluginInfoModifiers), skipped))
    }

    /** Adds the marker for the current line. */
    protected open fun addMarker() {
        if (currentLine < lines.size) {
            addMarker(lines[currentLine].timestamp.toMillis())
        } else {
            marker = null
        }
    }

    protected fun addMarker(timecode: Long) {
        // set before adding: a marker that is already passed is handled right away and moves on to the next one
        val marker = TrackMarker(timecode, this)
        this.marker = marker
        track.addMarker(marker)
    }
}
