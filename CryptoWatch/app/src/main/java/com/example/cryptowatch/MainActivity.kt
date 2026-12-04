package com.example.cryptowatch

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

class MainActivity : AppCompatActivity() {
    private lateinit var viewModel: MainViewModel
    private lateinit var historyAdapter: ArrayAdapter<String>
    private var autoRefreshJob: Job? = null

    private val cryptoSymbols = listOf("ETH", "BTC", "SOL")
    private val priceFormat = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 8
    }
    private val dateFormat = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val provider = ViewModelProvider(this)
        viewModel = provider.get(MainViewModel::class.java)
        initView()
        observeViewModel()
    }

    private fun initView() {
        val crypto = findViewById<Spinner>(R.id.crypto_spinner)
        val fiat = findViewById<Spinner>(R.id.fiat_spinner)
        setChoices(crypto, cryptoSymbols)
        setChoices(fiat, Fiat.entries.map { it.code })

        val history = findViewById<ListView>(R.id.quote_history)
        historyAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1)
        history.adapter = historyAdapter
        history.emptyView = findViewById(R.id.empty_history)

        fun refreshQuote() {
            val symbol = cryptoSymbols[crypto.selectedItemPosition]
            val currency = Fiat.entries[fiat.selectedItemPosition]
            viewModel.onRefreshClicked(symbol, currency)
        }

        findViewById<Button>(R.id.refresh_quote).setOnClickListener { refreshQuote() }

        val intervalInput = findViewById<EditText>(R.id.refresh_interval)
        val toggle = findViewById<Button>(R.id.toggle_auto_refresh)
        toggle.setOnClickListener {
            if (autoRefreshJob?.isActive == true) {
                autoRefreshJob?.cancel()
                autoRefreshJob = null
                intervalInput.isEnabled = true
                toggle.setText(R.string.start_auto_refresh)
                return@setOnClickListener
            }

            val seconds = intervalInput.text.toString().trim().toIntOrNull()
            if (seconds == null || seconds <= 0) {
                intervalInput.error = getString(R.string.invalid_refresh_interval)
                return@setOnClickListener
            }

            intervalInput.error = null
            intervalInput.isEnabled = false
            toggle.setText(R.string.stop_auto_refresh)
            autoRefreshJob = lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        delay(seconds * 1_000L)
                        refreshQuote()
                    }
                }
            }
        }
    }

    private fun observeViewModel() {
        val currentQuote = findViewById<TextView>(R.id.current_quote)
        val status = findViewById<TextView>(R.id.quote_status)
        val refresh = findViewById<Button>(R.id.refresh_quote)

        viewModel.quote.observe(this) { currentQuote.text = formatQuote(it) }
        viewModel.history.observe(this) { quotes ->
            historyAdapter.clear()
            historyAdapter.addAll(quotes.map { quote ->
                getString(R.string.history_entry, formatQuote(quote), dateFormat.format(Date(quote.timestamp)))
            })
        }
        viewModel.status.observe(this) { message ->
            status.text = message?.let { getString(it) }
            status.isVisible = message != null
        }
        viewModel.loading.observe(this) { refresh.isEnabled = !it }
    }

    private fun setChoices(spinner: Spinner, choices: List<String>) {
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, choices).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
    }

    private fun formatQuote(quote: Quote): String =
        getString(R.string.quote_value, quote.symbol, priceFormat.format(quote.price), quote.fiat.code)
}
