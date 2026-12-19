package com.example.core.diagnostics

import android.util.Log
import com.example.core.database.DiagnosticDao
import com.example.core.database.DiagnosticLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class DiagnosticLogger(private val diagnosticDao: DiagnosticDao) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val logs: Flow<List<DiagnosticLogEntity>> = diagnosticDao.observeLogs()

    fun info(tag: String, message: String) {
        Log.i("AirLink/$tag", message)
        record("INFO", tag, message)
    }

    fun warn(tag: String, message: String) {
        Log.w("AirLink/$tag", message)
        record("WARN", tag, message)
    }

    fun error(tag: String, message: String, throwable: Throwable? = null) {
        Log.e("AirLink/$tag", message, throwable)
        val full = if (throwable != null) "$message: ${throwable.localizedMessage ?: throwable.javaClass.simpleName}" else message
        record("ERROR", tag, full)
    }

    private fun record(level: String, tag: String, message: String) {
        scope.launch {
            runCatching {
                diagnosticDao.insertLog(
                    DiagnosticLogEntity(
                        timestampMillis = System.currentTimeMillis(),
                        level = level,
                        tag = tag,
                        message = message.take(500)
                    )
                )
            }
        }
    }

    suspend fun clear() {
        diagnosticDao.clearLogs()
    }
}
