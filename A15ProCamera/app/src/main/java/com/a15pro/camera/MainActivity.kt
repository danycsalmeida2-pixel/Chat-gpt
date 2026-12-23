package com.a15pro.camera

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Range
import android.view.Gravity
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var status: TextView
    private lateinit var zoomLabel: TextView
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var maxZoom = 1f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        if (hasPermissions()) startCamera() else ActivityCompat.requestPermissions(this,
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO), 41)
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(8,11,18)) }
        val header = TextView(this).apply {
            text = "A15 PRO CAMERA"; textSize = 20f; setTextColor(Color.rgb(0,217,245))
            gravity = Gravity.CENTER; setPadding(12,18,12,12)
        }
        root.addView(header)
        previewView = PreviewView(this).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        root.addView(previewView, LinearLayout.LayoutParams(-1,0,1f))
        status = TextView(this).apply { text = "Preparando câmera…"; textSize = 12f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER; setPadding(8,8,8,2) }
        root.addView(status)
        zoomLabel = TextView(this).apply { text = "ZOOM 1.0×"; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(8,8,8,0) }
        root.addView(zoomLabel)
        val zoom = SeekBar(this).apply {
            max = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) {
                        val ratio = 1f + (maxZoom - 1f) * p / 100f
                        camera?.cameraControl?.setZoomRatio(ratio)
                        zoomLabel.text = "ZOOM " + String.format(Locale.US,"%.1f",ratio) + "×  •  limite nativo " + String.format(Locale.US,"%.1f",maxZoom) + "×"
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        root.addView(zoom, LinearLayout.LayoutParams(-1,-2).apply { setMargins(18,0,18,0) })
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(4,10,4,18) }
        fun addButton(label: String, color: Int, action: () -> Unit) {
            controls.addView(Button(this).apply { text = label; textSize = 11f; setTextColor(color); isAllCaps = false; setOnClickListener { action() } })
        }
        addButton("Virar",Color.WHITE) { switchCamera() }
        addButton("FOTO",Color.rgb(0,217,245)) { takePhoto() }
        addButton("● REC",Color.rgb(255,122,24)) { toggleRecording() }
        root.addView(controls)
        setContentView(root)
    }

    private fun hasPermissions() =
        ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if (requestCode == 41 && hasPermissions()) startCamera() else status.text = "Permita câmera e microfone para continuar."
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({ provider = future.get(); bindCamera() },ContextCompat.getMainExecutor(this))
    }

    private fun bindCamera() {
        val p = provider ?: return
        try {
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            val info = p.availableCameraInfos.firstOrNull { selector.filter(listOf(it)).isNotEmpty() }
            val previewBuilder = Preview.Builder()
            var fps60 = false
            var eis = false
            if (info != null) {
                val c2 = Camera2CameraInfo.from(info)
                val ranges = c2.getCameraCharacteristic(android.hardware.camera2.CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                fps60 = ranges?.any { it.lower <= 60 && it.upper >= 60 } == true
                val modes = c2.getCameraCharacteristic(android.hardware.camera2.CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                eis = modes?.contains(android.hardware.camera2.CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON) == true
                if (fps60) Camera2Interop.Extender(previewBuilder).setCaptureRequestOption(
                    android.hardware.camera2.CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,Range(60,60))
                if (eis) Camera2Interop.Extender(previewBuilder).setCaptureRequestOption(
                    android.hardware.camera2.CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                    android.hardware.camera2.CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON)
            }
            val preview = previewBuilder.build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            imageCapture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
            val recorder = Recorder.Builder().setQualitySelector(
                QualitySelector.from(Quality.FHD,FallbackStrategy.lowerQualityOrHigherThan(Quality.SD))).build()
            videoCapture = VideoCapture.withOutput(recorder)
            p.unbindAll()
            camera = p.bindToLifecycle(this,selector,preview,imageCapture,videoCapture)
            maxZoom = camera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 4f
            zoomLabel.text = "ZOOM 1.0×  •  limite nativo " + String.format(Locale.US,"%.1f",maxZoom) + "×"
            status.text = "FHD • 60 FPS sensor: " + (if (fps60) "sim" else "não confirmado") + " • EIS: " + (if (eis) "suportado" else "não suportado")
        } catch (e: Exception) { status.text = "Erro ao abrir câmera: " + (e.localizedMessage ?: "desconhecido") }
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        bindCamera()
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(System.currentTimeMillis())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,"A15PRO_" + stamp + ".jpg")
            put(MediaStore.MediaColumns.MIME_TYPE,"image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/A15ProCamera")
        }
        val options = ImageCapture.OutputFileOptions.Builder(contentResolver,MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values).build()
        capture.takePicture(options,ContextCompat.getMainExecutor(this),object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(result: ImageCapture.OutputFileResults) { Toast.makeText(this@MainActivity,"Foto salva na galeria",Toast.LENGTH_SHORT).show() }
            override fun onError(error: ImageCaptureException) { Toast.makeText(this@MainActivity,"Erro: " + error.message,Toast.LENGTH_LONG).show() }
        })
    }

    private fun toggleRecording() {
        if (recording != null) { recording?.stop(); recording = null; status.text = "Finalizando vídeo…"; return }
        val capture = videoCapture ?: return
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(System.currentTimeMillis())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,"A15PRO_" + stamp + ".mp4")
            put(MediaStore.MediaColumns.MIME_TYPE,"video/mp4")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/A15ProCamera")
        }
        val output = MediaStoreOutputOptions.Builder(contentResolver,MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(values).build()
        var pending = capture.output.prepareRecording(this,output)
        if (ContextCompat.checkSelfPermission(this,Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) pending = pending.withAudioEnabled()
        recording = pending.start(ContextCompat.getMainExecutor(this)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> status.text = "● GRAVANDO • FHD"
                is VideoRecordEvent.Finalize -> {
                    recording = null
                    status.text = if (event.hasError()) "Erro ao gravar vídeo." else "Vídeo salvo na galeria."
                    Toast.makeText(this,status.text,Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
