package ru.muz.lyrics

internal fun supportsLyricsBlur(): Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
