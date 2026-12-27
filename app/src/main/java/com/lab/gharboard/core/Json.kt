package com.lab.gharboard.core

import com.google.gson.Gson
import com.google.gson.GsonBuilder

object Json {
    val gson: Gson = GsonBuilder().create()
}