package es.davidadrianrg.atril.core.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SaveBackupManagerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun manager(keep: Int = 5): SaveBackupManager =
        SaveBackupManager(tmp.newFolder(), keepPerFile = keep)

    private fun source(content: String): File =
        tmp.newFile().apply { writeText(content) }

    @Test
    fun `backup crea version listada con nombre original`() {
        val m = manager()
        val src = source("v1")
        val bak = m.backup(42, "game.sav", src)
        assertNotNull(bak)
        val versions = m.versions(42)
        assertEquals(1, versions.size)
        assertEquals("game.sav", versions[0].fileName)
        assertEquals("v1", versions[0].backupFile.readText())
        assertTrue(versions[0].timestamp > 0)
    }

    @Test
    fun `names con caracteres raros se sanitizan sin romper el listado`() {
        val m = manager()
        m.backup(7, "save/..\\weird:name.zip", source("data"))
        val versions = m.versions(7)
        assertEquals(1, versions.size)
        assertEquals("save/..\\weird:name.zip", versions[0].fileName)
    }

    @Test
    fun `prune conserva solo las N ultimas versiones por fichero`() {
        val m = manager(keep = 2)
        repeat(5) { i ->
            m.backup(1, "a.sav", source("a$i"))
            m.backup(1, "b.sav", source("b$i"))
            Thread.sleep(5) // timestamps distintos
        }
        assertEquals(2, m.versions(1, "a.sav").size)
        assertEquals(2, m.versions(1, "b.sav").size)
        // Las conservadas son las más recientes
        assertEquals("a4", m.versions(1, "a.sav")[0].backupFile.readText())
        assertEquals("a3", m.versions(1, "a.sav")[1].backupFile.readText())
    }

    @Test
    fun `roms distintos no comparten prunning`() {
        val m = manager(keep = 1)
        m.backup(1, "x.sav", source("r1"))
        Thread.sleep(5)
        m.backup(2, "x.sav", source("r2"))
        assertEquals(1, m.versions(1).size)
        assertEquals(1, m.versions(2).size)
    }

    @Test
    fun `backup de fuente inexistente devuelve null`() {
        val m = manager()
        assertNull(m.backup(3, "y.sav", File(tmp.root, "nope")))
        assertTrue(m.versions(3).isEmpty())
    }
    @Test
    fun `default retention keeps the newest 10 per save file`() {
        val m = SaveBackupManager(tmp.newFolder())
        assertEquals(SaveBackupManager.DEFAULT_KEEP_PER_FILE, m.keepPerFile)
        repeat(12) { i -> m.backup(1, "a.sav", source("v$i")) }
        val versions = m.versions(1, "a.sav")
        assertEquals(10, versions.size)
        assertEquals("v11", versions.first().backupFile.readText())
        assertEquals("v2", versions.last().backupFile.readText())
    }

    @Test
    fun `backups record their origin and never collide within the same millisecond`() {
        val m = manager(keep = 10)
        val server = m.backup(9, "a.sav", source("srv"), SaveBackupManager.ORIGIN_ROMM)!!
        val device = m.backup(9, "a.sav", source("dev"), SaveBackupManager.ORIGIN_DEVICE)!!
        val device2 = m.backup(9, "a.sav", source("dev2"), SaveBackupManager.ORIGIN_DEVICE)!!
        assertTrue(server.name != device.name && device.name != device2.name)
        val versions = m.versions(9, "a.sav")
        assertEquals(3, versions.size)
        assertEquals(1, versions.count { it.fromServer })
        assertEquals(setOf("srv", "dev", "dev2"), versions.map { it.backupFile.readText() }.toSet())
    }

    @Test
    fun `legacy backups without origin suffix still load as device copies`() {
        val root = tmp.newFolder()
        val m = SaveBackupManager(root)
        val dir = File(root, "10").apply { mkdirs() }
        File(dir, "Gex.srm.1700000000000.bak").writeText("legacy")
        File(dir, "index.properties").writeText("f.Gex.srm.1700000000000.bak=Gex.srm\n")
        val v = m.versions(10).single()
        assertEquals("Gex.srm", v.fileName)
        assertEquals(1700000000000L, v.timestamp)
        assertEquals(SaveBackupManager.ORIGIN_DEVICE, v.origin)
        assertEquals("legacy", v.backupFile.readText())
    }

    @Test
    fun `clear removes all backups of one rom only`() {
        val m = manager()
        m.backup(1, "x.sav", source("1"))
        m.backup(2, "x.sav", source("2"))
        m.clear(1)
        assertTrue(m.versions(1).isEmpty())
        assertEquals(1, m.versions(2).size)
    }
}
