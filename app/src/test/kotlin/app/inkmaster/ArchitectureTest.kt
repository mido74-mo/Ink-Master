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
    fun `manifest requests no network or tracking permissions`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
        assertFalse(manifest.contains("android.permission.INTERNET"))
        assertFalse(manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertFalse(manifest.contains("uses-permission"))
        assertFalse(manifest.contains("com.google.android.gms"))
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
    fun `practice and stats stay free of Android imports`() {
        val pureFiles = listOf(
            File("src/main/kotlin/app/inkmaster/practice/PracticeEngine.kt"),
            File("src/main/kotlin/app/inkmaster/practice/CanvasTransform.kt"),
            File("src/main/kotlin/app/inkmaster/progress/Stats.kt"),
            File("src/main/kotlin/app/inkmaster/data/AttemptRecord.kt")
        )
        for (file in pureFiles) {
            assertTrue("${file.name} missing", file.isFile)
            val code = file.readText()
            assertFalse("${file.name} imports android", Regex("""^import android\.""", RegexOption.MULTILINE).containsMatchIn(code))
            assertFalse("${file.name} imports androidx", code.contains("import androidx."))
        }
    }
}
