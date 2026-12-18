package com.kept.civic.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PhotoChoice
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateImageUrl
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import com.kept.civic.ui.theme.KeptSpace
import kotlinx.coroutines.launch

@Composable
fun PostPromiseSheet(
    isSignedIn: Boolean,
    uploadingPhoto: Boolean,
    onDismiss: () -> Unit,
    onCreatePromise: suspend (
        officialName: String,
        officialRole: OfficialRole,
        location: String,
        category: PolicyCategory,
        title: String,
        details: String,
        targetDate: String,
        status: PromiseStatus,
        sourceUrl: String,
        sourceTitle: String,
        sourceDomain: String,
        photo: PhotoChoice?,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<PhotoChoice?>(null) }
    var linkEntry by remember { mutableStateOf<String?>(null) }
    var officialName by remember { mutableStateOf("") }
    var officialRole by remember { mutableStateOf(OfficialRole.MAYOR) }
    var location by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PolicyCategory.TRANSIT) }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(PromiseStatus.PENDING) }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photo = PhotoChoice.Device(uri)
            linkEntry = null
        }
    }

    KeptSheet(onDismiss = onDismiss, title = "New promise") {
        // Start from the source: Kept reads the page and fills in what it can.
        FieldLabel("Start from a link")
        MetaText("Paste a news article or official page. Kept fills in what it can.", maxLines = 2)
        SourceFields(
            url = sourceUrl,
            onUrlChange = { sourceUrl = it },
            title = sourceTitle,
            onTitleChange = { sourceTitle = it },
            onArticle = { a ->
                if (title.isBlank()) title = a.title.fit(160)
                if (details.isBlank()) details = a.description.fit(600)
                if (photo == null && validateImageUrl(a.imageUrl) is UrlValidation.Valid) photo = PhotoChoice.Link(a.imageUrl)
            },
        )

        // Photo
        PhotoPickerBox(
            photo = photo,
            onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemove = { photo = null },
        )
        if (photo == null) {
            if (linkEntry == null) {
                TextAction(
                    text = "Or paste an image link",
                    icon = Icons.Outlined.Link,
                    onClick = { linkEntry = "" },
                    color = KeptColors.InkSecondary,
                    modifier = Modifier.offset(x = (-10).dp),
                )
            } else {
                val check = remember(linkEntry) { linkEntry?.takeIf { it.isNotBlank() }?.let { validateImageUrl(it) } }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeptTextField(
                        value = linkEntry.orEmpty(),
                        onValueChange = { linkEntry = it },
                        label = "Image link",
                        placeholder = "https://…/photo.jpg",
                        keyboardType = KeyboardType.Uri,
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                        text = "Use",
                        enabled = check is UrlValidation.Valid,
                        onClick = {
                            (check as? UrlValidation.Valid)?.let { photo = PhotoChoice.Link(it.url); linkEntry = null }
                        },
                    )
                }
                if (check is UrlValidation.Invalid) UrlHint(check)
            }
        }

        // Who
        FieldLabel("Who made it")
        KeptTextField(
            value = officialName,
            onValueChange = { if (it.length <= 100) officialName = it },
            label = "Official or government",
            placeholder = "e.g. Mayor Karen Bass",
        )
        ChoiceChips(
            options = OfficialRole.entries,
            selected = officialRole,
            label = { it.label },
            onSelect = { officialRole = it },
        )
        KeptTextField(
            value = location,
            onValueChange = { if (it.length <= 80) location = it },
            label = "Where",
            placeholder = "e.g. Denver, CO",
        )

        // What
        FieldLabel("The promise")
        KeptTextField(
            value = title,
            onValueChange = { if (it.length <= 160) title = it },
            label = "Headline",
            placeholder = "e.g. Build 40 miles of protected bike lanes",
            singleLine = false,
            maxLines = 3,
        )
        KeptTextField(
            value = details,
            onValueChange = { if (it.length <= 600) details = it },
            label = "How we'll know it's done",
            singleLine = false,
            minLines = 2,
        )
        ChoiceChips(
            options = PolicyCategory.entries,
            selected = category,
            label = { it.label },
            onSelect = { category = it },
        )
        KeptTextField(
            value = targetDate,
            onValueChange = { if (it.length <= 32) targetDate = it },
            label = "Deadline",
            placeholder = "e.g. Dec 2027",
        )
        FieldLabel("Status today")
        ChoiceChips(
            options = PromiseStatus.entries,
            selected = status,
            label = { it.label },
            onSelect = { status = it },
            leading = { StatusDot(it) },
        )

        FormError(error)
        PrimaryButton(
            text = when {
                uploadingPhoto -> "Uploading photo…"
                submitting -> "Posting…"
                isSignedIn -> "Post"
                else -> "Sign in & post"
            },
            loading = submitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val cleanOfficial = officialName.trim()
                val cleanLocation = location.trim()
                val cleanTitle = title.trim()
                val cleanDetails = details.trim()
                val cleanTarget = targetDate.trim()
                val cleanSourceTitle = sourceTitle.trim()
                val validated = validateSourceUrl(sourceUrl)
                error = when {
                    cleanOfficial.length < 2 -> "Enter who made the promise (2–100 characters)."
                    cleanLocation.length < 2 -> "Enter a city, state or country (2–80 characters)."
                    cleanTitle.length < 10 -> "Write the promise in a sentence (10–160 characters)."
                    cleanDetails.length < 15 -> "Say how we'll know it's done (15–600 characters)."
                    cleanTarget.length < 4 -> "Add a deadline or timeframe."
                    validated is UrlValidation.Invalid -> validated.error
                    cleanSourceTitle.length < 3 -> "Add a source title (3–140 characters)."
                    else -> null
                }
                if (error == null && validated is UrlValidation.Valid) {
                    submitting = true
                    scope.launch {
                        val ok = onCreatePromise(
                            cleanOfficial, officialRole, cleanLocation, category, cleanTitle, cleanDetails,
                            cleanTarget, status, validated.url, cleanSourceTitle, validated.domain, photo,
                        )
                        submitting = false
                        if (ok) onDismiss()
                    }
                }
            },
        )
    }
}

@Composable
private fun PhotoPickerBox(photo: PhotoChoice?, onPick: () -> Unit, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(20.dp))
            .background(KeptColors.InputFill)
            .clickable(onClick = onPick),
        contentAlignment = Alignment.Center,
    ) {
        if (photo == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KeptSpace.s)) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = KeptColors.InkSecondary, modifier = Modifier.size(32.dp))
                Text("Add a photo", style = MaterialTheme.typography.titleSmall, color = KeptColors.InkPrimary)
                MetaText("Optional · shown full screen in the feed")
            }
        } else {
            AsyncImage(
                model = when (photo) {
                    is PhotoChoice.Device -> photo.uri
                    is PhotoChoice.Link -> photo.url
                },
                contentDescription = "Selected photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            CircleIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "Remove photo",
                onClick = onRemove,
                size = 36.dp,
                iconSize = 18.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            )
        }
    }
}
