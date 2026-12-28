package io.appfactory.chromatruelab

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayReleaseContractTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "src/main/AndroidManifest.xml").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun playKeepXmlPreservesFirebaseAndOAuthResourcesUnderShrinking() {
        val keepXml = File(resolveAppDir(), "src/play/res/raw/keep.xml")
        assertTrue("Expected src/play/res/raw/keep.xml to exist", keepXml.isFile)
        val content = keepXml.readText(Charsets.UTF_8)
        assertTrue(content.contains("@string/default_web_client_id"))
        assertTrue(content.contains("@string/google_app_id"))
    }

    @Test
    fun playBuildUses16KbAlignedMediaPipeAndZeroTelemetrySdks() {
        val appDir = resolveAppDir()
        val buildGradle = File(appDir, "build.gradle.kts").readText(Charsets.UTF_8)
        val versionCatalog = File(appDir.parentFile, "gradle/libs.versions.toml").readText(Charsets.UTF_8)
        val mainActivity =
            File(appDir, "src/main/java/io/appfactory/chromatruelab/MainActivity.kt").readText(Charsets.UTF_8)
        assertFalse(buildGradle.contains("firebase.crashlytics"))
        assertFalse(buildGradle.contains("firebase.analytics"))
        assertTrue(buildGradle.contains("versionCode = 10003"))
        assertTrue(buildGradle.contains("useLegacyPackaging = false"))
        assertTrue(versionCatalog.contains("agp = \"8.10.1\""))
        assertTrue(versionCatalog.contains("mediapipeVision = \"0.10.29\""))
        assertTrue(versionCatalog.contains("activityCompose = \"1.10.1\""))
        val edgeIdx = mainActivity.indexOf("enableEdgeToEdge()")
        val superIdx = mainActivity.indexOf("super.onCreate(savedInstanceState)")
        assertTrue(edgeIdx in 0 until superIdx)
    }
}
