package com.pixeldrome.player.ui.theme

enum class PixelTheme(val key: String) {
    AMBER("amber"),
    OCEAN("ocean"),
    BERRY("berry"),
    GREEN("green"),
    PAPER("paper"),
    SYSTEM("system");

    companion object {
        fun restore(key: String?, legacyDynamic: Boolean, supportsSystem: Boolean): PixelTheme {
            val saved = when {
                key != null -> entries.firstOrNull { it.key == key } ?: AMBER
                legacyDynamic -> SYSTEM
                else -> AMBER
            }
            return if (saved == SYSTEM && !supportsSystem) AMBER else saved
        }
    }
}
