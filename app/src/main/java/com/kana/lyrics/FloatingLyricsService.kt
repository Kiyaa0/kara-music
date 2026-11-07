package com.kana.lyrics

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.kana.KanaApp
import com.kana.MainActivity
import com.kana.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

class FloatingLyricsService : Service() {

    private var windowManager: WindowManager? = null
    private var floatView: View? = null
    private var params: WindowManager.LayoutParams? = null

    private var lyricsTextView: TextView? = null
    private var playPauseButton: ImageView? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var currentLyricsData: LyricsData? = null
    private var lastMediaUri: Uri? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!hasOverlayPermission(this)) {
            stopSelf()
            return
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        setupFloatingView()
        observePlaybackAndLyrics()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFloatingView() {
        val wm = windowManager ?: return

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 200
        }
        params = lp

        val density = resources.displayMetrics.density
        val dpToPx = { dp: Int -> (dp * density).toInt() }

        val rootCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpToPx(12), dpToPx(8), dpToPx(10), dpToPx(8))

            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#E6121422")) // Deep Frosted Midnight
                cornerRadius = dpToPx(24).toFloat()
                setStroke(dpToPx(1), Color.parseColor("#33FFFFFF"))
            }
            background = bg
            elevation = dpToPx(8).toFloat()
        }

        // Music Note Icon
        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_music_note)
            setColorFilter(Color.parseColor("#FFFF2D73")) // Radiant Pink Accent
            layoutParams = LinearLayout.LayoutParams(dpToPx(18), dpToPx(18)).apply {
                marginEnd = dpToPx(8)
            }
        }
        rootCard.addView(icon)

        // Lyric Text
        val textView = TextView(this).apply {
            text = "Kana Music"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 2
            maxWidth = dpToPx(220)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dpToPx(10)
            }
        }
        lyricsTextView = textView
        rootCard.addView(textView)

        // Play/Pause Action
        val playBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_play)
            setColorFilter(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dpToPx(22), dpToPx(22)).apply {
                marginEnd = dpToPx(6)
            }
            setOnClickListener {
                val container = (application as? KanaApp)?.container
                container?.playerController?.playPause()
            }
        }
        playPauseButton = playBtn
        rootCard.addView(playBtn)

        // Close Action
        val closeBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_close)
            setColorFilter(Color.parseColor("#99FFFFFF"))
            layoutParams = LinearLayout.LayoutParams(dpToPx(18), dpToPx(18))
            setOnClickListener {
                stopSelf()
            }
        }
        rootCard.addView(closeBtn)

        // Dragging & Click-to-open gesture handler
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isClick = false

        rootCard.setOnTouchListener { v, event ->
            val p = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = p.x
                    initialY = p.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isClick = true
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        isClick = false
                    }
                    p.x = initialX + dx
                    p.y = initialY + dy
                    wm.updateViewLayout(rootCard, p)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isClick) {
                        v.performClick()
                        val intent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        startActivity(intent)
                    }
                    true
                }
                else -> false
            }
        }

        floatView = rootCard
        wm.addView(rootCard, lp)
    }

    private fun observePlaybackAndLyrics() {
        val app = application as? KanaApp ?: return
        val playerController = app.container.playerController
        val lyricsRepo = app.container.lyricsRepository

        // Observe lyrics state from repository
        serviceScope.launch {
            lyricsRepo.lyricsState.collectLatest { state ->
                when (state) {
                    is LyricsUiState.Success -> currentLyricsData = state.lyrics
                    else -> currentLyricsData = null
                }
            }
        }

        // Observe player state & timing
        serviceScope.launch {
            playerController.uiState.collectLatest { state ->
                playPauseButton?.setImageResource(
                    if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                )

                val mediaUri = state.mediaUri
                if (mediaUri == null) {
                    lyricsTextView?.text = "Tidak ada lagu diputar"
                    currentLyricsData = null
                    lastMediaUri = null
                    return@collectLatest
                }

                if (mediaUri != lastMediaUri) {
                    lastMediaUri = mediaUri
                    lyricsRepo.loadLyricsForSong(
                        song = null,
                        title = state.currentItemTitle,
                        artist = state.currentItemArtist,
                        durationMs = state.durationMs
                    )
                }

                val currentPos = state.currentPositionMs
                val lines = currentLyricsData?.lines
                if (!lines.isNullOrEmpty()) {
                    val activeIndex = lines.indexOfLast { it.timestampMs <= currentPos }
                    if (activeIndex in lines.indices) {
                        val activeLine = lines[activeIndex]
                        lyricsTextView?.text = activeLine.text
                    } else {
                        lyricsTextView?.text = lines.firstOrNull()?.text ?: (state.currentItemTitle ?: "Kana Music")
                    }
                } else {
                    val title = state.currentItemTitle ?: "Kana Music"
                    val artist = state.currentItemArtist
                    lyricsTextView?.text = if (!artist.isNullOrBlank()) "$title · $artist" else title
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        floatView?.let { view ->
            windowManager?.removeView(view)
            floatView = null
        }
    }

    companion object {
        fun hasOverlayPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else {
                true
            }
        }

        fun start(context: Context) {
            if (hasOverlayPermission(context)) {
                val intent = Intent(context, FloatingLyricsService::class.java)
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingLyricsService::class.java)
            context.stopService(intent)
        }
    }
}
