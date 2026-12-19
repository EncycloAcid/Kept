package com.kept.civic

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.kept.civic.data.SignInKeyRepair
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kept.civic.data.ArchivedCollection
import com.kept.civic.data.KeptArchive
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.GeoSelection
import com.kept.civic.model.ReviewItem
import com.kept.civic.model.RoleFilter
import com.kept.civic.model.StatusFilter
import com.kept.civic.model.defaultBackdropFor
import com.kept.civic.model.publicAuthorName
import com.kept.civic.ui.KeptViewModel
import com.kept.civic.ui.components.AccountSheet
import com.kept.civic.ui.components.ArchiveRecordScreen
import com.kept.civic.ui.components.ArchiveScreen
import com.kept.civic.ui.components.ActorProfileScreen
import com.kept.civic.ui.components.FeedScreen
import com.kept.civic.ui.components.FilterSheet
import com.kept.civic.ui.components.GovernmentExplorerScreen
import com.kept.civic.ui.components.KeptPointsScreen
import com.kept.civic.ui.components.PhotoSheet
import com.kept.civic.ui.components.PostActionsSheet
import com.kept.civic.ui.components.PostPromiseSheet
import com.kept.civic.ui.components.ReviewQueueScreen
import com.kept.civic.ui.components.ReviewSheet
import com.kept.civic.ui.components.StoryScreen
import com.kept.civic.ui.components.openUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Before any sign-in this launch: clear a sign-in key an older install or a restore left.
        SignInKeyRepair.clearAfterInstall(applicationContext, FirebaseApp.DEFAULT_APP_NAME)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            KeptTheme {
                KeptAndroidApp(activity = this)
            }
        }
    }
}

/** Which story is open, and whether it should open on the evidence tab. */
private data class StoryRequest(val promiseId: String, val evidence: Boolean, val nonce: Int)

@Composable
private fun KeptAndroidApp(
    activity: Activity,
    vm: KeptViewModel = viewModel(),
) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var story by remember { mutableStateOf<StoryRequest?>(null) }
    var storyNonce by remember { mutableIntStateOf(0) }
    var profileActorName by remember { mutableStateOf<String?>(null) }
    var exploreOpen by remember { mutableStateOf(false) }
    var geoSelection by remember { mutableStateOf(GeoSelection()) }
    var postSheetOpen by remember { mutableStateOf(false) }
    var filterSheetOpen by remember { mutableStateOf(false) }
    var accountSheetOpen by remember { mutableStateOf(false) }
    var actionsFor by remember { mutableStateOf<String?>(null) }
    var photoFor by remember { mutableStateOf<String?>(null) }
    var pointsOpen by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf<ReviewItem?>(null) }
    var archiveOpen by remember { mutableStateOf(false) }
    var archiveRecordFor by remember { mutableStateOf<String?>(null) }

    fun openStory(promiseId: String, evidence: Boolean = false) {
        storyNonce += 1
        story = StoryRequest(promiseId, evidence, storyNonce)
    }

    fun share(promise: CivicPromise) {
        val latestSource = state.verificationsByPromise[promise.id]?.firstOrNull()?.sourceUrl ?: promise.sourceUrl
        val text = "${promise.officialName} (${promise.location}) promised: \"${promise.title}\" — Source: $latestSource"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "A promise on Kept")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share"))
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnackbar()
    }

    val feed = state.visibleFeed
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { feed.size.coerceAtLeast(1) })

    LaunchedEffect(state.shuffleVersion) {
        if (feed.isNotEmpty()) pagerState.scrollToPage(0)
    }

    LaunchedEffect(state.jumpTargetPromiseId) {
        val targetId = state.jumpTargetPromiseId ?: return@LaunchedEffect
        openStory(targetId)
        vm.clearJumpTarget()
    }

    val filterLabel = listOfNotNull(
        state.roleFilter.takeIf { it != RoleFilter.ALL }?.label,
        state.statusFilter.takeIf { it != StatusFilter.ALL }?.label,
    ).joinToString(" · ").ifEmpty { null }
    val userName = state.user?.let { publicAuthorName(it.displayName) }

    FeedScreen(
        feed = feed,
        loading = state.loading,
        pagerState = pagerState,
        statusFor = { state.effectiveStatusFor(it) },
        saveCountFor = { it.endorseCount + (state.liveEndorsementsCountByPromise[it.id] ?: 0) },
        isSaved = { it.id in state.endorsedIds },
        savingId = state.endorsingPromiseId,
        highlightFor = { p -> state.discoveryHighlight?.takeIf { it.promiseId == p.id }?.badge },
        filterLabel = filterLabel,
        userName = userName,
        savedView = state.roleFilter == RoleFilter.SAVED,
        onOpenStory = { openStory(it.id) },
        onOpenOfficial = { profileActorName = it.officialName },
        onSave = { vm.toggleEndorse(activity, it.id) },
        onShare = { share(it) },
        onMore = { actionsFor = it.id },
        onOpenFilter = { filterSheetOpen = true },
        onClearFilter = { vm.resetFilters() },
        onOpenAccount = { accountSheetOpen = true },
        onNewPromise = { postSheetOpen = true },
        onExplore = { exploreOpen = true },
        onFeedHome = { scope.launch { if (feed.isNotEmpty()) pagerState.animateScrollToPage(0) } },
        onArchive = { archiveOpen = true },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = KeptColors.SurfaceElevated,
                    contentColor = KeptColors.InkPrimary,
                )
            }
        },
    )

    // Story page
    PageLayer(value = story?.let { req -> state.allPromises.firstOrNull { it.id == req.promiseId }?.let { req to it } }) { (req, promise) ->
        StoryScreen(
            promise = promise,
            effectiveStatus = state.effectiveStatusFor(promise),
            actors = state.actorsForPromise(promise.id),
            events = state.eventsForPromise(promise.id),
            records = state.recordsForPromise(promise.id),
            investigations = state.investigationsForPromise(promise.id),
            verifications = state.verificationsByPromise[promise.id].orEmpty(),
            relatedStories = state.relatedStoriesFor(promise),
            allPromises = state.allPromises,
            startInEvidence = req.evidence,
            openRequest = req.nonce,
            currentUserId = state.user?.uid,
            onBack = { story = null },
            onShare = { share(promise) },
            onMore = { actionsFor = promise.id },
            onOpenActorProfile = { profileActorName = it },
            onOpenRelatedStory = { vm.jumpToPromise(it) },
            onSubmitVerification = { verdict, url, title, domain, note ->
                vm.submitVerification(activity, promise.id, verdict, url, title, domain, note)
            },
            onAddActor = { name, role, summary, url, title, domain ->
                vm.addStoryActor(activity, promise.id, name, role, summary, url, title, domain)
            },
            onAddEvent = { date, stage, title, desc, url, srcTitle, domain ->
                vm.addStoryEvent(activity, promise.id, date, stage, title, desc, url, srcTitle, domain)
            },
            onAddRecord = { type, title, sub, summary, proposed, alloc, spent, pct, recipients, url, srcTitle, domain ->
                vm.addStoryRecord(activity, promise.id, type, title, sub, summary, proposed, alloc, spent, pct, recipients, url, srcTitle, domain)
            },
            onAddInvestigation = { type, title, body, relatedId, url, srcTitle, domain ->
                vm.addInvestigation(activity, promise.id, type, title, body, relatedId, url, srcTitle, domain)
            },
            onReviseInvestigation = { existing, title, body, url, srcTitle, domain, note ->
                vm.reviseInvestigation(activity, existing, title, body, url, srcTitle, domain, note)
            },
            onDeleteVerification = { vm.removeItem(ArchivedCollection.VERIFICATIONS, it) },
            onDeleteActor = { vm.removeItem(ArchivedCollection.STORY_ACTORS, it) },
            onDeleteEvent = { vm.removeItem(ArchivedCollection.STORY_EVENTS, it) },
            onDeleteRecord = { vm.removeItem(ArchivedCollection.STORY_RECORDS, it) },
            onDeleteInvestigation = { vm.removeItem(ArchivedCollection.INVESTIGATIONS, it) },
            onOpenArchiveRecord = { archiveRecordFor = promise.id },
            sourceRatings = if (state.sourceRatingsPromiseId == promise.id) state.sourceRatings else emptyList(),
            onRateSource = { url, dimension, value -> vm.rateSource(activity, promise.id, url, dimension, value) },
            onSaveSourceOrigin = { url, basedOn -> vm.setSourceOrigin(activity, promise.id, url, basedOn) },
            profileWords = state.politicianRecordsForPromise(promise.id),
        )
        DisposableEffect(promise.id) {
            vm.watchSourceRatings(promise.id)
            onDispose { vm.stopWatchingSourceRatings(promise.id) }
        }
    }

    // Explore page
    PageLayer(value = if (exploreOpen) geoSelection else null) { selection ->
        val discovery = remember(
            selection, state.allPromises, state.firestoreActors, state.firestoreEvents,
            state.firestoreRecords, state.firestoreInvestigations, state.verificationsByPromise,
        ) { state.discoverForGeo(selection) }
        GovernmentExplorerScreen(
            selection = selection,
            discovery = discovery,
            effectiveStatusFor = { state.effectiveStatusFor(it) },
            promiseCountFor = { state.geoPromiseCountFor(it) },
            placeCounts = state.geoPinCounts(),
            onSelectionChange = { geoSelection = it },
            onBack = { exploreOpen = false },
            onOpenPoliticianProfile = { profileActorName = it },
            onOpenPromiseStory = { openStory(it) },
        )
    }

    // Person / organization page (sits above story and explore)
    PageLayer(value = profileActorName) { actorName ->
        ActorProfileScreen(
            actorName = actorName,
            bio = state.bioForActor(actorName),
            involvements = state.involvementsForActorName(actorName),
            relationshipEdges = state.relationshipEdgesForActor(actorName),
            politicianRecords = state.politicianRecordsForActor(actorName),
            hub = remember(state, actorName) { state.profileHubFor(actorName) },
            currentUserId = state.user?.uid,
            onBack = { profileActorName = null },
            onExploreActor = { profileActorName = it },
            onSelectStory = { targetId ->
                profileActorName = null
                openStory(targetId)
            },
            onAddPoliticianRecord = { type, title, meta, summary, url, srcTitle, domain, promiseId ->
                vm.addPoliticianRecord(activity, actorName, type, title, meta, summary, url, srcTitle, domain, promiseId)
            },
            onDeletePoliticianRecord = { vm.removeItem(ArchivedCollection.POLITICIAN_RECORDS, it) },
        )
    }

    // Kept Archive: everything ever documented, removed items included
    PageLayer(value = if (archiveOpen) Unit else null) {
        val entries = remember(state) { state.archiveEntries() }
        ArchiveScreen(
            entries = entries,
            onBack = { archiveOpen = false },
            onOpenRecord = { archiveRecordFor = it },
            onOpenSource = { context.openUrl(it) },
        )
    }

    // One promise's archive record, then and now (above the archive and the story)
    PageLayer(value = archiveRecordFor) { promiseId ->
        val record = remember(state, promiseId) { KeptArchive.recordFor(promiseId, state.archiveEntries()) }
        if (record != null) {
            val live = state.allPromises.any { it.id == promiseId }
            ArchiveRecordScreen(
                record = record,
                onBack = { archiveRecordFor = null },
                onOpenSource = { context.openUrl(it) },
                onOpenStory = if (live) {
                    {
                        archiveRecordFor = null
                        archiveOpen = false
                        profileActorName = null
                        openStory(promiseId)
                    }
                } else {
                    null
                },
            )
        }
    }

    // Kept Points for the signed-in person
    PageLayer(value = if (pointsOpen) state.user?.uid else null) { uid ->
        val items = state.reviewItems.associateBy { it.reviewId }
        KeptPointsScreen(
            name = userName ?: "You",
            scores = state.reputationFor(uid),
            decisions = state.reviewsFor(uid),
            titleFor = { items[it.id]?.title },
            onBack = { pointsOpen = false },
        )
    }

    // Moderators' review queue
    PageLayer(value = if (queueOpen && state.isModerator) Unit else null) {
        val decided = state.reviewsById
        ReviewQueueScreen(
            pending = state.reviewQueue,
            decided = state.reviewItems
                .mapNotNull { item -> decided[item.reviewId]?.let { item to it } }
                .sortedByDescending { it.second.updatedAt },
            onReview = { reviewing = it },
            onOpenSource = { context.openUrl(it) },
            onBack = { queueOpen = false },
        )
    }

    reviewing?.let { item ->
        ReviewSheet(
            item = item,
            existing = state.reviewsById[item.reviewId],
            onSubmit = { outcome, accuracy, depth, concern, reason ->
                vm.submitReview(activity, item, outcome, accuracy, depth, concern, reason)
            },
            onDismiss = { reviewing = null },
            onRemove = { reason ->
                ArchivedCollection.entries.firstOrNull { it.path == item.collection.value }
                    ?.let { vm.removeItem(it, item.id, reason) }
            },
        )
    }

    // Sheets
    if (postSheetOpen) {
        PostPromiseSheet(
            isSignedIn = state.user != null,
            uploadingPhoto = state.uploadingPhoto,
            onDismiss = { postSheetOpen = false },
            onCreatePromise = { official, role, loc, cat, title, details, target, status, url, srcTitle, domain, photo ->
                vm.createPromise(
                    activity = activity,
                    officialName = official,
                    officialRole = role,
                    location = loc,
                    category = cat,
                    title = title,
                    details = details,
                    targetDate = target,
                    status = status,
                    sourceUrl = url,
                    sourceTitle = srcTitle,
                    sourceDomain = domain,
                    backdropKey = defaultBackdropFor(role, cat),
                    photo = photo,
                )
            },
        )
    }

    if (filterSheetOpen) {
        FilterSheet(
            roleFilter = state.roleFilter,
            statusFilter = state.statusFilter,
            isSignedIn = state.user != null,
            onRoleFilter = vm::setRoleFilter,
            onStatusFilter = vm::setStatusFilter,
            onReset = vm::resetFilters,
            onShuffle = vm::shuffleFeed,
            onDismiss = { filterSheetOpen = false },
        )
    }

    if (accountSheetOpen) {
        AccountSheet(
            userName = userName,
            onSignIn = { vm.signInManually(activity) },
            onShowSaved = { vm.setRoleFilter(RoleFilter.SAVED) },
            onSignOut = vm::signOut,
            onDismiss = { accountSheetOpen = false },
            points = state.user?.uid?.let { state.reputationFor(it).points } ?: 0,
            onOpenPoints = { pointsOpen = true },
            isModerator = state.isModerator,
            queueCount = if (state.isModerator) state.reviewQueue.size else 0,
            onOpenQueue = { queueOpen = true },
        )
    }

    actionsFor?.let { id -> state.allPromises.firstOrNull { it.id == id } }?.let { promise ->
        PostActionsSheet(
            promise = promise,
            isOwner = state.user?.uid == promise.ownerId,
            onCheckStatus = { openStory(promise.id, evidence = true) },
            onOpenSource = { context.openUrl(state.verificationsByPromise[promise.id]?.firstOrNull()?.sourceUrl ?: promise.sourceUrl) },
            onSurprise = {
                story = null
                vm.randomizeDiscovery(promise.id)
            },
            onChangePhoto = { photoFor = promise.id },
            onDelete = {
                if (story?.promiseId == promise.id) story = null
                vm.removeItem(ArchivedCollection.PROMISES, promise.id)
            },
            onDismiss = { actionsFor = null },
        )
    }

    photoFor?.let { id -> state.allPromises.firstOrNull { it.id == id } }?.let { promise ->
        PhotoSheet(
            hasPhoto = promise.imageUrl.isNotBlank(),
            onChoose = { choice -> vm.setPromisePhoto(activity, promise, choice) },
            onDismiss = { photoFor = null },
        )
    }
}

/**
 * Shows a full-screen page while [value] is non-null, sliding it in and out. Keeps the last
 * value during the exit animation so the page doesn't go blank while it leaves.
 */
@Composable
private fun <T : Any> PageLayer(value: T?, content: @Composable (T) -> Unit) {
    var last by remember { mutableStateOf(value) }
    if (value != null && value != last) last = value
    AnimatedVisibility(
        visible = value != null,
        enter = slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut(),
    ) {
        last?.let { content(it) }
    }
}
