package com.ariakas.intervalssync

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import com.ariakas.intervalssync.databinding.ActivityExportFormatsBinding
import com.ariakas.intervalssync.model.ExportFormat
import com.ariakas.intervalssync.model.SyncOptions
import com.ariakas.intervalssync.storage.Prefs

class ExportFormatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExportFormatsBinding
    private lateinit var prefs: Prefs
    private var initializing = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportFormatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)
        val current = prefs.loadOptions()

        val labels = ExportFormat.entries.map { it.label }
        setupSpinner(binding.spinnerStravaFormat, labels, current.stravaFormat) { selected ->
            updateOptions { it.copy(stravaFormat = selected) }
        }
        setupSpinner(binding.spinnerRunalyzeFormat, labels, current.runalyzeFormat) { selected ->
            updateOptions { it.copy(runalyzeFormat = selected) }
        }
        setupSpinner(binding.spinnerGarminFormat, labels, current.garminFormat) { selected ->
            updateOptions { it.copy(garminFormat = selected) }
        }
        setupSpinner(binding.spinnerDriveFormat, labels, current.driveFormat) { selected ->
            updateOptions { it.copy(driveFormat = selected) }
        }

        initializing = false

        binding.backFromFormats.setOnClickListener {
            finish()
        }
    }

    private fun setupSpinner(
        spinner: Spinner,
        labels: List<String>,
        currentFormat: ExportFormat,
        onSelect: (ExportFormat) -> Unit
    ) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.setSelection(ExportFormat.entries.indexOf(currentFormat).coerceAtLeast(0), false)

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                if (initializing) return
                val selected = ExportFormat.entries.getOrElse(position) { ExportFormat.ORIGINAL_FIT }
                onSelect(selected)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun updateOptions(transform: (SyncOptions) -> SyncOptions) {
        val updated = transform(prefs.loadOptions())
        prefs.saveOptions(updated)
    }
}
