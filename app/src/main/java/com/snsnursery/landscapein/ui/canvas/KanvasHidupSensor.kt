package com.snsnursery.landscapein.ui.canvas

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.snsnursery.landscapein.ui.ai.KanvasHidup

/**
 * Fase A: pendengar rotation-vector untuk kanvas hidup.
 *
 * Mengubah kemiringan perangkat (pitch/roll radian) menjadi callback yang
 * sudah di-throttle ~30Hz dan berhenti saat perangkat diam. Dipakai bersama
 * toggle kanvas hidup di ViewModel: panggil [start] saat toggle aktif dan
 * [stop] saat nonaktif atau layar dilepas. Tanpa kunci, tanpa jaringan.
 */
class KanvasHidupSensor(
    context: Context,
    private val onParallax: (pitchRad: Float, rollRad: Float) -> Unit,
) {
    private val manajer: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val sensorVektor: Sensor? =
        manajer?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private var terakhirMs: Long = 0L
    private var pitchTerakhir: Float? = null
    private var rollTerakhir: Float? = null
    private var berjalan = false

    private val pendengar = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (!berjalan) return
            if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
            val matriks = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(matriks, event.values)
            // Remap agar sumbu sesuai orientasi portrait layar kanvas.
            val remap = FloatArray(9)
            SensorManager.remapCoordinateSystem(
                matriks,
                SensorManager.AXIS_X,
                SensorManager.AXIS_Z,
                remap,
            )
            val orientasi = FloatArray(3)
            SensorManager.getOrientation(remap, orientasi)
            val pitch = orientasi[1]
            val roll = orientasi[2]
            if (!pitch.isFinite() || !roll.isFinite()) return

            val sekarang = System.currentTimeMillis()
            val duluPitch = pitchTerakhir
            val duluRoll = rollTerakhir
            if (duluPitch != null && duluRoll != null) {
                if (!KanvasHidup.masihBergerak(pitch - duluPitch, roll - duluRoll)) return
            }
            if (!KanvasHidup.bolehKirim(sekarang, terakhirMs)) return
            terakhirMs = sekarang
            pitchTerakhir = pitch
            rollTerakhir = roll
            onParallax(pitch, roll)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    /** True bila perangkat punya sensor rotation-vector. */
    fun tersedia(): Boolean = sensorVektor != null && manajer != null

    /** Mulai mendengar; aman dipanggil ulang (tidak ganda). */
    fun start() {
        val mgr = manajer ?: return
        val sen = sensorVektor ?: return
        if (berjalan) return
        berjalan = true
        // SENSOR_DELAY_GAME (~20ms) + throttle 33ms di KanvasHidup.
        mgr.registerListener(pendengar, sen, SensorManager.SENSOR_DELAY_GAME)
    }

    /** Berhenti mendengar dan reset status diam. */
    fun stop() {
        berjalan = false
        pitchTerakhir = null
        rollTerakhir = null
        manajer?.unregisterListener(pendengar)
    }
}
