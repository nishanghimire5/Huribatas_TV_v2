package com.huribatas.tv

import android.animation.ObjectAnimator
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerActivity : AppCompatActivity() {

    private lateinit var playerView: PlayerView
    private lateinit var progressBar: ProgressBar
    private lateinit var infoOverlay: LinearLayout
    private lateinit var infoNumber: TextView
    private lateinit var infoName: TextView
    private lateinit var infoCategory: TextView
    private lateinit var infoStar: ImageView
    private lateinit var listOverlay: View
    private lateinit var listRecycler: RecyclerView
    private lateinit var listOverlayTitle: TextView

    private var player: ExoPlayer? = null
    private var channelIds: List<String> = emptyList()
    private var currentIndex = 0
    private var retryCount = 0
    private var loadJob: Job? = null

    private val handler = Handler(Looper.getMainLooper())
    private var hideOverlayRunnable: Runnable? = null

    // Long-press detection state for up/down
    private var keyDownTimes = mutableMapOf<Int, Long>()
    private val LONG_PRESS_MS = 500L

    private lateinit var listAdapter: PlayerListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        playerView = findViewById(R.id.playerView)
        progressBar = findViewById(R.id.playerProgress)
        infoOverlay = findViewById(R.id.infoOverlay)
        infoNumber = findViewById(R.id.infoNumber)
        infoName = findViewById(R.id.infoName)
        infoCategory = findViewById(R.id.infoCategory)
        infoStar = findViewById(R.id.infoStar)
        listOverlay = findViewById(R.id.listOverlay)
        listRecycler = findViewById(R.id.listRecycler)
        listOverlayTitle = findViewById(R.id.listOverlayTitle)

        // Player view doesn't auto-show controls; we drive everything by remote
        playerView.useController = false

        channelIds = intent.getStringArrayListExtra("channelIds") ?: arrayListOf()
        currentIndex = intent.getIntExtra("startIndex", 0).coerceIn(0, (channelIds.size - 1).coerceAtLeast(0))

        if (channelIds.isEmpty()) {
            Toast.makeText(this, "No channels", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        listAdapter = PlayerListAdapter(this) { idx ->
            currentIndex = idx
            hideListOverlay()
            playCurrent()
        }
        listRecycler.layoutManager = LinearLayoutManager(this)
        listRecycler.adapter = listAdapter

        setupPlayer()
        playCurrent()
    }

    private fun setupPlayer() {
        player = ExoPlayer.Builder(this).build().also { exo ->
            playerView.player = exo
            exo.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    progressBar.visibility = if (state == Player.STATE_BUFFERING) View.VISIBLE else View.GONE
                    if (state == Player.STATE_READY) retryCount = 0
                }
                override fun onPlayerError(error: PlaybackException) {
                    if (retryCount < 3) {
                        retryCount++
                        // Silent recovery: refetch token and retry
                        playCurrent()
                    } else {
                        Toast.makeText(this@PlayerActivity, "Stream unavailable: ${error.message}", Toast.LENGTH_LONG).show()
                    }
                }
            })
        }
    }

    private fun playCurrent() {
        val id = channelIds[currentIndex]
        val ch = ChannelStore.get(id)
        showInfoOverlay(ch)

        // Persist as last-watched
        Prefs.setLastChannel(this, id)

        progressBar.visibility = View.VISIBLE
        loadJob?.cancel()
        loadJob = CoroutineScope(Dispatchers.Main).launch {
            try {
                val streamUrl = withContext(Dispatchers.IO) { TvApi.getStreamUrl(id) }
                playStream(streamUrl)
            } catch (e: Exception) {
                Toast.makeText(this@PlayerActivity, "Failed to load: ${e.message}", Toast.LENGTH_LONG).show()
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun playStream(url: String) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(TvApi.UA)
            .setDefaultRequestProperties(mapOf("Referer" to TvApi.REFERER))
            .setAllowCrossProtocolRedirects(true)

        val source = HlsMediaSource.Factory(httpFactory)
            .createMediaSource(MediaItem.fromUri(Uri.parse(url)))

        player?.apply {
            setMediaSource(source)
            prepare()
            playWhenReady = true
        }
    }

    private fun showInfoOverlay(ch: Channel?) {
        if (ch == null) return
        infoNumber.text = "${currentIndex + 1} / ${channelIds.size}"
        infoName.text = ch.name
        infoCategory.text = ch.category
        infoStar.visibility = if (Prefs.isFavorite(this, ch.id)) View.VISIBLE else View.GONE

        infoOverlay.visibility = View.VISIBLE
        infoOverlay.alpha = 1f
        ObjectAnimator.ofFloat(infoOverlay, "alpha", 1f, 1f).setDuration(0).start()

        hideOverlayRunnable?.let { handler.removeCallbacks(it) }
        hideOverlayRunnable = Runnable {
            ObjectAnimator.ofFloat(infoOverlay, "alpha", 1f, 0f).apply {
                duration = 400
                start()
            }
            handler.postDelayed({ infoOverlay.visibility = View.GONE }, 400)
        }
        handler.postDelayed(hideOverlayRunnable!!, 2500)
    }

    private fun nextChannel() {
        if (channelIds.isEmpty()) return
        currentIndex = (currentIndex + 1) % channelIds.size
        playCurrent()
    }

    private fun prevChannel() {
        if (channelIds.isEmpty()) return
        currentIndex = if (currentIndex == 0) channelIds.size - 1 else currentIndex - 1
        playCurrent()
    }

    private fun showListOverlay() {
        listOverlayTitle.text = "Channels"
        val items = channelIds.mapNotNull { ChannelStore.get(it) }
        listAdapter.submit(items, currentIndex)
        listOverlay.visibility = View.VISIBLE
        listRecycler.scrollToPosition(currentIndex)
        listRecycler.requestFocus()
    }

    private fun hideListOverlay() {
        listOverlay.visibility = View.GONE
        playerView.requestFocus()
    }

    private fun toggleFavorite() {
        val id = channelIds[currentIndex]
        val nowFav = Prefs.toggleFavorite(this, id)
        Toast.makeText(this, if (nowFav) "★ Added to Favorites" else "Removed from Favorites", Toast.LENGTH_SHORT).show()
        showInfoOverlay(ChannelStore.get(id))
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // Don't intercept keys while the channel list overlay is up
        if (listOverlay.visibility == View.VISIBLE) {
            if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE) {
                hideListOverlay()
                return true
            }
            return super.onKeyDown(keyCode, event)
        }

        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                if (event?.repeatCount == 0) keyDownTimes[keyCode] = SystemClock.uptimeMillis()
                // Long-press = list overlay
                val held = SystemClock.uptimeMillis() - (keyDownTimes[keyCode] ?: 0L)
                if (event?.repeatCount ?: 0 > 0 && held > LONG_PRESS_MS) {
                    keyDownTimes.remove(keyCode)
                    showListOverlay()
                    return true
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                if (event?.repeatCount == 0) keyDownTimes[keyCode] = SystemClock.uptimeMillis()
                val held = SystemClock.uptimeMillis() - (keyDownTimes[keyCode] ?: 0L)
                if (event?.repeatCount ?: 0 > 0 && held > LONG_PRESS_MS) {
                    keyDownTimes.remove(keyCode)
                    showListOverlay()
                    return true
                }
                return true
            }
            KeyEvent.KEYCODE_STAR, KeyEvent.KEYCODE_PROG_YELLOW, KeyEvent.KEYCODE_BUTTON_Y -> {
                toggleFavorite()
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                showInfoOverlay(ChannelStore.get(channelIds[currentIndex]))
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (listOverlay.visibility == View.VISIBLE) return super.onKeyUp(keyCode, event)

        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                val pressed = keyDownTimes.remove(keyCode) ?: return super.onKeyUp(keyCode, event)
                val held = SystemClock.uptimeMillis() - pressed
                if (held < LONG_PRESS_MS) prevChannel() else showListOverlay()
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                val pressed = keyDownTimes.remove(keyCode) ?: return super.onKeyUp(keyCode, event)
                val held = SystemClock.uptimeMillis() - pressed
                if (held < LONG_PRESS_MS) nextChannel() else showListOverlay()
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onPause() {
        super.onPause()
        player?.playWhenReady = false
    }

    override fun onResume() {
        super.onResume()
        player?.playWhenReady = true
    }

    override fun onDestroy() {
        super.onDestroy()
        loadJob?.cancel()
        player?.release()
        player = null
    }
}
