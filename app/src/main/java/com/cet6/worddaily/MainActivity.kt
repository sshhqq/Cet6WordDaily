package com.cet6.worddaily

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.cet6.worddaily.ui.Cet6App
import com.cet6.worddaily.ui.MainViewModel
import com.cet6.worddaily.ui.theme.Cet6Theme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    /**
     * 系统日期 / 时间 / 时区变化时立即刷新当天单词。
     * 配合 ViewModel 里「睡到零点」的定时器与 onStart 兜底，三重保证跨天自动更新。
     */
    private val dateChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshDate()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            dateChangeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            Cet6Theme {
                Cet6App(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // 从后台回到前台时重新取一次日期，避免长时间挂起导致显示昨天的单词。
        viewModel.refreshDate()
    }

    override fun onDestroy() {
        unregisterReceiver(dateChangeReceiver)
        super.onDestroy()
    }
}
