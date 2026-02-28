package com.example.s3_client

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class S3BrowserActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ENDPOINT = "extra_endpoint"
        const val EXTRA_REGION = "extra_region"
        const val EXTRA_BUCKET = "extra_bucket"
        const val EXTRA_ACCESS_KEY = "extra_access_key"
        const val EXTRA_SECRET_KEY = "extra_secret_key"
    }

    private lateinit var repository: S3Repository
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: S3EntryAdapter

    private val prefixStack = ArrayDeque<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_s3_browser)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val config = S3Config(
            endpoint = intent.getStringExtra(EXTRA_ENDPOINT) ?: "",
            region = intent.getStringExtra(EXTRA_REGION) ?: "us-east-1",
            bucketName = intent.getStringExtra(EXTRA_BUCKET) ?: "",
            accessKey = intent.getStringExtra(EXTRA_ACCESS_KEY) ?: "",
            secretKey = intent.getStringExtra(EXTRA_SECRET_KEY) ?: ""
        )
        repository = S3Repository(config)

        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        tvEmpty = findViewById(R.id.tvEmpty)

        adapter = S3EntryAdapter { entry ->
            when (entry) {
                is S3Entry.Folder -> {
                    prefixStack.addLast(entry.prefix)
                    loadEntries(entry.prefix)
                }
                is S3Entry.Object -> {
                    Toast.makeText(this, entry.key, Toast.LENGTH_LONG).show()
                }
            }
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))
        recyclerView.adapter = adapter

        loadEntries("")
    }

    override fun onSupportNavigateUp(): Boolean {
        if (prefixStack.isNotEmpty()) {
            prefixStack.removeLast()
            val prefix = prefixStack.lastOrNull() ?: ""
            loadEntries(prefix)
            return true
        }
        return super.onSupportNavigateUp()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (prefixStack.isNotEmpty()) {
            prefixStack.removeLast()
            val prefix = prefixStack.lastOrNull() ?: ""
            loadEntries(prefix)
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    private fun loadEntries(prefix: String) {
        updateTitle(prefix)
        progressBar.visibility = View.VISIBLE
        tvEmpty.visibility = View.GONE
        recyclerView.visibility = View.GONE

        lifecycleScope.launch(Dispatchers.IO) {
            val result = runCatching { repository.listEntries(prefix) }
            withContext(Dispatchers.Main) {
                progressBar.visibility = View.GONE
                result.onSuccess { entries ->
                    if (entries.isEmpty()) {
                        tvEmpty.visibility = View.VISIBLE
                    } else {
                        recyclerView.visibility = View.VISIBLE
                        adapter.submitList(entries)
                    }
                }.onFailure { error ->
                    tvEmpty.visibility = View.VISIBLE
                    Toast.makeText(
                        this@S3BrowserActivity,
                        getString(R.string.error_loading, error.message),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun updateTitle(prefix: String) {
        supportActionBar?.title = if (prefix.isEmpty()) {
            getString(R.string.title_root)
        } else {
            prefix.trimEnd('/').substringAfterLast('/')
        }
    }
}

class S3EntryAdapter(
    private val onItemClick: (S3Entry) -> Unit
) : RecyclerView.Adapter<S3EntryAdapter.ViewHolder>() {

    private val items = mutableListOf<S3Entry>()

    fun submitList(newItems: List<S3Entry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_s3_entry, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivIcon)

        fun bind(entry: S3Entry) {
            when (entry) {
                is S3Entry.Folder -> {
                    tvName.text = entry.name
                    ivIcon.setImageResource(android.R.drawable.ic_menu_more)
                    ivIcon.contentDescription = itemView.context.getString(R.string.cd_folder)
                }
                is S3Entry.Object -> {
                    tvName.text = entry.name
                    ivIcon.setImageResource(android.R.drawable.ic_menu_agenda)
                    ivIcon.contentDescription = itemView.context.getString(R.string.cd_file)
                }
            }
            itemView.setOnClickListener { onItemClick(entry) }
        }
    }
}
