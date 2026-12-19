package com.kept.civic.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.UrlValidation
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import com.kept.civic.ui.theme.dotColor
import com.kept.civic.ui.theme.pillTextColor
import com.kept.civic.ui.theme.pillTint
import com.kept.civic.R
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.LocalContentColor

// ---------------------------------------------------------------------------------------------
// Imagery
// ---------------------------------------------------------------------------------------------

/** The post's own photo when it has one, otherwise its built-in background. */
@Composable
fun PromiseImage(
    promise: CivicPromise,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val backdrop = painterResource(id = promise.backdropKey.drawableRes)
    if (promise.imageUrl.isBlank() || LocalInspectionMode.current) {
        Image(
            painter = backdrop,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        AsyncImage(
            model = promise.imageUrl,
            contentDescription = contentDescription,
            placeholder = backdrop,
            error = backdrop,
            fallback = backdrop,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Status
// ---------------------------------------------------------------------------------------------

@Composable
fun StatusDot(status: PromiseStatus, size: Dp = 8.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(status.dotColor()),
    )
}

/** Small pill with a colored dot and the status name. Use [onImage] when it sits on a photo. */
@Composable
fun StatusBadge(status: PromiseStatus, modifier: Modifier = Modifier, onImage: Boolean = false) {
    Surface(
        shape = CircleShape,
        color = if (onImage) KeptColors.GlassDark else status.pillTint(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatusDot(status, size = 7.dp)
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (onImage) KeptColors.InkPrimary else status.pillTextColor(),
            )
        }
    }
}

/** Kept for older call sites; same as [StatusBadge]. */
@Composable
fun StoryStatusPill(status: PromiseStatus) = StatusBadge(status)

// ---------------------------------------------------------------------------------------------
// Buttons
// ---------------------------------------------------------------------------------------------

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: KeptIcon? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = KeptColors.InkPrimary,
            contentColor = KeptColors.Canvas,
            disabledContainerColor = KeptColors.SurfaceElevated,
            disabledContentColor = KeptColors.InkMuted,
        ),
        contentPadding = PaddingValues(horizontal = 22.dp),
        modifier = modifier.height(52.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = KeptColors.InkSecondary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
        } else if (leading != null) {
            leading()
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            KeptAnimatedIcon(icon, LocalContentColor.current, Modifier.size(18.dp), playOnAppear = true)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: KeptIcon? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = KeptColors.SurfaceElevated,
            contentColor = KeptColors.InkPrimary,
            disabledContainerColor = KeptColors.Surface,
            disabledContentColor = KeptColors.InkMuted,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = modifier.height(46.dp),
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            KeptAnimatedIcon(icon, LocalContentColor.current, Modifier.size(18.dp), playOnAppear = true)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Low-emphasis text action, e.g. "Add" next to a section title. */
@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: KeptIcon? = null,
    color: Color = KeptColors.Accent,
) {
    var tick by remember { mutableIntStateOf(0) }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .clickable {
                tick += 1
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) KeptAnimatedIcon(icon, color, Modifier.size(16.dp), trigger = tick)
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    container: Color = KeptColors.GlassDark,
    tint: Color = KeptColors.InkPrimary,
    showDot: Boolean = false,
) {
    CircleCustomButton(
        onClick = onClick,
        modifier = modifier,
        size = size,
        container = container,
        showDot = showDot,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Round button with an animated icon that plays when tapped. */
@Composable
fun CircleIconButton(
    icon: KeptIcon,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    container: Color = KeptColors.GlassDark,
    tint: Color = KeptColors.InkPrimary,
    showDot: Boolean = false,
) {
    var tick by remember { mutableIntStateOf(0) }
    CircleCustomButton(
        onClick = {
            tick += 1
            onClick()
        },
        modifier = if (contentDescription != null) {
            modifier.semantics { this.contentDescription = contentDescription }
        } else {
            modifier
        },
        size = size,
        container = container,
        showDot = showDot,
    ) {
        KeptAnimatedIcon(icon, tint, Modifier.size(iconSize), trigger = tick)
    }
}

@Composable
fun CircleCustomButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    container: Color = KeptColors.GlassDark,
    showDot: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(size / 5)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(KeptColors.Accent),
            )
        }
    }
}

@Composable
fun DeleteIconButton(contentDescription: String, onClick: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable {
                tick += 1
                confirm = true
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        LucideTrashIcon(tint = KeptColors.InkMuted, trigger = tick, modifier = Modifier.size(18.dp))
    }
    if (confirm) {
        ConfirmDialog(
            title = "Remove this?",
            text = REMOVE_EXPLAINER,
            confirmLabel = "Remove",
            onConfirm = { confirm = false; onClick() },
            onDismiss = { confirm = false },
        )
    }
}

/** What removing means, shown before anything is removed. */
const val REMOVE_EXPLAINER =
    "It leaves the story, but it isn't erased: the Kept Archive keeps it, marked as removed. This can't be undone."

// ---------------------------------------------------------------------------------------------
// Page structure
// ---------------------------------------------------------------------------------------------

/** A full-screen page that sits over the feed. Handles the system back gesture. */
@Composable
fun FullScreenPage(onBack: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    if (LocalOnBackPressedDispatcherOwner.current != null) BackHandler(onBack = onBack)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KeptColors.Canvas)
            // Swallow taps so they never reach the feed underneath.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        content = content,
    )
}

/** Top bar for pages: back button, optional title, optional trailing actions. */
@Composable
fun PageTopBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onImage: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircleIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            container = if (onImage) KeptColors.GlassDark else KeptColors.Surface,
        )
        Box(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = KeptColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
        actions()
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: KeptIcon? = KeptIcon.PLUS,
    onAction: (() -> Unit)? = null,
) {
    Row(
        // Same height with or without an action, so headers line up from tab to tab.
        modifier = modifier.fillMaxWidth().heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = KeptColors.InkPrimary,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextAction(text = actionLabel, onClick = onAction, icon = actionIcon)
        }
    }
}

@Composable
fun KeptCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = KeptSpace.l,
    spacing: Dp = KeptSpace.s,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = KeptColors.Surface,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = KeptColors.InkMuted,
        modifier = modifier.padding(vertical = 4.dp),
    )
}

@Composable
fun MetaText(text: String, modifier: Modifier = Modifier, maxLines: Int = 2) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = KeptColors.InkMuted,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    HorizontalDivider(color = KeptColors.Hairline, modifier = modifier)
}

/** Compact link to a cited source: domain, title, open icon. */
@Composable
fun SourceLink(domain: String, title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var tick by remember { mutableIntStateOf(0) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                tick += 1
                onClick()
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (title.isBlank()) domain else "$domain · $title",
            style = MaterialTheme.typography.labelSmall,
            color = KeptColors.InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        LucideExternalLinkIcon(
            tint = KeptColors.InkMuted,
            trigger = tick,
            modifier = Modifier
                .size(14.dp)
                .semantics { contentDescription = "Open source" },
        )
    }
}

private val TITLE_WORDS = setOf(
    "mayor", "governor", "gov", "senator", "sen", "rep", "representative", "president", "councilor",
    "councilmember", "secretary", "director", "commissioner", "judge", "former", "acting", "dr", "mr", "ms", "mrs",
    "of", "the", "and", "&",
)

/** Initials in a circle, for people and organizations. */
@Composable
fun Avatar(name: String, size: Dp = 40.dp, container: Color = KeptColors.SurfaceElevated) {
    val initials = remember(name) {
        val words = name.split(" ", "-", ".").filter { it.isNotBlank() && it.first().isLetter() }
        // "Mayor Michelle Wu" reads as MW, not MM: titles aren't part of a name.
        val named = words.filter { it.lowercase() !in TITLE_WORDS }.ifEmpty { words }
        named.take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "•" }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = KeptColors.InkPrimary,
        )
    }
}

/** The Kept logo: the seal-and-check mark next to the name. */
@Composable
fun KeptWordmark(modifier: Modifier = Modifier, markSize: Dp = 26.dp) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_kept_mark),
            contentDescription = null,
            modifier = Modifier.size(markSize),
        )
        Text(
            text = "Kept",
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            color = KeptColors.InkPrimary,
        )
    }
}

/** Pill tabs in a horizontally scrolling row. */
@Composable
fun PillTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: Dp = KeptSpace.screen,
) {
    val scroll = rememberScrollState()
    val bounds = remember(labels) { mutableMapOf<Int, IntRange>() }
    val edgePx = with(LocalDensity.current) { (contentPadding + 24.dp).roundToPx() }
    // Keep the selected tab in view, e.g. when another part of the page switches tabs.
    LaunchedEffect(selectedIndex, scroll.maxValue) {
        val r = bounds[selectedIndex] ?: return@LaunchedEffect
        val viewport = scroll.viewportSize
        if (viewport == 0) return@LaunchedEffect
        when {
            r.first - edgePx < scroll.value -> scroll.animateScrollTo((r.first - edgePx).coerceAtLeast(0))
            r.last + edgePx > scroll.value + viewport -> scroll.animateScrollTo(r.last + edgePx - viewport)
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(horizontal = contentPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .onGloballyPositioned { c ->
                        val x = c.positionInParent().x.toInt()
                        bounds[index] = x..(x + c.size.width)
                    }
                    .clip(CircleShape)
                    .background(if (selected) KeptColors.InkPrimary else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) KeptColors.Canvas else KeptColors.InkSecondary,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Sheets and dialogs
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeptSheet(
    onDismiss: () -> Unit,
    title: String? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalInspectionMode.current) {
        // Previews and screenshot tests can't show a bottom-sheet window; draw the sheet inline.
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = KeptColors.Surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KeptSpace.screen)
                    .padding(top = 24.dp, bottom = KeptSpace.xl),
                verticalArrangement = Arrangement.spacedBy(KeptSpace.l),
            ) {
                if (title != null) Text(title, style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
                content()
            }
        }
        return
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = KeptColors.Surface,
        contentColor = KeptColors.InkPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(KeptColors.HairlineStrong),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = KeptSpace.screen)
                .padding(bottom = KeptSpace.xl),
            verticalArrangement = Arrangement.spacedBy(KeptSpace.l),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = KeptColors.InkPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            content()
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KeptColors.SurfaceElevated,
        titleContentColor = KeptColors.InkPrimary,
        textContentColor = KeptColors.InkSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = KeptColors.ErrorRed, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KeptColors.InkSecondary) }
        },
    )
}

// ---------------------------------------------------------------------------------------------
// Forms
// ---------------------------------------------------------------------------------------------

@Composable
fun keptFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = KeptColors.HairlineStrong,
    unfocusedBorderColor = Color.Transparent,
    errorBorderColor = KeptColors.ErrorRed,
    focusedContainerColor = KeptColors.InputFill,
    unfocusedContainerColor = KeptColors.InputFill,
    focusedTextColor = KeptColors.InkPrimary,
    unfocusedTextColor = KeptColors.InkPrimary,
    focusedLabelColor = KeptColors.InkSecondary,
    unfocusedLabelColor = KeptColors.InkMuted,
    focusedPlaceholderColor = KeptColors.InkMuted,
    unfocusedPlaceholderColor = KeptColors.InkMuted,
    focusedLeadingIconColor = KeptColors.InkSecondary,
    unfocusedLeadingIconColor = KeptColors.InkMuted,
    cursorColor = KeptColors.Accent,
)

@Composable
fun KeptTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    leadingIcon: KeptIcon? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    var focusTick by remember { mutableIntStateOf(0) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        leadingIcon = leadingIcon?.let {
            { KeptAnimatedIcon(it, LocalContentColor.current, Modifier.size(18.dp), trigger = focusTick) }
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = keptFieldColors(),
        textStyle = MaterialTheme.typography.bodyMedium,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.isFocused) focusTick += 1 },
    )
}

/** Single-choice pills that wrap onto more lines when needed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable (T) -> Unit)? = null,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Row(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) KeptColors.InkPrimary else KeptColors.SurfaceElevated)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                leading?.invoke(option)
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) KeptColors.Canvas else KeptColors.InkSecondary,
                )
            }
        }
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = KeptColors.InkSecondary,
        modifier = modifier,
    )
}

@Composable
fun UrlHint(check: UrlValidation?) {
    when (check) {
        null -> Unit
        is UrlValidation.Valid -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            LucideCheckIcon(
                tint = KeptColors.ValidGreen,
                playOnAppear = true,
                modifier = Modifier.size(15.dp),
            )
            Text(check.domain, style = MaterialTheme.typography.labelSmall, color = KeptColors.ValidGreen)
        }
        is UrlValidation.Invalid -> Text(check.error, style = MaterialTheme.typography.labelSmall, color = KeptColors.ErrorRed)
    }
}

@Composable
fun FormError(text: String?) {
    if (text != null) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = KeptColors.ErrorRed)
    }
}

/** Container for an inline "add" form inside a page section. */
@Composable
fun InlineForm(
    title: String,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = KeptColors.Surface,
        border = BorderStroke(1.dp, KeptColors.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(KeptSpace.l),
            verticalArrangement = Arrangement.spacedBy(KeptSpace.m),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = KeptColors.InkPrimary,
                    modifier = Modifier.weight(1f),
                )
                CircleIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close",
                    onClick = onClose,
                    size = 32.dp,
                    iconSize = 16.dp,
                    container = KeptColors.SurfaceElevated,
                    tint = KeptColors.InkSecondary,
                )
            }
            content()
        }
    }
}

fun submitLabel(isSignedIn: Boolean, submitting: Boolean, action: String = "Save"): String = when {
    submitting -> "Saving…"
    isSignedIn -> action
    else -> "Sign in & ${action.lowercase()}"
}

fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
