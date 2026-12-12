package com.yesmin.ai.youtube

import android.content.Context
import android.content.Intent
import android.net.Uri

class YouTubeController(private val context: Context) {

    fun searchAndPlay(query: String) {
        val cleanQuery = query.trim()
        val appIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", cleanQuery)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(appIntent)
        } catch (_: Exception) {
            val webUri = Uri.parse(
                "https://www.youtube.com/results?search_query=${Uri.encode(cleanQuery)}"
            )
            val fallbackIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }
}
