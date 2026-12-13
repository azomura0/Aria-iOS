package ru.muz.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import ru.muz.i18n.I18n

@Composable
internal fun LoginScreen(
    busy: Boolean,
    message: String,
    onConnect: (String) -> Unit,
    language: String = I18n.SYSTEM,
    onLanguage: (String) -> Unit = {},
) {
    val context = LocalContext.current
    SharedLoginScreen(
        busy = busy,
        message = message,
        onConnect = onConnect,
        language = I18n.language,
        onLanguage = { if (language != it) onLanguage(it) },
        open = { url ->
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        },
        clipboard = {
            val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.primaryClip
            clip?.getItemAt(0)?.coerceToText(context)?.toString()
        },
        logo = { modifier ->
            AndroidView(
                factory = { android.widget.ImageView(it).apply { setImageResource(ru.muz.R.mipmap.ic_launcher) } },
                modifier = modifier,
            )
        },
        cornerScale = LocalCornerRadiusScale.current,
        loading = { MuzLoadingIndicator(it, color = MaterialTheme.colorScheme.onPrimary) },
    )
}
