package com.lagradost.desktop.platform

import java.awt.RenderingHints
import java.awt.Window
import java.awt.image.BufferedImage
import java.awt.Color
import java.awt.geom.Path2D
import javax.imageio.ImageIO

/** The Mstream Gold logo for the taskbar, Alt+Tab and the window; the exe itself gets icon.ico from the packaging */
object AppIcon {
    private val SIZES = intArrayOf(16, 20, 24, 32, 40, 48, 64, 128, 256)

    @Volatile
    private var prepared: List<BufferedImage>? = null

    /** Own identity for the taskbar (not "java"), so the window shows its own icon and groups under it */
    fun setAppId() {
        runCatching { com.sun.jna.platform.win32.Shell32.INSTANCE.SetCurrentProcessExplicitAppUserModelID(com.sun.jna.WString("Mstream.Desktop")) }
    }

    /** Scales the icon in the background at start; getScaledInstance on the UI thread took 1.7 s while the window opened */
    fun prepareAsync() {
        Thread({ prepared = runCatching { build() }.getOrNull() }, "app-icon").apply { isDaemon = true }.start()
    }

    private fun build(): List<BufferedImage>? {
        val branded = runCatching { AppIcon::class.java.classLoader.getResourceAsStream("app-icon.png")?.use { ImageIO.read(it) } }.getOrNull()
        if (branded != null) return SIZES.map { scale(branded, it) }
        val source = BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB)
        val g = source.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.color = Color(0x0D0D0D)
            g.fillRoundRect(4, 4, 248, 248, 62, 62)
            g.color = Color(0xD4AF37)
            g.stroke = java.awt.BasicStroke(5f)
            g.drawRoundRect(7, 7, 242, 242, 58, 58)
            val play = Path2D.Float().apply {
                moveTo(94.0, 65.0)
                lineTo(184.0, 128.0)
                lineTo(94.0, 191.0)
                closePath()
            }
            g.fill(play)
        } finally {
            g.dispose()
        }
        return SIZES.map { scale(source, it) }
    }

    /** Halving steps and a final bicubic one: no jagged edges at 16 px, and fast */
    private fun scale(source: BufferedImage, size: Int): BufferedImage {
        var current = source
        while (current.width / 2 >= size) current = draw(current, current.width / 2)
        return draw(current, size)
    }

    private fun draw(source: BufferedImage, size: Int): BufferedImage = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB).also { out ->
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.drawImage(source, 0, 0, size, size, null)
        g.dispose()
    }

    fun install(window: Window) {
        runCatching {
            val images = prepared ?: build() ?: return
            window.iconImages = images
        }
    }
}
