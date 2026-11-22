package app.recit.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Couvertures stockées dans le stockage privé de l'application, réduites à 1024 px.
 * Pendant un import elles sont d'abord écrites dans le cache, puis déplacées par [commit].
 */
@Singleton
class CoverStore @Inject constructor(@ApplicationContext private val context: Context) {

    private val coversDir get() = File(context.filesDir, "covers").apply { mkdirs() }
    private val pendingDir get() = File(context.cacheDir, "pending-covers").apply { mkdirs() }

    fun fromUri(uri: Uri): String? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        fromBytes(bytes)
    }.getOrNull()

    fun fromBytes(bytes: ByteArray): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIZE) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        return writePending(bitmap)
    }

    /** Couverture générée : titre sur fond de couleur. */
    fun generate(title: String, author: String): String {
        val size = MAX_SIZE
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val color = PALETTE[abs(title.hashCode()) % PALETTE.size]
        canvas.drawColor(color)

        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.argb(60, 255, 255, 255) }
        canvas.drawRect(0f, size * 0.86f, size.toFloat(), size * 0.88f, accent)

        val margin = (size * 0.1f).toInt()
        val width = size - 2 * margin
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = size * 0.095f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(6)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(margin.toFloat(), size * 0.14f)
        titleLayout.draw(canvas)
        canvas.restore()

        if (author.isNotBlank()) {
            val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(220, 255, 255, 255)
                textSize = size * 0.055f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val authorLayout = StaticLayout.Builder.obtain(author, 0, author.length, authorPaint, width)
                .setMaxLines(2)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
            canvas.save()
            canvas.translate(margin.toFloat(), size * 0.92f - authorLayout.height - size * 0.08f)
            authorLayout.draw(canvas)
            canvas.restore()
        }
        return writePending(bitmap)
    }

    /** Déplace une couverture provisoire dans le stockage définitif. */
    fun commit(path: String): String {
        val file = File(path)
        if (file.parentFile == coversDir) return path
        val dest = File(coversDir, file.name)
        if (!file.renameTo(dest)) {
            file.copyTo(dest, overwrite = true)
            file.delete()
        }
        return dest.absolutePath
    }

    fun delete(path: String) {
        File(path).delete()
    }

    private fun writePending(bitmap: Bitmap): String {
        val file = File(pendingDir, "cover_${UUID.randomUUID()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        return file.absolutePath
    }

    private companion object {
        const val MAX_SIZE = 1024
        val PALETTE = intArrayOf(
            0xFF5B3A29.toInt(), 0xFF2E4A62.toInt(), 0xFF3D5A40.toInt(), 0xFF6B2E3E.toInt(),
            0xFF4A3B6B.toInt(), 0xFF7A4B1E.toInt(), 0xFF24515A.toInt(), 0xFF5A2A52.toInt(),
        )
    }
}
