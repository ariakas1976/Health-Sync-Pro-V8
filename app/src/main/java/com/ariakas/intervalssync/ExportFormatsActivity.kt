package com.ariakas.intervalssync

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import com.ariakas.intervalssync.databinding.ActivityExportFormatsBinding
import com.ariakas.intervalssync.model.ExportFormat
import com.ariakas.intervalssync.storage.Prefs

class ExportFormatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExportFormatsBinding
    private lateinit var prefs: Prefs
    private val formats = ExportFormat.entries

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportFormatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)
        val current = prefs.loadOptions()

        setupSpinner(binding.spinnerRunalyzeFormat, current.runalyzeFormat)
        setupSpinner(binding.spinnerStravaFormat, current.stravaFormat)
        setupSpinner(binding.spinnerDriveFormat, current.driveFormat)

        binding.saveFormats.setOnClickListener {
            val latest = prefs.loadOptions()
            val updated = latest.copy(
                runalyzeFormat = selectedFormat(binding.spinnerRunalyzeFormat),
                stravaFormat = selectedFormat(binding.spinnerStravaFormat),
                driveFormat = selectedFormat(binding.spinnerDriveFormat)
            )
            prefs.saveOptions(updated)
            binding.formatsStatus.text =
                "✅ Formatos guardados:\n" +
                "• Runalyze: ${updated.runalyzeFormat.label}\n" +
                "• Strava: ${updated.stravaFormat.label}\n" +
                "• Carpeta/Drive: ${updated.driveFormat.label}"
        }

        binding.backFromFormats.setOnClickListener {
            finish()
        }
    }

    private fun setupSpinner(spinner: Spinner, initial: ExportFormat) {
        val labels = formats.map { it.label }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinner.adapter = adapter
        val index = formats.indexOf(initial).coerceAtLeast(0)
        spinner.setSelection(index)
    }

    private fun selectedFormat(spinner: Spinner): ExportFormat {
        val idx = spinner.selectedItemPosition.coerceIn(0, formats.lastIndex)
        return formats[idx]
    }
}