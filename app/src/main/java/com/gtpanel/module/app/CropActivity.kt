package com.gtpanel.module.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.gtpanel.module.R
import com.gtpanel.module.config.MediaCrop
import com.gtpanel.module.config.MediaType
import com.gtpanel.module.config.PanelStore
import com.gtpanel.module.databinding.ActivityCropBinding
import com.gtpanel.module.ui.Wallpaper
import java.io.File
import java.util.concurrent.Executors

/** "Adjust the image": picks the 2:1 part of a picture, animation or video that ends up behind the panel. */
class CropActivity : ComponentActivity() {

    private lateinit var ui: ActivityCropBinding
    private lateinit var store: PanelStore
    private lateinit var draftFile: File
    private val io = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityCropBinding.inflate(layoutInflater)
        setInsetContentView(ui.root)
        store = PanelStore(this)

        ui.overlay.show(store.config, wallpaper = null)
        ui.overlay.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            ui.crop.setFrame(left, top, right, bottom, ui.overlay.cornerRadius)
        }
        ui.cancel.setOnClickListener { finish() }
        ui.add.isEnabled = false

        store.clearDrafts()
        draftFile = store.newDraft()
        val uri = intent.data ?: return finish()
        inBackground(R.string.error_open_picture, { Draft.create(this, uri, draftFile) }, ::adjust)
    }

    private fun adjust(draft: Draft) {
        ui.crop.setWallpaper(Wallpaper(draft.type, draft.still, MediaCrop(), draft::open, ::onPlaybackError))
        ui.hint.setText(R.string.crop_hint)
        ui.add.isEnabled = true
        ui.add.setOnClickListener {
            val save = saving(draft) ?: return@setOnClickListener
            ui.add.isEnabled = false
            inBackground(R.string.error_save_picture, save) { finish() }
        }
    }

    /** Reads the crop now; the returned work runs in the background. Null before the first layout. */
    private fun saving(draft: Draft): (() -> Unit)? {
        if (draft.type == MediaType.IMAGE) {
            val crop = ui.crop.crop() ?: return null
            return {
                val image = CropImage.render(draft.still, crop)
                store.addImage(image, CropImage.thumbnail(image, MediaCrop()))
            }
        }
        val crop = ui.crop.mediaCrop() ?: return null
        return { store.addMoving(draft.type, draftFile, crop, CropImage.thumbnail(draft.still, crop)) }
    }

    override fun onResume() {
        super.onResume()
        ui.crop.paused = false
    }

    override fun onPause() {
        ui.crop.paused = true
        super.onPause()
    }

    override fun onDestroy() {
        // Queued behind a running import, so nothing is left once that is over.
        io.execute { draftFile.delete() }
        io.shutdown()
        super.onDestroy()
    }

    /** What does not play here would not play in Game Turbo either. */
    private fun onPlaybackError(message: String, error: Throwable?) {
        logError(message, error)
        closeWith(R.string.error_playback)
    }

    private fun closeWith(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }

    /** A failure is reported to the user and closes the screen. */
    private fun <T> inBackground(errorMessage: Int, work: () -> T, onDone: (T) -> Unit) = io.execute {
        val result = runCatching(work)
        runOnUiThread {
            if (isDestroyed) return@runOnUiThread
            result.onSuccess(onDone).onFailure {
                logError("Crop screen failed", it)
                closeWith((it as? ImportException)?.userMessage ?: errorMessage)
            }
        }
    }

    companion object {
        fun intent(context: Context, picture: Uri): Intent = Intent(context, CropActivity::class.java).setData(picture)
    }
}
