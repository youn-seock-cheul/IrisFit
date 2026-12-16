package com.example.myapplication.billing

import com.example.myapplication.model.FamilySubscriptionGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Legacy stub kept only for source compatibility; v1.0 is strictly 100% on-device with no family/server sharing.
 */
class CompanionGroupManager(
    private val entitlementManager: EntitlementManager
) {
    private val _currentGroup = MutableStateFlow<FamilySubscriptionGroup?>(null)
    val currentGroup: StateFlow<FamilySubscriptionGroup?> = _currentGroup.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun createOrFetchInviteGroup(hostEmail: String, onComplete: (String?) -> Unit) {
        _statusMessage.value = null
        onComplete(null)
    }

    fun joinGroupByInviteCode(inviteCode: String, guestEmail: String, onResult: (Boolean) -> Unit) {
        _statusMessage.value = null
        onResult(false)
    }

    fun restoreHostPrivilege(hostEmail: String = "") {
        entitlementManager.restoreHostPrivilege(hostEmail.ifBlank { null })
    }

    fun syncRevocationForGroup(inviteCode: String) {
        entitlementManager.revokeFamilySubscription()
    }
}
