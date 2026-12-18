package com.example.ui.welcome

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanyProfile
import com.example.ui.theme.AvatarBadgeSurface
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CharterBlueStart
import com.example.ui.theme.CharterVioletEnd
import com.example.ui.theme.CyanInk
import com.example.ui.theme.DispatchCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.HighwayGoldMuted
import com.example.ui.theme.InputSurface
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextKicker
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.welcome.components.HighwayEmblem
import com.example.ui.welcome.components.NightHighwayBackdrop
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    uiState: WelcomeUiState,
    onToggleCreateCompany: () -> Unit,
    onCompanyNameChanged: (String) -> Unit,
    onClearInput: () -> Unit,
    onSubmitCompany: () -> Unit,
    onOpenHeadquarters: () -> Unit,
    onDismissHeadquarters: () -> Unit,
    onOpenCreateForRename: () -> Unit,
    onDismissCreatedNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val greetingRes = remember { resolveGreetingStringRes() }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = NightBase,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NightHighwayBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                HighwayEmblem()

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(id = greetingRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextKicker,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(26.dp))

                // Active company card appears cleanly once created
                AnimatedVisibility(
                    visible = uiState.activeCompany != null,
                    enter = fadeIn() + expandVertically(animationSpec = spring()),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.activeCompany?.let { company ->
                        Column {
                            ActiveCompanyCard(
                                company = company,
                                onPlayClick = onOpenHeadquarters,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }

                // Inline confirmation chip right after creating a company
                AnimatedVisibility(
                    visible = uiState.justCreatedCompanyName != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    uiState.justCreatedCompanyName?.let { createdName ->
                        Column {
                            CreatedConfirmationChip(
                                companyName = createdName,
                                onDismiss = onDismissCreatedNotice,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }

                // Create New Company toggle button + expandable field
                CreateCompanyToggleSection(
                    isExpanded = uiState.isCreateFormExpanded,
                    companyNameInput = uiState.companyNameInput,
                    inputError = uiState.inputError,
                    isSubmitting = uiState.isSubmitting,
                    onToggle = onToggleCreateCompany,
                    onNameChanged = onCompanyNameChanged,
                    onClearInput = onClearInput,
                    onSubmit = onSubmitCompany,
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Signature gradient highlight card styled like reference
                StarterCharterCard()

                Spacer(modifier = Modifier.height(14.dp))

                // Warm gold-bordered dispatch card styled like reference
                NightDispatchCard()

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
        }
    }

    if (uiState.showHeadquartersSheet && uiState.activeCompany != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissHeadquarters,
            sheetState = sheetState,
            containerColor = Color(0xFF13171E),
            contentColor = TextPrimary,
            contentWindowInsets = { WindowInsets.safeDrawing },
        ) {
            HeadquartersReadySheetContent(
                company = uiState.activeCompany,
                onEnterDashboard = {
                    onDismissHeadquarters()
                    onOpenHeadquarters()
                },
                onRenameClick = onOpenCreateForRename,
                onCloseClick = onDismissHeadquarters,
            )
        }
    }
}

@Composable
private fun ActiveCompanyCard(
    company: CompanyProfile,
    onPlayClick: () -> Unit,
) {
    val formattedCapital = remember(company.capitalDollars) {
        "$" + NumberFormat.getNumberInstance(Locale.US).format(company.capitalDollars)
    }
    val rigsText = if (company.rigCount == 1) {
        stringResource(id = R.string.starting_rig_singular)
    } else {
        "${company.rigCount} Rigs"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_company_card")
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlayClick),
        shape = RoundedCornerShape(22.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AvatarBadgeSurface),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = company.initials,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.continue_hauling_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextKicker,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = company.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("active_company_name"),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        id = R.string.company_stats_template,
                        company.day,
                        formattedCapital,
                        rigsText,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(ElectricCyan)
                    .clickable(onClick = onPlayClick)
                    .testTag("continue_play_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(id = R.string.cd_company_play),
                    tint = CyanInk,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun CreateCompanyToggleSection(
    isExpanded: Boolean,
    companyNameInput: String,
    inputError: CompanyNameError?,
    isSubmitting: Boolean,
    onToggle: () -> Unit,
    onNameChanged: (String) -> Unit,
    onClearInput: () -> Unit,
    onSubmit: () -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "create_toggle_chevron",
    )
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            focusRequester.requestFocus()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Primary pill toggle button styled after the reference action pills
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onToggle)
                .testTag("create_company_toggle"),
            shape = RoundedCornerShape(24.dp),
            color = PillSurface,
            border = BorderStroke(
                width = 1.dp,
                color = if (isExpanded) ElectricCyan.copy(alpha = 0.65f) else PillBorder,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddBusiness,
                    contentDescription = null,
                    tint = if (isExpanded) ElectricCyan else TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.create_new_company),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(id = R.string.cd_toggle_create),
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation),
                )
            }
        }

        // Expandable Company Name input & submit panel
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + expandVertically(animationSpec = spring()),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("create_company_panel"),
                shape = RoundedCornerShape(22.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.company_name_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = "${companyNameInput.length}/${WelcomeViewModel.MAX_COMPANY_NAME_LENGTH}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextKicker,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = stringResource(id = R.string.create_new_company_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = companyNameInput,
                        onValueChange = onNameChanged,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("company_name_input"),
                        placeholder = {
                            Text(
                                text = stringResource(id = R.string.company_name_placeholder),
                                color = TextKicker,
                            )
                        },
                        singleLine = true,
                        isError = inputError != null,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = InputSurface,
                            unfocusedContainerColor = InputSurface,
                            errorContainerColor = InputSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = PillBorder,
                            errorBorderColor = ErrorCoral,
                            cursorColor = ElectricCyan,
                        ),
                        trailingIcon = {
                            if (companyNameInput.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearInput,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(id = R.string.cd_clear_input),
                                        tint = TextSecondary,
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                keyboardController?.hide()
                                onSubmit()
                            },
                        ),
                    )

                    if (inputError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val errorText = when (inputError) {
                            CompanyNameError.EMPTY -> stringResource(id = R.string.company_name_error_empty)
                            CompanyNameError.TOO_SHORT -> stringResource(id = R.string.company_name_error_short)
                        }
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorCoral,
                            modifier = Modifier.testTag("company_name_error"),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onToggle,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("cancel_create_button"),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.cancel_action),
                                color = TextSecondary,
                            )
                        }

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                onSubmit()
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("submit_company_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = CyanInk,
                            ),
                        ) {
                            Text(
                                text = stringResource(id = R.string.submit_company),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatedConfirmationChip(
    companyName: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onDismiss)
            .testTag("created_confirmation_banner"),
        shape = RoundedCornerShape(16.dp),
        color = ElectricCyan.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "$companyName is open for business.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StarterCharterCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(CharterBlueStart, CharterVioletEnd),
                ),
            )
            .padding(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.charter_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .padding(horizontal = 9.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.new_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = CharterBlueStart,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.charter_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
private fun NightDispatchCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, HighwayGoldMuted.copy(alpha = 0.72f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DispatchCrimson),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Route,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.highway_notes_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(id = R.string.highway_notes_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun HeadquartersReadySheetContent(
    company: CompanyProfile,
    onEnterDashboard: () -> Unit,
    onRenameClick: () -> Unit,
    onCloseClick: () -> Unit,
) {
    val formattedCapital = remember(company.capitalDollars) {
        "$" + NumberFormat.getNumberInstance(Locale.US).format(company.capitalDollars)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(HighwayGold.copy(alpha = 0.16f))
                    .border(1.dp, HighwayGold.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = company.initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = HighwayGold,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(id = R.string.hq_sheet_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
                Text(
                    text = company.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(id = R.string.hq_sheet_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = PillSurface,
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HqStatRow(
                    label = stringResource(id = R.string.hq_stat_capital_label),
                    value = formattedCapital,
                )
                HqStatRow(
                    label = stringResource(id = R.string.hq_stat_fleet_label),
                    value = stringResource(id = R.string.hq_stat_fleet_value),
                )
                HqStatRow(
                    label = stringResource(id = R.string.hq_stat_status_label),
                    value = stringResource(id = R.string.hq_stat_status_value),
                    valueColor = ElectricCyan,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextButton(
                onClick = onRenameClick,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.hq_sheet_rename),
                    color = TextSecondary,
                )
            }
            Button(
                onClick = onEnterDashboard,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("hq_sheet_enter_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = CyanInk,
                ),
            ) {
                Text(
                    text = stringResource(id = R.string.hq_sheet_enter_dashboard),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HqStatRow(
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun resolveGreetingStringRes(): Int {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> R.string.greeting_morning
        in 12..16 -> R.string.greeting_afternoon
        in 17..20 -> R.string.greeting_evening
        else -> R.string.greeting_night
    }
}
