package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.components.PureVegBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SmashingAmber
import com.example.ui.theme.SmashingAmberInk
import com.example.ui.theme.SmashingCharcoal
import com.example.ui.theme.SmashingGoldOnDark
import com.example.ui.theme.SmashingGreen
import com.example.ui.theme.SmashingGreenSoft
import com.example.ui.theme.SmashingOnCharcoal
import com.example.ui.theme.SmashingPurple
import com.example.ui.theme.SmashingPurpleSoft
import com.example.ui.viewmodel.AppMode
import com.example.util.AppIconOption

@Composable
fun EnvironmentSelectorScreen(
    selectedIconId: String,
    onSelectMode: (AppMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIcon = AppIconOption.fromId(selectedIconId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SmashingCharcoal)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand Icon Preview
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(2.dp, SmashingAmber),
                shadowElevation = 10.dp,
                modifier = Modifier.size(92.dp)
            ) {
                Image(
                    painter = painterResource(id = activeIcon.previewRes),
                    contentDescription = "Smashing Burger icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Smashing Burger",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = SmashingOnCharcoal
                )
                PureVegBadge()
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Choose workspace mode before opening",
                style = MaterialTheme.typography.bodyMedium,
                color = SmashingGoldOnDark
            )

            Spacer(modifier = Modifier.height(28.dp))

            // LIVE MODE CARD
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                border = BorderStroke(2.dp, SmashingAmber),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMode(AppMode.LIVE) }
                    .testTag("select_live_mode_card")
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SmashingGreenSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = SmashingGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Live App",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SmashingAmberInk
                                )
                                StatusPill("PRODUCTION", SmashingGreenSoft, SmashingGreen)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SmashingAmber),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.ArrowForward,
                                contentDescription = "Open Live App",
                                tint = SmashingAmberInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Real customer orders, inventory deductions, staff salaries, and live Google Sheets sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SmashingAmberInk.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = SmashingGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Connected to production database",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SmashingGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // TESTING SANDBOX CARD
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                border = BorderStroke(2.dp, SmashingPurple),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMode(AppMode.TESTING) }
                    .testTag("select_testing_mode_card")
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SmashingPurpleSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = SmashingPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Testing Version",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SmashingAmberInk
                                )
                                StatusPill("SAFE SANDBOX", SmashingPurpleSoft, SmashingPurple)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SmashingPurpleSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.ArrowForward,
                                contentDescription = "Open Testing Version",
                                tint = SmashingPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Try new menu items, images, prices, orders, or features safely with isolated practice data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SmashingAmberInk.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = SmashingPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ZERO impact on Google Sheets or Live database",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SmashingPurple
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "v${BuildConfig.VERSION_NAME} • You can switch modes anytime from inside the app",
                style = MaterialTheme.typography.labelSmall,
                color = SmashingOnCharcoal.copy(alpha = 0.65f)
            )
        }
    }
}
