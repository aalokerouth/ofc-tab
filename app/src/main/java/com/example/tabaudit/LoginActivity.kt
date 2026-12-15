package com.example.tabaudit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.tabaudit.api.LoginRequest
import com.example.tabaudit.api.RetrofitClient
import com.example.tabaudit.api.ServerUrlManager
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var tvCurrentIp: TextView
    private lateinit var etUser: EditText
    private lateinit var etPass: EditText
    private lateinit var btnLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Always sync the latest Cloudflare Tunnel URL first
        ServerUrlManager.fetchLiveUrl(this) { url, _ ->
            runOnUiThread {
                // Auto-login check AFTER URL is synced
                if (SessionManager.getToken(this) != null) {
                    startActivity(Intent(this, UserDashboardActivity::class.java))
                    finish()
                    return@runOnUiThread
                }
                if (::tvCurrentIp.isInitialized) {
                    updateIpDisplay(url)
                }
            }
        }

        // If already logged in, wait briefly for the callback above instead of flashing login UI
        if (SessionManager.getToken(this) != null) {
            return
        }

        setContentView(R.layout.activity_login)

        tvCurrentIp = findViewById(R.id.tvCurrentIp)
        etUser = findViewById(R.id.etUsername)
        etPass = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)

        tvCurrentIp.text = "Server: Connecting..."

        // If the user was kicked out by AuthInterceptor, their ID will be waiting here.
        val prefs = getSharedPreferences("tab_audit_pref", Context.MODE_PRIVATE)
        val savedUser = prefs.getString("saved_username", "")
        if (!savedUser.isNullOrEmpty()) {
            etUser.setText(savedUser)
        }

        // --- SETTINGS BUTTON: Manual Local IP & PORT Fallback ---
        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            showIpDialog()
        }

        btnLogin.setOnClickListener {
            val user = etUser.text.toString().trim()
            val pass = etPass.text.toString().trim()

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please enter credentials", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    val api = RetrofitClient.getApi(this@LoginActivity)
                    val response = api.login(LoginRequest(user, pass))

                    if (response.isSuccessful && response.body() != null) {
                        val auth = response.body()!!

                        // SAVE EMPLOYEE ID FOR NEXT TIME
                        getSharedPreferences("tab_audit_pref", Context.MODE_PRIVATE).edit()
                            .putString("saved_username", user)
                            .apply()

                        // Play Sound
                        try { SoundManager.play(this@LoginActivity, R.raw.melody_login) } catch (e: Exception) {}

                        SessionManager.saveAuth(this@LoginActivity, auth.access, auth.user.role)
                        startActivity(Intent(this@LoginActivity, UserDashboardActivity::class.java))
                        finish()
                    } else {
                        Toast.makeText(this@LoginActivity, "Login Failed: Invalid ID or Password", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@LoginActivity, "Connection Error: Check server or internet", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
        }
    }

    private fun showIpDialog() {
        val currentIp = SessionManager.getServerIp(this)
        val currentPort = SessionManager.getServerPort(this)

        val ipInput = EditText(this)
        ipInput.setText(currentIp)
        ipInput.hint = "IP (e.g., 192.168.1.10)"

        val portInput = EditText(this)
        portInput.setText(currentPort)
        portInput.hint = "Port (e.g., 8000)"
        portInput.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(50, 40, 50, 10)
        container.addView(ipInput)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = 20
        container.addView(portInput, params)

        AlertDialog.Builder(this)
            .setTitle("Set Local Server IP & Port")
            .setMessage("Manual override for local LAN. Restart app to re-sync Cloudflare Tunnel.")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val newIp = ipInput.text.toString().trim()
                val newPort = portInput.text.toString().trim()

                if (newIp.isNotEmpty() && newPort.isNotEmpty()) {
                    SessionManager.saveServerIp(this, newIp)
                    SessionManager.saveServerPort(this, newPort)
                    // Clear tunnel URL in memory so RetrofitClient uses this manual LAN IP
                    RetrofitClient.updateBaseUrl(null)
                    updateIpDisplay(null)
                    Toast.makeText(this, "Local Server Settings Updated!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "IP and Port cannot be empty!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateIpDisplay(tunnelUrl: String? = ServerUrlManager.getCachedUrl(this)) {
        if (!tunnelUrl.isNullOrBlank()) {
            tvCurrentIp.text = "Server: Cloud Tunnel (Active)"
        } else {
            val ip = SessionManager.getServerIp(this)
            val port = SessionManager.getServerPort(this)
            tvCurrentIp.text = "Server: $ip:$port"
        }
    }
}