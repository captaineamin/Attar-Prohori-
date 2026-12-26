package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attarprohori.shared.WebsiteCategoryCatalog
import com.attarprohori.shared.WebsiteCategorySpec

/**
 * Expandable 5-category website blocker card (Social, Meta, Messaging, Search Engines, News)
 * driven by the shared Kotlin Multiplatform WebsiteCategoryCatalog.
 * Enforced live inside LocalShieldVpnService and Safe Browser.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebsiteCategoriesCard(
    blockedCategories: Set<String>,
    enabled: Boolean = true,
    onToggleCategory: (categoryId: String, blocked: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val expandedMap = remember {
        mutableStateMapOf<String, Boolean>().apply {
            WebsiteCategoryCatalog.ALL_CATEGORIES.forEach { cat ->
                this[cat.id] = cat.id == "social"
            }
        }
    }
    val blockedCount = remember(blockedCategories) {
        WebsiteCategoryCatalog.ALL_CATEGORIES.count { it.id in blockedCategories }
    }
    val domainCount = remember(blockedCategories) {
        WebsiteCategoryCatalog.expandDomainsForCategories(blockedCategories).size
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("website_categories_card"),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Website Categories",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = if (blockedCount == 0) {
                                "Tap a toggle to block entire site groups"
                            } else {
                                "$blockedCount categories active · $domainCount domains blocked"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            WebsiteCategoryCatalog.ALL_CATEGORIES.forEachIndexed { index, category ->
                val isBlocked = category.id in blockedCategories
                val isExpanded = expandedMap[category.id] == true
                CategoryRow(
                    category = category,
                    isBlocked = isBlocked,
                    isExpanded = isExpanded,
                    enabled = enabled,
                    onToggleExpand = { expandedMap[category.id] = !isExpanded },
                    onToggleBlock = { checked -> onToggleCategory(category.id, checked) }
                )
                if (index < WebsiteCategoryCatalog.ALL_CATEGORIES.lastIndex) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryRow(
    category: WebsiteCategorySpec,
    isBlocked: Boolean,
    isExpanded: Boolean,
    enabled: Boolean,
    onToggleExpand: () -> Unit,
    onToggleBlock: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 6.dp)
                .testTag("web_cat_row_${category.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse ${category.title}" else "Expand ${category.title}",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                TextButton(
                    onClick = onToggleExpand,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("web_cat_view_all_${category.id}")
                ) {
                    Text(
                        text = if (isExpanded) "Hide Domains" else "View All (${category.domains.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.primary
                    )
                }
            }
            Switch(
                checked = isBlocked,
                enabled = enabled,
                onCheckedChange = onToggleBlock,
                modifier = Modifier.testTag("web_cat_switch_${category.id}")
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp, end = 4.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                category.domains.forEach { domain ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isBlocked) {
                            cs.errorContainer.copy(alpha = 0.65f)
                        } else {
                            cs.surfaceContainerLow
                        },
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = domain,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBlocked) cs.onErrorContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
