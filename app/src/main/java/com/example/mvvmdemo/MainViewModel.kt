package com.example.mvvmdemo

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CurrencyPair(val crypto: String, val fiat: String)
data class Quote(val pair: CurrencyPair, val price: String, val time: Long)

data class QuoteState(
    val pair: CurrencyPair = CurrencyPair("ETH", "USD"),
    val current: Quote? = null,
    val history: List<Quote> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class MainViewModel : ViewModel() {
    private val api = QuoteApi()
    private val mutableState = MutableLiveData(QuoteState())
    val state: LiveData<QuoteState> = mutableState

    private var request: Job? = null
    private var timer: Job? = null
    private var screenVisible = false
    var intervalSeconds: Int? = null
        private set

    fun selectPair(pair: CurrencyPair) {
        val previous = mutableState.value ?: return
        if (previous.pair == pair) return
        request?.cancel()
        mutableState.value = previous.copy(pair = pair, current = null, loading = false, error = null)
    }

    fun refreshQuote() {
        if (request?.isActive == true) return
        val current = mutableState.value ?: return
        request = viewModelScope.launch {
            mutableState.value = current.copy(loading = true, error = null)
            try {
                val pair = current.pair
                val price = api.load(pair.crypto, pair.fiat)
                val quote = Quote(pair, price, System.currentTimeMillis())
                mutableState.value = current.copy(current = quote, history = listOf(quote) + current.history)
            } catch (e: CancellationException) {
                throw e
            } catch (e: QuoteApi.ApiError) {
                mutableState.value = current.copy(error = e.message)
            } catch (e: Exception) {
                mutableState.value = current.copy(error = "Не удалось получить котировку. Проверьте интернет.")
            }
        }
    }

    fun setInterval(seconds: Int?) {
        intervalSeconds = seconds
        restartTimer()
    }

    fun setScreenVisible(visible: Boolean) {
        screenVisible = visible
        restartTimer()
    }

    private fun restartTimer() {
        timer?.cancel()
        val seconds = intervalSeconds ?: return
        if (!screenVisible) return
        timer = viewModelScope.launch {
            while (isActive) {
                delay(seconds * 1000L)
                refreshQuote()
            }
        }
    }
}
