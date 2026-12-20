package com.kept.civic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.AuthorLink
import com.kept.civic.data.AuthorProfile
import com.kept.civic.data.AuthorProfiles
import com.kept.civic.model.formatShortDate
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace

/**
 * A contributor's public page: what they published, the sources that were accepted, their
 * corrections, Kept Points and everything else they added. Public name only.
 */
@Composable
fun AuthorProfileScreen(
    profile: AuthorProfile,
    isYou: Boolean,
    onBack: () -> Unit,
    onOpen: (AuthorLink) -> Unit,
) {
    var tab by rememberSaveable(profile.uid) { mutableIntStateOf(0) }
    val tabs = listOf(
        "Reports" to profile.reports.size,
        "Investigations" to profile.investigations.size + profile.storyResearch.size,
        "Sources" to profile.acceptedSources.size,
        "Corrections" to profile.corrections.size,
        "Activity" to profile.activity.size,
    )

    FullScreenPage(onBack = onBack) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.l),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.l)) {
                        Avatar(profile.name, size = 64.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(profile.name, style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
                            MetaText(
                                buildString {
                                    append(if (isYou) "Your public page" else "Kept contributor")
                                    if (profile.since.isNotBlank()) append(" · since ${formatShortDate(profile.since)}")
                                },
                                maxLines = 1,
                            )
                        }
                    }
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                        Stat("Published", profile.publishedCount, Modifier.weight(1f).fillMaxHeight())
                        Stat("Sources", profile.acceptedSources.size, Modifier.weight(1f).fillMaxHeight())
                        Stat("Kept Points", profile.scores.points, Modifier.weight(1f).fillMaxHeight())
                    }
                    ReputationCard(profile.scores)
                }
            }
            item {
                PillTabs(
                    labels = tabs.map { (label, n) -> if (n > 0) "$label $n" else label },
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.padding(top = KeptSpace.xl, bottom = KeptSpace.m),
                )
            }
            when (tab) {
                0 -> {
                    if (profile.reports.isEmpty()) item { TabEmpty("No published news, updates, opinion or fact checks yet.") }
                    items(profile.reports, key = { "r:${it.id}" }) { post ->
                        NewsCard(post, onClick = { onOpen(AuthorLink.Report(post.id)) }, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp))
                    }
                }
                1 -> {
                    if (profile.investigations.isEmpty() && profile.storyResearch.isEmpty()) {
                        item { TabEmpty("No investigations or story research yet.") }
                    }
                    items(profile.investigations, key = { "i:${it.id}" }) { post ->
                        NewsCard(post, onClick = { onOpen(AuthorLink.Report(post.id)) }, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp))
                    }
                    if (profile.storyResearch.isNotEmpty()) {
                        item {
                            FieldLabel(
                                "Research added to Kept stories",
                                modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, top = KeptSpace.l, bottom = 4.dp),
                            )
                        }
                        items(profile.storyResearch, key = { "s:${it.id}" }) { r ->
                            KeptCard(
                                onClick = { onOpen(AuthorLink.Story(r.promiseId)) },
                                modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp),
                            ) {
                                MetaText("${r.contributionType.label} · ${formatShortDate(r.createdAt)}", maxLines = 1)
                                Text(r.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                2 -> {
                    if (profile.acceptedSources.isEmpty()) item { TabEmpty("No reviewed sources accepted yet. Moderators review what people add to stories and reports.") }
                    items(profile.acceptedSources) { s ->
                        RowItem(over = "${s.outcome.label} · ${formatShortDate(s.at)}", title = s.title, detail = s.reason, onClick = null)
                    }
                }
                3 -> {
                    item {
                        MetaText(
                            "Corrections are part of good reporting. They stay on the record for good.",
                            maxLines = 2,
                            modifier = Modifier.padding(start = KeptSpace.screen, end = KeptSpace.screen, bottom = KeptSpace.s),
                        )
                    }
                    if (profile.corrections.isEmpty()) item { TabEmpty("No corrections.") }
                    items(profile.corrections) { c ->
                        RowItem(
                            over = "${c.kind} · ${formatShortDate(c.at)}",
                            title = c.text,
                            detail = c.about.takeIf { it.isNotBlank() }?.let { "On “$it”" }.orEmpty(),
                            onClick = c.link?.let { link -> { onOpen(link) } },
                        )
                    }
                }
                else -> {
                    if (profile.activity.isEmpty()) item { TabEmpty("Nothing public yet.") }
                    items(profile.activity.take(100)) { a ->
                        RowItem(
                            over = "${a.label} · ${formatShortDate(a.at)}",
                            title = a.title.ifBlank { "Removed or private item" },
                            detail = "",
                            onClick = a.link?.let { link -> { onOpen(link) } },
                        )
                    }
                }
            }
            item {
                MetaText(
                    AuthorProfiles.PRIVACY_NOTE,
                    maxLines = 3,
                    modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = KeptSpace.xl),
                )
            }
            item { Spacer(Modifier.navigationBarsPadding().height(KeptSpace.xl)) }
        }
        PageTopBar(
            onBack = onBack,
            modifier = Modifier
                .background(KeptColors.Canvas)
                .statusBarsPadding(),
        )
    }
}

@Composable
private fun Stat(label: String, value: Int, modifier: Modifier = Modifier) {
    KeptCard(modifier = modifier, padding = KeptSpace.m, spacing = 2.dp) {
        Text("%,d".format(value), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = KeptColors.InkPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = KeptColors.InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TabEmpty(text: String) {
    EmptyNote(text, modifier = Modifier.padding(horizontal = KeptSpace.screen))
}

@Composable
private fun RowItem(over: String, title: String, detail: String, onClick: (() -> Unit)?) {
    KeptCard(onClick = onClick, modifier = Modifier.padding(horizontal = KeptSpace.screen, vertical = 6.dp)) {
        MetaText(over, maxLines = 1)
        Text(title, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkPrimary, maxLines = 4, overflow = TextOverflow.Ellipsis)
        if (detail.isNotBlank()) MetaText(detail, maxLines = 2)
    }
}
