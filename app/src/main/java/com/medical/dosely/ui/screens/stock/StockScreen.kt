package com.medical.dosely.ui.screens.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.components.NotificationsSheet
import com.medical.dosely.ui.components.PillIcon
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import com.medical.dosely.ui.theme.DoselyColors

@Composable
fun StockScreen(
    state: StockState,
    onOpen: (StockItem) -> Unit,
    onAdd: () -> Unit,
    onNavigate: (DoselyDestination) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(StockFilter.All) }
    var showNotifications by remember { mutableStateOf(false) }
    var readIds by remember { mutableStateOf(setOf<String>()) }

    val notifications = remember(state, readIds) {
        state.items.filter { it.low }.map {
            NotificationUI(
                id = "low-${it.id}",
                type = NotificationType.LOW_STOCK,
                title = "Running low",
                message = "${it.name} has about ${it.daysLeft} days left",
                timeLabel = "Now",
                isUnread = "low-${it.id}" !in readIds
            )
        }
    }

    val visible = state.items.filter { item ->
        item.name.contains(search.trim(), ignoreCase = true) &&
                when (filter) {
                    StockFilter.All -> true
                    StockFilter.Low -> item.low
                    StockFilter.Expiring -> item.expiringSoon
                }
    }

    Scaffold(
        containerColor = DoselyColors.SecondaryText,
        bottomBar = {
            DoselyBottomNavBar(
                current = DoselyDestination.Stock,
                onNavigate = onNavigate
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = DoselyColors.Tertiary,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Add medicine"
                )
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Stock",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = DoselyColors.PrimaryText
                        )

                        Text(
                            "${state.items.size} medicines tracked",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DoselyColors.PrimaryText
                        )
                    }

                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(DoselyColors.Neutral)
                            .clickable(role = Role.Button) {
                                showNotifications = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = DoselyColors.PrimaryText
                        )

                        if (notifications.any { it.isUnread }) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 9.dp, end = 9.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(DoselyColors.Tertiary)
                            )
                        }
                    }
                }
            }

            item {
                DoselyTextField(
                    search,
                    { search = it },
                    "Search medicine",
                    "Search medicine",
                    Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        StockFilter.All to "All",
                        StockFilter.Low to "Low Stock",
                        StockFilter.Expiring to "Expiring Soon"
                    ).forEach { (value, label) ->

                        FilterChip(
                            selected = filter == value,
                            onClick = { filter = value },
                            label = {
                                Text(
                                    label,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            shape = RoundedCornerShape(22.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DoselyColors.Neutral,
                                selectedContainerColor = DoselyColors.Primary,
                                labelColor = DoselyColors.PrimaryText,
                                selectedLabelColor = DoselyColors.PrimaryText
                            ),
                            border = null
                        )
                    }
                }
            }

            if (!state.loading && visible.isEmpty()) {
                item {
                    Text(
                        if (state.items.isEmpty())
                            "No medicines yet. Tap + to add one."
                        else
                            "Nothing matches.",
                        color = DoselyColors.PrimaryText,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            }

            items(visible, key = { it.id }) {
                StockCard(it) {
                    onOpen(it)
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onDismiss = {
                showNotifications = false
            },
            onMarkAllRead = {
                readIds = readIds + notifications.map { it.id }
            },
            onSeeAll = {
                showNotifications = false
            }
        )
    }
}

@Composable
private fun StockCard(
    item: StockItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = DoselyColors.Neutral,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            PillIcon(item.shape, item.color)

            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        item.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = DoselyColors.PrimaryText,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (item.dosage.isNotBlank()) {
                        Tag(
                            item.dosage,
                            DoselyColors.SecondaryText,
                            DoselyColors.PrimaryText
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    if (item.low) {
                        Tag(
                            "Low Stock",
                            DoselyColors.Tertiary,
                            Color(0xFF2B1111)
                        )
                    } else if (item.expiringSoon) {
                        Tag(
                            "Expires ${
                                item.expiry?.month?.name
                                    ?.take(3)
                                    ?.lowercase()
                                    ?.replaceFirstChar { it.uppercase() }
                            } ${item.expiry?.year}",
                            Color(0xFFE8C45A),
                            Color(0xFF2B2000)
                        )
                    }
                }

                val left = item.daysLeft?.let {
                    " | ~$it days left"
                }.orEmpty()

                Text(
                    "${item.count?.clean() ?: "?"} ${item.unit}$left",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DoselyColors.PrimaryText
                )

                Spacer(Modifier.height(6.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(DoselyColors.SecondaryText)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(item.progress)
                            .fillMaxHeight()
                            .background(
                                if (item.low)
                                    DoselyColors.Tertiary
                                else
                                    DoselyColors.PingDark
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun Tag(
    text: String,
    background: Color,
    content: Color
) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = content,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}