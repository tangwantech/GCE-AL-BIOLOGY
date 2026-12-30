package com.example.gcealbiology.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gcealbiology.UserDataManager
//import com.example.gceolmcqs.AppDataUpdater
import com.example.gcealbiology.VersionChecker
import com.example.gcealbiology.datamodels.*
import com.example.gcealbiology.repository.LocalUserDataRepository
//import com.example.gceolmcqs.repository.AppDataLocalRepository

//import com.example.gceolmcqs.repository.RemoteRepoManager
import kotlinx.coroutines.launch

class MainActivityViewModel : ViewModel() {
    private var indexOfCurrentSubject: Int? = null
    private val userDataManager = UserDataManager()



    fun updateSubscriptionData(subjectPackageData: SubjectPackageData, listener: LocalUserDataRepository.OnUpdateUserDataListener){
        userDataManager.updateSubscriptionDataInLocaldb(subjectPackageData, listener)
    }

    fun getSubjectPackageData(): SubjectPackageData?{
        return userDataManager.getSubjectPackageAt(0)
    }

    fun setIndexOfCurrentSubject(index: Int){
        indexOfCurrentSubject = index
    }

    fun getIndexOfCurrentSubject(): Int?{
        return indexOfCurrentSubject
    }

    fun checkForLatestVersionAvailable(id: String, onCheckVersionListener: VersionChecker.OnCheckVersionListener){
        viewModelScope.launch {
            VersionChecker().getLatestVersion(id, onCheckVersionListener)
        }

    }

    fun isUserDataInitialised():Boolean{
        return userDataManager.isUserDataInitialised()
    }

    fun beginSetup(id: String, context: Context, listener: UserDataManager.UserDataManagerListener){
        userDataManager.apply {
            initUserDataDao(context)
            initID(id)
            start(listener)
        }

    }

    fun getSubjectsPackages(): List<SubjectPackageData> {
        return userDataManager.getSubjectsPackagesList()
    }

    fun isPaperAvailableAt(paperIndex: Int, subjectIndex: Int): Boolean{
        var isPaperAvailable = false
        when (paperIndex){
            0 -> {
               isPaperAvailable = userDataManager.isPaper1Available(subjectIndex)
            }
            1 -> {
                isPaperAvailable = userDataManager.isPaper2Available(subjectIndex)
            }
        }
        return isPaperAvailable
    }

    fun syncSubscriptionDataFromRemote(context: Context, onUpdated: (() -> Unit)? = null) {
        val id = com.example.gcealbiology.UtilityFunctions().getDeviceId(context)
        userDataManager.syncSubscriptionDataFromRemote(id, object : LocalUserDataRepository.OnUpdateUserDataListener {
            override fun onUpdateSuccessful() {
                onUpdated?.invoke()
            }
        })
    }
}
