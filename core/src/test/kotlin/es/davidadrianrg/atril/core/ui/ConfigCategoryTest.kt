package es.davidadrianrg.atril.core.ui

import es.davidadrianrg.atril.core.i18n.I18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigCategoryTest {

    @Test
    fun `hub categories keep the shared order and hide desktop-only entries on Android`() {
        assertEquals(
            listOf(
                ConfigCategory.CONNECTION,
                ConfigCategory.LIBRARY,
                ConfigCategory.DOWNLOADS,
                ConfigCategory.SAVE_SYNC,
                ConfigCategory.ESDE,
                ConfigCategory.LANGUAGE,
                ConfigCategory.UPDATES,
                ConfigCategory.SYSTEM,
                ConfigCategory.ABOUT,
            ),
            ConfigCategory.entries,
        )
        val android = ConfigCategory.entries.filter { it.androidVisible }
        assertEquals(
            listOf(
                ConfigCategory.CONNECTION,
                ConfigCategory.LIBRARY,
                ConfigCategory.DOWNLOADS,
                ConfigCategory.SAVE_SYNC,
                ConfigCategory.ESDE,
                ConfigCategory.LANGUAGE,
                ConfigCategory.UPDATES,
            ),
            android,
        )
        assertFalse(android.contains(ConfigCategory.SYSTEM))
    }

    @Test
    fun `every hub category has a translated title and subtitle`() {
        val base = I18n.load(null)!!
        val es = I18n.load("es")!!
        for (category in ConfigCategory.entries) {
            for (props in listOf(base, es)) {
                assertNotEquals(category.titleKey, props.getProperty(category.titleKey))
                assertNotEquals(category.subtitleKey, props.getProperty(category.subtitleKey))
            }
            assertTrue(base.getProperty(category.titleKey)!!.isNotBlank())
        }
    }
}
