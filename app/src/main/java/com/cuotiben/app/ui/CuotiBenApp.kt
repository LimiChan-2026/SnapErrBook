package com.cuotiben.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.cuotiben.app.R
import com.cuotiben.app.ui.screens.QuestionsScreen
import com.cuotiben.app.ui.screens.ReviewScreen
import com.cuotiben.app.ui.screens.ScanScreen
import com.cuotiben.app.ui.screens.SettingsScreen

private enum class Tab(@param:DrawableRes val iconRes: Int, val labelRes: Int) {
    Scan(R.drawable.ic_tab_scan, R.string.tab_scan),
    Questions(R.drawable.ic_tab_questions, R.string.tab_questions),
    Review(R.drawable.ic_tab_review, R.string.tab_review),
    Settings(R.drawable.ic_tab_settings, R.string.tab_settings),
}

@Composable
fun CuotiBenApp() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val tabs = Tab.entries

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (tabs[selected]) {
                Tab.Scan -> ScanScreen()
                Tab.Questions -> QuestionsScreen()
                Tab.Review -> ReviewScreen()
                Tab.Settings -> SettingsScreen()
            }
        }
    }
}
