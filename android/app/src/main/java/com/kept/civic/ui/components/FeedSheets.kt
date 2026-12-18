package com.kept.civic.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kept.civic.model.CivicPromise
import com.kept.civic.model.PhotoChoice
import com.kept.civic.model.RoleFilter
import com.kept.civic.model.StatusFilter
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateImageUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace

/** One tappable line in a menu sheet. */
@Composable
fun MenuRow(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = KeptColors.InkPrimary) {
    MenuRow(
        leading = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) },
        label = label,
        onClick = onClick,
        tint = tint,
    )
}

/** One tappable line in a menu sheet with a custom animated icon. */
@Composable
fun MenuRow(
    leading: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit,
    tint: Color = KeptColors.InkPrimary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KeptSpace.l),
    ) {
        leading()
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
fun FilterSheet(
    roleFilter: RoleFilter,
    statusFilter: StatusFilter,
    isSignedIn: Boolean,
    onRoleFilter: (RoleFilter) -> Unit,
    onStatusFilter: (StatusFilter) -> Unit,
    onReset: () -> Unit,
    onShuffle: () -> Unit,
    onDismiss: () -> Unit,
) {
    KeptSheet(onDismiss = onDismiss, title = "Filter") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel("Show")
            ChoiceChips(
                options = RoleFilter.entries.filter { it != RoleFilter.SAVED || isSignedIn },
                selected = roleFilter,
                label = { it.label },
                onSelect = onRoleFilter,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel("Status")
            ChoiceChips(
                options = StatusFilter.entries,
                selected = statusFilter,
                label = { it.label },
                onSelect = onStatusFilter,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = KeptSpace.s),
            horizontalArrangement = Arrangement.spacedBy(KeptSpace.s),
        ) {
            SecondaryButton(
                text = "Shuffle",
                leading = {
                    LucideDiceIcon(
                        tint = KeptColors.InkPrimary,
                        playOnAppear = true,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = { onShuffle(); onDismiss() },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(text = "Reset", onClick = onReset, modifier = Modifier.weight(1f))
        }
        PrimaryButton(text = "Done", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun AccountSheet(
    userName: String?,
    onSignIn: () -> Unit,
    onShowSaved: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
    points: Int = 0,
    onOpenPoints: () -> Unit = {},
    isModerator: Boolean = false,
    queueCount: Int = 0,
    onOpenQueue: () -> Unit = {},
) {
    KeptSheet(onDismiss = onDismiss) {
        if (userName == null) {
            Text("Sign in", style = MaterialTheme.typography.headlineSmall, color = KeptColors.InkPrimary)
            Text(
                "Save promises, add evidence and post your own.",
                style = MaterialTheme.typography.bodyMedium,
                color = KeptColors.InkSecondary,
            )
            PrimaryButton(text = "Continue with Google", onClick = { onDismiss(); onSignIn() }, modifier = Modifier.fillMaxWidth())
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KeptSpace.m)) {
                Avatar(name = userName, size = 56.dp)
                Column {
                    Text(userName, style = MaterialTheme.typography.titleLarge, color = KeptColors.InkPrimary)
                    MetaText("Signed in with Google")
                }
            }
            Column {
                MenuRow(
                    leading = { LucideShieldCheckIcon(tint = KeptColors.InkPrimary, playOnAppear = true, modifier = Modifier.size(22.dp)) },
                    label = "Kept Points · $points",
                    onClick = { onOpenPoints(); onDismiss() },
                )
                if (isModerator) {
                    MenuRow(
                        leading = { LucideCheckIcon(tint = KeptColors.InkPrimary, playOnAppear = true, modifier = Modifier.size(22.dp)) },
                        label = if (queueCount > 0) "Review queue · $queueCount waiting" else "Review queue",
                        onClick = { onOpenQueue(); onDismiss() },
                    )
                }
                MenuRow(
                    leading = { LucideBookmarkIcon(tint = KeptColors.InkPrimary, playOnAppear = true, modifier = Modifier.size(22.dp)) },
                    label = "Saved promises",
                    onClick = { onShowSaved(); onDismiss() },
                )
                MenuRow(Icons.AutoMirrored.Rounded.Logout, "Sign out", onClick = { onSignOut(); onDismiss() }, tint = KeptColors.InkSecondary)
            }
        }
    }
}

/** The "More" menu for one post. */
@Composable
fun PostActionsSheet(
    promise: CivicPromise,
    isOwner: Boolean,
    onCheckStatus: () -> Unit,
    onOpenSource: () -> Unit,
    onSurprise: () -> Unit,
    onChangePhoto: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    KeptSheet(onDismiss = onDismiss) {
        Text(
            promise.title,
            style = MaterialTheme.typography.titleMedium,
            color = KeptColors.InkSecondary,
            maxLines = 2,
        )
        Column {
            MenuRow(
                leading = { LucideShieldCheckIcon(tint = KeptColors.InkPrimary, playOnAppear = true, modifier = Modifier.size(22.dp)) },
                label = "Check the status",
                onClick = { onDismiss(); onCheckStatus() },
            )
            MenuRow(Icons.AutoMirrored.Rounded.OpenInNew, "Open original source", onClick = { onDismiss(); onOpenSource() })
            MenuRow(
                leading = { LucideDiceIcon(tint = KeptColors.InkPrimary, playOnAppear = true, modifier = Modifier.size(22.dp)) },
                label = "Surprise me",
                onClick = { onDismiss(); onSurprise() },
            )
            if (isOwner) {
                MenuRow(
                    leading = { LucideImageIcon(tint = KeptColors.InkPrimary, playOnAppear = true, modifier = Modifier.size(22.dp)) },
                    label = if (promise.imageUrl.isBlank()) "Add a photo" else "Change photo",
                    onClick = { onDismiss(); onChangePhoto() },
                )
                MenuRow(Icons.Outlined.DeleteOutline, "Remove post", onClick = { confirmDelete = true }, tint = KeptColors.ErrorRed)
            }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Remove this post?",
            text = "It leaves the feed, but it isn't erased: the Kept Archive keeps the promise and everything " +
                "people added to it, marked as removed. No one can add to it after this. This can't be undone.",
            confirmLabel = "Remove",
            onConfirm = { confirmDelete = false; onDismiss(); onDelete() },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Pick a photo for a post you own: from the phone, from a link, or remove it. */
@Composable
fun PhotoSheet(
    hasPhoto: Boolean,
    onChoose: (PhotoChoice?) -> Unit,
    onDismiss: () -> Unit,
) {
    var linkMode by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onChoose(PhotoChoice.Device(uri))
            onDismiss()
        }
    }
    KeptSheet(onDismiss = onDismiss, title = "Photo") {
        if (!linkMode) {
            Column {
                MenuRow(
                    leading = { LucideImageIcon(tint = KeptColors.InkPrimary, playOnAppear = true, modifier = Modifier.size(22.dp)) },
                    label = "Choose from phone",
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
                MenuRow(Icons.Outlined.Link, "Paste an image link", onClick = { linkMode = true })
                if (hasPhoto) {
                    MenuRow(Icons.Outlined.HideImage, "Remove photo", onClick = { onChoose(null); onDismiss() }, tint = KeptColors.ErrorRed)
                }
            }
        } else {
            KeptTextField(
                value = link,
                onValueChange = { link = it; error = null },
                label = "Image link",
                placeholder = "https://…/photo.jpg",
                leadingIcon = Icons.Outlined.Link,
                keyboardType = KeyboardType.Uri,
            )
            FormError(error)
            PrimaryButton(
                text = "Use this photo",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    when (val check = validateImageUrl(link)) {
                        is UrlValidation.Valid -> { onChoose(PhotoChoice.Link(check.url)); onDismiss() }
                        is UrlValidation.Invalid -> error = check.error
                    }
                },
            )
        }
    }
}
