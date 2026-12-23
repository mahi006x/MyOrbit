package com.myorbit.app.util

import java.util.UUID

actual fun generateId(): String = UUID.randomUUID().toString()
