package com.homegoods.tracker.data.local

import com.homegoods.tracker.data.local.entity.WorkerEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor() {
    private val _currentUser = MutableStateFlow<WorkerEntity?>(null)
    val currentUser: StateFlow<WorkerEntity?> = _currentUser.asStateFlow()

    fun signIn(worker: WorkerEntity) {
        _currentUser.value = worker
    }

    fun updateCurrentUserIfSame(worker: WorkerEntity) {
        if (_currentUser.value?.id == worker.id) {
            _currentUser.value = worker
        }
    }

    fun signOut() {
        _currentUser.value = null
    }
}
