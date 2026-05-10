package com.huribatas.tv

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var categoryRecycler: RecyclerView
    private lateinit var channelRecycler: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var searchBox: EditText
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var channelAdapter: ChannelAdapter

    private var allChannels: List<Channel> = emptyList()
    private var availableCategories: List<String> = emptyList()
    private var selectedCategory: String = Category.NEPALI

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        categoryRecycler = findViewById(R.id.categoryRecycler)
        channelRecycler = findViewById(R.id.channelRecycler)
        progressBar = findViewById(R.id.progressBar)
        statusText = findViewById(R.id.statusText)
        searchBox = findViewById(R.id.searchBox)

        // Categories: horizontal row at top
        categoryRecycler.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        categoryAdapter = CategoryAdapter { cat ->
            selectedCategory = cat
            applyFilter(searchBox.text.toString())
        }
        categoryRecycler.adapter = categoryAdapter

        // Channels: grid, columns scaled by screen
        val dm = resources.displayMetrics
        val widthDp = dm.widthPixels / dm.density
        val columns = when {
            widthDp >= 1200 -> 6
            widthDp >= 800  -> 4
            else            -> 3
        }
        channelRecycler.layoutManager = GridLayoutManager(this, columns)
        channelAdapter = ChannelAdapter(this, onClick = { ch -> openPlayer(ch) })
        channelRecycler.adapter = channelAdapter

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadChannels()
    }

    override fun onResume() {
        super.onResume()
        // Refresh favorite stars when returning from player
        if (allChannels.isNotEmpty()) applyFilter(searchBox.text.toString())
    }

    private fun loadChannels() {
        progressBar.visibility = View.VISIBLE
        statusText.text = "Loading channels..."

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val channels = withContext(Dispatchers.IO) { TvApi.loadChannels() }
                allChannels = channels
                ChannelStore.set(channels)

                // Build category list — only show categories that have channels
                val cats = mutableListOf<String>()
                val favs = Prefs.getFavorites(this@MainActivity)
                if (favs.isNotEmpty()) cats.add(Category.FAVORITES)

                val present = channels.map { it.category }.toSet()
                for (cat in Category.displayOrder) {
                    if (cat == Category.FAVORITES || cat == Category.ALL) continue
                    if (cat in present) cats.add(cat)
                }
                cats.add(Category.ALL)
                availableCategories = cats

                // Pick a sensible default selection
                selectedCategory = when {
                    Category.NEPALI in cats -> Category.NEPALI
                    cats.isNotEmpty() -> cats.first()
                    else -> Category.ALL
                }
                categoryAdapter.submit(cats, selectedCategory)
                applyFilter("")
                progressBar.visibility = View.GONE
                channelRecycler.requestFocus()
            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                statusText.text = "Failed to load: ${e.message}"
                Toast.makeText(this@MainActivity, "Load failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun applyFilter(query: String) {
        val q = query.trim().lowercase()
        val favs = Prefs.getFavorites(this)
        val base = when (selectedCategory) {
            Category.FAVORITES -> allChannels.filter { it.id in favs }
            Category.ALL -> allChannels
            else -> allChannels.filter { it.category == selectedCategory }
        }
        val filtered = if (q.isEmpty()) base else base.filter { it.name.lowercase().contains(q) }
        channelAdapter.submit(filtered)
        statusText.text = "${filtered.size} channels"
        categoryAdapter.submit(availableCategories, selectedCategory)
    }

    private fun openPlayer(channel: Channel) {
        // Build the index list this channel belongs to so the player can do up/down switching
        val list = when (selectedCategory) {
            Category.FAVORITES -> allChannels.filter { it.id in Prefs.getFavorites(this) }
            Category.ALL -> allChannels
            else -> allChannels.filter { it.category == selectedCategory }
        }
        val ids = list.map { it.id }
        val idx = ids.indexOf(channel.id).coerceAtLeast(0)

        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra("startIndex", idx)
            putStringArrayListExtra("channelIds", ArrayList(ids))
        }
        startActivity(intent)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_SEARCH) {
            searchBox.requestFocus()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
