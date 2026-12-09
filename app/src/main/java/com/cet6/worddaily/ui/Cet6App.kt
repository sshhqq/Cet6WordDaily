package com.cet6.worddaily.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cet6.worddaily.data.StudyStatus
import com.cet6.worddaily.ui.components.rememberTtsSpeaker

private enum class Tab(val title: String) {
    TODAY("今日"),
    HISTORY("历史")
}

@Composable
fun Cet6App(viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val bankType by viewModel.bankType.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val filter by viewModel.historyFilter.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    // 放在上层，切换 Tab 时不会反复销毁 / 重建语音引擎
    val speaker = rememberTtsSpeaker()

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = if (tab == Tab.TODAY) {
                                    Icons.Rounded.Today
                                } else {
                                    Icons.Rounded.History
                                },
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (selectedTab == Tab.TODAY.ordinal) {
                HomeScreen(
                    state = homeState,
                    bankType = bankType,
                    onBankSelected = viewModel::onBankSelected,
                    speaker = speaker,
                    onStatusClick = { word, date, target, current ->
                        viewModel.onStatusClick(word, date, target, current)
                    },
                    onToggleMeaning = viewModel::toggleMeaningHidden
                )
            } else {
                HistoryScreen(
                    items = history,
                    filter = filter,
                    today = homeState.date,
                    onFilterChange = viewModel::setFilter,
                    onStatusClick = { item, status ->
                        viewModel.setStatus(item.word, item.date, status)
                    }
                )
            }
        }
    }
}
