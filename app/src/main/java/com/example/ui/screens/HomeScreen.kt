package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AppScreen
import com.example.ui.theme.ActionEmerald
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.ForestTealDark
import com.example.ui.theme.ForestTealLight

@Composable
fun HomeScreen(
    siteCount: Int,
    employeeCount: Int,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Branded company header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(ForestTealDark, ForestTeal, ForestTealLight)
                    )
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ForestTeal,
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(58.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.school_building_icon_clean),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Main 4 options (Add Designation removed per user request)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                HomeOptionCard(
                    stepNumber = "1",
                    title = stringResource(R.string.option_add_site),
                    subtitle = stringResource(R.string.option_add_site_desc),
                    badgeText = if (siteCount == 1) "1 class" else "$siteCount classes",
                    icon = Icons.Filled.Domain,
                    style = HomeCardStyle.STANDARD,
                    testTag = "home_option_add_site",
                    onClick = { onNavigate(AppScreen.ADD_SITE) }
                )
            }
            item {
                HomeOptionCard(
                    stepNumber = "2",
                    title = stringResource(R.string.option_add_employee),
                    subtitle = stringResource(R.string.option_add_employee_desc),
                    badgeText = if (employeeCount == 1) "1 name" else "$employeeCount names",
                    icon = Icons.Filled.PersonAdd,
                    style = HomeCardStyle.STANDARD,
                    testTag = "home_option_add_employee",
                    onClick = { onNavigate(AppScreen.ADD_EMPLOYEE) }
                )
            }
            item {
                Spacer(modifier = Modifier.height(4.dp))
                HomeOptionCard(
                    stepNumber = "3",
                    title = stringResource(R.string.option_mark_attendance),
                    subtitle = null,
                    badgeText = "Main",
                    icon = Icons.Filled.CalendarMonth,
                    style = HomeCardStyle.PRIMARY,
                    testTag = "home_option_mark_attendance",
                    onClick = { onNavigate(AppScreen.MARK_ATTENDANCE) }
                )
            }
            item {
                HomeOptionCard(
                    stepNumber = "4",
                    title = stringResource(R.string.option_export_excel),
                    subtitle = stringResource(R.string.option_export_excel_desc),
                    badgeText = ".xlsx",
                    icon = Icons.Filled.TableChart,
                    style = HomeCardStyle.EXCEL,
                    testTag = "home_option_export_excel",
                    onClick = { onNavigate(AppScreen.EXPORT_EXCEL) }
                )
            }
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "All data is saved offline on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private enum class HomeCardStyle {
    STANDARD, PRIMARY, EXCEL
}

@Composable
private fun HomeOptionCard(
    stepNumber: String,
    title: String,
    subtitle: String?,
    badgeText: String,
    icon: ImageVector,
    style: HomeCardStyle,
    testTag: String,
    onClick: () -> Unit
) {
    val containerColor = when (style) {
        HomeCardStyle.STANDARD -> MaterialTheme.colorScheme.surface
        HomeCardStyle.PRIMARY -> MaterialTheme.colorScheme.primary
        HomeCardStyle.EXCEL -> ActionEmerald
    }
    val contentColor = when (style) {
        HomeCardStyle.STANDARD -> MaterialTheme.colorScheme.onSurface
        HomeCardStyle.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        HomeCardStyle.EXCEL -> Color.White
    }
    val subtitleColor = when (style) {
        HomeCardStyle.STANDARD -> MaterialTheme.colorScheme.onSurfaceVariant
        HomeCardStyle.PRIMARY -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        HomeCardStyle.EXCEL -> Color.White.copy(alpha = 0.88f)
    }
    val iconBg = when (style) {
        HomeCardStyle.STANDARD -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
        HomeCardStyle.PRIMARY -> Color.White.copy(alpha = 0.16f)
        HomeCardStyle.EXCEL -> Color.White.copy(alpha = 0.18f)
    }
    val iconTint = when (style) {
        HomeCardStyle.STANDARD -> MaterialTheme.colorScheme.primary
        HomeCardStyle.PRIMARY -> Color.White
        HomeCardStyle.EXCEL -> Color.White
    }
    val badgeBg = when (style) {
        HomeCardStyle.STANDARD -> MaterialTheme.colorScheme.surfaceVariant
        HomeCardStyle.PRIMARY -> Color.White.copy(alpha = 0.2f)
        HomeCardStyle.EXCEL -> Color.White.copy(alpha = 0.2f)
    }
    val border = when (style) {
        HomeCardStyle.STANDARD -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        HomeCardStyle.PRIMARY -> null
        HomeCardStyle.EXCEL -> null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = border,
        shadowElevation = if (style == HomeCardStyle.STANDARD) 1.dp else 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(iconBg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 2
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = subtitleColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
