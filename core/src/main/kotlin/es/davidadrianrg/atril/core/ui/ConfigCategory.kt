package es.davidadrianrg.atril.core.ui

/**
 * Categories of the Settings hub, shared by Android and desktop so both apps
 * expose the same order, hierarchy and translated title/subtitle keys.
 *
 * `androidVisible = false` entries are desktop-only (tray/system and about);
 * Android keeps them out of its hub but the translation keys still exist.
 */
enum class ConfigCategory(val id: String, val androidVisible: Boolean = true) {
    CONNECTION("connection"),
    LIBRARY("library"),
    DOWNLOADS("downloads"),
    SAVE_SYNC("save_sync"),
    ESDE("esde"),
    LANGUAGE("language"),
    UPDATES("updates"),
    SYSTEM("system", androidVisible = false),
    ABOUT("about", androidVisible = false),
    ;

    val titleKey: String get() = "config.hub.$id.title"
    val subtitleKey: String get() = "config.hub.$id.subtitle"
}
