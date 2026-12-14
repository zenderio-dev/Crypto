package com.example.mvvmdemo

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var viewModel: MainViewModel
    private lateinit var historyAdapter: ArrayAdapter<String>
    private var displayedHistory: List<Quote>? = null
    private val historyRows = mutableListOf<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        val root = findViewById<View>(R.id.main)
        val padding = root.paddingLeft
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(bars.left + padding, bars.top + padding, bars.right + padding, bars.bottom + padding)
            insets
        }
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        initView()
        observeViewModel()
    }

    private fun initView() {
        val crypto = findViewById<Spinner>(R.id.crypto_spinner)
        val fiat = findViewById<Spinner>(R.id.fiat_spinner)
        viewModel.state.value?.pair?.let { pair ->
            crypto.setSelection(resources.getStringArray(R.array.crypto_symbols).indexOf(pair.crypto))
            fiat.setSelection(resources.getStringArray(R.array.fiat_symbols).indexOf(pair.fiat))
        }

        fun updatePair() {
            viewModel.selectPair(CurrencyPair(crypto.selectedItem.toString(), fiat.selectedItem.toString()))
        }

        val pairListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                updatePair()
            }

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
        crypto.onItemSelectedListener = pairListener
        fiat.onItemSelectedListener = pairListener
        findViewById<Button>(R.id.refresh).setOnClickListener {
            updatePair()
            viewModel.refreshQuote()
        }

        val interval = findViewById<EditText>(R.id.interval)
        val auto = findViewById<SwitchCompat>(R.id.auto_refresh)
        val activeInterval = viewModel.intervalSeconds
        interval.setText((activeInterval ?: 30).toString())
        interval.isEnabled = activeInterval == null
        auto.isChecked = activeInterval != null
        auto.setOnCheckedChangeListener { _, checked ->
            if (!checked) {
                viewModel.setInterval(null)
                interval.isEnabled = true
            } else {
                val seconds = interval.text.toString().toIntOrNull()
                if (seconds == null || seconds !in 10..3600) {
                    auto.isChecked = false
                    interval.error = getString(R.string.interval_error)
                } else {
                    interval.error = null
                    interval.isEnabled = false
                    updatePair()
                    viewModel.setInterval(seconds)
                }
            }
        }

        historyAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, historyRows)
        findViewById<ListView>(R.id.history).apply {
            adapter = historyAdapter
            emptyView = this@MainActivity.findViewById<View>(R.id.history_empty)
        }
    }

    private fun observeViewModel() {
        val quoteView = findViewById<TextView>(R.id.quote)
        val status = findViewById<TextView>(R.id.status)
        val refresh = findViewById<Button>(R.id.refresh)
        viewModel.state.observe(this) { state ->
            quoteView.text = state.current?.let(::formatQuote)
                ?: getString(R.string.quote_placeholder, state.pair.crypto, state.pair.fiat)
            status.text = when {
                state.loading -> getString(R.string.loading)
                state.error != null -> state.error
                state.current != null -> getString(R.string.ready, formatTime(state.current.time))
                else -> ""
            }
            refresh.isEnabled = !state.loading
            if (displayedHistory !== state.history) {
                displayedHistory = state.history
                historyRows.clear()
                historyRows.addAll(state.history.map {
                    getString(R.string.history_row, formatTime(it.time), formatQuote(it))
                })
                historyAdapter.notifyDataSetChanged()
            }
        }
    }

    private fun formatQuote(quote: Quote): String =
        getString(R.string.current_quote, quote.pair.crypto, quote.price, quote.pair.fiat)

    private fun formatTime(time: Long): String = timeFormat.format(Date(time))

    override fun onStart() {
        super.onStart()
        viewModel.setScreenVisible(true)
    }

    override fun onStop() {
        viewModel.setScreenVisible(false)
        super.onStop()
    }
}
