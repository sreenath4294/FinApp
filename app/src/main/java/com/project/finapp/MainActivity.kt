package com.project.finapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import com.project.finapp.data.AppDataRepository
import com.project.finapp.data.TransactionRepository
import com.project.finapp.data.local.AppDatabase
import com.project.finapp.data.local.MIGRATION_1_2
import com.project.finapp.security.DbKeyManager
import com.project.finapp.ui.common.LocalCurrency
import com.project.finapp.ui.screens.AppRoot
import com.project.finapp.ui.screens.LockScreen
import com.project.finapp.ui.theme.FinanceTheme
import com.project.finapp.viewmodel.FinanceViewModel

class MainActivity : FragmentActivity() {

    private val db by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "finance.db")
            .addMigrations(MIGRATION_1_2)
            .openHelperFactory(
                net.zetetic.database.sqlcipher.SupportOpenHelperFactory(
                    DbKeyManager.getPassphrase(applicationContext)
                )
            )
            .build()
    }

    private val vm by viewModels<FinanceViewModel> {
        viewModelFactory {
            initializer {
                FinanceViewModel(
                    TransactionRepository(db.dao()),
                    AppDataRepository(db.keyValueDao())
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Loads the SQLCipher native library. This must run before the database opens.
        System.loadLibrary("sqlcipher")
        super.onCreate(savedInstanceState)

        // Blocks screenshots, screen recording, and recent-app previews
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

        setContent {
            FinanceTheme {
                val state by vm.appState.collectAsState()
                CompositionLocalProvider(LocalCurrency provides state.currency) {
                    var unlocked by remember { mutableStateOf(false) }
                    if (unlocked) {
                        AppRoot(vm)
                    } else {
                        LockScreen(onUnlocked = { unlocked = true })
                    }
                }
            }
        }
    }
}