package com.bentolauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bentolauncher.data.SystemStatus
import com.bentolauncher.data.UsageTracker
import com.bentolauncher.model.CurrencySnapshot
import com.bentolauncher.model.WeatherSnapshot
import com.bentolauncher.ui.theme.bentoGlassTile

@Composable
fun BentoHeader(
    status: SystemStatus,
    userName: String,
    use24HourClock: Boolean,
    showWeatherStrip: Boolean,
    weatherCity: String,
    weather: WeatherSnapshot?,
    showCurrencyStrip: Boolean,
    baseCurrency: String,
    currency: CurrencySnapshot?,
    hasUsagePermission: Boolean,
    dynamicUsageRanking: Boolean,
    dismissUsageBanner: Boolean,
    totalScreenTimeTodayMs: Long,
    glassOpacity: Float,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onWeatherClick: () -> Unit,
    onCurrencyClick: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onDismissUsageBanner: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = status.greeting(userName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = status.formattedDateUpper,
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDateClick)
                        .padding(vertical = 2.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(36.dp)
                    .bentoGlassTile(opacity = glassOpacity, shape = RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Customize launcher",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Signature DotGothic16 digital clock — tapping opens Alarms / Clock
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClockClick)
                    .padding(end = 10.dp, top = 2.dp, bottom = 2.dp)
            ) {
                Text(
                    text = if (use24HourClock) status.formattedTime24h else status.formattedTime12h,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                if (!use24HourClock) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = status.amPm,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (hasUsagePermission && totalScreenTimeTodayMs > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueryStats,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = UsageTracker.formatUsageDuration(totalScreenTimeTodayMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Single-line Weather + Divider + Battery Strip (Android Police Bento layout)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showWeatherStrip) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onWeatherClick)
                        .padding(vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = "Weather",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = weather?.summaryLine ?: "Weather · $weatherCity",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = if (dynamicUsageRanking) "Bento · Adaptive" else "Bento · Pinned",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f)
                )
            }

            HorizontalDivider(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                thickness = 1.dp,
                color = Color.White.copy(alpha = 0.18f)
            )

            Icon(
                imageVector = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = "Battery",
                tint = if (status.isCharging) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "${status.batteryPercent}%",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.90f)
            )
        }

        // Live Hourly Currency Converter Strip (1 Base -> 4 target currencies, tap opens Google converter)
        if (showCurrencyStrip) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoGlassTile(
                        opacity = glassOpacity,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(onClick = onCurrencyClick)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CurrencyExchange,
                    contentDescription = "Currency converter",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "1 ${currency?.baseCurrency ?: baseCurrency}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )

                val items = currency?.items.orEmpty()
                if (items.isNotEmpty()) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEach { item ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = item.code,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = Color.White.copy(alpha = 0.58f),
                                    maxLines = 1
                                )
                                Text(
                                    text = item.formattedValue,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Tap to open converter · hourly rates",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Optional compact prompt to unlock hourly usage-based Bento auto-sizing
        if (dynamicUsageRanking && !hasUsagePermission && !dismissUsageBanner) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoGlassTile(
                        opacity = glassOpacity,
                        shape = RoundedCornerShape(16.dp),
                        accentHighlight = true
                    )
                    .clickable(onClick = onRequestUsageAccess)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueryStats,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable usage-based Bento sizing",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Auto-promotes your top 2 apps hourly (resets 4 AM)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    IconButton(
                        onClick = onDismissUsageBanner,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
