package com.ariakas.intervalssync

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ariakas.intervalssync.databinding.ActivityMainBinding
import com.ariakas.intervalssync.model.SyncOptions
import com.ariakas.intervalssync.storage.LogStore
import com.ariakas.intervalssync.storage.Prefs
import com.ariakas.intervalssync.storage.SyncStore
import com.ariakas.intervalssync.sync.SyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: Prefs
    private lateinit var store: SyncStore
    private lateinit var logStore: LogStore
    private var isSyncing = false

    private val pickFolder = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val current = readOptionsFromUi()
            val updated = current.copy(
                drive = true,
                driveUri = uri.toString()
            )
            prefs.saveOptions(updated)
            applyOptionsToUi(updated)
            binding.folderPath.text = uri.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)
        store = SyncStore(this)
        logStore = LogStore(this)

        val keys = prefs.loadKeys()
        val options = prefs.loadOptions()

        binding.days.setText(keys.days.toString())
        setupSelectionListeners()
        applyOptionsToUi(options)
        binding.summaryText.text = prefs.summary()
        setProgress("activities", 0, 100)
        setProgress("health", 0, 100)

        binding.openCredentials.setOnClickListener {
            saveCurrentState()
            startActivity(Intent(this, CredentialsActivity::class.java))
        }

        binding.openFormats.setOnClickListener {
            saveCurrentState()
            startActivity(Intent(this, ExportFormatsActivity::class.java))
        }

        binding.chooseFolder.setOnClickListener {
            pickFolder.launch(null)
        }

        binding.logs.setOnClickListener {
            startActivity(Intent(this, LogsActivity::class.java))
        }

        binding.syncNow.setOnClickListener {
            if (!isSyncing) {
                startSync()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val options = prefs.loadOptions()
        applyOptionsToUi(options)
        binding.summaryText.text = prefs.summary()
    }

    private fun setupSelectionListeners() {
        val pairs = listOf(
            binding.rowStrava to binding.useStrava,
            binding.rowRunalyzeActivities to binding.useRunalyzeActivities,
            binding.rowRunalyzeHealth to binding.useRunalyzeHealth,
            binding.rowGarmin to binding.useGarmin,
            binding.rowDrive to binding.useDrive
        )
        pairs.forEach { (row, checkBox) ->
            row.setOnClickListener {
                checkBox.isChecked = !checkBox.isChecked
            }
            checkBox.setOnCheckedChangeListener { _, isChecked ->
                row.isSelected = isChecked
                row.alpha = if (isChecked) 1.0f else 0.85f
            }
        }
    }

    private fun applyOptionsToUi(options: SyncOptions) {
        binding.useStrava.isChecked = options.strava
        binding.useRunalyzeActivities.isChecked = options.runalyzeActivities
        binding.useRunalyzeHealth.isChecked = options.runalyzeHealth
        binding.useGarmin.isChecked = options.garmin
        binding.useDrive.isChecked = options.drive

        binding.rowStrava.isSelected = options.strava
        binding.rowRunalyzeActivities.isSelected = options.runalyzeActivities
        binding.rowRunalyzeHealth.isSelected = options.runalyzeHealth
        binding.rowGarmin.isSelected = options.garmin
        binding.rowDrive.isSelected = options.drive

        binding.folderPath.text = if (options.driveUri.isBlank()) {
            "Ninguna carpeta seleccionada"
        } else {
            options.driveUri
        }
    }

    private fun readOptionsFromUi(): SyncOptions {
        val current = prefs.loadOptions()
        return current.copy(
            strava = binding.useStrava.isChecked,
            runalyzeActivities = binding.useRunalyzeActivities.isChecked,
            runalyzeHealth = binding.useRunalyzeHealth.isChecked,
            garmin = binding.useGarmin.isChecked,
            drive = binding.useDrive.isChecked
        )
    }

    private fun saveCurrentState() {
        val currentKeys = prefs.loadKeys()
        val days = binding.days.text.toString().toIntOrNull()?.coerceIn(1, 3650) ?: currentKeys.days
        binding.days.setText(days.toString())
        prefs.saveKeys(currentKeys.copy(days = days))
        prefs.saveOptions(readOptionsFromUi())
    }

    private fun startSync() {
        saveCurrentState()

        val keys = prefs.loadKeys()
        val options = prefs.loadOptions()

        if (keys.intervals.isBlank()) {
            Toast.makeText(this, "Configura primero tu API Key de Intervals.icu", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, CredentialsActivity::class.java))
            return
        }

        if (options.garmin && keys.garminToken.isBlank()) {
            Toast.makeText(this, "Configura primero el token de Garmin en Claves API", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, CredentialsActivity::class.java))
            return
        }

        if (options.drive && options.driveUri.isBlank()) {
            Toast.makeText(this, "Selecciona una carpeta de destino antes de sincronizar", Toast.LENGTH_LONG).show()
            return
        }

        isSyncing = true
        binding.syncNow.isEnabled = false
        binding.syncNow.text = "SINCRONIZANDO..."
        setProgress("activities", 0, 100)
        setProgress("health", 0, 100)

        lifecycleScope.launch {
            try {
                logStore.clear()
                logStore.append("Iniciando sincronización (${keys.days} días)...")

                val result = withContext(Dispatchers.IO) {
                    val manager = SyncManager(
                        context = applicationContext,
                        keys = keys,
                        options = options,
                        store = store,
                        log = { msg -> logStore.append(msg) },
                        progress = { type, completed, total ->
                            runOnUiThread {
                                setProgress(type, completed, total)
                            }
                        }
                    )
                    manager.run()
                }

                val summary =
                    "Actividades → Enviadas: ${result.activities.sent} | Omitidas: ${result.activities.skipped} | Errores: ${result.activities.errors}\n" +
                    "Salud → Enviadas: ${result.health.sent} | Omitidas: ${result.health.skipped} | Errores: ${result.health.errors}"

                prefs.saveSummary(summary)
                binding.summaryText.text = summary
                logStore.append("Sincronización finalizada.")
                Toast.makeText(this@MainActivity, "Sincronización completada", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                val errMsg = "❌ Error general: ${e.message ?: e.javaClass.simpleName}"
                logStore.append(errMsg)
                binding.summaryText.text = errMsg
                Toast.makeText(this@MainActivity, "Error durante la sincronización", Toast.LENGTH_LONG).show()
            } finally {
                isSyncing = false
                binding.syncNow.isEnabled = true
                binding.syncNow.text = "SINCRONIZAR AHORA"
            }
        }
    }

    private fun setProgress(type: String, completed: Int, total: Int) {
        val percent = if (total <= 0) 100 else ((completed * 100f) / total).toInt().coerceIn(0, 100)
        when (type) {
            "activities" -> {
                binding.progressActivities.progress = percent
                binding.progressActivitiesText.text = "$percent%"
            }
            "health" -> {
                binding.progressHealth.progress = percent
                binding.progressHealthText.text = "$percent%"
            }
        }
    }
}
