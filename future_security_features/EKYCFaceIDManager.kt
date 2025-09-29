package com.krishna.licence.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Base64
import android.util.Size
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.resume

class EKYCFaceIDManager(private val context: Context) {
    
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var cameraDevice: CameraDevice? = null
    private var imageReader: ImageReader? = null
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    
    /**
     * Check if FaceID/biometric authentication is available
     */
    fun isFaceIDAvailable(): Boolean {
        val biometricManager = BiometricManager.from(context)
        return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> true
            else -> false
        }
    }
    
    /**
     * Perform FaceID authentication with liveness detection
     */
    suspend fun authenticateWithFaceID(activity: FragmentActivity): EKYCAuthResult {
        return suspendCancellableCoroutine { continuation ->
            if (!isFaceIDAvailable()) {
                continuation.resume(EKYCAuthResult.Failure("FaceID not available"))
                return@suspendCancellableCoroutine
            }
            
            val executor = ContextCompat.getMainExecutor(activity)
            val biometricPrompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    SecureLogger.logSecurityEvent("FACEID_AUTH_ERROR", "FaceID authentication error: $errString")
                    continuation.resume(EKYCAuthResult.Failure("Authentication error: $errString"))
                }
                
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    SecureLogger.logSecurityEvent("FACEID_AUTH_SUCCESS", "FaceID authentication successful")
                    
                    // Perform liveness detection
                    performLivenessDetection { livenessResult ->
                        if (livenessResult.isSuccess) {
                            continuation.resume(EKYCAuthResult.Success(
                                biometricData = livenessResult.biometricData,
                                livenessScore = livenessResult.livenessScore,
                                confidence = livenessResult.confidence
                            ))
                        } else {
                            continuation.resume(EKYCAuthResult.Failure("Liveness detection failed"))
                        }
                    }
                }
                
                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    SecureLogger.logSecurityEvent("FACEID_AUTH_FAILED", "FaceID authentication failed")
                    continuation.resume(EKYCAuthResult.Failure("Authentication failed"))
                }
            })
            
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("FaceID Authentication")
                .setSubtitle("Use FaceID for secure authentication")
                .setDescription("Look at the camera and follow the instructions")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build()
            
            biometricPrompt.authenticate(promptInfo)
            
            continuation.invokeOnCancellation {
                biometricPrompt.cancelAuthentication()
            }
        }
    }
    
    /**
     * Perform liveness detection using camera
     */
    private fun performLivenessDetection(callback: (LivenessResult) -> Unit) {
        try {
            startBackgroundThread()
            
            val cameraId = getFrontCameraId()
            if (cameraId == null) {
                callback(LivenessResult.Failure("Front camera not available"))
                return
            }
            
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val streamConfigurationMap = characteristics.get(android.hardware.camera2.CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val sizes = streamConfigurationMap?.getOutputSizes(ImageFormat.YUV_420_888)
            val size = sizes?.maxByOrNull { it.width * it.height } ?: Size(640, 480)
            
            imageReader = ImageReader.newInstance(size.width, size.height, ImageFormat.YUV_420_888, 1)
            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage()
                if (image != null) {
                    val livenessResult = analyzeLiveness(image)
                    image.close()
                    callback(livenessResult)
                } else {
                    callback(LivenessResult.Failure("Failed to capture image"))
                }
            }, backgroundHandler)
            
            cameraManager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    val surfaces = listOf(imageReader?.surface)
                    val captureRequestBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                    captureRequestBuilder.addTarget(imageReader?.surface!!)
                    
                    camera.createCaptureSession(surfaces, object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                            val captureRequest = captureRequestBuilder.build()
                            session.setRepeatingRequest(captureRequest, null, backgroundHandler)
                        }
                        
                        override fun onConfigureFailed(session: CameraCaptureSession) {
                            callback(LivenessResult.Failure("Camera configuration failed"))
                        }
                    }, backgroundHandler)
                }
                
                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                }
                
                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    callback(LivenessResult.Failure("Camera error: $error"))
                }
            }, backgroundHandler)
            
        } catch (e: CameraAccessException) {
            SecureLogger.logError("Camera access error during liveness detection", e)
            callback(LivenessResult.Failure("Camera access denied"))
        } catch (e: Exception) {
            SecureLogger.logError("Liveness detection error", e)
            callback(LivenessResult.Failure("Liveness detection failed"))
        }
    }
    
    /**
     * Analyze captured image for liveness
     */
    private fun analyzeLiveness(image: Image): LivenessResult {
        return try {
            // Convert Image to Bitmap
            val bitmap = imageToBitmap(image)
            
            // Perform liveness analysis
            val livenessScore = calculateLivenessScore(bitmap)
            val confidence = calculateConfidence(bitmap)
            val biometricData = extractBiometricData(bitmap)
            
            if (livenessScore > 0.7 && confidence > 0.8) {
                LivenessResult.Success(
                    biometricData = biometricData,
                    livenessScore = livenessScore,
                    confidence = confidence
                )
            } else {
                LivenessResult.Failure("Liveness detection failed: score=$livenessScore, confidence=$confidence")
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to analyze liveness", e)
            LivenessResult.Failure("Liveness analysis failed")
        }
    }
    
    /**
     * Convert Image to Bitmap
     */
    private fun imageToBitmap(image: Image): Bitmap {
        val planes = image.planes
        val yBuffer = planes[0].buffer
        val uBuffer = planes[1].buffer
        val vBuffer = planes[2].buffer
        
        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()
        
        val nv21 = ByteArray(ySize + uSize + vSize)
        
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)
        
        val yuvImage = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 50, out)
        val imageBytes = out.toByteArray()
        
        return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
    }
    
    /**
     * Calculate liveness score (mock implementation)
     */
    private fun calculateLivenessScore(bitmap: Bitmap): Double {
        // In production, this would use ML models for liveness detection
        // For now, return a mock score based on image properties
        val width = bitmap.width
        val height = bitmap.height
        val aspectRatio = width.toDouble() / height
        
        // Mock liveness score calculation
        return when {
            aspectRatio > 0.7 && aspectRatio < 0.9 -> 0.85
            aspectRatio > 0.6 && aspectRatio < 1.0 -> 0.75
            else -> 0.5
        }
    }
    
    /**
     * Calculate confidence score (mock implementation)
     */
    private fun calculateConfidence(bitmap: Bitmap): Double {
        // In production, this would analyze image quality, lighting, etc.
        val width = bitmap.width
        val height = bitmap.height
        
        return when {
            width >= 640 && height >= 480 -> 0.9
            width >= 480 && height >= 360 -> 0.8
            else -> 0.6
        }
    }
    
    /**
     * Extract biometric data from image
     */
    private fun extractBiometricData(bitmap: Bitmap): String {
        // In production, this would extract facial features, landmarks, etc.
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val imageBytes = outputStream.toByteArray()
        return Base64.encodeToString(imageBytes, Base64.NO_WRAP)
    }
    
    /**
     * Get front camera ID
     */
    private fun getFrontCameraId(): String? {
        return try {
            for (cameraId in cameraManager.cameraIdList) {
                val characteristics = cameraManager.getCameraCharacteristics(cameraId)
                val facing = characteristics.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING)
                if (facing == android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT) {
                    return cameraId
                }
            }
            null
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get front camera ID", e)
            null
        }
    }
    
    /**
     * Start background thread for camera operations
     */
    private fun startBackgroundThread() {
        backgroundThread = HandlerThread("CameraBackground").apply { start() }
        backgroundHandler = Handler(backgroundThread?.looper!!)
    }
    
    /**
     * Stop background thread
     */
    private fun stopBackgroundThread() {
        backgroundThread?.quitSafely()
        try {
            backgroundThread?.join()
            backgroundThread = null
            backgroundHandler = null
        } catch (e: InterruptedException) {
            SecureLogger.logError("Failed to stop background thread", e)
        }
    }
    
    /**
     * Clean up resources
     */
    fun cleanup() {
        cameraDevice?.close()
        imageReader?.close()
        stopBackgroundThread()
    }
}

sealed class EKYCAuthResult {
    data class Success(
        val biometricData: String,
        val livenessScore: Double,
        val confidence: Double
    ) : EKYCAuthResult()
    
    data class Failure(val message: String) : EKYCAuthResult()
    
    val isSuccess: Boolean get() = this is Success
}

sealed class LivenessResult {
    data class Success(
        val biometricData: String,
        val livenessScore: Double,
        val confidence: Double
    ) : LivenessResult()
    
    data class Failure(val message: String) : LivenessResult()
    
    val isSuccess: Boolean get() = this is Success
}
