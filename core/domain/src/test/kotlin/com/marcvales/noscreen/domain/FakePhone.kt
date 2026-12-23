package com.marcvales.noscreen.domain

import kotlinx.coroutines.flow.MutableStateFlow

class FakePhone : PhoneState {
    override var isLocked = false
    override val calls = MutableStateFlow(false)
    var callApp: String? = null

    override fun mayShowCall(packageName: String) = packageName == callApp
}
