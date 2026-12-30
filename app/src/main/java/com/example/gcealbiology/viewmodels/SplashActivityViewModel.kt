package com.example.gcealbiology.viewmodels


import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.gcealbiology.UserDataManager


//import com.example.gceolmcqs.repository.RemoteRepoManager
//import com.example.gceolmcqs.repository.RemoteRepoManager.OnAppDataAvailableListener


class SplashActivityViewModel : ViewModel() {
    private val userDataManager = UserDataManager()

    fun beginSetup(id: String, context: Context, listener: UserDataManager.UserDataManagerListener){
        userDataManager.apply {
            initUserDataDao(context)
            initID(id)
            start(listener)
        }

    }


}