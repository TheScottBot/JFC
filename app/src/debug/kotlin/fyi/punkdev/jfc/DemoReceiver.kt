package fyi.punkdev.jfc

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import java.io.File
import java.util.Locale
import kotlin.concurrent.thread

/**
 * Draws the README's demonstration, for scripts/record-demo.sh. In the debug app only, and only adb may ask for it.
 * Nothing is shown on the phone or read from it.
 */
class DemoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val panel = DemoPanel(
            context,
            width = (DemoScene.SCREEN_WIDTH * DemoScene.SCALE).toInt(),
            height = (DemoScene.SCREEN_HEIGHT * DemoScene.SCALE).toInt(),
            density = (DemoScene.SCALE * 160).toInt(),
        )
        val scene = DemoScene(panel)
        val pictures = mutableListOf<Pair<Bitmap, Int>>()
        play(panel) { shot -> pictures += scene.draw(shot) to shot.milliseconds }
        // Views are drawn on the main thread, and files are written away from it.
        val answer = goAsync()
        val folder = File(context.filesDir, "demo")
        thread {
            save(pictures, folder)
            answer.resultData = "drew ${pictures.size} pictures"
            answer.finish()
        }
    }

    private fun save(pictures: List<Pair<Bitmap, Int>>, folder: File) {
        folder.deleteRecursively()
        folder.mkdirs()
        for ((index, picture) in pictures.withIndex()) {
            File(folder, "%03d.png".format(Locale.ROOT, index)).outputStream().use { file ->
                picture.first.compress(Bitmap.CompressFormat.PNG, 100, file)
            }
        }
        File(folder, "times").writeText(pictures.joinToString("\n") { (_, milliseconds) -> milliseconds.toString() })
    }

    private fun play(panel: DemoPanel, show: (DemoShot) -> Unit) {
        show(DemoShot("Some forms refuse the +44 and spaces", 2_000))

        val swipe = "Swipe in from a bottom corner"
        val places = List(8) { step -> DemoScene.SCREEN_WIDTH - 8 - step * 17f to DemoScene.SCREEN_HEIGHT - 8 - step * 19f }
        for (end in 1..places.size) show(DemoShot(swipe, if (end == 1) 500 else 60, finger = places.take(end)))
        show(DemoShot(swipe, 250, finger = places))
        show(DemoShot(swipe, 150, panelOpacity = 1f))

        panel.decide()
        val cleaned = "JFC copies it clean"
        show(DemoShot(cleaned, 2_900, panelOpacity = 1f, showsCopy = true))
        for (step in 4 downTo 1) show(DemoShot(cleaned, 100, panelOpacity = step / 5f, showsCopy = true))

        val paste = "Then paste"
        show(DemoShot(paste, 900, showsForm = true))
        val field = listOf(308f to DemoScene.FIELD_MIDDLE)
        show(DemoShot(paste, 350, showsForm = true, isPhoneFieldChosen = true, finger = field))
        show(DemoShot(paste, 700, showsForm = true, isPhoneFieldChosen = true, offersPaste = true))
        show(DemoShot(paste, 350, showsForm = true, isPhoneFieldChosen = true, offersPaste = true, finger = listOf(330f to 284f)))
        show(DemoShot("No +44, no spaces, no retyping", 3_000, showsForm = true, isPhoneFieldChosen = true, pasted = panel.copied))
    }
}
