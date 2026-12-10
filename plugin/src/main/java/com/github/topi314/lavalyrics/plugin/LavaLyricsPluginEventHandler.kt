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
import org.springframework.beans.factory.DisposableBean
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

@Component
class LavaLyricsPluginEventHandler(
    private val lyricsManager: LyricsManager,
    private val pluginInfoModifiers: List<LyricsPluginInfoModifier>
) : PluginEventHandler(), DisposableBean {

    // Lavaplayer calls onTrackStart inside startTrack, so loading lyrics there held up the request that started the track
    private val lyricsLoader = Executors.newFixedThreadPool(4) { Thread(it, "lavalyrics-loader").apply { isDaemon = true } }

    // written from REST threads, the WebSocket thread and player events
    val subscribedPlayers = ConcurrentHashMap<String, ConcurrentHashMap<Long, LyricsSubscription>>()

    override fun onWebSocketOpen(context: ISocketContext, resumed: Boolean) {
        // also called when a session resumes, which keeps its subscriptions
        this.subscribedPlayers.putIfAbsent(context.sessionId, ConcurrentHashMap())
    }

    override fun onSocketContextDestroyed(context: ISocketContext) {
        this.subscribedPlayers.remove(context.sessionId)?.values?.forEach { it.stop() }
    }

    override fun onNewPlayer(context: ISocketContext, player: IPlayer) {
        player.audioPlayer.addListener(PlayerListener(this, context, player.guildId))
    }

    override fun onDestroyPlayer(context: ISocketContext, player: IPlayer) {
        subscribedPlayers[context.sessionId]?.remove(player.guildId)?.stop()
    }

    /** Subscribes the guild, replacing its previous subscription. Returns null when the session is unknown. */
    fun subscribe(sessionId: String, guildId: Long, skipTrackSource: Boolean): LyricsSubscription? {
        val subscriptions = subscribedPlayers[sessionId] ?: return null
        val subscription = LyricsSubscription(skipTrackSource)
        subscriptions.put(guildId, subscription)?.stop()
        return subscription
    }

    fun unsubscribe(sessionId: String, guildId: Long) {
        subscribedPlayers[sessionId]?.remove(guildId)?.stop()
    }

    override fun destroy() {
        lyricsLoader.shutdownNow()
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
            val subscription = plugin.subscribedPlayers[socketContext.sessionId]?.get(guildId) ?: return
            try {
                plugin.lyricsLoader.execute { loadLyrics(player, track, subscription) }
            } catch (e: RejectedExecutionException) {
                // the server is shutting down
            }
        }

        private fun loadLyrics(player: AudioPlayer, track: AudioTrack, subscription: LyricsSubscription) {
            // tell the client there are no lyrics when every source failed
            val lyrics = try {
                plugin.lyricsManager.loadLyrics(track, subscription.skipTrackSource)
            } catch (e: Exception) {
                log.error("Failed to load lyrics for track {}", track.identifier, e)
                null
            }
            // the track may have changed while the lyrics were loading
            if (player.playingTrack !== track) {
                return
            }
            // and the guild may have unsubscribed, which stops the subscription
            subscription.ifActive {
                if (lyrics == null || lyrics.lines == null || lyrics.lines!!.isEmpty()) {
                    socketContext.sendMessage(LyricsNotFoundEvent.serializer(), LyricsNotFoundEvent(guildId.toString()))
                } else {
                    socketContext.sendMessage(LyricsFoundEvent.serializer(), LyricsFoundEvent(guildId.toString(), lyrics.toLyrics(plugin.pluginInfoModifiers)))
                    subscription.startLines { LineHandler.start(socketContext, plugin.pluginInfoModifiers, guildId, track, lyrics.lines!!) }
                }
            }
        }

    }

    /** A guild's subscription, with the handler sending the lines of its current track. */
    class LyricsSubscription(val skipTrackSource: Boolean) {
        private var lineHandler: LineHandler? = null
        private var stopped = false

        /** Stops the previous line handler and starts a new one, unless this subscription was stopped. */
        @Synchronized
        fun startLines(start: () -> LineHandler) {
            if (stopped) {
                return
            }
            lineHandler?.stop()
            lineHandler = start()
        }

        @Synchronized
        fun ifActive(action: () -> Unit) {
            if (!stopped) {
                action()
            }
        }

        @Synchronized
        fun stop() {
            stopped = true
            lineHandler?.stop()
            lineHandler = null
        }
    }

}