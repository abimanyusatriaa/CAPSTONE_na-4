package com.example.sikumbangmadu_kader.ui.maps

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.sikumbangmadu_kader.ui.screens.maps.PersebaranWilayahScreen

@Composable
fun MapsScreen(
    onNavigateToTab: (Int) -> Unit,
    onChildDetailClick: (String) -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    PersebaranWilayahScreen(
        onNavigateToChildDetail = onChildDetailClick,
        onBackClick = onBackClick,
        onNavigateToTab = onNavigateToTab,
        modifier = modifier
    )
}
