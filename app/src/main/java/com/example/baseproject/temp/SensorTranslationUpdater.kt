package com.example.baseproject.temp

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.annotation.NonNull
import androidx.annotation.Nullable

class SensorTranslationUpdater
    (private val sensorManager: SensorManager?) : TranslationUpdater, SensorEventListener {
    private val mTiltVector = FloatArray(3)
    private var mTargeted = false
    private val mTargetMatrix = FloatArray(16)
    private val mRotationMatrix = FloatArray(16)
    private val mOrientedRotationMatrix = FloatArray(16)
    private var mTruncatedRotationVector: FloatArray? = null
    private var mTiltSensitivity = 2.0f
    private var parallax: ParallaxLayerLayout? = null

    constructor(context: Context) : this(context.getSystemService(Context.SENSOR_SERVICE) as SensorManager?)

    override fun subscribe(parallaxLayerLayout: ParallaxLayerLayout?) {
        parallax = parallaxLayerLayout
    }

    override fun unSubscribe() {
        parallax = null
    }

    fun registerSensorManager() {
        if (sensorManager != null) {
            val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            if (rotationVectorSensor != null) {
                sensorManager.registerListener(this, rotationVectorSensor, DEFAULT_SAMPLING_PERIOD)
            }
        }
    }

    fun unregisterSensorManager() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (parallax == null) {
            return
        }

        val vectors = interpretSensorEvent(parallax!!.getContext(), event)
        if (vectors == null) {
            return
        }

        val roll = vectors[2]
        val pitch = -vectors[1]

        parallax!!.updateTranslations(floatArrayOf(roll, pitch))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        //NA
    }

    @Nullable
    private fun interpretSensorEvent(
        @NonNull context: Context,
        @Nullable event: SensorEvent?
    ): FloatArray? {
        if (event == null) {
            return null
        }

        // Retrieves the RotationVector from SensorEvent
        val rotationVector = getRotationVectorFromSensorEvent(event)

        // Set target rotation if none has been set
        if (!mTargeted) {
            setTargetVector(rotationVector)
            return null
        }

        // Get rotation matrix from event's values
        SensorManager.getRotationMatrixFromVector(mRotationMatrix, rotationVector)

        // Acquire rotation of screen
        val rotation =
            (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).getDefaultDisplay()
                .getRotation()

        // Calculate angle differential between target and current orientation
        if (rotation == Surface.ROTATION_0) {
            SensorManager.getAngleChange(mTiltVector, mRotationMatrix, mTargetMatrix)
        } else {
            // Adjust axes on screen orientation by remapping coordinates
            when (rotation) {
                Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                    mRotationMatrix, SensorManager.AXIS_Y,
                    SensorManager.AXIS_MINUS_X, mOrientedRotationMatrix
                )

                Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                    mRotationMatrix, SensorManager.AXIS_MINUS_X,
                    SensorManager.AXIS_MINUS_Y, mOrientedRotationMatrix
                )

                Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                    mRotationMatrix, SensorManager.AXIS_MINUS_Y,
                    SensorManager.AXIS_X, mOrientedRotationMatrix
                )

                else -> {}
            }

            SensorManager.getAngleChange(mTiltVector, mOrientedRotationMatrix, mTargetMatrix)
        }

        // Perform value scaling and clamping on value array
        for (i in mTiltVector.indices) {
            // Map domain of tilt vector from radian (-PI, PI) to fraction (-1, 1)
            mTiltVector[i] /= Math.PI.toFloat()

            // Adjust for tilt sensitivity
            mTiltVector[i] *= mTiltSensitivity

            // Clamp values to bounds
            if (mTiltVector[i] > 1) {
                mTiltVector[i] = 1f
            } else if (mTiltVector[i] < -1) {
                mTiltVector[i] = -1f
            }
        }

        return mTiltVector
    }

    @NonNull
    private fun getRotationVectorFromSensorEvent(@NonNull event: SensorEvent): FloatArray? {
        if (event.values.size > 4) {
            // On some Samsung devices SensorManager.getRotationMatrixFromVector
            // appears to throw an exception if rotation vector has length > 4.
            // For the purposes of this class the first 4 values of the
            // rotation vector are sufficient (see crbug.com/335298 for details).
            if (mTruncatedRotationVector == null) {
                mTruncatedRotationVector = FloatArray(4)
            }
            System.arraycopy(event.values, 0, mTruncatedRotationVector, 0, 4)
            return mTruncatedRotationVector
        } else {
            return event.values
        }
    }

    /**
     * Sets the target direction used for angle deltas to determine tilt.
     *
     * @param values a rotation vector (presumably from a ROTATION_VECTOR sensor)
     */
    private fun setTargetVector(values: FloatArray?) {
        SensorManager.getRotationMatrixFromVector(mTargetMatrix, values)
        mTargeted = true
    }

    fun reset() {
        mTargeted = false
    }

    /**
     * Sets the new sensitivity that will scale tilt calculations by. If this
     * sensitivity is above 1, the interpreter will have to clamp percentages to 100% and -100% at
     * the tilt extremes.
     *
     * @param tiltSensitivity the new tilt sensitivity
     */
    fun setTiltSensitivity(tiltSensitivity: Float) {
        require(!(tiltSensitivity <= 0)) { "Tilt sensitivity must be positive" }

        mTiltSensitivity = tiltSensitivity
    }

    companion object {
        private const val DEFAULT_SAMPLING_PERIOD = 100
    }
}