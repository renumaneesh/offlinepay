package com.offlinepay.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Thread-safe singleton bridge between the background [com.offlinepay.receiver.SmsReceiver]
 * and the foreground UI to notify when an incoming bank SMS delivers a real transaction RefId.
 */
object SmsVerificationManager {

    private val _latestRefId = MutableStateFlow<String?>(null)
    val latestRefId: StateFlow<String?> = _latestRefId.asStateFlow()

    fun onRefIdDetected(refId: String) {
        _latestRefId.value = refId
    }

    fun clear() {
        _latestRefId.value = null
    }
}

