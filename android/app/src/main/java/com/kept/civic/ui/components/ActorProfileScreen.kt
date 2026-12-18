package com.kept.civic.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.CoverageAnalysis
import com.kept.civic.data.HubEntry
import com.kept.civic.data.HubEntryKind
import com.kept.civic.data.HubGroup
import com.kept.civic.data.ProfileHub
import com.kept.civic.data.ProfileHubData
import com.kept.civic.model.ActorInvolvement
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.GraphNodeKind
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.PoliticianBio
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.RelationshipEdge
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

enum class ProfileTab(val label: String) {
    OVERVIEW("Overview"),
    PROMISES("Promises"),
    TIMELINE("Timeline"),
    STATEMENTS("Statements"),
    RECORD("Record"),
    CONNECTIONS("Connections"),
    ABOUT("About"),
}

/**
 * A person or organization's hub: what they promised and where each promise stands, everything
 * that happened on a timeline, their statements and responses, their record, who they're
 * connected to and the sources behind it all. Facts and sources only; nobody gets a score.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActorProfileScreen(
    actorName: String,
    bio: PoliticianBio?,
    involvements: List<ActorInvolvement>,
    relationshipEdges: List<RelationshipEdge>,
    politicianRecords: List<PoliticianRecord>,
    hub: ProfileHubData,
    currentUserId: String?,
    onBack: () -> Unit,
    onExploreActor: (nextActorName: String) -> Unit,
    onSelectStory: (promiseId: String) -> Unit,
    onAddPoliticianRecord: suspend (
        entryType: PoliticianRecordType,
        title: String,
        metaLabel: String,
        summary: String,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        promiseId: String,
    ) -> Boolean,
    onDeletePoliticianRecord: (String) -> Unit,
    previewTab: ProfileTab? = null,
) {
    val context = LocalContext.current
    var tab by remember(actorName) { mutableStateOf(previewTab ?: ProfileTab.OVERVIEW) }
    var formType by remember(actorName) { mutableStateOf<PoliticianRecordType?>(null) }
    var statusFilter by remember(actorName) { mutableStateOf<PromiseStatus?>(null) }
    var timelineFilter by remember(actorName) { mutableStateOf<HubGroup?>(null) }
    fun toggleForm(type: PoliticianRecordType) {
        formType = if (formType == type) null else type
    }
    fun open(next: ProfileTab) {
        tab = next
        formType = null
    }

    val promisesMade = remember(involvements) {
        involvements.filter { it.actor.roleType == ActorRoleType.PROMISOR }.distinctBy { it.promise.id }
    }
    val otherStories = remember(involvements) {
        val made = promisesMade.map { it.promise.id }.toSet()
        involvements.filter { it.promise.id !in made }.distinctBy { it.promise.id }
    }
    val promiseChoices = remember(involvements) { involvements.map { it.promise }.distinctBy { it.id } }
    val communityAbout = remember(politicianRecords) {
        politicianRecords.filter { it.entryType == PoliticianRecordType.OFFICE_HISTORY || it.entryType == PoliticianRecordType.POSITION }
    }
    val votes = remember(hub) { hub.timeline.filter { it.kind == HubEntryKind.VOTE } }
    val people = remember(relationshipEdges) { relationshipEdges.filter { it.targetKind != GraphNodeKind.PROMISE } }
    fun canDelete(rec: PoliticianRecord) = !rec.isSeedFallback && currentUserId != null && currentUserId == rec.ownerId
    fun deleteFor(entry: HubEntry): (() -> Unit)? =
        entry.record?.takeIf { canDelete(it) }?.let { rec -> { onDeletePoliticianRecord(rec.id) } }

    val listState = remember(actorName) { LazyListState() }
    // The bar turns solid as soon as the page moves, so the name and photo never slide under
    // the back button; the name joins the bar once the big one has scrolled away.
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 } }
    val density = LocalDensity.current
    val titleThresholdPx = with(density) { 150.dp.roundToPx() }
    val collapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > titleThresholdPx }
    }

    @Composable
    fun RecordForm() {
        val type = formType ?: return
        AddPoliticianRecordForm(
            actorName = actorName,
            initialType = type,
            promises = promiseChoices,
            isSignedIn = currentUserId != null,
            onClose = { formType = null },
            onSubmit = { t, title, meta, summary, url, srcTitle, domain, promiseId ->
                onAddPoliticianRecord(t, title, meta, summary, url, srcTitle, domain, promiseId).also { if (it) formType = null }
            },
        )
    }

    @Composable
    fun Words(entry: HubEntry) = WordsCard(
        entry = entry,
        onOpenSource = { context.openUrl(entry.sourceUrl) },
        onOpenPromise = onSelectStory,
        onDelete = deleteFor(entry),
    )

    FullScreenPage(onBack = onBack) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 68.dp, start = KeptSpace.screen, end = KeptSpace.screen),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.m),
                ) {
                    Avatar(name = actorName, size = 72.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(actorName, style = MaterialTheme.typography.headlineMedium, color = KeptColors.InkPrimary)
                        val subtitle = listOfNotNull(
                            bio?.currentOffice,
                            bio?.party?.takeIf { it.isNotBlank() },
                            bio?.jurisdiction?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        if (subtitle.isNotBlank()) {
                            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkSecondary)
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(KeptSpace.l),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Stat(promisesMade.size, if (promisesMade.size == 1) "promise" else "promises") { open(ProfileTab.PROMISES) }
                        Stat(people.size, if (people.size == 1) "connection" else "connections") { open(ProfileTab.CONNECTIONS) }
                        Stat(hub.sources.size, if (hub.sources.size == 1) "source" else "sources", null)
                    }
                }
            }
            item(key = "tabs") {
                PillTabs(
                    labels = ProfileTab.entries.map { it.label },
                    selectedIndex = tab.ordinal,
                    onSelect = { open(ProfileTab.entries[it]) },
                    modifier = Modifier.padding(top = KeptSpace.xl, bottom = KeptSpace.s),
                )
            }
            item(key = "content-${tab.name}") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KeptSpace.screen)
                        .padding(top = KeptSpace.m, bottom = KeptSpace.xxl)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(KeptSpace.l),
                ) {
                    when (tab) {
                        ProfileTab.OVERVIEW -> {
                            if (bio != null) {
                                Text(
                                    bio.biography,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KeptColors.InkSecondary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { open(ProfileTab.ABOUT) },
                                )
                            }
                            PromiseRecordCard(hub.statusCounts, onOpenStatus = { statusFilter = it; open(ProfileTab.PROMISES) })

                            val latest = hub.timeline.filter { it.sortKey > 0 }.take(3)
                            if (latest.isNotEmpty()) {
                                SectionHeader("Latest", actionLabel = "Timeline", actionIcon = null, onAction = { open(ProfileTab.TIMELINE) })
                                Column {
                                    latest.forEachIndexed { i, e ->
                                        HubTimelineRow(
                                            entry = e,
                                            isLast = i == latest.lastIndex,
                                            showPromise = true,
                                            onOpenSource = { context.openUrl(e.sourceUrl) },
                                            onOpenPromise = onSelectStory,
                                        )
                                    }
                                }
                            }

                            SectionHeader("In their words", actionLabel = "All", actionIcon = null, onAction = { open(ProfileTab.STATEMENTS) })
                            val words = hub.responses.firstOrNull() ?: hub.statements.firstOrNull()
                            if (words != null) Words(words) else EmptyNote("No statements or responses yet.")

                            if (people.isNotEmpty()) {
                                SectionHeader("Connected to", actionLabel = "Web", actionIcon = null, onAction = { open(ProfileTab.CONNECTIONS) })
                                KeptCard(padding = 0.dp, spacing = 0.dp) {
                                    people.take(4).forEachIndexed { i, edge ->
                                        if (i > 0) Hairline(Modifier.padding(start = 68.dp))
                                        ConnectionPreviewRow(edge, onClick = { onExploreActor(edge.targetName) })
                                    }
                                }
                            }

                            if (hub.sources.isNotEmpty()) {
                                KeptPerspectiveCard(
                                    counts = CoverageAnalysis.perspectiveCounts(hub.sources),
                                    title = "Sources behind this profile",
                                    subtitle = "${hub.sources.size} sources across their promises and record. Labels describe outlets, not articles.",
                                )
                            }
                            MetaText("Facts and sources only. Kept doesn't score people.", maxLines = 2)
                        }

                        ProfileTab.PROMISES -> {
                            ChoiceChips(
                                options = listOf<PromiseStatus?>(null) + ProfileHub.STATUS_ORDER,
                                selected = statusFilter,
                                label = { s -> if (s == null) "All ${promisesMade.size}" else "${s.label} ${hub.statusCounts[s] ?: 0}" },
                                onSelect = { statusFilter = it },
                                leading = { s -> if (s != null) StatusDot(s, size = 7.dp) },
                            )
                            val shown = promisesMade.filter { statusFilter == null || it.effectiveStatus == statusFilter }
                            SectionHeader("Promises made")
                            if (shown.isEmpty()) {
                                EmptyNote(statusFilter?.let { "No promises marked ${it.label.lowercase()}." } ?: "No promises logged yet.")
                            }
                            shown.forEach { item -> InvolvementRow(item, onClick = { onSelectStory(item.promise.id) }) }
                            if (otherStories.isNotEmpty() && statusFilter == null) {
                                Spacer(Modifier.height(KeptSpace.s))
                                SectionHeader("Also involved in")
                                otherStories.forEach { item -> InvolvementRow(item, onClick = { onSelectStory(item.promise.id) }) }
                            }
                        }

                        ProfileTab.TIMELINE -> {
                            ChoiceChips(
                                options = listOf<HubGroup?>(null) + HubGroup.entries,
                                selected = timelineFilter,
                                label = { it?.label ?: "All" },
                                onSelect = { timelineFilter = it },
                            )
                            val shown = hub.timeline.filter { timelineFilter == null || it.kind.group == timelineFilter }
                            if (shown.isEmpty()) EmptyNote("Nothing here yet.")
                            shown.groupBy { if (it.sortKey > 0) it.year.toString() else "Undated" }.forEach { (year, list) ->
                                Text(year, style = MaterialTheme.typography.titleLarge, color = KeptColors.InkPrimary)
                                Column {
                                    list.forEachIndexed { i, e ->
                                        HubTimelineRow(
                                            entry = e,
                                            isLast = i == list.lastIndex,
                                            showPromise = true,
                                            onOpenSource = { context.openUrl(e.sourceUrl) },
                                            onOpenPromise = onSelectStory,
                                            onDelete = deleteFor(e),
                                        )
                                    }
                                }
                            }
                            MetaText(
                                "Built from their promises' timelines and status checks, their statements and their record. Every line links to its source.",
                                maxLines = 3,
                            )
                        }

                        ProfileTab.STATEMENTS -> {
                            SectionHeader("Responses", actionLabel = "Add", onAction = { toggleForm(PoliticianRecordType.RESPONSE) })
                            AnimatedVisibility(formType == PoliticianRecordType.RESPONSE) { RecordForm() }
                            if (hub.responses.isEmpty()) {
                                EmptyNote("No responses yet. When they answer a question, a challenge or a status check, add it with a source.")
                            }
                            hub.responses.forEach { Words(it) }

                            Spacer(Modifier.height(KeptSpace.s))
                            SectionHeader("Statements and videos", actionLabel = "Add", onAction = { toggleForm(PoliticianRecordType.PUBLIC_STATEMENT) })
                            AnimatedVisibility(formType == PoliticianRecordType.PUBLIC_STATEMENT) { RecordForm() }
                            if (hub.statements.isEmpty()) EmptyNote("No statements yet.")
                            hub.statements.forEach { Words(it) }
                        }

                        ProfileTab.RECORD -> {
                            SectionHeader("Votes & laws", actionLabel = "Add", onAction = { toggleForm(PoliticianRecordType.VOTE_RECORD) })
                            AnimatedVisibility(formType == PoliticianRecordType.VOTE_RECORD) { RecordForm() }
                            if (votes.isEmpty()) EmptyNote("No votes or signed bills yet.")
                            votes.forEach { e ->
                                val rec = e.record ?: return@forEach
                                PoliticianRecordCard(
                                    record = rec,
                                    promiseTitle = e.promiseTitle,
                                    canDelete = canDelete(rec),
                                    onOpen = { context.openUrl(rec.sourceUrl) },
                                    onOpenPromise = { e.promiseId?.let(onSelectStory) },
                                    onDelete = { onDeletePoliticianRecord(rec.id) },
                                )
                            }
                        }

                        ProfileTab.CONNECTIONS -> PoliticalRelationshipMap(
                            centerName = actorName,
                            edges = relationshipEdges,
                            onExploreActor = onExploreActor,
                            onOpenPromise = onSelectStory,
                        )

                        ProfileTab.ABOUT -> {
                            if (bio != null) {
                                Text(bio.biography, style = MaterialTheme.typography.bodyLarge, color = KeptColors.InkSecondary)
                                SourceLink(domain = bio.sourceDomain, title = bio.sourceTitle, onClick = { context.openUrl(bio.sourceUrl) })
                                if (bio.offices.isNotEmpty()) {
                                    SectionHeader("Offices")
                                    KeptCard(padding = 0.dp, spacing = 0.dp) {
                                        bio.offices.forEachIndexed { idx, office ->
                                            if (idx > 0) Hairline(Modifier.padding(horizontal = KeptSpace.l))
                                            Row(
                                                modifier = Modifier.padding(horizontal = KeptSpace.l, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(office.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                                                    MetaText(office.period)
                                                }
                                                if (office.isCurrent) {
                                                    Text(
                                                        "Current",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = KeptColors.Accent,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (bio.positions.isNotEmpty()) {
                                    SectionHeader("Positions")
                                    Column(verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                                        bio.positions.forEach { pos ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    Modifier
                                                        .padding(top = 8.dp)
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(KeptColors.InkMuted),
                                                )
                                                Text(pos, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkSecondary)
                                            }
                                        }
                                    }
                                }
                            } else {
                                EmptyNote("No biography yet. Add offices held or positions with a source.")
                            }
                            SectionHeader(
                                "Added by the community",
                                actionLabel = "Add",
                                onAction = { toggleForm(PoliticianRecordType.OFFICE_HISTORY) },
                            )
                            AnimatedVisibility(formType == PoliticianRecordType.OFFICE_HISTORY || formType == PoliticianRecordType.POSITION) {
                                RecordForm()
                            }
                            if (communityAbout.isEmpty()) EmptyNote("Nothing added yet.")
                            communityAbout.forEach { rec ->
                                PoliticianRecordCard(rec, null, canDelete(rec), onOpen = { context.openUrl(rec.sourceUrl) }, onOpenPromise = {}, onDelete = { onDeletePoliticianRecord(rec.id) })
                            }
                            MetaText("Facts and sources only. Kept doesn't score people.", maxLines = 2)
                        }
                    }
                }
            }
        }

        PageTopBar(
            onBack = onBack,
            title = if (collapsed) actorName else null,
            modifier = Modifier
                .background(if (scrolled) KeptColors.Canvas else Color.Transparent)
                .statusBarsPadding(),
        )
    }
}

@Composable
private fun Stat(value: Int, label: String, onClick: (() -> Unit)?) {
    Row(
        modifier = if (onClick != null) Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick) else Modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, color = KeptColors.InkPrimary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkMuted)
    }
}

@Composable
private fun InvolvementRow(item: ActorInvolvement, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
    ) {
        PromiseImage(
            promise = item.promise,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusDot(item.effectiveStatus, size = 7.dp)
                Text(item.actor.roleType.label, style = MaterialTheme.typography.labelSmall, color = item.actor.roleType.badgeColor())
                MetaText("· ${item.promise.location}")
            }
            Text(
                item.promise.title,
                style = MaterialTheme.typography.titleSmall,
                color = KeptColors.InkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = KeptColors.InkMuted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PoliticianRecordCard(
    record: PoliticianRecord,
    promiseTitle: String?,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onOpenPromise: () -> Unit,
    onDelete: () -> Unit,
) {
    val icon = when (record.entryType) {
        PoliticianRecordType.VOTE_RECORD -> Icons.Outlined.Gavel
        PoliticianRecordType.PUBLIC_STATEMENT -> Icons.Outlined.RecordVoiceOver
        PoliticianRecordType.RESPONSE -> Icons.AutoMirrored.Outlined.Reply
        PoliticianRecordType.OFFICE_HISTORY -> Icons.Outlined.WorkHistory
        PoliticianRecordType.POSITION -> Icons.Outlined.Info
    }
    KeptCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = KeptColors.InkSecondary, modifier = Modifier.size(16.dp))
            MetaText(record.metaLabel, modifier = Modifier.weight(1f))
            if (canDelete) DeleteIconButton("Remove record", onDelete)
        }
        Text(record.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        Text(record.summary, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
        if (promiseTitle != null) PromiseLink(promiseTitle, onClick = onOpenPromise)
        SourceLink(domain = record.sourceDomain, title = record.sourceTitle, onClick = onOpen)
    }
}

@Composable
private fun AddPoliticianRecordForm(
    actorName: String,
    initialType: PoliticianRecordType,
    promises: List<CivicPromise>,
    isSignedIn: Boolean,
    onClose: () -> Unit,
    onSubmit: suspend (PoliticianRecordType, String, String, String, String, String, String, String) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    val types = when (initialType) {
        PoliticianRecordType.OFFICE_HISTORY, PoliticianRecordType.POSITION ->
            listOf(PoliticianRecordType.OFFICE_HISTORY, PoliticianRecordType.POSITION)
        PoliticianRecordType.RESPONSE, PoliticianRecordType.PUBLIC_STATEMENT ->
            listOf(PoliticianRecordType.RESPONSE, PoliticianRecordType.PUBLIC_STATEMENT)
        else -> listOf(initialType)
    }
    var entryType by remember(initialType) { mutableStateOf(initialType) }
    var promiseId by remember { mutableStateOf<String?>(null) }
    val canLink = entryType != PoliticianRecordType.OFFICE_HISTORY && entryType != PoliticianRecordType.POSITION
    var title by remember { mutableStateOf("") }
    var metaLabel by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    InlineForm(title = "Add to $actorName's record", onClose = onClose) {
        if (types.size > 1) {
            ChoiceChips(options = types, selected = entryType, label = { it.label }, onSelect = { entryType = it })
        }
        KeptTextField(
            value = title,
            onValueChange = { if (it.length <= 140) title = it },
            label = when (entryType) {
                PoliticianRecordType.VOTE_RECORD -> "Bill or vote"
                PoliticianRecordType.PUBLIC_STATEMENT -> "What they said"
                PoliticianRecordType.RESPONSE -> "What they said in response"
                PoliticianRecordType.OFFICE_HISTORY -> "Office"
                PoliticianRecordType.POSITION -> "Position"
            },
        )
        KeptTextField(
            value = metaLabel,
            onValueChange = { if (it.length <= 100) metaLabel = it },
            label = "When / how",
            placeholder = when (entryType) {
                PoliticianRecordType.VOTE_RECORD -> "e.g. Voted yes · Roll call #42"
                PoliticianRecordType.OFFICE_HISTORY -> "e.g. 2018–2022"
                PoliticianRecordType.RESPONSE -> "e.g. Press conference · Mar 2026"
                else -> "e.g. Mar 2026"
            },
        )
        KeptTextField(
            value = summary,
            onValueChange = { if (it.length <= 400) summary = it },
            label = if (entryType == PoliticianRecordType.RESPONSE) "What they were responding to" else "Summary",
            singleLine = false,
            minLines = 2,
        )
        if (canLink && promises.isNotEmpty()) {
            FieldLabel("About which promise? (optional)")
            ChoiceChips(
                options = listOf<String?>(null) + promises.map { it.id },
                selected = promiseId,
                label = { id -> promises.firstOrNull { it.id == id }?.title?.fit(40) ?: "None" },
                onSelect = { promiseId = it },
            )
        }
        SourceFields(sourceUrl, { sourceUrl = it }, sourceTitle, { sourceTitle = it }, onArticle = { a ->
            if (title.isBlank()) title = a.title.fit(140)
            if (metaLabel.isBlank()) metaLabel = listOf(a.siteName, a.publishedLabel).filter { it.isNotBlank() }.joinToString(" · ").fit(100)
            if (summary.isBlank()) summary = a.description.fit(400)
        })
        FormError(error)
        PrimaryButton(
            text = submitLabel(isSignedIn, submitting),
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val cleanTitle = title.trim()
                val cleanMeta = metaLabel.trim()
                val cleanSummary = summary.trim()
                val cleanSrcTitle = sourceTitle.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    cleanTitle.length < 5 -> "Enter a title (5–140 characters)."
                    cleanMeta.length < 2 -> "Enter when or how (2–100 characters)."
                    cleanSummary.length < 10 -> "Add a summary (10–400 characters)."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanSrcTitle.length < 3 -> "Enter a source title (3–140 characters)."
                    else -> null
                }
                if (error == null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        val link = if (canLink) promiseId.orEmpty() else ""
                        val ok = onSubmit(entryType, cleanTitle, cleanMeta, cleanSummary, validated.url, cleanSrcTitle, validated.domain, link)
                        submitting = false
                        if (ok) {
                            title = ""; metaLabel = ""; summary = ""; sourceUrl = ""; sourceTitle = ""; promiseId = null
                        }
                    }
                }
            },
        )
    }
}
