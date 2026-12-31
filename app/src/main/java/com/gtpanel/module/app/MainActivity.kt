package com.gtpanel.module.app

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.View
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import com.gtpanel.module.R
import com.gtpanel.module.config.DashboardPosition
import com.gtpanel.module.config.MediaType
import com.gtpanel.module.config.PanelConfig
import com.gtpanel.module.config.PanelStore
import com.gtpanel.module.config.ThirdMetric
import com.gtpanel.module.databinding.ActivityMainBinding
import com.gtpanel.module.databinding.ItemWallpaperBinding
import com.gtpanel.module.hook.BitmapLoader
import com.gtpanel.module.ui.Wallpaper
import java.util.concurrent.Executors

/** Every control saves immediately; the hook picks the change up the next time Game Turbo opens. */
class MainActivity : ComponentActivity() {

    private lateinit var ui: ActivityMainBinding
    private lateinit var store: PanelStore
    private val io = Executors.newSingleThreadExecutor()
    private var wallpaper: Wallpaper? = null

    /** Id of [wallpaper]. The files never change, so the same id does not have to be loaded again. */
    private var loadedId: String? = null

    private val picker = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) startActivity(CropActivity.intent(this, uri))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityMainBinding.inflate(layoutInflater)
        setInsetContentView(ui.root)
        store = PanelStore(this)

        // Shown before the listeners exist, so filling in the saved values does not count as an edit.
        showConfig()
        ui.enabled.setOnCheckedChangeListener { _, checked -> edit { it.copy(enabled = checked) } }
        ui.usageRow.setOnCheckedChangeListener { _, checked -> edit { it.copy(showUsageRow = checked) } }
        ui.blur.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) edit { it.copy(blurLevel = progress) }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        presets().forEach { (view, position) -> view.setOnClickListener { edit { it.copy(position = position) } } }
        metrics().forEach { (view, metric) -> view.setOnClickListener { edit { it.copy(thirdMetric = metric) } } }

        ui.version.text = getString(R.string.version, packageManager.getPackageInfo(packageName, 0).versionName)
        ui.github.setOnClickListener { openGitHub() }
    }

    override fun onStart() {
        super.onStart()
        showWallpapers() // The crop screen may have added one.
    }

    override fun onResume() {
        super.onResume()
        ui.preview.paused = false
    }

    override fun onPause() {
        ui.preview.paused = true
        super.onPause()
    }

    override fun onDestroy() {
        io.shutdown()
        super.onDestroy()
    }

    private fun presets() = listOf(
        ui.presetBottom to DashboardPosition.BOTTOM,
        ui.presetCenter to DashboardPosition.CENTER,
        ui.presetTop to DashboardPosition.TOP,
    )

    private fun metrics() = listOf(ui.metricCpu to ThirdMetric.CPU, ui.metricMemory to ThirdMetric.MEMORY)

    private fun edit(transform: (PanelConfig) -> PanelConfig) {
        store.update(transform)
        showConfig()
    }

    private fun showConfig() {
        val config = store.config
        ui.presetBottomImage.position = DashboardPosition.BOTTOM
        ui.presetCenterImage.position = DashboardPosition.CENTER
        ui.presetTopImage.position = DashboardPosition.TOP

        ui.enabled.isChecked = config.enabled
        ui.usageRow.isChecked = config.showUsageRow
        ui.blur.max = PanelConfig.MAX_BLUR_LEVEL
        ui.blur.progress = config.blurLevel
        ui.blurValue.text = if (config.blurLevel == 0) getString(R.string.blur_default) else config.blurLevel.toString()
        presets().forEach { (view, position) -> view.isSelected = position == config.position }
        metrics().forEach { (view, metric) -> view.isSelected = metric == config.thirdMetric }

        ui.preview.show(config, wallpaper)
        ui.preview.alpha = if (config.enabled) 1f else 0.35f
        ui.status.setText(if (config.enabled) R.string.status_on else R.string.status_off)
    }

    private fun showWallpapers() {
        val pictures = store.wallpapers
        val active = store.activeWallpaper
        ui.wallpapers.removeAllViews()

        val full = pictures.size >= PanelStore.MAX_WALLPAPERS
        ui.wallpapers.addView(layoutInflater.inflate(R.layout.item_add, ui.wallpapers, false).apply {
            alpha = if (full) 0.4f else 1f
            setOnClickListener {
                if (full) {
                    val message = getString(R.string.wallpapers_full, PanelStore.MAX_WALLPAPERS)
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                } else {
                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo))
                }
            }
        })
        pictures.forEachIndexed { i, id ->
            val tile = addTile(id, id == active, getString(description(store.mediaType(id)), i + 1))
            tile.setOnLongClickListener {
                confirmRemoval(id)
                true
            }
        }
        addTile(null, active == null, getString(R.string.picture_sample))

        if (wallpaper == null || loadedId != active) loadPreview(active)
    }

    private fun description(type: MediaType): Int = when (type) {
        MediaType.IMAGE -> R.string.picture_number
        MediaType.GIF -> R.string.animation_number
        MediaType.VIDEO -> R.string.video_number
    }

    private fun loadPreview(id: String?) {
        val load = {
            Wallpaper.load(store.mediaType(id), store.crop(id), ::logError) {
                ParcelFileDescriptor.open(store.file(id), ParcelFileDescriptor.MODE_READ_ONLY)
            }
        }
        inBackground("load wallpaper ${id ?: "sample"}", load) {
            if (id != store.activeWallpaper) return@inBackground // Another one was picked meanwhile.
            wallpaper = it
            loadedId = id
            ui.preview.show(store.config, it)
        }
    }

    private fun addTile(id: String?, selected: Boolean, description: String): View {
        val tile = ItemWallpaperBinding.inflate(layoutInflater, ui.wallpapers, true)
        tile.root.isSelected = selected
        tile.root.contentDescription = description
        tile.root.setOnClickListener {
            store.select(id)
            showWallpapers()
        }
        tile.image.clipToOutline = true
        val load = { BitmapLoader.decode(store.thumbnail(id).readBytes(), THUMBNAIL_SIDE_PX) }
        inBackground("load thumbnail ${id ?: "sample"}", load, tile.image::setImageBitmap)
        return tile.root
    }

    private fun confirmRemoval(id: String) {
        AlertDialog.Builder(this)
            .setMessage(R.string.remove_question)
            .setPositiveButton(R.string.remove) { _, _ ->
                store.delete(id)
                showWallpapers()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun openGitHub() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.github_url))))
        } catch (e: ActivityNotFoundException) {
            logError("Cannot open the GitHub page", e)
            Toast.makeText(this, R.string.error_no_browser, Toast.LENGTH_LONG).show()
        }
    }

    private fun <T> inBackground(name: String, work: () -> T, onDone: (T) -> Unit) = io.execute {
        val result = try {
            work()
        } catch (e: Exception) {
            logError("Cannot $name", e)
            return@execute
        }
        runOnUiThread { if (!isDestroyed) onDone(result) }
    }

    private companion object {
        const val THUMBNAIL_SIDE_PX = 600
    }
}
