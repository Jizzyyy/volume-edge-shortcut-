package com.kadhafi.volumeedge

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.materialswitch.MaterialSwitch

/**
 * Main configuration screen for permissions, overlay toggle, and handle appearance.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var switchService: MaterialSwitch
    private lateinit var tvOverlayStatus: TextView
    private lateinit var btnGrantOverlay: MaterialButton
    private lateinit var toggleStyle: MaterialButtonToggleGroup
    private lateinit var toggleSide: MaterialButtonToggleGroup
    private lateinit var tvHeightLabel: TextView
    private lateinit var seekHeight: SeekBar
    private lateinit var tvAlphaLabel: TextView
    private lateinit var seekAlpha: SeekBar

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshPermissionUi()
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startOverlayService()
            } else {
                Toast.makeText(
                    this,
                    "Izin notifikasi disarankan agar layanan tetap berjalan di background.",
                    Toast.LENGTH_LONG
                ).show()
                startOverlayService()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)
        bindViews()
        setupListeners()
        loadInitialValues()
        refreshPermissionUi()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionUi()
    }

    private fun bindViews() {
        switchService = findViewById(R.id.switchService)
        tvOverlayStatus = findViewById(R.id.tvOverlayPermissionStatus)
        btnGrantOverlay = findViewById(R.id.btnGrantOverlay)
        toggleStyle = findViewById(R.id.toggleStyle)
        toggleSide = findViewById(R.id.toggleSide)
        tvHeightLabel = findViewById(R.id.tvHeightLabel)
        seekHeight = findViewById(R.id.seekHeight)
        tvAlphaLabel = findViewById(R.id.tvAlphaLabel)
        seekAlpha = findViewById(R.id.seekAlpha)
    }

    private fun loadInitialValues() {
        switchService.isChecked = prefs.isServiceEnabled && Settings.canDrawOverlays(this)
        val styleButtonId = when (prefs.buttonStyle) {
            PrefsManager.STYLE_EDGE_TAB -> R.id.btnStyleTab
            PrefsManager.STYLE_FLOATING_BUBBLE -> R.id.btnStyleBubble
            else -> R.id.btnStyleHandle
        }
        toggleStyle.check(styleButtonId)
        toggleSide.check(if (prefs.isRightSide) R.id.btnSideRight else R.id.btnSideLeft)

        val heightProgress = (prefs.handleHeightDp - MIN_HEIGHT_DP).coerceIn(0, seekHeight.max)
        seekHeight.progress = heightProgress
        tvHeightLabel.text = "Tinggi Handle: ${prefs.handleHeightDp} dp"

        val alphaProgress = (prefs.handleAlphaPercent - MIN_ALPHA_PERCENT).coerceIn(0, seekAlpha.max)
        seekAlpha.progress = alphaProgress
        tvAlphaLabel.text = "Opasitas (Transparansi): ${prefs.handleAlphaPercent}%"
    }

    private fun setupListeners() {
        switchService.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (!Settings.canDrawOverlays(this)) {
                    switchService.isChecked = false
                    requestOverlayPermission()
                    return@setOnCheckedChangeListener
                }
                ensureNotificationAndStart()
            } else {
                stopOverlayService()
            }
        }

        btnGrantOverlay.setOnClickListener {
            requestOverlayPermission()
        }

        findViewById<MaterialButton>(R.id.btnTestVolume).setOnClickListener {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI
            )
        }

        toggleStyle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                prefs.buttonStyle = when (checkedId) {
                    R.id.btnStyleTab -> PrefsManager.STYLE_EDGE_TAB
                    R.id.btnStyleBubble -> PrefsManager.STYLE_FLOATING_BUBBLE
                    else -> PrefsManager.STYLE_EDGE_HANDLE
                }
                notifyServiceAppearanceChanged()
            }
        }

        toggleSide.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                val right = (checkedId == R.id.btnSideRight)
                prefs.isRightSide = right
                if (prefs.buttonStyle == PrefsManager.STYLE_FLOATING_BUBBLE) {
                    prefs.xPercent = if (right) 0.90f else 0.05f
                }
                notifyServiceAppearanceChanged()
            }
        }

        seekHeight.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val dp = MIN_HEIGHT_DP + progress
                prefs.handleHeightDp = dp
                tvHeightLabel.text = "Tinggi Handle: $dp dp"
                if (fromUser) notifyServiceAppearanceChanged()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        seekAlpha.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = MIN_ALPHA_PERCENT + progress
                prefs.handleAlphaPercent = percent
                tvAlphaLabel.text = "Opasitas (Transparansi): $percent%"
                if (fromUser) notifyServiceAppearanceChanged()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        findViewById<MaterialButton>(R.id.btnOpenAppInfo).setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }

    private fun refreshPermissionUi() {
        val hasOverlay = Settings.canDrawOverlays(this)
        if (hasOverlay) {
            tvOverlayStatus.text = "Izin overlay: Sudah aktif"
            btnGrantOverlay.visibility = View.GONE
        } else {
            tvOverlayStatus.text = "Izin overlay: Belum diizinkan"
            btnGrantOverlay.visibility = View.VISIBLE
            switchService.isChecked = false
        }
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        overlayPermissionLauncher.launch(intent)
    }

    private fun ensureNotificationAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        startOverlayService()
    }

    private fun startOverlayService() {
        prefs.isServiceEnabled = true
        val intent = Intent(this, VolumeOverlayService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopOverlayService() {
        prefs.isServiceEnabled = false
        stopService(Intent(this, VolumeOverlayService::class.java))
    }

    private fun notifyServiceAppearanceChanged() {
        if (prefs.isServiceEnabled && Settings.canDrawOverlays(this)) {
            val intent = Intent(this, VolumeOverlayService::class.java).apply {
                action = VolumeOverlayService.ACTION_UPDATE_APPEARANCE
            }
            ContextCompat.startForegroundService(this, intent)
        }
    }

    companion object {
        private const val MIN_HEIGHT_DP = 50
        private const val MIN_ALPHA_PERCENT = 15
    }
}
