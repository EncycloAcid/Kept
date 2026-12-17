package com.kept.civic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kept.civic.model.BackdropKey
import com.kept.civic.model.OfficialRole
import com.kept.civic.model.PolicyCategory
import com.kept.civic.model.PromiseStatus
import com.kept.civic.model.UrlValidation
import com.kept.civic.model.validateSourceUrl
import com.kept.civic.ui.theme.KeptColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostPromiseBottomSheet(
    isSignedIn: Boolean,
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
        backdropKey: BackdropKey,
    ) -> Boolean,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var officialName by remember { mutableStateOf("") }
    var officialRole by remember { mutableStateOf(OfficialRole.MAYOR) }
    var location by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PolicyCategory.TRANSIT) }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("2027-12-31") }
    var status by remember { mutableStateOf(PromiseStatus.PENDING) }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceTitle by remember { mutableStateOf("") }
    var backdropKey by remember { mutableStateOf(BackdropKey.CITY_HALL) }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val liveUrlCheck = remember(sourceUrl) {
        if (sourceUrl.isBlank()) null else validateSourceUrl(sourceUrl)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KeptColors.SheetBg,
        contentColor = KeptColors.InkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NEW CIVIC RECORD",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = KeptColors.WarmGold,
                    )
                    Text(
                        text = "Log a Public Promise",
                        style = MaterialTheme.typography.headlineSmall,
                        color = KeptColors.InkPrimary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = KeptColors.InkSecondary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0x18E6C78C),
                border = BorderStroke(1.dp, Color(0x3DE6C78C)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(11.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = KeptColors.WarmGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Every promise on Kept requires a verifiable primary source URL.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = KeptColors.InkSecondary,
                    )
                }
            }

            OutlinedTextField(
                value = officialName,
                onValueChange = { if (it.length <= 100) officialName = it },
                label = { Text("Official or City *") },
                placeholder = { Text("e.g., Mayor Karen Bass or City of Denver") },
                singleLine = true,
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = location,
                onValueChange = { if (it.length <= 80) location = it },
                label = { Text("Location *") },
                placeholder = { Text("e.g., Denver, CO") },
                singleLine = true,
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel("Office level")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OfficialRole.entries.forEach { role ->
                    SelectableChip(
                        label = role.label,
                        selected = officialRole == role,
                        onClick = { officialRole = role },
                    )
                }
            }

            SectionLabel("Policy area")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PolicyCategory.entries.forEach { cat ->
                    SelectableChip(
                        label = cat.label,
                        selected = category == cat,
                        onClick = { category = cat },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 160) title = it },
                label = { Text("Promised goal headline * (${title.length}/160)") },
                placeholder = { Text("e.g., Build 40 miles of protected bike lanes by 2027") },
                singleLine = false,
                maxLines = 3,
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = details,
                onValueChange = { if (it.length <= 600) details = it },
                label = { Text("Measurable details * (${details.length}/600)") },
                placeholder = { Text("Specific benchmark, budget, or deliverable confirming completion") },
                minLines = 3,
                maxLines = 5,
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = targetDate,
                onValueChange = { if (it.length <= 32) targetDate = it },
                label = { Text("Target deadline *") },
                placeholder = { Text("2027-12-31 or Q4 2027") },
                singleLine = true,
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel("Current status")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    PromiseStatus.PENDING,
                    PromiseStatus.IN_PROGRESS,
                    PromiseStatus.KEPT,
                    PromiseStatus.BROKEN,
                ).forEach { st ->
                    SelectableChip(
                        label = st.label,
                        selected = status == st,
                        onClick = { status = st },
                    )
                }
            }

            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it },
                label = { Text("Primary source URL *") },
                placeholder = { Text("https://official.gov/announcement-or-report") },
                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                singleLine = true,
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            when (val check = liveUrlCheck) {
                is UrlValidation.Valid -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = KeptColors.ValidGreen,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Source domain verified: ${check.domain}",
                            fontSize = 12.sp,
                            color = KeptColors.ValidGreen,
                        )
                    }
                }
                is UrlValidation.Invalid -> {
                    Text(text = check.error, fontSize = 12.sp, color = KeptColors.ErrorRed)
                }
                null -> Unit
            }

            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { if (it.length <= 140) sourceTitle = it },
                label = { Text("Source title *") },
                placeholder = { Text("e.g., Official City Budget Brief or Reuters") },
                singleLine = true,
                colors = keptFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel("Card visual atmosphere")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BackdropKey.entries.forEach { option ->
                    val selected = backdropKey == option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = 2.dp,
                                color = if (selected) KeptColors.WarmGold else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { backdropKey = option },
                    ) {
                        Image(
                            painter = painterResource(id = option.drawableRes),
                            contentDescription = option.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color(0xC7090A0C))
                                .padding(vertical = 3.dp, horizontal = 4.dp),
                        ) {
                            Text(
                                text = option.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KeptColors.InkPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            error?.let { errMsg ->
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0x33B83333),
                    border = BorderStroke(1.dp, Color(0x8CB83333)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errMsg,
                        fontSize = 12.sp,
                        color = Color(0xFFFFD0D0),
                        modifier = Modifier.padding(11.dp),
                    )
                }
            }

            Button(
                enabled = !submitting,
                onClick = {
                    val cleanOfficial = officialName.trim()
                    val cleanLocation = location.trim()
                    val cleanTitle = title.trim()
                    val cleanDetails = details.trim()
                    val cleanTarget = targetDate.trim()
                    val cleanSourceTitle = sourceTitle.trim()

                    when {
                        cleanOfficial.length < 2 -> {
                            error = "Enter the official, city, or governing body name (2–100 chars)."
                            return@Button
                        }
                        cleanLocation.length < 2 -> {
                            error = "Enter a city, state, or country (2–80 chars)."
                            return@Button
                        }
                        cleanTitle.length < 10 -> {
                            error = "Write a clear promise headline (10–160 chars)."
                            return@Button
                        }
                        cleanDetails.length < 15 -> {
                            error = "Add measurable details (15–600 chars)."
                            return@Button
                        }
                        cleanTarget.length < 4 -> {
                            error = "Specify a target date or timeframe."
                            return@Button
                        }
                        cleanSourceTitle.length < 3 -> {
                            error = "Add a source title or publication label (3–140 chars)."
                            return@Button
                        }
                    }

                    val validated = validateSourceUrl(sourceUrl)
                    if (validated !is UrlValidation.Valid) {
                        error = (validated as UrlValidation.Invalid).error
                        return@Button
                    }

                    error = null
                    submitting = true
                    scope.launch {
                        val ok = onCreatePromise(
                            cleanOfficial,
                            officialRole,
                            cleanLocation,
                            category,
                            cleanTitle,
                            cleanDetails,
                            cleanTarget,
                            status,
                            validated.url,
                            cleanSourceTitle,
                            validated.domain,
                            backdropKey,
                        )
                        submitting = false
                        if (ok) onDismiss()
                    }
                },
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KeptColors.WarmGold,
                    contentColor = KeptColors.WarmGoldInk,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text(
                    text = when {
                        submitting -> "Publishing promise…"
                        isSignedIn -> "Publish to Kept feed"
                        else -> "Sign in with Google & publish"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = KeptColors.InkSecondary,
    )
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) KeptColors.InkPrimary else KeptColors.InputBg,
        border = BorderStroke(1.dp, if (selected) Color.Transparent else KeptColors.BorderSubtle),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) KeptColors.StudioBg else KeptColors.InkSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
