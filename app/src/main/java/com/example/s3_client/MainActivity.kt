package com.example.s3_client

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class MainActivity : AppCompatActivity() {

    companion object {
        const val PREF_NAME = "s3_prefs"
        const val KEY_ENDPOINT = "endpoint"
        const val KEY_REGION = "region"
        const val KEY_BUCKET = "bucket"
        const val KEY_ACCESS_KEY = "access_key"
        const val KEY_SECRET_KEY = "secret_key"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = createEncryptedPrefs()
        val etEndpoint = findViewById<EditText>(R.id.etEndpoint)
        val etRegion = findViewById<EditText>(R.id.etRegion)
        val etBucket = findViewById<EditText>(R.id.etBucket)
        val etAccessKey = findViewById<EditText>(R.id.etAccessKey)
        val etSecretKey = findViewById<EditText>(R.id.etSecretKey)
        val btnConnect = findViewById<Button>(R.id.btnConnect)

        etEndpoint.setText(prefs.getString(KEY_ENDPOINT, ""))
        etRegion.setText(prefs.getString(KEY_REGION, "us-east-1"))
        etBucket.setText(prefs.getString(KEY_BUCKET, ""))
        etAccessKey.setText(prefs.getString(KEY_ACCESS_KEY, ""))
        etSecretKey.setText(prefs.getString(KEY_SECRET_KEY, ""))

        btnConnect.setOnClickListener {
            val endpoint = etEndpoint.text.toString().trim()
            val region = etRegion.text.toString().trim()
            val bucket = etBucket.text.toString().trim()
            val accessKey = etAccessKey.text.toString().trim()
            val secretKey = etSecretKey.text.toString().trim()

            if (bucket.isBlank() || accessKey.isBlank() || secretKey.isBlank()) {
                Toast.makeText(this, getString(R.string.error_required_fields), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            prefs.edit()
                .putString(KEY_ENDPOINT, endpoint)
                .putString(KEY_REGION, region.ifBlank { "us-east-1" })
                .putString(KEY_BUCKET, bucket)
                .putString(KEY_ACCESS_KEY, accessKey)
                .putString(KEY_SECRET_KEY, secretKey)
                .apply()

            val intent = Intent(this, S3BrowserActivity::class.java).apply {
                putExtra(S3BrowserActivity.EXTRA_ENDPOINT, endpoint)
                putExtra(S3BrowserActivity.EXTRA_REGION, region.ifBlank { "us-east-1" })
                putExtra(S3BrowserActivity.EXTRA_BUCKET, bucket)
                putExtra(S3BrowserActivity.EXTRA_ACCESS_KEY, accessKey)
                putExtra(S3BrowserActivity.EXTRA_SECRET_KEY, secretKey)
            }
            startActivity(intent)
        }
    }

    private fun createEncryptedPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(this)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            this,
            PREF_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
}
