import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

plugins { id("com.android.asset-pack") }

assetPack {
    packName.set("edition_2028")
    dynamicDelivery { deliveryType.set("install-time") }
}

val encryptArt = providers.gradleProperty("orihon.encryptArt").map { it.toBooleanStrict() }.orElse(false)
val artKey = if (encryptArt.get()) providers.environmentVariable("ORIHON_DARK_ART_KEY").orNull else null
require(!encryptArt.get() || (artKey != null && artKey.matches(Regex("[0-9a-fA-F]{64}")))) {
    "ORIHON_DARK_ART_KEY must contain exactly 64 hexadecimal characters when art encryption is enabled."
}

// AssetPack 9.4 exposes its conventional src/main/assets directory. Generate it from
// the single approved-content source, rather than maintain a second copy in git.
val stageAssets = tasks.register<Sync>("stageAssets") {
    from(rootProject.file("content/production"))
    from(layout.projectDirectory.file("pack_info.json"))
    into(layout.projectDirectory.dir("src/main/assets"))
    // Recopy plaintext before every run: key changes and random nonces must never reuse staged ciphertext.
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }
    doFirst { delete(layout.projectDirectory.dir("src/main/assets")) }
    doLast {
        if (encryptArt.get()) {
            val key = artKey!!.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            val random = SecureRandom()
            layout.projectDirectory.dir("src/main/assets").asFile.walkTopDown()
                .filter { it.isFile && it.name in setOf("subject_light.webp", "subject_dark.webp") }
                .forEach { file ->
                    val nonce = ByteArray(12).also(random::nextBytes)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
                    val encrypted = cipher.doFinal(file.readBytes())
                    file.writeBytes("ORIHON01".toByteArray(Charsets.US_ASCII) + nonce + encrypted)
                }
        }
    }
}
tasks.named("generateAssetPackManifest").configure { dependsOn(stageAssets) }
configurations.named("packElements").configure {
    outgoing.artifacts.clear()
}
artifacts.add("packElements", layout.projectDirectory.dir("src/main/assets")) { builtBy(stageAssets) }
