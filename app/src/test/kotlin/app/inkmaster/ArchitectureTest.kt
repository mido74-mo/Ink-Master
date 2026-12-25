package app.inkmaster

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the offline, layered architecture with static checks. */
class ArchitectureTest {

    private fun sourceFiles(dir: File): List<File> =
        dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun `domain module has no Android or app-layer dependencies`() {
        val domainDir = File("../domain/src/main/kotlin")
        assertTrue(domainDir.isDirectory)
        val files = sourceFiles(domainDir)
        assertTrue(files.isNotEmpty())
        for (file in files) {
            val code = file.readText()
            assertFalse("${file.name} imports android", code.contains("import android."))
            assertFalse("${file.name} imports androidx", code.contains("import androidx."))
            assertFalse("${file.name} imports app data/ui", code.contains("import app.inkmaster.data"))
            assertFalse("${file.name} imports app ui", code.contains("import app.inkmaster.ui"))
        }
    }

    @Test
    fun `manifest requests only local reminder permissions and no network`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertFalse(manifest.contains("android.permission.INTERNET"))
        assertFalse(manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertFalse(manifest.contains("com.google.android.gms"))
        val requested = Regex("""android:name="(android\.permission\.[^"]+)"""")
            .findAll(manifest)
            .map { it.groupValues[1] }
            .toSet()
        val allowlist = setOf(
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.RECEIVE_BOOT_COMPLETED"
        )
        assertTrue("Unexpected permissions: ${requested - allowlist}", allowlist.containsAll(requested))
        assertTrue("Expected reminder permissions missing: ${allowlist - requested}", requested.containsAll(allowlist))
    }

    @Test
    fun `manifest declares local reminder receivers`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertTrue(manifest.contains("android:name=\".reminders.ReminderReceiver\""))
        assertTrue(manifest.contains("android:name=\".reminders.BootReceiver\""))
        assertTrue(manifest.contains("android:name=\"android.intent.action.BOOT_COMPLETED\""))
        assertTrue(manifest.contains("android:name=\"android.intent.action.MY_PACKAGE_REPLACED\""))
        assertTrue(manifest.contains("android:exported=\"false\""))
    }

    @Test
    fun `app source does not use networking APIs`() {
        val files = sourceFiles(File("src/main/kotlin"))
        assertTrue(files.isNotEmpty())
        val forbidden = listOf(
            "java.net.",
            "javax.net.",
            "okhttp",
            "retrofit",
            "HttpURLConnection",
            "java.net.Socket",
            "WebView"
        )
        for (file in files) {
            val code = file.readText()
            for (token in forbidden) {
                assertFalse("${file.name} references $token", code.contains(token))
            }
        }
    }

    @Test
    fun `raw colors are defined only in Palette kt`() {
        val files = sourceFiles(File("src/main/kotlin"))
        val offenders = files
            .filter { it.name != "Palette.kt" }
            .filter { it.readText().contains("Color(0x") }
            .map { it.name }
        assertTrue("Raw colors outside Palette.kt: $offenders", offenders.isEmpty())
    }

    @Test
    fun `manifest turns off Android backup`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
    }

    @Test
    fun `release build enables R8 and requires external signing secrets`() {
        val script = File("build.gradle.kts").readText()
        assertTrue("release build must enable R8 minification", script.contains("isMinifyEnabled = true"))
        assertTrue("release build must shrink resources", script.contains("isShrinkResources = true"))
        assertTrue("release build must use proguard-rules.pro", script.contains("\"proguard-rules.pro\""))
        assertTrue("proguard-rules.pro is missing", File("proguard-rules.pro").isFile)
        for (key in listOf(
            "INKMASTER_RELEASE_STORE_FILE",
            "INKMASTER_RELEASE_STORE_PASSWORD",
            "INKMASTER_RELEASE_KEY_ALIAS",
            "INKMASTER_RELEASE_KEY_PASSWORD"
        )) {
            assertTrue("build script must read $key from Gradle properties or environment", script.contains(key))
        }
        assertFalse(
            "hardcoded store password found",
            Regex("storePassword\\s*=\\s*\"").containsMatchIn(script)
        )
        assertFalse(
            "hardcoded key password found",
            Regex("keyPassword\\s*=\\s*\"").containsMatchIn(script)
        )
        val ignore = File("../.gitignore").readText().lines().map { it.trim() }
        assertTrue("keystores must be ignored", ignore.contains("*.keystore") || ignore.contains("*.jks"))
        assertTrue("keystore.properties must be ignored", ignore.contains("keystore.properties"))
    }

    @Test
    fun `settings warns that reinstalling erases progress`() {
        val settings = File("src/main/kotlin/app/inkmaster/ui/screens/SettingsScreen.kt").readText()
        assertTrue(settings.contains("Reinstalling", ignoreCase = true))
        assertTrue(settings.contains("erases", ignoreCase = true))
        assertTrue(settings.contains("backup", ignoreCase = true))
    }

    @Test
    fun `version is 0_3_0 and settings shows reminders, read-aloud note, and developer credit`() {
        val script = File("build.gradle.kts").readText()
        assertTrue(script.contains("versionCode = 3"))
        assertTrue(script.contains("versionName = \"0.3.0\""))
        val app = File("src/main/kotlin/app/inkmaster/InkApp.kt").readText()
        assertTrue(app.contains("appVersion = \"0.3.0\""))
        val settings = File("src/main/kotlin/app/inkmaster/ui/screens/SettingsScreen.kt").readText()
        assertTrue(settings.contains("Version 0.3.0"))
        assertTrue(settings.contains("Developed by Mohamed yahia"))
        assertTrue(settings.contains("Daily practice reminder"))
        assertTrue(settings.contains("text-to-speech", ignoreCase = true))
        assertTrue(settings.contains("POST_NOTIFICATIONS"))
        assertFalse(settings.contains("Version 0.2.0"))
    }

    @Test
    fun `practice and stats stay free of Android imports`() {
        val pureFiles = listOf(
            File("src/main/kotlin/app/inkmaster/practice/PracticeEngine.kt"),
            File("src/main/kotlin/app/inkmaster/practice/CanvasTransform.kt"),
            File("src/main/kotlin/app/inkmaster/progress/Stats.kt"),
            File("src/main/kotlin/app/inkmaster/data/AttemptRecord.kt"),
            File("src/main/kotlin/app/inkmaster/speech/SpeechContent.kt"),
            File("src/main/kotlin/app/inkmaster/reminders/ReminderTime.kt")
        )
        for (file in pureFiles) {
            assertTrue("${file.name} missing", file.isFile)
            val code = file.readText()
            assertFalse("${file.name} imports android", Regex("""^import android\.""", RegexOption.MULTILINE).containsMatchIn(code))
            assertFalse("${file.name} imports androidx", code.contains("import androidx."))
        }
    }
}
