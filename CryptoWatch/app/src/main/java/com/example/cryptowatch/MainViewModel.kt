package com.example.cryptowatch

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException

class MainViewModel : ViewModel() {
    private val api = CoinCapApi(BuildConfig.COINCAP_API_KEY)

    private val _quote = MutableLiveData<Quote>()
    val quote: LiveData<Quote> = _quote

    private val _history = MutableLiveData<List<Quote>>(emptyList())
    val history: LiveData<List<Quote>> = _history

    private val _status = MutableLiveData<Int?>()
    val status: LiveData<Int?> = _status

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    fun onRefreshClicked(symbol: String, fiat: Fiat) {
        if (_loading.value == true) return
        if (BuildConfig.COINCAP_API_KEY.isBlank()) {
            _status.value = R.string.missing_api_key
            return
        }

        _loading.value = true
        _status.value = R.string.loading_quote
        viewModelScope.launch {
            try {
                val newQuote = api.loadQuote(symbol, fiat)
                _quote.value = newQuote
                _history.value = listOf(newQuote) + _history.value.orEmpty()
                _status.value = null
            } catch (error: CoinCapApi.HttpError) {
                _status.value = when (error.status) {
                    401, 403 -> R.string.api_access_denied
                    429 -> R.string.api_limit
                    else -> R.string.quote_error
                }
            } catch (_: IOException) {
                _status.value = R.string.quote_error
            } catch (_: JSONException) {
                _status.value = R.string.quote_error
            } finally {
                _loading.value = false
            }
        }
    }
}
