package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SecurityCallSession(
    val isActive: Boolean = false,
    val targetPhoneNumber: String = "",
    val reason: String = "LEVEL 7 PROTOCOL AUTHORIZATION",
    val status: String = "IDLE", // "DIALING", "CONNECTED", "PERMIT_GRANTED", "PERMIT_DENIED"
    val timestamp: Long = System.currentTimeMillis()
)

class SecurityPermitManager(private val context: Context) {

    private val _currentSession = MutableStateFlow(SecurityCallSession())
    val currentSession: StateFlow<SecurityCallSession> = _currentSession.asStateFlow()

    /**
     * Initiates a security authorization call to the user's mobile phone.
     */
    fun initiatePermitCall(
        phoneNumber: String,
        reason: String = "LEVEL 7 PROTOCOL CLEARANCE"
    ): Boolean {
        val clean = phoneNumber.replace(Regex("[^0-9+]"), "").ifBlank { "+13105550199" }

        _currentSession.value = SecurityCallSession(
            isActive = true,
            targetPhoneNumber = clean,
            reason = reason,
            status = "DIALING PROTOCOL UPLINK..."
        )

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val intent = if (hasCallPermission) {
            Intent(Intent.ACTION_CALL, Uri.parse("tel:$clean")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }

        return try {
            context.startActivity(intent)
            _currentSession.value = _currentSession.value.copy(
                status = "CELLULAR CARRIER LINK ACTIVE // AWAITING VOICE PERMIT"
            )
            true
        } catch (_: Exception) {
            _currentSession.value = _currentSession.value.copy(
                status = "ANOMALY: CARRIER LINK FAILED"
            )
            false
        }
    }

    fun grantPermit() {
        _currentSession.value = _currentSession.value.copy(
            status = "PERMIT GRANTED // CLEARANCE CONFIRMED",
            isActive = false
        )
    }

    fun dismissSession() {
        _currentSession.value = SecurityCallSession(isActive = false)
    }
}
