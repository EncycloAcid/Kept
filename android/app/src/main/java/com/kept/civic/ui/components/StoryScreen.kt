package com.kept.civic.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kept.civic.data.CoverageAnalysis
import com.kept.civic.data.Perspective
import com.kept.civic.data.SourceAssessment
import com.kept.civic.model.ActorRoleType
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.CommunityInvestigation
import com.kept.civic.model.InvestigationType
import com.kept.civic.model.PoliticianRecord
import com.kept.civic.model.PoliticianRecordType
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.RatingDimension
import com.kept.civic.model.RelatedStoryLink
import com.kept.civic.model.SourceKeys
import com.kept.civic.model.SourceRating
import com.kept.civic.model.SourceVerification
import com.kept.civic.model.StoryActor
import com.kept.civic.model.StoryEvent
import com.kept.civic.model.StoryRecord
import com.kept.civic.model.StoryRecordType
import com.kept.civic.model.TimelineStage
import com.kept.civic.model.formatCompactUsd
import com.kept.civic.model.formatShortDate
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace

enum class StoryTab(val label: String) {
    OVERVIEW("Overview"),
    TIMELINE("Timeline"),
    PEOPLE("People"),
    MONEY("Money"),
    EVIDENCE("Evidence"),
    SOURCES("Sources"),
    COMMUNITY("Community"),
}

/** Which inline add-form is open; only one at a time keeps the page calm. */
private enum class OpenForm { NONE, ACTOR, EVENT, CLIP, LAW, FUNDING, VERIFY }

/**
 * The full story behind one promise, as a full-screen page: photo header, then six short tabs
 * (overview, timeline, people, money, evidence, community).
 */
@Composable
fun StoryScreen(
    promise: CivicPromise,
    effectiveStatus: PromiseStatus,
    actors: List<StoryActor>,
    events: List<StoryEvent>,
    records: List<StoryRecord>,
    investigations: List<CommunityInvestigation>,
    verifications: List<SourceVerification>,
    relatedStories: List<RelatedStoryLink>,
    allPromises: List<CivicPromise>,
    startInEvidence: Boolean,
    currentUserId: String?,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onMore: () -> Unit,
    onOpenActorProfile: (actorName: String) -> Unit,
    onOpenRelatedStory: (promiseId: String) -> Unit,
    onSubmitVerification: suspend (PromiseStatus, String, String, String, String) -> Boolean,
    onAddActor: suspend (String, ActorRoleType, String, String, String, String) -> Boolean,
    onAddEvent: suspend (String, TimelineStage, String, String, String, String, String) -> Boolean,
    onAddRecord: suspend (StoryRecordType, String, String, String, Long, Long, Long, Int, String, String, String, String) -> Boolean,
    onAddInvestigation: suspend (InvestigationType, String, String, String, String, String, String) -> Boolean,
    onReviseInvestigation: suspend (CommunityInvestigation, String, String, String, String, String, String) -> Boolean,
    onDeleteVerification: (String) -> Unit,
    onDeleteActor: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onDeleteInvestigation: (String) -> Unit,
    openRequest: Int = 0,
    previewTab: StoryTab? = null,
    sourceRatings: List<SourceRating> = emptyList(),
    onRateSource: (sourceUrl: String, RatingDimension, String) -> Unit = { _, _, _ -> },
    onSaveSourceOrigin: suspend (sourceUrl: String, basedOnUrl: String) -> Boolean = { _, _ -> false },
    previewSourceUrl: String? = null,
    /** Statements and responses linked to this promise from people's profiles. */
    profileWords: List<PoliticianRecord> = emptyList(),
    /** Opens this promise's Kept Archive record: then and now, removed items included. */
    onOpenArchiveRecord: () -> Unit = {},
) {
    val context = LocalContext.current
    val isSignedIn = currentUserId != null
    fun canDelete(ownerId: String, isSeed: Boolean) = !isSeed && currentUserId != null && currentUserId == ownerId

    var tab by remember(promise.id, startInEvidence, openRequest) {
        mutableStateOf(previewTab ?: if (startInEvidence) StoryTab.EVIDENCE else StoryTab.OVERVIEW)
    }
    var openForm by remember(promise.id, startInEvidence, openRequest) {
        mutableStateOf(if (startInEvidence) OpenForm.VERIFY else OpenForm.NONE)
    }
    fun toggle(form: OpenForm) {
        openForm = if (openForm == form) OpenForm.NONE else form
    }

    val clips = remember(records) {
        records.filter { it.recordType == StoryRecordType.STATEMENT || it.recordType == StoryRecordType.VIDEO }
    }
    val linkedWords = remember(profileWords, clips) {
        fun norm(t: String) = t.lowercase().filter { it.isLetterOrDigit() }.take(60)
        val shown = clips.map { norm(it.title) }.toSet()
        profileWords
            .filter { it.entryType == PoliticianRecordType.RESPONSE || it.entryType == PoliticianRecordType.PUBLIC_STATEMENT }
            .filter { norm(it.title) !in shown }
            .map { it.asLinkedWords() }
    }
    val laws = remember(records) { records.filter { it.recordType == StoryRecordType.LAW_POLICY } }
    val funding = remember(records) { records.filter { it.recordType == StoryRecordType.FUNDING } }

    val sources = remember(promise, verifications, actors, events, records, investigations) {
        CoverageAnalysis.storySources(promise, verifications, actors, events, records, investigations)
    }
    val assessments = remember(sources, sourceRatings) { CoverageAnalysis.assessAll(sources, sourceRatings) }
    val perspectiveCounts = remember(sources) { CoverageAnalysis.perspectiveCounts(sources) }
    var openSourceKey by remember(promise.id, openRequest) {
        mutableStateOf(previewSourceUrl?.let { SourceKeys.key(it) })
    }
    // Every source in the story opens its source sheet (identity + community ratings) first.
    fun showSource(url: String) {
        if (url.isBlank()) return
        val key = SourceKeys.key(url)
        if (sources.any { it.key == key }) openSourceKey = key else context.openUrl(url)
    }

    val listState = remember(promise.id) { LazyListState() }
    val collapsed by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    FullScreenPage(onBack = onBack) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "hero") {
                StoryHero(
                    promise = promise,
                    status = effectiveStatus,
                    onOpenOfficial = { onOpenActorProfile(promise.officialName) },
                )
            }
            item(key = "tabs") {
                PillTabs(
                    labels = StoryTab.entries.map { it.label },
                    selectedIndex = tab.ordinal,
                    onSelect = { tab = StoryTab.entries[it]; openForm = OpenForm.NONE },
                    modifier = Modifier.padding(top = KeptSpace.l, bottom = KeptSpace.s),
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
                        StoryTab.OVERVIEW -> OverviewTab(
                            promise = promise,
                            counts = listOf(
                                actors.size to "involved",
                                events.size to if (events.size == 1) "step" else "steps",
                                sources.size to if (sources.size == 1) "source" else "sources",
                            ),
                            relatedStories = relatedStories,
                            perspectiveCounts = perspectiveCounts,
                            onOpenSources = { tab = StoryTab.SOURCES; openForm = OpenForm.NONE },
                            onOpenSource = { showSource(promise.sourceUrl) },
                            onOpenRelatedStory = onOpenRelatedStory,
                            onOpenArchiveRecord = onOpenArchiveRecord,
                        )

                        StoryTab.TIMELINE -> {
                            SectionHeader("What was said", actionLabel = "Add", onAction = { toggle(OpenForm.CLIP) })
                            AnimatedVisibility(openForm == OpenForm.CLIP) {
                                AddRecordForm(
                                    allowedTypes = listOf(StoryRecordType.VIDEO, StoryRecordType.STATEMENT),
                                    isSignedIn = isSignedIn,
                                    onClose = { openForm = OpenForm.NONE },
                                    onSubmit = { a, b, c, d, e, f, g, h, i, j, k, l ->
                                        onAddRecord(a, b, c, d, e, f, g, h, i, j, k, l).also { if (it) openForm = OpenForm.NONE }
                                    },
                                )
                            }
                            if (clips.isEmpty() && linkedWords.isEmpty()) EmptyNote("No statements or videos yet.")
                            clips.forEach { rec ->
                                RecordCard(
                                    record = rec,
                                    canDelete = canDelete(rec.ownerId, rec.isSeedFallback),
                                    onOpen = { showSource(rec.sourceUrl) },
                                    onDelete = { onDeleteRecord(rec.id) },
                                )
                            }
                            linkedWords.forEach { entry ->
                                WordsCard(
                                    entry = entry,
                                    onOpenSource = { showSource(entry.sourceUrl) },
                                    onOpenPromise = {},
                                    onOpenSpeaker = { onOpenActorProfile(entry.speaker) },
                                )
                            }

                            Spacer(Modifier.height(KeptSpace.s))
                            SectionHeader("Timeline", actionLabel = "Add", onAction = { toggle(OpenForm.EVENT) })
                            AnimatedVisibility(openForm == OpenForm.EVENT) {
                                AddEventForm(
                                    isSignedIn = isSignedIn,
                                    onClose = { openForm = OpenForm.NONE },
                                    onSubmit = { a, b, c, d, e, f, g ->
                                        onAddEvent(a, b, c, d, e, f, g).also { if (it) openForm = OpenForm.NONE }
                                    },
                                )
                            }
                            if (events.isEmpty()) EmptyNote("No timeline steps yet.")
                            Column {
                                events.forEachIndexed { idx, event ->
                                    TimelineRow(
                                        event = event,
                                        isLast = idx == events.lastIndex,
                                        canDelete = canDelete(event.ownerId, event.isSeedFallback),
                                        onOpenSource = { showSource(event.sourceUrl) },
                                        onDelete = { onDeleteEvent(event.id) },
                                    )
                                }
                            }
                        }

                        StoryTab.PEOPLE -> {
                            SectionHeader("Everyone involved", actionLabel = "Add", onAction = { toggle(OpenForm.ACTOR) })
                            AnimatedVisibility(openForm == OpenForm.ACTOR) {
                                AddActorForm(
                                    isSignedIn = isSignedIn,
                                    onClose = { openForm = OpenForm.NONE },
                                    onSubmit = { a, b, c, d, e, f ->
                                        onAddActor(a, b, c, d, e, f).also { if (it) openForm = OpenForm.NONE }
                                    },
                                )
                            }
                            KeptCard(padding = 0.dp, spacing = 0.dp) {
                                actors.forEachIndexed { idx, actor ->
                                    if (idx > 0) Hairline(Modifier.padding(start = 72.dp))
                                    ActorRow(
                                        actor = actor,
                                        canDelete = canDelete(actor.ownerId, actor.isSeedFallback),
                                        onOpen = { onOpenActorProfile(actor.name) },
                                        onOpenSource = { showSource(actor.sourceUrl) },
                                        onDelete = { onDeleteActor(actor.id) },
                                    )
                                }
                            }
                            NavRow(
                                icon = Icons.Outlined.Hub,
                                title = "Relationship map",
                                subtitle = "How ${promise.officialName} connects to others",
                                onClick = { onOpenActorProfile(promise.officialName) },
                            )
                        }

                        StoryTab.MONEY -> {
                            if (funding.size > 1) MoneySummary(funding)
                            SectionHeader("Funding", actionLabel = "Add", onAction = { toggle(OpenForm.FUNDING) })
                            AnimatedVisibility(openForm == OpenForm.FUNDING) {
                                AddRecordForm(
                                    allowedTypes = listOf(StoryRecordType.FUNDING),
                                    isSignedIn = isSignedIn,
                                    onClose = { openForm = OpenForm.NONE },
                                    onSubmit = { a, b, c, d, e, f, g, h, i, j, k, l ->
                                        onAddRecord(a, b, c, d, e, f, g, h, i, j, k, l).also { if (it) openForm = OpenForm.NONE }
                                    },
                                )
                            }
                            if (funding.isEmpty()) EmptyNote("No budgets or spending records yet.")
                            funding.forEach { rec ->
                                FundingCard(
                                    record = rec,
                                    canDelete = canDelete(rec.ownerId, rec.isSeedFallback),
                                    onOpen = { showSource(rec.sourceUrl) },
                                    onOpenRecipient = onOpenActorProfile,
                                    onDelete = { onDeleteRecord(rec.id) },
                                )
                            }

                            Spacer(Modifier.height(KeptSpace.s))
                            SectionHeader("Laws & policies", actionLabel = "Add", onAction = { toggle(OpenForm.LAW) })
                            AnimatedVisibility(openForm == OpenForm.LAW) {
                                AddRecordForm(
                                    allowedTypes = listOf(StoryRecordType.LAW_POLICY),
                                    isSignedIn = isSignedIn,
                                    onClose = { openForm = OpenForm.NONE },
                                    onSubmit = { a, b, c, d, e, f, g, h, i, j, k, l ->
                                        onAddRecord(a, b, c, d, e, f, g, h, i, j, k, l).also { if (it) openForm = OpenForm.NONE }
                                    },
                                )
                            }
                            if (laws.isEmpty()) EmptyNote("No laws or policies linked yet.")
                            laws.forEach { rec ->
                                RecordCard(
                                    record = rec,
                                    canDelete = canDelete(rec.ownerId, rec.isSeedFallback),
                                    onOpen = { showSource(rec.sourceUrl) },
                                    onDelete = { onDeleteRecord(rec.id) },
                                )
                            }
                        }

                        StoryTab.EVIDENCE -> {
                            SectionHeader("Evidence")
                            if (openForm != OpenForm.VERIFY) {
                                PrimaryButton(
                                    text = "Check the status with a source",
                                    leading = {
                                        LucideShieldCheckIcon(
                                            tint = KeptColors.Canvas,
                                            playOnAppear = true,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = { openForm = OpenForm.VERIFY },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            AnimatedVisibility(openForm == OpenForm.VERIFY) {
                                VerifyForm(
                                    isSignedIn = isSignedIn,
                                    onClose = { openForm = OpenForm.NONE },
                                    onSubmit = { v, u, t, d, n ->
                                        onSubmitVerification(v, u, t, d, n).also { if (it) openForm = OpenForm.NONE }
                                    },
                                )
                            }
                            verifications.forEach { ver ->
                                EvidenceCard(
                                    badge = { StatusBadge(ver.verdict) },
                                    title = ver.sourceTitle,
                                    body = ver.note,
                                    meta = "${ver.authorName} · ${formatShortDate(ver.createdAt)}",
                                    domain = ver.sourceDomain,
                                    canDelete = currentUserId != null && currentUserId == ver.ownerId,
                                    onOpen = { showSource(ver.sourceUrl) },
                                    onDelete = { onDeleteVerification(ver.id) },
                                )
                            }
                            EvidenceCard(
                                badge = { MetaText("Original promise") },
                                title = promise.sourceTitle,
                                body = null,
                                meta = "${promise.authorName} · ${formatShortDate(promise.createdAt)}",
                                domain = promise.sourceDomain,
                                canDelete = false,
                                onOpen = { showSource(promise.sourceUrl) },
                                onDelete = {},
                            )
                        }

                        StoryTab.SOURCES -> SourcesTabContent(
                            sources = sources,
                            assessments = assessments,
                            observations = remember(sources, assessments) {
                                CoverageAnalysis.observations(sources, assessments)
                            },
                            blindspots = remember(sources, assessments, records, events, verifications, investigations) {
                                CoverageAnalysis.blindspots(sources, assessments, records, events, verifications, investigations)
                            },
                            onOpenSource = { openSourceKey = it.key },
                        )

                        StoryTab.COMMUNITY -> CommunityInvestigationsSection(
                            currentPromiseId = promise.id,
                            investigations = investigations,
                            allPromises = allPromises,
                            currentUserId = currentUserId,
                            onOpenRelatedStory = onOpenRelatedStory,
                            onAddInvestigation = onAddInvestigation,
                            onReviseInvestigation = onReviseInvestigation,
                            onDeleteInvestigation = onDeleteInvestigation,
                            onOpenSource = ::showSource,
                        )
                    }
                }
            }
        }

        // Floating bar: transparent over the photo, solid once the photo scrolls away.
        var shareTick by remember { mutableStateOf(0) }
        PageTopBar(
            onBack = onBack,
            onImage = !collapsed,
            title = if (collapsed) promise.title else null,
            modifier = Modifier
                .background(if (collapsed) KeptColors.Canvas else Color.Transparent)
                .statusBarsPadding(),
        ) {
            CircleCustomButton(
                onClick = {
                    shareTick += 1
                    onShare()
                },
                container = if (collapsed) KeptColors.Surface else KeptColors.GlassDark,
            ) {
                LucideShareIcon(
                    tint = KeptColors.InkPrimary,
                    trigger = shareTick,
                    modifier = Modifier.size(20.dp),
                )
            }
            CircleIconButton(
                icon = Icons.Rounded.MoreHoriz,
                contentDescription = "More actions",
                onClick = onMore,
                container = if (collapsed) KeptColors.Surface else KeptColors.GlassDark,
            )
        }
    }

    val sheetSource = sources.firstOrNull { it.key == openSourceKey }
    if (sheetSource != null) {
        val mine = currentUserId?.let { uid ->
            val docId = SourceKeys.ratingDocId(promise.id, sheetSource.url, uid)
            sourceRatings.firstOrNull { it.id == docId }
        }
        SourceSheet(
            source = sheetSource,
            assessment = assessments[sheetSource.key] ?: SourceAssessment.EMPTY,
            mine = mine,
            isSignedIn = isSignedIn,
            onRate = { dimension, value -> onRateSource(sheetSource.url, dimension, value) },
            onSaveOrigin = { basedOn -> onSaveSourceOrigin(sheetSource.url, basedOn) },
            onOpenUrl = { context.openUrl(it) },
            onDismiss = { openSourceKey = null },
        )
    }
}

@Composable
private fun StoryHero(promise: CivicPromise, status: PromiseStatus, onOpenOfficial: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(440.dp),
    ) {
        PromiseImage(promise = promise, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x800B0C0F),
                        0.25f to Color.Transparent,
                        0.55f to Color(0x660B0C0F),
                        1.0f to KeptColors.Canvas,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = KeptSpace.screen),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatusBadge(status = status, onImage = true)
            Text(
                text = promise.title,
                style = MaterialTheme.typography.headlineMedium,
                color = KeptColors.InkPrimary,
            )
            Text(
                text = "${promise.officialName} · ${promise.location}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = KeptColors.InkSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenOfficial)
                    .padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun OverviewTab(
    promise: CivicPromise,
    counts: List<Pair<Int, String>>,
    relatedStories: List<RelatedStoryLink>,
    perspectiveCounts: Map<Perspective, Int>,
    onOpenSources: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenRelatedStory: (String) -> Unit,
    onOpenArchiveRecord: () -> Unit,
) {
    Text(
        text = promise.details,
        style = MaterialTheme.typography.bodyLarge,
        color = KeptColors.InkSecondary,
    )
    KeptCard(spacing = 0.dp, padding = 0.dp) {
        FactRow("Target", promise.targetDate)
        Hairline(Modifier.padding(horizontal = KeptSpace.l))
        FactRow("Topic", promise.category.label)
        Hairline(Modifier.padding(horizontal = KeptSpace.l))
        FactRow("Posted by", promise.authorName)
        Hairline(Modifier.padding(horizontal = KeptSpace.l))
        FactRow("Source", promise.sourceDomain, onClick = onOpenSource)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.s),
    ) {
        counts.forEach { (value, label) ->
            KeptCard(modifier = Modifier.weight(1f), spacing = 2.dp, padding = 14.dp) {
                Text(value.toString(), style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
                MetaText(label)
            }
        }
    }
    KeptPerspectiveCard(perspectiveCounts, onOpen = onOpenSources)
    NavRow(
        icon = Icons.Outlined.Inventory2,
        title = "Archive record",
        subtitle = "What was promised, everything since, and where it stands",
        onClick = onOpenArchiveRecord,
    )
    if (relatedStories.isNotEmpty()) {
        Spacer(Modifier.height(KeptSpace.s))
        SectionHeader("Related")
        relatedStories.forEach { related ->
            RelatedStoryRow(related = related, onClick = { onOpenRelatedStory(related.promise.id) })
        }
    }
}

@Composable
private fun FactRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = KeptSpace.l, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = KeptColors.InkMuted, modifier = Modifier.width(96.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (onClick != null) KeptColors.Accent else KeptColors.InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun RelatedStoryRow(related: RelatedStoryLink, onClick: () -> Unit) {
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
            promise = related.promise,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(14.dp)),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusDot(related.effectiveStatus, size = 7.dp)
                MetaText(related.connectionReason)
            }
            Text(
                text = related.promise.title,
                style = MaterialTheme.typography.titleSmall,
                color = KeptColors.InkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = KeptColors.InkMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    KeptCard(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(KeptColors.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = KeptColors.Accent, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                MetaText(subtitle)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = KeptColors.InkMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ActorRow(
    actor: StoryActor,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onOpenSource: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = KeptSpace.l, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.m),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(actor.roleType.badgeTint()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(actor.roleType.icon(), contentDescription = null, tint = actor.roleType.badgeColor(), modifier = Modifier.size(19.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = actor.name,
                style = MaterialTheme.typography.titleSmall,
                color = KeptColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(actor.roleType.label, style = MaterialTheme.typography.labelSmall, color = actor.roleType.badgeColor())
            Text(
                text = actor.roleSummary,
                style = MaterialTheme.typography.bodySmall,
                color = KeptColors.InkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            SourceLink(domain = actor.sourceDomain, title = "", onClick = onOpenSource)
        }
        if (canDelete) DeleteIconButton("Remove ${actor.name}", onDelete)
    }
}

@Composable
private fun TimelineRow(
    event: StoryEvent,
    isLast: Boolean,
    canDelete: Boolean,
    onOpenSource: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(12.dp)
                .fillMaxHeight(),
        ) {
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (event.stage == TimelineStage.OUTCOME) KeptColors.Accent else KeptColors.InkSecondary),
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(KeptColors.HairlineStrong),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else KeptSpace.xl),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetaText("${event.eventDate} · ${event.stage.label}", modifier = Modifier.weight(1f))
                if (canDelete) DeleteIconButton("Remove step", onDelete)
            }
            Text(event.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
            Text(
                text = event.description,
                style = MaterialTheme.typography.bodySmall,
                color = KeptColors.InkSecondary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            SourceLink(domain = event.sourceDomain, title = event.sourceTitle, onClick = onOpenSource)
        }
    }
}

@Composable
private fun RecordCard(record: StoryRecord, canDelete: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val icon = when (record.recordType) {
        StoryRecordType.VIDEO -> Icons.Outlined.PlayCircle
        StoryRecordType.STATEMENT -> Icons.Outlined.RecordVoiceOver
        StoryRecordType.LAW_POLICY -> Icons.Outlined.Balance
        StoryRecordType.FUNDING -> Icons.Outlined.Payments
    }
    KeptCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (record.recordType == StoryRecordType.STATEMENT) {
                LucideMegaphoneIcon(
                    tint = KeptColors.InkSecondary,
                    playOnAppear = true,
                    modifier = Modifier.size(17.dp),
                )
            } else {
                Icon(icon, contentDescription = null, tint = KeptColors.InkSecondary, modifier = Modifier.size(16.dp))
            }
            MetaText(
                text = listOf(record.recordType.label, record.subtitle).filter { it.isNotBlank() }.joinToString(" · "),
                modifier = Modifier.weight(1f),
            )
            if (canDelete) DeleteIconButton("Remove record", onDelete)
        }
        Text(record.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        Text(
            text = record.summary,
            style = MaterialTheme.typography.bodySmall,
            color = KeptColors.InkSecondary,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        SourceLink(domain = record.sourceDomain, title = record.sourceTitle, onClick = onOpen)
    }
}

@Composable
private fun MoneySummary(funding: List<StoryRecord>) {
    val approved = funding.sumOf { it.allocatedUsd }
    val spent = funding.sumOf { it.spentUsd }
    val proposed = funding.sumOf { it.proposedUsd }
    KeptCard {
        Row(Modifier.fillMaxWidth()) {
            MoneyFigure("Proposed", proposed, Modifier.weight(1f))
            MoneyFigure("Approved", approved, Modifier.weight(1f))
            MoneyFigure("Spent", spent, Modifier.weight(1f), highlight = true)
        }
        if (approved > 0) {
            LinearProgressIndicator(
                progress = { (spent.toFloat() / approved).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(6.dp)
                    .clip(CircleShape),
                color = KeptColors.Accent,
                trackColor = KeptColors.SurfaceElevated,
                drawStopIndicator = {},
            )
            MetaText("${((spent.toDouble() / approved) * 100).toInt()}% of approved money spent")
        }
    }
}

@Composable
private fun MoneyFigure(label: String, amount: Long, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        MetaText(label)
        Text(
            text = if (amount > 0) formatCompactUsd(amount) else "—",
            style = MaterialTheme.typography.titleLarge,
            color = if (highlight && amount > 0) KeptColors.Accent else KeptColors.InkPrimary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FundingCard(
    record: StoryRecord,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onOpenRecipient: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val recipients = remember(record.recipients) {
        record.recipients.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
    KeptCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetaText(record.subtitle, modifier = Modifier.weight(1f))
            if (canDelete) DeleteIconButton("Remove funding record", onDelete)
        }
        Text(record.title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        if (record.proposedUsd > 0 || record.allocatedUsd > 0 || record.spentUsd > 0) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                MoneyFigure("Proposed", record.proposedUsd, Modifier.weight(1f))
                MoneyFigure("Approved", record.allocatedUsd, Modifier.weight(1f))
                MoneyFigure("Spent", record.spentUsd, Modifier.weight(1f), highlight = true)
            }
        }
        if (record.progressPercent > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LinearProgressIndicator(
                    progress = { (record.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape),
                    color = if (record.progressPercent >= 100) KeptColors.Accent else KeptColors.ProgressDot,
                    trackColor = KeptColors.SurfaceElevated,
                    drawStopIndicator = {},
                )
                MetaText("${record.progressPercent}% done")
            }
        }
        Text(
            text = record.summary,
            style = MaterialTheme.typography.bodySmall,
            color = KeptColors.InkSecondary,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        if (recipients.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                recipients.forEach { name ->
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = KeptColors.InkPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(KeptColors.SurfaceElevated)
                            .clickable { onOpenRecipient(name) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
        SourceLink(domain = record.sourceDomain, title = record.sourceTitle, onClick = onOpen)
    }
}

@Composable
private fun EvidenceCard(
    badge: @Composable () -> Unit,
    title: String,
    body: String?,
    meta: String,
    domain: String,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    KeptCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { badge() }
            if (canDelete) DeleteIconButton("Remove evidence", onDelete)
        }
        Text(title, style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
        if (!body.isNullOrBlank()) {
            Text(body, style = MaterialTheme.typography.bodySmall, color = KeptColors.InkSecondary, maxLines = 5, overflow = TextOverflow.Ellipsis)
        }
        SourceLink(domain = domain, title = meta, onClick = onOpen)
    }
}

fun ActorRoleType.icon(): ImageVector = when (this) {
    ActorRoleType.PROMISOR -> Icons.Outlined.AccountBalance
    ActorRoleType.DECISION_MAKER -> Icons.Outlined.Gavel
    ActorRoleType.IMPLEMENTER -> Icons.Outlined.Engineering
    ActorRoleType.FUNDER -> Icons.Outlined.Payments
    ActorRoleType.AFFECTED_PARTY -> Icons.Outlined.Groups
    ActorRoleType.OVERSIGHT -> Icons.Outlined.Visibility
}

fun ActorRoleType.badgeColor(): Color = when (this) {
    ActorRoleType.PROMISOR -> KeptColors.Accent
    ActorRoleType.DECISION_MAKER -> Color(0xFF7AA7FF)
    ActorRoleType.IMPLEMENTER -> KeptColors.ProgressDot
    ActorRoleType.FUNDER -> Color(0xFF5CC8F0)
    ActorRoleType.AFFECTED_PARTY -> Color(0xFFF59E6B)
    ActorRoleType.OVERSIGHT -> KeptColors.PendingDot
}

fun ActorRoleType.badgeTint(): Color = badgeColor().copy(alpha = 0.14f)
