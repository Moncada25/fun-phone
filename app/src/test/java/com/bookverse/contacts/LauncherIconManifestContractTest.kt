package com.bookverse.contacts

import com.bookverse.contacts.domain.launcher.LauncherIcon
import com.bookverse.contacts.ui.navigation.INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class LauncherIconManifestContractTest {
    private val androidNs = "http://schemas.android.com/apk/res/android"
    private val manifest: Element by lazy {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        factory.newDocumentBuilder().parse(File("src/main/AndroidManifest.xml")).documentElement
    }

    private fun Element.children(tag: String): List<Element> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun Element.androidAttr(name: String): String = getAttributeNS(androidNs, name)

    private fun Element.isLauncher(): Boolean = children("intent-filter").any { filter ->
        filter.children("action").any { it.androidAttr("name") == "android.intent.action.MAIN" } &&
            filter.children("category").any { it.androidAttr("name") == "android.intent.category.LAUNCHER" }
    }

    private fun qualified(name: String): String =
        if (name.startsWith(".")) "com.bookverse.contacts$name" else name

    private val allAliases: List<Element>
        get() = manifest.children("activity-alias")

    private val aliases: List<Element>
        get() = allAliases.filterNot { qualified(it.androidAttr("name")) == INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME }

    @Test
    fun internalNotificationEntryIsNotExportedAndHasNoFilters() {
        val entry = allAliases.single { qualified(it.androidAttr("name")) == INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME }
        assertEquals("false", entry.androidAttr("exported"))
        assertEquals(MainActivity::class.java.name, qualified(entry.androidAttr("targetActivity")))
        assertTrue(entry.children("intent-filter").isEmpty())
    }

    @Test
    fun everyLauncherIconHasAMatchingAlias() {
        val aliasNames = aliases.map { qualified(it.androidAttr("name")) }.toSet()
        assertEquals(LauncherIcon.entries.map(LauncherIcon::aliasClassName).toSet(), aliasNames)
    }

    @Test
    fun aliasesTargetMainActivityAndExposeTheLauncherEntry() {
        aliases.forEach { alias ->
            assertEquals(MainActivity::class.java.name, qualified(alias.androidAttr("targetActivity")))
            assertEquals("true", alias.androidAttr("exported"))
            assertTrue(alias.isLauncher())
            assertTrue(alias.androidAttr("icon").startsWith("@mipmap/"))
        }
    }

    @Test
    fun manifestDefaultsMatchTheIconCatalog() {
        LauncherIcon.entries.forEach { icon ->
            val alias = aliases.single { qualified(it.androidAttr("name")) == icon.aliasClassName }
            assertEquals(icon.enabledByDefault.toString(), alias.androidAttr("enabled"))
        }
    }

    @Test
    fun mainActivityNoLongerOwnsTheLauncherEntry() {
        val mainActivity = manifest.children("activity").single {
            qualified(it.androidAttr("name")) == MainActivity::class.java.name
        }
        assertFalse(mainActivity.isLauncher())
    }
}
