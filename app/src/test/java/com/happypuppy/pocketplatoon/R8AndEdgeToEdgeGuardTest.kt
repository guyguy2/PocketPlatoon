package com.happypuppy.pocketplatoon

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class R8AndEdgeToEdgeGuardTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    private fun resolveRepoDir(): File = requireNotNull(resolveAppDir().canonicalFile.parentFile)

    @Test
    fun proguardRulesAvoidBlanketLibgdxKeepWildcards() {
        val proguardRules = File(resolveAppDir(), "proguard-rules.pro").readText()
        val activeLines = proguardRules.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .joinToString("\n")

        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.backends.android.**",
            !activeLines.contains("com.badlogic.gdx.backends.android.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.graphics.**",
            !activeLines.contains("com.badlogic.gdx.graphics.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.utils.**",
            !activeLines.contains("com.badlogic.gdx.utils.**"),
        )
        assertTrue(
            "proguard-rules.pro must not suppress all libGDX warnings with -dontwarn com.badlogic.gdx.**",
            !activeLines.contains("-dontwarn com.badlogic.gdx.**"),
        )
        assertTrue(
            "proguard-rules.pro must preserve JNI native methods and descriptors",
            activeLines.contains("-keepclasseswithmembernames,includedescriptorclasses") &&
                activeLines.contains("native <methods>;"),
        )
    }

    @Test
    fun api35StylesOmitDeprecatedBarColorsAndUseAlwaysCutout() {
        val stylesV35File = File(resolveAppDir(), "src/main/res/values-v35/styles.xml")
        assertTrue("values-v35/styles.xml must exist", stylesV35File.exists())
        val stylesV35Xml = stylesV35File.readText()

        assertTrue(
            "values-v35/styles.xml must override PocketPlatoonTheme.Base",
            stylesV35Xml.contains("PocketPlatoonTheme.Base"),
        )
        assertTrue(
            "values-v35/styles.xml must set windowBackground",
            stylesV35Xml.contains("android:windowBackground"),
        )
        assertTrue(
            "values-v35/styles.xml must set always cutout mode",
            stylesV35Xml.contains("always"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated statusBarColor",
            !stylesV35Xml.contains("android:statusBarColor"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated navigationBarColor",
            !stylesV35Xml.contains("android:navigationBarColor"),
        )
    }

    @Test
    fun androidLauncherCachesSystemReducedMotionOffGlThread() {
        val launcherFile = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/pocketplatoon/AndroidLauncher.kt",
        )
        assertTrue("AndroidLauncher.kt must exist", launcherFile.exists())
        val source = launcherFile.readText()

        assertTrue(
            "AndroidLauncher must declare @Volatile cachedSystemReducedMotion",
            Regex("""@Volatile\s+private\s+var\s+cachedSystemReducedMotion\s*:\s*Boolean""").containsMatchIn(source),
        )
        assertTrue(
            "AndroidLauncher must refresh cachedSystemReducedMotion in onResume()",
            Regex("""override\s+fun\s+onResume\s*\(\s*\)\s*\{[^}]*cachedSystemReducedMotion\s*=\s*readSystemReducedMotion\(\)""")
                .containsMatchIn(source),
        )
        assertTrue(
            "AndroidLauncher must pass cachedSystemReducedMotion lambda to systemReducedMotionProvider",
            Regex("""systemReducedMotionProvider\s*=\s*\{\s*cachedSystemReducedMotion\s*\}""").containsMatchIn(source),
        )
        assertFalse(
            "AndroidLauncher must not pass ::readSystemReducedMotion directly to systemReducedMotionProvider",
            source.contains("::readSystemReducedMotion"),
        )
    }

    @Test
    fun backupAndDataExtractionRulesTargetPocketPlatoonSaveAndExcludeCloudBackup() {
        val backupRulesFile = File(resolveAppDir(), "src/main/res/xml/backup_rules.xml")
        val dataExtractionFile = File(resolveAppDir(), "src/main/res/xml/data_extraction_rules.xml")
        assertTrue("backup_rules.xml must exist", backupRulesFile.exists())
        assertTrue("data_extraction_rules.xml must exist", dataExtractionFile.exists())

        val backupRulesXml = backupRulesFile.readText()
        val dataExtractionXml = dataExtractionFile.readText()

        assertTrue(
            "backup_rules.xml must reference pocket_platoon_save_v1.xml",
            backupRulesXml.contains("pocket_platoon_save_v1.xml"),
        )
        assertTrue(
            "data_extraction_rules.xml must reference pocket_platoon_save_v1.xml",
            dataExtractionXml.contains("pocket_platoon_save_v1.xml"),
        )
        assertFalse(
            "backup_rules.xml must never reference chopper_and_buggy",
            backupRulesXml.contains("chopper_and_buggy"),
        )
        assertFalse(
            "data_extraction_rules.xml must never reference chopper_and_buggy",
            dataExtractionXml.contains("chopper_and_buggy"),
        )

        val cloudBackupBlock = Regex("""<cloud-backup>[\s\S]*?</cloud-backup>""")
            .find(dataExtractionXml)?.value
        assertNotNull("data_extraction_rules.xml must declare <cloud-backup>", cloudBackupBlock)
        assertTrue(
            "<cloud-backup> must exclude sharedpref",
            Regex("""<exclude\s+domain="sharedpref"\s+path="\."\s*/>""").containsMatchIn(cloudBackupBlock!!),
        )
        assertFalse(
            "<cloud-backup> must not include sharedpref",
            cloudBackupBlock.contains("<include"),
        )

        val deviceTransferBlock = Regex("""<device-transfer>[\s\S]*?</device-transfer>""")
            .find(dataExtractionXml)?.value
        assertNotNull("data_extraction_rules.xml must declare <device-transfer>", deviceTransferBlock)
        assertTrue(
            "<device-transfer> must include pocket_platoon_save_v1.xml",
            Regex("""<include\s+domain="sharedpref"\s+path="pocket_platoon_save_v1\.xml"\s*/>""")
                .containsMatchIn(deviceTransferBlock!!),
        )
    }

    @Test
    fun manifestDeclaresGameCategoryAndSmallestScreenSizeConfigChange() {
        val manifestFile = File(resolveAppDir(), "src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml must exist", manifestFile.exists())
        val manifestXml = manifestFile.readText()

        assertTrue(
            "AndroidManifest.xml must declare android:appCategory=\"game\"",
            manifestXml.contains("android:appCategory=\"game\""),
        )
        val configChangesMatch = Regex("android:configChanges=\"([^\"]+)\"").find(manifestXml)
        assertNotNull("AndroidManifest.xml must declare android:configChanges", configChangesMatch)
        val configFlags = configChangesMatch!!.groupValues[1].split("|").map { it.trim() }
        assertTrue(
            "android:configChanges must include smallestScreenSize",
            configFlags.contains("smallestScreenSize"),
        )
    }

    @Test
    fun privacyPolicyUrlMatchesStoreListingAndAvoidsBrokenLowercasePath() {
        val expectedUrl = "https://guyguy2.github.io/PocketPlatoon/privacy.html"
        val launcherFile = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/pocketplatoon/AndroidLauncher.kt",
        )
        val storeListingFile = File(resolveRepoDir(), "docs/store-assets/store_listing.md")
        assertTrue("AndroidLauncher.kt must exist", launcherFile.exists())
        assertTrue("docs/store-assets/store_listing.md must exist", storeListingFile.exists())

        val launcherSource = launcherFile.readText()
        val storeListing = storeListingFile.readText()

        assertTrue(
            "AndroidLauncher.kt must open the canonical Privacy Policy URL",
            launcherSource.contains(expectedUrl),
        )
        assertFalse(
            "AndroidLauncher.kt must not contain broken lowercase pocket-platoon/privacy.html",
            launcherSource.contains("pocket-platoon/privacy.html"),
        )

        val listingUrlMatch = Regex("""\*\*Privacy Policy URL:\*\*\s*`([^`]+)`""").find(storeListing)
        assertNotNull("store_listing.md must list Privacy Policy URL", listingUrlMatch)
        assertEquals(
            "AndroidLauncher.kt Privacy Policy URL must match docs/store-assets/store_listing.md",
            listingUrlMatch!!.groupValues[1],
            expectedUrl,
        )
    }
}
