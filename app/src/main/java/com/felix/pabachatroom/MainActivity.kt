package com.felix.pabachatroom

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.felix.pabachatroom.databinding.ActivityMainBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var galleryAdapter: GalleryAdapter
    private lateinit var chatAdapter: ChatAdapter
    private var currentMessages: List<ChatMessage> = emptyList()
    private var savedUsername: String = ""
    private var savedUserId: String = ""

    private val colorOptions = listOf(
        "Biru" to "#DBEAFE",
        "Hijau" to "#DCFCE7",
        "Kuning" to "#FEF9C3",
        "Pink" to "#FCE7F3",
        "Ungu" to "#F3E8FF",
        "Oranye" to "#FFEDD5"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.spinnerColor.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            colorOptions.map { it.first }
        )

        val prefs = getSharedPreferences(
            "ChatPrefs",
            Context.MODE_PRIVATE
        )

        savedUsername = prefs.getString("username", "") ?: ""
        savedUserId = prefs.getString("userId", "") ?: ""
        val savedColorIndex = prefs.getInt("colorIndex", 0)
        binding.spinnerColor.setSelection(savedColorIndex)

        chatAdapter = ChatAdapter(emptyList(), savedUsername)
        binding.rvChat.apply {
            layoutManager = LinearLayoutManager(this@MainActivity).apply {
                stackFromEnd = true
            }
            adapter = chatAdapter
        }

        galleryAdapter = GalleryAdapter(emptyList())
        binding.rvGallery.apply {
            layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = galleryAdapter
        }

        updateSessionUI(savedUsername.isNotEmpty())

        binding.btnAuth.setOnClickListener {
            if (savedUsername.isEmpty()) {
                val inputName = binding.etSender.text.toString().trim()
                if (inputName.isEmpty()) {
                    Toast.makeText(
                        this,
                        "Nama tidak boleh kosong",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }
                loginWithUniqueCheck(inputName, prefs)
            } else {
                logoutUser(prefs)
            }
        }

        lifecycleScope.launch {
            while (isActive) {
                loadMessages()
                loadGallery()
                delay(3000)
            }
        }

        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString().trim()
            val selectedColorHex = colorOptions[binding.spinnerColor.selectedItemPosition].second

            if (savedUsername.isNotEmpty() && text.isNotEmpty()) {
                binding.etMessage.text.clear()
                sendNewMessage(savedUsername, text, selectedColorHex)
            }
        }

        binding.btnFoto.setOnClickListener {
            val url = binding.etMessage.text.toString().trim()

            if (savedUsername.isEmpty()) {
                Toast.makeText(
                    this,
                    "Login dulu",
                    Toast.LENGTH_SHORT
                ).show()
            } else if (!url.startsWith("http")) {
                Toast.makeText(
                    this,
                    "Masukkan URL gambar di kolom pesan",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                binding.etMessage.text.clear()
                sendImage(savedUsername, url)
            }
        }
    }

    private fun loginWithUniqueCheck(inputName: String, prefs: SharedPreferences) {
        binding.btnAuth.isEnabled = false
        binding.btnAuth.text = "Cek..."

        lifecycleScope.launch {
            try {
                val isTaken = ChatClient.service.getActiveUsers()
                    .any { it.username.equals(inputName, ignoreCase = true) }
                if (isTaken) {
                    Toast.makeText(
                        this@MainActivity,
                        "Nickname sudah dipakai!",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                val user = ChatClient.service.registerUser(ActiveUser(username = inputName))
                savedUsername = user.username
                savedUserId = user.id.orEmpty()

                prefs.edit {
                    putString("username", savedUsername)
                    putString("userId", savedUserId)
                    putInt("colorIndex", binding.spinnerColor.selectedItemPosition)
                }
                chatAdapter.updateData(currentMessages, savedUsername)
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Gagal: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                binding.btnAuth.isEnabled = true
                updateSessionUI(savedUsername.isNotEmpty())
            }
        }
    }

    private fun logoutUser(prefs: SharedPreferences) {
        binding.btnAuth.isEnabled = false
        lifecycleScope.launch {
            try {
                if (savedUserId.isNotEmpty()) {
                    ChatClient.service.removeUser(savedUserId)
                }
            } catch (e: Exception) {
            } finally {
                savedUsername = ""
                savedUserId = ""
                prefs.edit().remove("username").remove("userId").apply()
                binding.etSender.text.clear()

                binding.btnAuth.isEnabled = true
                updateSessionUI(isLoggedIn = false)
                chatAdapter.updateData(currentMessages, "")
            }
        }
    }

    private fun updateSessionUI(isLoggedIn: Boolean) {
        binding.btnAuth.text = if (isLoggedIn) "Keluar" else "Mulai"
        binding.etSender.isEnabled = !isLoggedIn
        binding.etMessage.isEnabled = isLoggedIn
        binding.btnSend.isEnabled = isLoggedIn
        binding.btnFoto.isEnabled = isLoggedIn
        if (isLoggedIn) {
            binding.etSender.setText(savedUsername)
        }
    }

    private suspend fun loadMessages() {
        try {
            val newMessages = ChatClient.service.getMessages()
            if (newMessages != currentMessages) {
                currentMessages = newMessages
                chatAdapter.updateData(currentMessages, savedUsername)
                if (currentMessages.isNotEmpty()) {
                    binding.rvChat.scrollToPosition(currentMessages.size - 1)
                }
            }
        } catch (e: Exception) {
        }
    }

    private fun sendNewMessage(sender: String, message: String, color: String) {
        lifecycleScope.launch {
            try {
                ChatClient.service.sendMessage(
                    ChatMessage(sender = sender, message = message, color = color)
                )
                loadMessages()
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Gagal kirim: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private suspend fun loadGallery() {
        try {
            val semua = GalleryClient.service.getGallery()
            val terakhir = semua.takeLast(10).reversed()
            galleryAdapter.updateData(terakhir)
        } catch (e: Exception) {
        }
    }

    private fun sendImage(sender: String, url: String) {
        lifecycleScope.launch {
            try {
                GalleryClient.service.addImage(GalleryItem(sender = sender, url = url))
                Toast.makeText(
                    this@MainActivity,
                    "Foto terkirim",
                    Toast.LENGTH_SHORT
                ).show()
                loadGallery()
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Gagal kirim foto: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}