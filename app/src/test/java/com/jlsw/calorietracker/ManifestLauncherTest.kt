package com.jlsw.calorietracker

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManifestLauncherTest {

    @Test
    fun `manifest declares valid MAIN action and LAUNCHER category`() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).first { it.exists() }
        val xml = manifestFile.readText(Charsets.UTF_8)

        assertTrue(
            "AndroidManifest.xml must declare android.intent.action.MAIN",
            xml.contains("""<action android:name="android.intent.action.MAIN" />""")
        )
        assertTrue(
            "AndroidManifest.xml must declare android.intent.category.LAUNCHER",
            xml.contains("""<category android:name="android.intent.category.LAUNCHER" />""")
        )
        assertFalse(
            "AndroidManifest.xml must not contain typo android.intent.action.LAUNCHER",
            xml.contains("android.intent.action.LAUNCHER")
        )
        val resRoot = manifestFile.parentFile.resolve("res")
        assertTrue(
            "Fallback xxhdpi PNG launcher icon must exist for OEM ROM compatibility",
            resRoot.resolve("mipmap-xxhdpi/ic_launcher.png").exists()
        )
    }
}
