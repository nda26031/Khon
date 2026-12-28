package com.khonsaving.feature.scan.presentation

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonToastTone

/**
 * Màn Quét QR. Quyền camera chỉ được xin khi màn này mở ra, tức là ngay sau khi người dùng bấm Quét. Bị từ chối thì
 * vẫn chọn được ảnh hoặc ghi tay. Đang chọn ảnh bằng bộ chọn của hệ thống (Photo Picker) nên không cần quyền đọc ảnh.
 */
@Composable
internal fun ScanRoute(
    close: () -> Unit,
    openManualEntry: () -> Unit,
    openPending: () -> Unit,
    onDarkChange: (Boolean) -> Unit,
    showMessage: (String, KhonToastTone) -> Unit,
    model: ScanViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by model.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current

    val policy = LocalCameraPermissionPolicy.current
    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    // Đã hiện hộp thoại xin quyền trong lần mở màn này; giữ qua xoay màn hình để không hỏi lặp.
    var asked by rememberSaveable { mutableStateOf(false) }
    var access by remember {
        mutableStateOf(
            when {
                !hasCamera -> ScanCameraAccess.Unavailable
                policy.isGranted(context) -> ScanCameraAccess.Granted
                asked -> deniedAccess(policy, context)
                else -> ScanCameraAccess.Waiting
            },
        )
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        access = if (granted) ScanCameraAccess.Granted else deniedAccess(policy, context)
    }
    LaunchedEffect(Unit) {
        if (access == ScanCameraAccess.Waiting && !asked) {
            asked = true
            permission.launch(Manifest.permission.CAMERA)
        }
    }
    // Quay lại từ Cài đặt sau khi người dùng đã bật quyền: vào thẳng camera.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasCamera && policy.isGranted(context) && access != ScanCameraAccess.Granted) access = ScanCameraAccess.Granted
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) model.onIntent(ScanIntent.ImagePicked(uri.toString()))
    }
    val pickImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    var torch by rememberSaveable { mutableStateOf(false) }
    var hasTorch by remember { mutableStateOf(false) }

    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effect.collect { effect ->
                when (effect) {
                    is ScanEffect.OpenPending -> {
                        if (effect.alreadyWaiting) {
                            showMessage(resources.getString(R.string.scan_toast_already_pending), KhonToastTone.Info)
                        }
                        openPending()
                    }
                    ScanEffect.AlreadyHandled ->
                        showMessage(resources.getString(R.string.scan_toast_already_handled), KhonToastTone.Info)
                }
            }
        }
    }

    val dark = access.dark()
    LaunchedEffect(dark) { onDarkChange(dark) }
    DisposableEffect(Unit) { onDispose { onDarkChange(true) } }
    SystemBarIcons(lightIcons = dark)

    ScanScreen(
        state = state,
        access = access,
        torch = torch,
        hasTorch = hasTorch,
        onIntent = model::onIntent,
        onClose = close,
        onToggleTorch = { torch = !torch },
        onAllowCamera = {
            if (access == ScanCameraAccess.CanAsk) permission.launch(Manifest.permission.CAMERA) else openAppSettings(context)
        },
        onPickImage = pickImage,
        onManualEntry = openManualEntry,
        camera = { frame ->
            QrCameraPreview(
                analyzing = state.phase is ScanPhase.Scanning,
                torch = torch,
                frame = frame,
                onCodes = { model.onIntent(ScanIntent.CodesSeen(it)) },
                onReady = { hasTorch = it },
                onUnavailable = { access = ScanCameraAccess.Unavailable },
                modifier = Modifier.fillMaxSize(),
            )
        },
    )
}

/**
 * Cách màn quét hỏi hệ thống về quyền camera. Tách riêng để test dựng được từng tình huống (đã cấp, từ chối còn hỏi lại được,
 * từ chối hẳn) mà không phải đổi quyền thật của máy, vì thu hồi quyền sẽ làm hệ thống tắt luôn tiến trình test.
 */
internal class CameraPermissionPolicy(
    val isGranted: (Context) -> Boolean,
    val canAskAgain: (Context) -> Boolean,
) {
    companion object {
        val System = CameraPermissionPolicy(
            isGranted = { context ->
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            },
            canAskAgain = { context ->
                val activity = context.findActivity()
                activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            },
        )
    }
}

internal val LocalCameraPermissionPolicy = staticCompositionLocalOf { CameraPermissionPolicy.System }

/** Từ chối lần đầu thì hệ thống còn cho hỏi lại; từ chối hẳn thì chỉ còn mở Cài đặt. */
private fun deniedAccess(policy: CameraPermissionPolicy, context: Context): ScanCameraAccess =
    if (policy.canAskAgain(context)) ScanCameraAccess.CanAsk else ScanCameraAccess.NeedsSettings

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    // Hiếm khi máy không có màn Cài đặt ứng dụng; khi đó người dùng vẫn còn nút chọn ảnh và ghi tay.
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Biểu tượng thanh trạng thái và thanh điều hướng sáng trên nền camera tối, trả lại như cũ khi rời màn. */
@Composable
private fun SystemBarIcons(lightIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(lightIcons) {
        val window = view.context.findActivity()?.window
        if (window == null) {
            onDispose { }
        } else {
            val controller = WindowCompat.getInsetsController(window, view)
            val previousStatus = controller.isAppearanceLightStatusBars
            val previousNavigation = controller.isAppearanceLightNavigationBars
            controller.isAppearanceLightStatusBars = !lightIcons
            controller.isAppearanceLightNavigationBars = !lightIcons
            onDispose {
                controller.isAppearanceLightStatusBars = previousStatus
                controller.isAppearanceLightNavigationBars = previousNavigation
            }
        }
    }
}
