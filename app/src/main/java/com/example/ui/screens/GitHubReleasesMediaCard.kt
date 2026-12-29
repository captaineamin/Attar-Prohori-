package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.GitHubReleasesMediaHelper
import com.example.data.remote.GitHubReleasesMediaHelper.AssetKind
import com.example.data.remote.GitHubReleasesMediaHelper.GitHubReleaseAsset
import com.example.data.remote.GitHubReleasesMediaHelper.GitHubReleaseSummary
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import kotlinx.coroutines.launch

/**
 * Admin Motivation Studio card for picking zero-cost media assets directly from
 * a public GitHub Release (`captaineamin/Attar-Prohori-` by default).
 * Only image, audio, and video assets can be attached; APKs/executables are blocked.
 */
@Composable
internal fun GitHubReleasesMediaPickerCard(
    onAssetSelected: (GitHubReleaseAsset) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var ownerInput by remember { mutableStateOf(GitHubReleasesMediaHelper.DEFAULT_OWNER) }
    var repoInput by remember { mutableStateOf(GitHubReleasesMediaHelper.DEFAULT_REPO) }
    var tagInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var summary by remember { mutableStateOf<GitHubReleaseSummary?>(null) }
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("github_releases_media_card"),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "GitHub Releases Media",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        StatusPill(text = "0 COST", color = GuardGreen)
                    }
                    Text(
                        text = "Upload .jpg/.png/.webp, .mp3/.m4a or .mp4 to a GitHub Release & attach with one tap.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("github_releases_toggle_btn")
                ) {
                    Text(if (expanded) "Hide" else "Browse")
                }
            }

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ownerInput,
                        onValueChange = { ownerInput = it.take(60) },
                        label = { Text("Owner") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = { repoInput = it.take(80) },
                        label = { Text("Repo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it.take(60) },
                        label = { Text("Tag (blank = latest)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        enabled = !isLoading,
                        onClick = {
                            errorText = null
                            isLoading = true
                            scope.launch {
                                val res = GitHubReleasesMediaHelper.fetchReleaseAssets(
                                    owner = ownerInput,
                                    repo = repoInput,
                                    tag = tagInput.ifBlank { null }
                                )
                                isLoading = false
                                res.onSuccess {
                                    summary = it
                                }.onFailure { err ->
                                    summary = null
                                    errorText = err.message ?: "Failed to load GitHub Release assets."
                                }
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("github_releases_fetch_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isLoading) "Loading" else "Fetch")
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertRed
                    )
                }

                summary?.let { rel ->
                    val attachable = rel.assets.filter {
                        it.kind == AssetKind.IMAGE || it.kind == AssetKind.AUDIO || it.kind == AssetKind.VIDEO
                    }
                    Text(
                        text = "Release: ${rel.tagName} • ${attachable.size} media asset(s)" +
                            if (rel.skippedExecutableCount > 0) " (${rel.skippedExecutableCount} non-media skipped)" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = GuardGreen
                    )
                    if (attachable.isEmpty()) {
                        Text(
                            text = "No image, audio, or video files found in this release yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            attachable.forEach { asset ->
                                val badgeColor = when (asset.kind) {
                                    AssetKind.IMAGE -> GuardGreen
                                    AssetKind.AUDIO -> NeonPurpleSoft
                                    AssetKind.VIDEO -> NeonBlueSoft
                                    else -> AmberGoldSoft
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, cs.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatusPill(text = asset.kind.name, color = badgeColor)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = asset.name,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = cs.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = asset.sizeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = { onAssetSelected(asset) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Use", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
