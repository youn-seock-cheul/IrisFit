package com.example.myapplication.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

const val isLiveCameraDistanceSupported: Boolean = false

@Composable
fun SmartCameraDistancePreview(
    permissionBtnLabel: String,
    onFaceDistance: (isFaceDetected: Boolean, distanceCm: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Release builds stay 100% camera-free per VerifyReleaseBoundary; sensor-guided 40cm flow is used.
}
