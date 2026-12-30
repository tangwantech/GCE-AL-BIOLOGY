package com.example.gcealbiology.repository

import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException


class RestRepository {
    companion object{
        const val SIGN_UP = "signup"
        const val GET_APP_DATA = "getAppData"
        const val GET_APP_VERSION = "getAppVersion"
        const val UPDATE_SUBSCRIPTION = "updateSubscription"
        const val GET_PACKAGE_TYPES = "getPackageTypes"
        const val GET_CAMPAY_CREDENTIALS = "getCampayCredentials"

//        const val GET_USER_DATA = "getUserData"
        const val UPDATE_SCORES_STATS = "updateScoresStats"
        const val APPLICATION_ID = "9W3lYkeIpf3JWrjroH4bE9mL5HPC9ZFybVdLgOLn"
        const val CLIENT_KEY = "wPNTqR18DRbZr7UK8jfaIQItw7t7q9xiUX96AWMe"
        const val CREATE_TRANSACTION = "createTransaction"
        const val GET_TRANSACTION_STATUS = "checkTransactionStatus"
        const val GET_SUBSCRIPTION = "getSubscription"
        const val GET_NOTIFICATION = "getNotification"

    }

    fun query(queryType:String, params: HashMap<String, String>, listener: OnQueryListener){
        val client: OkHttpClient = OkHttpClient.Builder().build()
        val url = when (queryType){
            SIGN_UP -> "https://parseapi.back4app.com/functions/${SIGN_UP}V2"
            GET_APP_DATA -> "https://parseapi.back4app.com/functions/$GET_APP_DATA"
            UPDATE_SUBSCRIPTION -> "https://parseapi.back4app.com/functions/$UPDATE_SUBSCRIPTION"
            UPDATE_SCORES_STATS -> "https://parseapi.back4app.com/functions/updateUserScoresStats"
            GET_PACKAGE_TYPES -> "https://parseapi.back4app.com/functions/${GET_PACKAGE_TYPES}V1"
            GET_CAMPAY_CREDENTIALS -> "https://parseapi.back4app.com/functions/getCampayCredentials"
            CREATE_TRANSACTION -> "https://parseapi.back4app.com/functions/$CREATE_TRANSACTION"
            GET_TRANSACTION_STATUS -> "https://parseapi.back4app.com/functions/getTransactionStatus"
            GET_SUBSCRIPTION -> "https://parseapi.back4app.com/functions/$GET_SUBSCRIPTION"
            GET_NOTIFICATION -> "https://parseapi.back4app.com/functions/$GET_NOTIFICATION"
            else -> "https://parseapi.back4app.com/functions/$GET_APP_VERSION"

        }


        val mediaType = "application/json;charset=utf-8".toMediaType()
        val requestBody = RequestBody.create(mediaType, JSONObject(params as Map<*, *>).toString())

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .addHeader("Content-Type", "application/json")
            .addHeader("X-Parse-Application-Id", APPLICATION_ID)
            .addHeader("X-Parse-REST-API-Key", CLIENT_KEY)
            .build()
        client.newCall(request).enqueue(object : Callback{
            override fun onFailure(call: Call, e: IOException) {
//                    e.localizedMessage?.let { listener.onError(it)}
                println("error withing enqueue...${e.localizedMessage?.toString()}")
                call.cancel()
                listener.onError(e.localizedMessage)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val responseBody = response.body?.string().orEmpty()
                    if (responseBody.isBlank()) {
                        listener.onError("Empty response body")
                        return
                    }
                    val json = JSONObject(responseBody)

                    if (json.has("error")) {
                        println("error....$json")
                        listener.onError(json.optString("error", "Unknown server error"))
                    } else if (json.has("result")) {
                        listener.onSuccess(json.get("result").toString())
                    } else {
                        listener.onSuccess(responseBody)
                    }
                } catch (e: Exception) {
                    println("error in RestRepository onResponse: ${e.localizedMessage}")
                    listener.onError(e.localizedMessage ?: "Parsing error")
                }
            }
        })

    }

    fun getNotification(params: HashMap<String, String>, listener: OnQueryListener) {
        query(GET_NOTIFICATION, params, listener)
    }

    interface OnQueryListener{
        fun onSuccess(result: String)
        fun onError(error: String?)

    }
}