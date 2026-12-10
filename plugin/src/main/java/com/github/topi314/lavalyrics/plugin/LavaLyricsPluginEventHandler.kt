package com.github.topi314.lavalyrics.plugin

import com.github.topi314.lavalyrics.LyricsManager
import com.github.topi314.lavalyrics.api.LyricsPluginInfoModifier
import com.github.topi314.lavalyrics.protocol.LyricsFoundEvent
import com.github.topi314.lavalyrics.protocol.LyricsNotFoundEvent
import com.sedmelluq.discord.lavaplayer.player.AudioPlayer
import com.sedmelluq.discord.lavaplayer.player.event.AudioEventAdapter
import com.sedmelluq.discord.lavaplayer.track.AudioTrack
import dev.arbjerg.lavalink.api.IPlayer
import dev.arbjerg.lavalink.api.ISocketContext
import dev.arbjerg.lavalink.api.PluginEventHandler
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

@Component
class LavaLyricsPluginEventHandler(
    private val lyricsManager: LyricsManager,
    private val pluginInfoModifiers: List<LyricsPluginInfoModifier>
) : PluginEventHandler() {

    // written from REST threads, the WebSocket thread and player events
    val subscribedPlayers = ConcurrentHashMap<String, ConcurrentHashMap<Long, LyricsSubscriptionConfig>>()

    override fun onWebSocketOpen(context: ISocketContext, resumed: Boolean) {
        // also called when a session resumes, which keeps its subscriptions
        this.subscribedPlayers.putIfAbsent(context.sessionId, ConcurrentHashMap())
    }

    override fun onSocketContextDestroyed(context: ISocketContext) {
        this.subscribedPlayers.remove(context.sessionId)
    }

    override fun onNewPlayer(context: ISocketContext, player: IPlayer) {
        player.audioPlayer.addListener(PlayerListener(this, context, player.guildId))
    }

    override fun onDestroyPlayer(context: ISocketContext, player: IPlayer) {
        subscribedPlayers[context.sessionId]?.remove(player.guildId)
    }

    class PlayerListener(
        private val plugin: LavaLyricsPluginEventHandler,
        private val socketContext: ISocketContext,
        private val guildId: Long,
    ) : AudioEventAdapter() {
        companion object {
            private val log: Logger = LoggerFactory.getLogger(PlayerListener::class.java)
        }

        override fun onTrackStart(player: AudioPlayer, track: AudioTrack) {
            val config: LyricsSubscriptionConfig = plugin.subscribedPlayers[socketContext.sessionId]?.get(guildId) ?: return

            // the listener must not throw: tell the client there are no lyrics when every source failed
            val lyrics = try {
                plugin.lyricsManager.loadLyrics(track, config.skipTrackSource)
            } catch (e: Exception) {
                log.error("Failed to load lyrics for track {}", track.identifier, e)
                null
            }
            if (lyrics == null || lyrics.lines == null || lyrics.lines!!.isEmpty()) {
                socketContext.sendMessage(LyricsNotFoundEvent.serializer(), LyricsNotFoundEvent(guildId.toString()))
                return
            }

            socketContext.sendMessage(LyricsFoundEvent.serializer(), LyricsFoundEvent(guildId.toString(), lyrics.toLyrics(plugin.pluginInfoModifiers)))

            LineHandler.start(socketContext, plugin.pluginInfoModifiers, guildId, track, lyrics.lines!!)
        }

    }

    data class LyricsSubscriptionConfig(
        val skipTrackSource: Boolean
    )

}