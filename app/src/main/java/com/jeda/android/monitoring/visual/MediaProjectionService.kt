package com.jeda.android.monitoring.visual

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.jeda.android.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MediaProjectionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var runId: Long? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var samplingJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY

        when (action) {
            ACTION_START -> {
                val id = intent.getLongExtra(EXTRA_RUN_ID, -1L)
                if (!VisualSamplingManager.isCurrent(id)) {
                    if (runId == null) stopSelf(startId)
                    return START_NOT_STICKY
                }
                if (runId == id) return START_NOT_STICKY
                if (runId != null) stopSampling()
                runId = id
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode == Activity.RESULT_OK && resultData != null) {
                    try {
                        startForegroundWithNotification()
                        initMediaProjection(id, resultCode, resultData)
                        if (VisualSamplingManager.projectionStarted(id)) startSampling(id) else finishSharing()
                    } catch (_: RuntimeException) {
                        Log.w("JEDA_VISUAL", "Screen sharing setup failed")
                        finishSharing()
                    }
                } else {
                    finishSharing()
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun startForegroundWithNotification() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("JEDA screen sharing")
            .setContentText("Use Android screen sharing controls to stop.")
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            }
            startForeground(NOTIFICATION_ID, notification, serviceType)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("WrongConstant")
    private fun initMediaProjection(id: Long, resultCode: Int, resultData: Intent) {
        val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = checkNotNull(projectionManager.getMediaProjection(resultCode, resultData))
        mediaProjection = projection

        val callback = object : MediaProjection.Callback() {
            override fun onStop() {
                if (runId == id) finishSharing()
            }
            override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
                VisualSamplingManager.onVisibilityChanged(id, isVisible)
            }
        }
        projectionCallback = callback
        projection.registerCallback(callback, Handler(Looper.getMainLooper()))

        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(width, height, android.graphics.PixelFormat.RGBA_8888, 2)
        virtualDisplay = checkNotNull(projection.createVirtualDisplay(
            "JedaVirtualDisplay",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            null
        ))
    }

    private fun startSampling(id: Long) {
        samplingJob?.cancel()
        samplingJob = serviceScope.launch {
            while (isActive) {
                delay(VisualSamplingManager.currentIntervalMillis)
                val stamp = VisualSamplingManager.observation()
                val image = imageReader?.acquireLatestImage() ?: continue
                // Keep draining the queue while suspended. Never process a buffered frame from another session.
                if (stamp == null || image.timestamp <= 0L || image.timestamp / 1_000_000L < stamp.since + 350L) {
                    image.close()
                    continue
                }
                val frame = FrameProcessor.processImage(image, targetWidth = 224, targetHeight = 224, quality = 80)
                if (frame != null) VisualSamplingManager.onFrameCaptured(id, stamp, frame)
            }
        }
    }

    private fun stopSampling() {
        val stoppedId = runId
        runId = null
        if (stoppedId != null && VisualSamplingManager.projectionStopped(stoppedId) &&
            com.jeda.android.monitoring.MonitoringManager.scopedRun != null) {
            com.jeda.android.monitoring.MonitoringManager.stopMonitoring(this)
        }
        samplingJob?.cancel()
        samplingJob = null

        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        val projection = mediaProjection.also { mediaProjection = null }
        projectionCallback?.let { projection?.unregisterCallback(it) }
        projectionCallback = null
        projection?.stop()
    }

    private fun finishSharing() {
        stopSampling()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSampling()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Visual Monitoring Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows notification while screen sampling is active"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_START = "com.jeda.android.action.START_MEDIA_PROJECTION"
        const val EXTRA_RUN_ID = "extra_run_id"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        private const val CHANNEL_ID = "jeda_visual_monitoring_channel"
        private const val NOTIFICATION_ID = 2002
    }
}
