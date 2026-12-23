package com.krishinest_ai.ui.nursery.tools

import android.content.Context
import android.content.Intent
import com.krishinest_ai.R

/**
 * WhatsApp-first one-tap sharing helper for Indian nurseries & farmers (Section 5.3).
 * Targets WhatsApp (`com.whatsapp`) or WhatsApp Business (`com.whatsapp.w4b`), falling back
 * cleanly to the Android system share chooser when WhatsApp is not installed.
 */
object WhatsAppShareHelper {

    fun shareText(context: Context, message: String, chooserTitle: String = "Share via WhatsApp") {
        val pm = context.packageManager
        val targetPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (targetPkg != null) {
                setPackage(targetPkg)
            }
        }

        val launchedDirect = if (targetPkg != null) {
            runCatching { context.startActivity(sendIntent) }.isSuccess
        } else {
            false
        }
        if (!launchedDirect) {
            val fallback = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                },
                chooserTitle,
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun buildNurseryShareMessage(nurseryName: String, publicId: String, verified: Boolean): String {
        val badge = if (verified) " (Verified Nursery)" else ""
        val url = if (publicId.isNotBlank()) "https://krishinest.ai/nurseries/$publicId" else "https://krishinest.ai"
        return "🌿 *$nurseryName*$badge on KrishiNest AI\nOrder healthy, traceable seedlings online:\n$url"
    }

    fun buildListingShareMessage(
        crop: String,
        variety: String,
        pricePerPlant: Double,
        minPlants: Int,
        nurseryName: String,
        publicId: String,
    ): String {
        val title = if (variety.isNotBlank()) "$crop ($variety)" else crop
        val url = if (publicId.isNotBlank()) "https://krishinest.ai/nurseries/$publicId" else "https://krishinest.ai"
        return "🌱 *$title* available at *${nurseryName.ifBlank { "KrishiNest Nursery" }}*\n" +
            "• Price: ₹${"%.2f".format(pricePerPlant)} / plant (Min $minPlants plants)\n" +
            "• Verified quality & traceable batch\nOrder here: $url"
    }

    fun buildPassportShareMessage(crop: String, variety: String, token: String): String {
        val title = if (variety.isNotBlank()) "$crop ($variety)" else crop
        return "✅ *Verified KrishiNest Plant Passport* — $title\nVerify SHA-256 provenance chain:\nhttps://krishinest.ai/passport/$token"
    }
}
