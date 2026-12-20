package com.omnifit.shared.storage

import kotlinx.serialization.json.Json

val OmniFitJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = false
}

val OmniFitPrettyJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}
