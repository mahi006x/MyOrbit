package com.myorbit.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
