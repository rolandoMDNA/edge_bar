package com.jok3r.edgebar.security

import android.app.KeyguardManager
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Bus de eventos 100% en memoria local del proceso.
 * Sustituye por completo los Broadcasts IPC de Android para que ninguna aplicación
 * externa pueda interceptar notificaciones ni inyectar eventos falsos (UI Spoofing).
 */
object EdgeInternalEventBus {

    sealed class SecurityEvent {
        data class NotificationPosted(val packageName: String, val safeContent: String) : SecurityEvent()
        object CallStarted : SecurityEvent()
        object CallEnded : SecurityEvent()
    }

    private val _events = MutableSharedFlow<SecurityEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<SecurityEvent> = _events.asSharedFlow()

    fun postNotification(packageName: String, safeContent: String) {
        _events.tryEmit(SecurityEvent.NotificationPosted(packageName, safeContent))
    }

    fun postCallStarted() {
        _events.tryEmit(SecurityEvent.CallStarted)
    }

    fun postCallEnded() {
        _events.tryEmit(SecurityEvent.CallEnded)
    }
}

/**
 * Filtro de privacidad para notificaciones entrantes.
 * Protege códigos 2FA/OTP y oculta el contenido sensible cuando la pantalla está bloqueada.
 */
object NotificationPrivacyGuard {

    private val packageRegex = Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")

    // Palabras clave asociadas a códigos 2FA / OTP / Banca
    private val sensitiveKeywords = listOf(
        "código", "codigo", "code", "otp", "verificación", "verificacion",
        "clave", "pin", "token", "autenticación", "autenticacion",
        "banco", "bank", "passcode", "2fa", "seguridad"
    )

    // Secuencias numéricas típicas de códigos OTP (4 a 8 dígitos)
    private val otpCodeRegex = Regex("\\b\\d{4,8}\\b")

    /**
     * Devuelve el texto seguro para mostrar en la Isla Dinámica o null si debe omitirse.
     */
    fun sanitizeNotification(context: Context, sbn: StatusBarNotification): String? {
        val notification = sbn.notification ?: return null

        // 1. Nunca mostrar notificaciones marcadas como VISIBILITY_SECRET por el sistema/app
        if (notification.visibility == Notification.VISIBILITY_SECRET) {
            return null
        }

        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceLocked = keyguardManager?.isKeyguardLocked == true || keyguardManager?.isDeviceLocked == true

        // 2. Si el dispositivo está bloqueado, proteger siempre el contenido privado
        if (isDeviceLocked) {
            val publicVersion = notification.publicVersion
            if (publicVersion != null) {
                val pubTitle = publicVersion.extras?.getString(Notification.EXTRA_TITLE)?.trim().orEmpty()
                val pubText = publicVersion.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (pubTitle.isNotEmpty() || pubText.isNotEmpty()) {
                    return if (pubTitle.isNotEmpty() && pubText.isNotEmpty()) "$pubTitle: $pubText" else pubTitle.ifEmpty { pubText }
                }
            }
            return "🔒 Notificación protegida (Pantalla bloqueada)"
        }

        // 3. Extraer título y texto limitando longitud para prevenir desbordamiento de UI
        val extras = notification.extras ?: return null
        val title = extras.getString(Notification.EXTRA_TITLE)?.trim()?.take(60).orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.take(140).orEmpty()

        if (title.isEmpty() && rawText.isEmpty()) return null

        // 4. Enmascarar códigos 2FA / OTP automáticamente para evitar robo visual (shoulder surfing / screen capture)
        val combinedLower = "$title $rawText".lowercase()
        val containsSensitiveKeyword = sensitiveKeywords.any { combinedLower.contains(it) }
        val safeText = if (containsSensitiveKeyword && otpCodeRegex.containsMatchIn(rawText)) {
            otpCodeRegex.replace(rawText, "••••••")
        } else {
            rawText
        }

        return if (title.isNotEmpty() && safeText.isNotEmpty()) {
            "$title: $safeText"
        } else {
            title.ifEmpty { safeText }
        }
    }

    fun isValidPackageName(packageName: String): Boolean {
        return packageName.length <= 150 && packageRegex.matches(packageName)
    }
}

/**
 * Lanzador seguro de aplicaciones con validación de paquetes y limpieza de flags peligrosos.
 */
object SafeAppLauncher {

    fun launchAppSafely(context: Context, packageName: String): Boolean {
        if (!NotificationPrivacyGuard.isValidPackageName(packageName)) {
            return false
        }

        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            if (!appInfo.enabled) return false

            val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false

            // Blindaje del Intent: eliminar selectores anidados y permisos URI delegados
            launchIntent.selector = null
            launchIntent.clipData = null
            launchIntent.removeFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
            )
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )

            context.startActivity(launchIntent)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
