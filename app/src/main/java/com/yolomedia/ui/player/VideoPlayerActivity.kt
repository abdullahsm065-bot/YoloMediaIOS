package com.yolomedia.ui.player

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import com.yolomedia.data.model.VideoItem
import com.yolomedia.databinding.ActivityVideoPlayerBinding
import com.yolomedia.util.FormatUtils
import com.yolomedia.util.Haptics
import kotlin.math.abs

/**
 * Premium VideoView-based player with a custom overlay:
 *  - auto-hiding glass control panel
 *  - vertical swipe = volume (right) / brightness (left)
 *  - horizontal swipe = seek
 *  - double tap = play/pause
 *  - fullscreen toggle and looping
 */
class VideoPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoPlayerBinding
    private val handler = Handler(Looper.getMainLooper())
    private val hideControlsTask = Runnable { hideControls() }

    private lateinit var audioManager: AudioManager
    private var maxVolume = 0

    private var isFullscreen = false
    private var userSeeking = false

    private val progressUpdater = object : Runnable {
        override fun run() {
            if (!isFinishing && !userSeeking) {
                val pos = binding.videoView.currentPosition
                val dur = binding.videoView.duration.coerceAtLeast(1)
                binding.seekbar.max = dur
                binding.seekbar.progress = pos
                binding.positionText.text = FormatUtils.duration(pos.toLong())
                binding.durationText.text = FormatUtils.duration(dur.toLong())
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val uri: Uri = intent.getParcelableExtra(EXTRA_URI)
            ?: run { finish(); return }
        val title = intent.getStringExtra(EXTRA_TITLE) ?: ""

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

        binding.titleText.text = title
        binding.videoView.setVideoURI(uri)
        binding.videoView.setOnPreparedListener { mp ->
            mp.isLooping = false
            binding.videoView.start()
            showControls()
            scheduleHide()
        }
        binding.videoView.setOnCompletionListener {
            binding.playPause.setImageResource(com.yolomedia.R.drawable.ic_play)
            showControls()
            handler.removeCallbacks(hideControlsTask)
        }

        binding.playPause.setOnClickListener { togglePlay() }
        binding.btnBack.setOnClickListener { finish() }
        binding.btnFullscreen.setOnClickListener { toggleFullscreen() }
        binding.btnLoop.setOnClickListener {
            val currentlyLooping = binding.btnLoop.isSelected
            binding.btnLoop.isSelected = !currentlyLooping
            binding.btnLoop.alpha = if (!currentlyLooping) 1f else 0.6f
            Haptics.tap(it)
        }

        binding.seekbar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) binding.positionText.text = FormatUtils.duration(p.toLong())
            }
            override fun onStartTrackingTouch(sb: SeekBar?) { userSeeking = true; handler.removeCallbacks(hideControlsTask) }
            override fun onStopTrackingTouch(sb: SeekBar?) {
                userSeeking = false
                binding.videoView.seekTo(sb?.progress ?: 0)
                scheduleHide()
            }
        })

        setupGestures()
        handler.post(progressUpdater)
    }

    private fun togglePlay() {
        if (binding.videoView.isPlaying) {
            binding.videoView.pause()
            binding.playPause.setImageResource(com.yolomedia.R.drawable.ic_play)
        } else {
            binding.videoView.start()
            binding.playPause.setImageResource(com.yolomedia.R.drawable.ic_pause)
        }
        showControls()
        scheduleHide()
        Haptics.tap(binding.playPause)
    }

    private fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        requestedOrientation = if (isFullscreen)
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        Haptics.tap(binding.btnFullscreen)
    }

    private fun showControls() {
        binding.controls.animate().cancel()
        if (binding.controls.visibility == View.VISIBLE && binding.controls.alpha == 1f) return
        binding.controls.visibility = View.VISIBLE
        binding.controls.animate().alpha(1f).setDuration(220).start()
    }

    private fun hideControls() {
        binding.controls.animate().alpha(0f).setDuration(320)
            .withEndAction { binding.controls.visibility = View.INVISIBLE }.start()
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideControlsTask)
        handler.postDelayed(hideControlsTask, 3500)
    }

    // --- Gestures ---------------------------------------------------------

    private fun setupGestures() {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (binding.controls.visibility == View.VISIBLE) hideControls() else { showControls(); scheduleHide() }
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                togglePlay()
                return true
            }
        })

        var startX = 0f
        var startY = 0f
        var startVolume = 0
        var startBrightness = 0.5f
        var startPosition = 0
        var swipeMode = 0 // 1 = seek, 2 = volume, 3 = brightness

        binding.gestureLayer.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.x; startY = event.y
                    startPosition = binding.videoView.currentPosition
                    startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    startBrightness = runCatching {
                        window.attributes.screenBrightness.takeIf { it >= 0f }
                            ?: Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
                    }.getOrDefault(0.5f)
                    swipeMode = 0
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - startX
                    val dy = event.y - startY
                    if (swipeMode == 0) {
                        if (abs(dx) > 60f && abs(dx) > abs(dy)) swipeMode = 1
                        else if (abs(dy) > 60f) swipeMode = if (event.x > binding.root.width / 2f) 2 else 3
                    }
                    when (swipeMode) {
                        1 -> {
                            val dur = binding.videoView.duration.coerceAtLeast(1)
                            val delta = (dx / binding.root.width * dur).toInt()
                            val target = (startPosition + delta).coerceIn(0, dur)
                            binding.seekbar.progress = target
                            binding.overlayInfo.visibility = View.VISIBLE
                            binding.overlayInfo.text = "${FormatUtils.duration(target.toLong())} / ${FormatUtils.duration(dur.toLong())}"
                        }
                        2 -> {
                            val dv = (-dy / binding.root.height * maxVolume * 2).toInt()
                            val target = (startVolume + dv).coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                            binding.overlayInfo.visibility = View.VISIBLE
                            binding.overlayInfo.text = "Volume ${target * 100 / maxVolume}%"
                        }
                        3 -> {
                            val db = -dy / binding.root.height
                            val target = (startBrightness + db).coerceIn(0.05f, 1f)
                            val lp = window.attributes
                            lp.screenBrightness = target
                            window.attributes = lp
                            binding.overlayInfo.visibility = View.VISIBLE
                            binding.overlayInfo.text = "Brightness ${(target * 100).toInt()}%"
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (swipeMode == 1) binding.videoView.seekTo(binding.seekbar.progress)
                    binding.overlayInfo.postDelayed({ binding.overlayInfo.visibility = View.INVISIBLE }, 400)
                    scheduleHide()
                }
            }
            true
        }
    }

    override fun onPause() {
        super.onPause()
        binding.videoView.pause()
        binding.playPause.setImageResource(com.yolomedia.R.drawable.ic_play)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }

    companion object {
        private const val EXTRA_URI = "extra_uri"
        private const val EXTRA_TITLE = "extra_title"

        fun intent(context: Context, v: VideoItem): Intent =
            Intent(context, VideoPlayerActivity::class.java)
                .putExtra(EXTRA_URI, v.uri)
                .putExtra(EXTRA_TITLE, v.name)

        fun intentForFile(context: Context, uri: Uri, title: String): Intent =
            Intent(context, VideoPlayerActivity::class.java)
                .putExtra(EXTRA_URI, uri)
                .putExtra(EXTRA_TITLE, title)
    }
}
