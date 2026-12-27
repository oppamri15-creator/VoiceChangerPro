package com.example.voicechangerpro

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import android.view.Gravity
import android.graphics.Typeface
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Starter MVP: real-time microphone monitoring with pitch/speed presets.
 * This does NOT replace the microphone input of other Android apps or cellular calls.
 */
class MainActivity : Activity() {
    private val sampleRate = 44100
    private val running = AtomicBoolean(false)
    @Volatile private var pitchFactor = 1.0f
    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null
    private lateinit var status: TextView
    private lateinit var pitchLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val title = TextView(this).apply {
            text = "Voice Changer Pro"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "مغيّر الصوت المباشر"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        }
        status = TextView(this).apply {
            text = "الحالة: متوقف"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 18)
        }
        pitchLabel = TextView(this).apply {
            text = "درجة الصوت: طبيعي"
            textSize = 16f
            gravity = Gravity.CENTER
        }
        val slider = SeekBar(this).apply {
            max = 100
            progress = 50
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    pitchFactor = 0.7f + (progress / 100f) * 0.6f
                    pitchLabel.text = "درجة الصوت: ${String.format("%.2f", pitchFactor)}x"
                    updatePlaybackRate()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        val presets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("عميق" to 0.78f, "طبيعي" to 1.0f, "رفيع" to 1.22f).forEach { (name, value) ->
            presets.addView(Button(this).apply {
                text = name
                setOnClickListener {
                    pitchFactor = value
                    slider.progress = (((value - 0.7f) / 0.6f) * 100).toInt()
                    pitchLabel.text = "درجة الصوت: ${String.format("%.2f", value)}x"
                    updatePlaybackRate()
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val start = Button(this).apply {
            text = "تشغيل تغيير الصوت"
            setOnClickListener { if (running.get()) stopAudio() else requestAndStart() }
        }
        val note = TextView(this).apply {
            text = "ملاحظة: هذه نسخة أولية للاستماع المباشر عبر سماعات الهاتف. لا تغيّر صوت الميكروفون داخل TikTok أو المكالمات تلقائياً. استخدم سماعات لتقليل الصدى."
            textSize = 13f
            setPadding(0, 28, 0, 0)
        }
        root.addView(title); root.addView(subtitle); root.addView(status)
        root.addView(pitchLabel); root.addView(slider)
        root.addView(presets)
        root.addView(start, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 })
        root.addView(note)
        setContentView(root)
    }

    private fun requestAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 10)
        } else startAudio()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startAudio()
        else Toast.makeText(this, "يلزم السماح باستخدام الميكروفون", Toast.LENGTH_LONG).show()
    }

    private fun startAudio() {
        if (running.get()) return
        val minIn = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val minOut = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minIn <= 0 || minOut <= 0) {
            Toast.makeText(this, "هذا الجهاز لا يدعم إعداد الصوت المطلوب", Toast.LENGTH_LONG).show(); return
        }
        try {
            recorder = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, minIn * 2)
            player = AudioTrack.Builder()
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(minOut * 2)
                .setTransferMode(AudioTrack.MODE_STREAM).build()
            recorder?.startRecording(); player?.play()
            running.set(true)
            status.text = "الحالة: يعمل الآن — استخدم سماعات"
            thread(name = "VoiceAudioLoop") {
                val buffer = ShortArray(1024)
                while (running.get()) {
                    val count = recorder?.read(buffer, 0, buffer.size) ?: 0
                    if (count > 0) player?.write(buffer, 0, count)
                }
            }
        } catch (e: Exception) {
            stopAudio()
            runOnUiThread { Toast.makeText(this, "تعذر تشغيل الصوت: ${e.message}", Toast.LENGTH_LONG).show() }
        }
    }

    private fun updatePlaybackRate() {
        try { player?.playbackRate = (sampleRate * pitchFactor).toInt() } catch (_: Exception) {}
    }

    private fun stopAudio() {
        running.set(false)
        try { recorder?.stop() } catch (_: Exception) {}
        try { player?.stop() } catch (_: Exception) {}
        recorder?.release(); player?.release()
        recorder = null; player = null
        if (::status.isInitialized) status.text = "الحالة: متوقف"
    }

    override fun onDestroy() { stopAudio(); super.onDestroy() }
}
