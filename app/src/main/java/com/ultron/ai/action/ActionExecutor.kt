package com.ultron.ai.action

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.ultron.ai.core.AppEntry
import com.ultron.ai.core.AppMatcher

/** Every function reports whether Android actually accepted the request. */
class ActionExecutor(private val context: Context) {

    fun installedApps(): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        return pm.queryIntentActivities(intent, 0)
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    fun openApp(name: String): Boolean {
        val system = when (AppMatcher.normalize(name)) {
            "settings" -> Intent(Settings.ACTION_SETTINGS)
            "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "gallery", "photos" -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
            "calculator" -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
            else -> null
        }
        if (system != null && start(system)) return true
        val app = AppMatcher.find(name, installedApps()) ?: return false
        val launch = context.packageManager.getLaunchIntentForPackage(app.packageName) ?: return false
        return start(launch)
    }

    fun youtube(query: String): Boolean {
        if (query.isBlank()) return openApp("youtube")
        val inApp = Intent(Intent.ACTION_SEARCH)
            .setPackage("com.google.android.youtube")
            .putExtra(SearchManager.QUERY, query)
        if (start(inApp)) return true
        return view("https://www.youtube.com/results?search_query=" + Uri.encode(query))
    }

    fun webSearch(query: String): Boolean = view("https://www.google.com/search?q=" + Uri.encode(query))

    private fun view(url: String) = start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    /** Opens a draft only. The user reviews it and presses Send. */
    fun emailDraft(to: String, subject: String, body: String): Boolean {
        val address = if ('@' in to) Uri.encode(to, "@") else ""
        val uri = Uri.parse("mailto:$address?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
        return start(Intent(Intent.ACTION_SENDTO, uri))
    }

    /** Saves to the public Downloads folder. Returns the saved file name, or null. */
    fun saveToDownloads(fileName: String, text: String): String? = try {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri == null) null else {
            val stream = resolver.openOutputStream(uri)
            if (stream == null) null else {
                stream.use { it.write(text.toByteArray()) }
                fileName
            }
        }
    } catch (e: Exception) {
        null
    }
}
