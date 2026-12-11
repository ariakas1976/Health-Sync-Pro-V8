package com.ariakas.intervalssync

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.ariakas.intervalssync.databinding.ActivityCredentialsBinding
import com.ariakas.intervalssync.model.Keys
import com.ariakas.intervalssync.network.GarminApi
import com.ariakas.intervalssync.network.IntervalsApi
import com.ariakas.intervalssync.network.RunalyzeApi
import com.ariakas.intervalssync.network.StravaApi
import com.ariakas.intervalssync.storage.Prefs
import kotlin.concurrent.thread

class CredentialsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCredentialsBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCredentialsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)
        val current = prefs.loadKeys()
        binding.intervals.setText(current.intervals)
        binding.runalyze.setText(current.runalyze)
        binding.clientId.setText(current.clientId)
        binding.clientSecret.setText(current.clientSecret)
        binding.refreshToken.setText(current.refreshToken)
        binding.garminToken.setText(current.garminToken)

        binding.saveCredentials.setOnClickListener {
            val savedDays = prefs.loadKeys().days
            prefs.saveKeys(readKeys(savedDays))
            showStatus("✅ Credenciales guardadas correctamente")
        }

        binding.testConnections.setOnClickListener {
            val keys = readKeys(prefs.loadKeys().days)
            prefs.saveKeys(keys)
            setButtonsEnabled(false)
            showStatus("Probando conexiones…")
            thread {
                val lines = mutableListOf<String>()
                try {
                    IntervalsApi(keys.intervals).test()
                    lines.add("✅ Intervals.icu conectado")
                } catch (e: Exception) {
                    lines.add("❌ Intervals.icu: ${e.message}")
                }
                try {
                    RunalyzeApi(keys.runalyze).test()
                    lines.add("✅ Runalyze conectado")
                } catch (e: Exception) {
                    lines.add("❌ Runalyze: ${e.message}")
                }
                if (keys.clientId.isNotBlank() && keys.clientSecret.isNotBlank() && keys.refreshToken.isNotBlank()) {
                    try {
                        StravaApi(keys).accessToken()
                        lines.add("✅ Strava conectado")
                    } catch (e: Exception) {
                        lines.add("❌ Strava: ${e.message}")
                    }
                } else {
                    lines.add("⚠ Strava: credenciales incompletas (omitido)")
                }
                if (keys.garminToken.isNotBlank()) {
                    try {
                        GarminApi(keys.garminToken).test()
                        lines.add("✅ Garmin token configurado")
                    } catch (e: Exception) {
                        lines.add("❌ Garmin: ${e.message}")
                    }
                } else {
                    lines.add("⚠ Garmin: token vacío (omitido)")
                }
                runOnUiThread {
                    showStatus(lines.joinToString("\n"))
                    setButtonsEnabled(true)
                }
            }
        }

        binding.backFromCreds.setOnClickListener {
            finish()
        }
    }

    private fun readKeys(days: Int): Keys {
        return Keys(
            intervals = binding.intervals.text.toString().trim(),
            runalyze = binding.runalyze.text.toString().trim(),
            clientId = binding.clientId.text.toString().trim(),
            clientSecret = binding.clientSecret.text.toString().trim(),
            refreshToken = binding.refreshToken.text.toString().trim(),
            days = days,
            garminToken = binding.garminToken.text.toString().trim()
        )
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.saveCredentials.isEnabled = enabled
        binding.testConnections.isEnabled = enabled
        binding.backFromCreds.isEnabled = enabled
    }

    private fun showStatus(msg: String) {
        binding.credStatus.text = msg
    }
}
