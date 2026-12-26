package com.example.myapplication.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

class InAppUpdateManager private constructor(context: Context) {

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context.applicationContext)
    private var installStateListener: InstallStateUpdatedListener? = null

    fun checkForUpdate(
        activity: Activity,
        requestCode: Int = REQUEST_CODE_UPDATE,
        updateType: Int = AppUpdateType.FLEXIBLE,
        onUpdateDownloaded: (() -> Unit)? = null
    ) {
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(updateType)
            ) {
                Log.i(TAG, "In-app update available. Starting update type: $updateType")
                if (updateType == AppUpdateType.FLEXIBLE && onUpdateDownloaded != null) {
                    registerInstallListener(onUpdateDownloaded)
                }
                try {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        activity,
                        AppUpdateOptions.defaultOptions(updateType),
                        requestCode
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start in-app update flow", e)
                }
            } else if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                Log.i(TAG, "In-app update already downloaded. Prompting completion.")
                onUpdateDownloaded?.invoke()
            } else {
                Log.d(TAG, "No in-app update available. Availability: ${appUpdateInfo.updateAvailability()}")
            }
        }.addOnFailureListener { e ->
            Log.e(TAG, "Failed to check for in-app update", e)
        }
    }

    private fun registerInstallListener(onUpdateDownloaded: () -> Unit) {
        if (installStateListener != null) return
        installStateListener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                Log.i(TAG, "Flexible in-app update download completed.")
                onUpdateDownloaded.invoke()
            }
        }
        appUpdateManager.registerListener(installStateListener!!)
    }

    fun completeUpdate() {
        appUpdateManager.completeUpdate()
    }

    fun resumeUpdate(activity: Activity, requestCode: Int = REQUEST_CODE_UPDATE) {
        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                Log.i(TAG, "In-app update downloaded, completing update on resume.")
                completeUpdate()
            } else if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                Log.i(TAG, "Resuming in-progress immediate update.")
                try {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        activity,
                        AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE),
                        requestCode
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to resume in-app update flow", e)
                }
            }
        }
    }

    fun unregisterListener() {
        installStateListener?.let {
            appUpdateManager.unregisterListener(it)
            installStateListener = null
        }
    }

    companion object {
        private const val TAG = "InAppUpdateManager"
        const val REQUEST_CODE_UPDATE = 8888

        @Volatile
        private var INSTANCE: InAppUpdateManager? = null

        fun getInstance(context: Context): InAppUpdateManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: InAppUpdateManager(context).also { INSTANCE = it }
            }
        }
    }
}
