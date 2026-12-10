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
    // stop() comes from another thread than the marker calls, so they all hold the handler's lock
    protected var currentLine = 0
    protected var marker: TrackMarker? = null
    protected var stopped = false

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
        ): LineHandler {
            val handler = if (seekAware) {
                seekAwareLineHandler(context, pluginInfoModifiers, guildId, track, lines)
            } else {
                LineHandler(context, pluginInfoModifiers, guildId, track, lines)
            }
            synchronized(handler) {
                handler.addMarker()
            }
            return handler
        }
    }

    /** Stops sending lines and removes the marker of the next line. */
    @Synchronized
    fun stop() {
        stopped = true
        marker?.let {
            marker = null
            track.removeMarker(it)
        }
    }

    @Synchronized
    override fun handle(state: MarkerState) {
        if (!(state == MarkerState.REACHED || state == MarkerState.LATE || state == MarkerState.BYPASSED)) {
            return
        }
        if (stopped || currentLine >= lines.size) {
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
        if (stopped) {
            return
        }
        // set before adding: a marker that is already passed is handled right away and moves on to the next one
        val marker = TrackMarker(timecode, this)
        this.marker = marker
        track.addMarker(marker)
    }
}
