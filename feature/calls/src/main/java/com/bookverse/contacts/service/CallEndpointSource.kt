package com.bookverse.contacts.service

import android.telecom.CallEndpoint

interface CallEndpointSource {
    fun getAvailableEndpointsSnapshot(): List<CallEndpoint>
}
