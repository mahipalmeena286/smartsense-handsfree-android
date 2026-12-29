package com.smartsense.handsfree.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.smartsense.handsfree.data.InstalledAppsLoader
import com.smartsense.handsfree.data.model.AppSettings
import com.smartsense.handsfree.data.model.InstalledAppInfo
import com.smartsense.handsfree.data.model.PerAppScrollProfile
import com.smartsense.handsfree.data.model.ScrollSpeedPreset
import com.smartsense.handsfree.data.model.SmartSenseUiState
import com.smartsense.handsfree.ui.components.SectionCard
import com.smartsense.handsfree.ui.i18n.LocalStrings
import com.smartsense.handsfree.ui.theme.SmartSenseColors

@Composable
fun TargetAppsScreen(
    state: SmartSenseUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onToggleApp: (packageName: String, enabled: Boolean) -> Unit,
    onLaunchAndScroll: (packageName: String) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scroll = state.settings.scroll

    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Selected, 2=Popular

    LaunchedEffect(Unit) {
        isLoading = true
        installedApps = InstalledAppsLoader.loadLaunchableApps(context)
        isLoading = false
    }

    val filteredApps = remember(installedApps, query, filterTab, scroll.allowedPackages) {
        installedApps.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchesFilter = when (filterTab) {
                1 -> scroll.allowedPackages.contains(app.packageName)
                2 -> PerAppScrollProfile.defaultAllowedPackages.contains(app.packageName)
                else -> true
            }
            matchesQuery && matchesFilter
        }.sortedWith(
            compareByDescending<InstalledAppInfo> { scroll.allowedPackages.contains(it.packageName) }
                .thenBy { it.label.lowercase() }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = s.targetAppsTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = s.targetAppsSubtitle,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(10.dp))

        SectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.onlyWorkSelectedApps,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (scroll.restrictToSelectedApps) {
                            "${s.safeModeOnPrefix} ${scroll.allowedPackages.size} ${s.selectedAutoStopSuffix}"
                        } else {
                            s.activeInAllAppsNote
                        },
                        fontSize = 11.sp,
                        color = if (scroll.restrictToSelectedApps) SmartSenseColors.NeonGreen else SmartSenseColors.AmberWarn
                    )
                }
                Switch(
                    checked = scroll.restrictToSelectedApps,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { st ->
                            st.copy(scroll = st.scroll.copy(restrictToSelectedApps = enabled))
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SmartSenseColors.NeonGreen
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(s.searchAppsHint) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filterTab == 0,
                onClick = { filterTab = 0 },
                label = { Text("${s.tabAll} (${installedApps.size})") }
            )
            FilterChip(
                selected = filterTab == 1,
                onClick = { filterTab = 1 },
                label = {
                    val count = installedApps.count { scroll.allowedPackages.contains(it.packageName) }
                    Text("${s.tabSelected} ($count)")
                }
            )
            FilterChip(
                selected = filterTab == 2,
                onClick = { filterTab = 2 },
                label = { Text(s.tabPopular) }
            )
        }

        Spacer(Modifier.height(8.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SmartSenseColors.NeonGreen)
            }
        } else if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (filterTab == 1) s.noSelectedAppsInstalled else s.noMatchingApps,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isEnabled = scroll.allowedPackages.contains(app.packageName)
                    val profile = scroll.perAppProfiles.firstOrNull { it.packageName == app.packageName }
                    val speedFactor = profile?.speedFactor ?: scroll.speedFactor
                    val preset = ScrollSpeedPreset.fromFactor(speedFactor)

                    val iconBitmap = remember(app.packageName) {
                        runCatching {
                            InstalledAppsLoader.loadAppIcon(context, app.packageName)
                                ?.toBitmap(width = 96, height = 96)
                                ?.asImageBitmap()
                        }.getOrNull()
                    }

                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Apps, contentDescription = null)
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isEnabled) "${s.enabled} • ${s.speedLabel}: ${s.scrollPreset(preset)}" else app.packageName,
                                    fontSize = 11.sp,
                                    color = if (isEnabled) SmartSenseColors.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Switch(
                                checked = isEnabled,
                                onCheckedChange = { onToggleApp(app.packageName, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SmartSenseColors.EmeraldMid
                                )
                            )
                        }

                        if (isEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${s.scrollSpeedPrefix} ${(speedFactor * 100).toInt()}%",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = speedFactor,
                                        valueRange = 0.1f..1.0f,
                                        onValueChange = { newSpeed ->
                                            onUpdateSettings { st ->
                                                val list = st.scroll.perAppProfiles.toMutableList()
                                                val idx = list.indexOfFirst { it.packageName == app.packageName }
                                                val updated = PerAppScrollProfile(
                                                    packageName = app.packageName,
                                                    appName = app.label,
                                                    speedFactor = newSpeed,
                                                    enabled = true
                                                )
                                                if (idx >= 0) list[idx] = updated else list.add(updated)
                                                st.copy(scroll = st.scroll.copy(perAppProfiles = list))
                                            }
                                        }
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { onLaunchAndScroll(app.packageName) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SmartSenseColors.ElectricBlue)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.open, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
