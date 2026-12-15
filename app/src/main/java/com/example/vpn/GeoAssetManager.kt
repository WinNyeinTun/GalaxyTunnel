package com.example.vpn

import android.content.Context
import libv2ray.Libv2ray
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

object GeoAssetManager {

    private val coreInitialized = AtomicBoolean(false)
    private val geoFiles = listOf("geoip.dat", "geosite.dat")

    fun assetDir(context: Context): File = context.filesDir

    /**
     * Copies bundled geoip.dat and geosite.dat from APK assets into filesDir if missing,
     * then initializes Xray's asset environment once via Libv2ray.initCoreEnv.
     */
    fun ensureAssetsAndInitCore(context: Context): GeoInitResult {
        val dir = assetDir(context)
        if (!dir.exists()) dir.mkdirs()

        var copiedCount = 0
        var geoReady = true

        for (fileName in geoFiles) {
            val outFile = File(dir, fileName)
            if (!outFile.exists() || outFile.length() < 64_000L) {
                val ok = copyAssetFile(context, fileName, outFile)
                if (ok) {
                    copiedCount++
                } else {
                    geoReady = false
                }
            }
        }

        if (coreInitialized.compareAndSet(false, true)) {
            try {
                Libv2ray.initCoreEnv(dir.absolutePath, "")
            } catch (_: Throwable) {
                coreInitialized.set(false)
            }
        }

        return GeoInitResult(
            assetPath = dir.absolutePath,
            geoReady = geoReady && hasGeoAssets(context),
            copiedFiles = copiedCount,
            coreVersion = getCoreVersion(),
        )
    }

    fun hasGeoAssets(context: Context): Boolean {
        val dir = assetDir(context)
        return geoFiles.all { name ->
            val f = File(dir, name)
            f.exists() && f.length() > 64_000L
        }
    }

    fun getCoreVersion(): String {
        return try {
            Libv2ray.checkVersionX().orEmpty().trim().ifEmpty { "Xray Core" }
        } catch (_: Throwable) {
            "Xray Core"
        }
    }

    private fun copyAssetFile(context: Context, assetName: String, target: File): Boolean {
        return try {
            val tmp = File(target.parentFile, "$assetName.tmp")
            context.assets.open(assetName).use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 65536)
                }
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            target.exists() && target.length() > 64_000L
        } catch (_: Exception) {
            false
        }
    }
}

data class GeoInitResult(
    val assetPath: String,
    val geoReady: Boolean,
    val copiedFiles: Int,
    val coreVersion: String,
)
