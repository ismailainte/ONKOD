package com.somalikeyboard.app.keyboard

import android.content.Context
import com.somalikeyboard.app.R

fun loadBuiltInPlaceNames(context: Context): List<String> =
    listOf(R.raw.somali_places, R.raw.somali_places_manual)
        .asSequence()
        .flatMap { resourceId ->
            context.resources.openRawResource(resourceId).bufferedReader().useLines { lines ->
                lines
                    .map(String::trim)
                    .filter { it.isNotEmpty() && !it.startsWith('#') }
                    .toList()
            }.asSequence()
        }
        .distinctBy(String::lowercase)
        .toList()
