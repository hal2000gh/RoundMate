package com.hal2000pd.gamepoints

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
