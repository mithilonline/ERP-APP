package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.ErpNextConfig
import com.example.ui.components.verticalScrollbar
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.BurntRust
import com.example.ui.theme.CardBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimarySlateInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryCharcoalInk
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledCrimson
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.WarmAlabaster
import com.example.ui.theme.WarmApricotWash
import com.example.ui.viewmodel.AuthUiState

@Composable
fun FrappeLoginScreen(
    authState: AuthUiState,
    isOnline: Boolean,
    onSiteUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var passwordVisible by remember { mutableStateOf(false) }
    val hasValidPreFilledUrl = ErpNextConfig.isValidHttpsUrl(
        ErpNextConfig.normalizeHttpsSiteUrl(authState.siteUrlInput)
    )
    var showServerEditor by remember(authState.siteUrlInput.isBlank()) {
        mutableStateOf(!hasValidPreFilledUrl)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = BlazeOrange,
        unfocusedBorderColor = CardBorder,
        focusedLabelColor = BurntRust,
        unfocusedLabelColor = SecondaryCharcoalInk,
        focusedLeadingIconColor = BlazeOrange,
        unfocusedLeadingIconColor = SecondaryCharcoalInk,
        cursorColor = BlazeOrange,
        focusedTextColor = PrimarySlateInk,
        unfocusedTextColor = PrimarySlateInk,
        focusedContainerColor = PureWhite,
        unfocusedContainerColor = PureWhite
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WarmAlabaster)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val loginScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScrollbar(loginScrollState)
                .verticalScroll(loginScrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Branded Orange Daylight Header Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large),
                color = BlazeOrange,
                shadowElevation = 2.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_order_hero_1797048638525),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .align(Alignment.CenterEnd),
                        alpha = 0.22f
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        BurntRust.copy(alpha = 0.96f),
                                        BlazeOrange.copy(alpha = 0.90f),
                                        BlazeOrange.copy(alpha = 0.80f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhite.copy(alpha = 0.20f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "FRAPPE ERPNEXT AUTH",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = PureWhite
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "Sign in with your Frappe ERPNext account to book and manage event sales orders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            if (!isOnline) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusPendingBg,
                    border = BorderStroke(1.dp, StatusPendingAmber.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_offline_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = "No internet connection",
                            tint = StatusPendingAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "No internet connection. Connect to Wi-Fi or mobile data to sign in with Frappe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusPendingAmber
                        )
                    }
                }
            }

            if (!authState.infoMessage.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = WarmApricotWash,
                    border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = BurntRust,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = authState.infoMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = BurntRust
                        )
                    }
                }
            }

            // Sign In Form Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.login_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimarySlateInk
                    )

                    // Compact ERPNext Server pill when pre-filled, with toggle to edit
                    if (hasValidPreFilledUrl && !showServerEditor) {
                        val hostLabel = remember(authState.siteUrlInput) {
                            val normalized = ErpNextConfig.normalizeHttpsSiteUrl(authState.siteUrlInput)
                            runCatching { android.net.Uri.parse(normalized).host }.getOrNull()
                                ?: authState.siteUrlInput
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = WarmApricotWash,
                            border = BorderStroke(1.dp, BlazeOrange.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Cloud,
                                        contentDescription = null,
                                        tint = BlazeOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "ERPNEXT SERVER",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = BurntRust
                                        )
                                        Text(
                                            text = hostLabel,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = PrimarySlateInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { showServerEditor = true },
                                    modifier = Modifier.testTag("login_change_server_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.cd_change_server),
                                        tint = BlazeOrange,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Change", color = BlazeOrange, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showServerEditor || !hasValidPreFilledUrl) {
                        OutlinedTextField(
                            value = authState.siteUrlInput,
                            onValueChange = onSiteUrlChange,
                            label = { Text("ERPNext Server URL") },
                            placeholder = { Text("https://your-site.erpnext.com") },
                            leadingIcon = { Icon(Icons.Filled.Cloud, contentDescription = null) },
                            supportingText = {
                                Text("HTTPS URL of your Frappe ERPNext site")
                            },
                            singleLine = true,
                            enabled = !authState.isLoggingIn,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            colors = fieldColors,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_site_url_input")
                        )
                    }

                    OutlinedTextField(
                        value = authState.usernameInput,
                        onValueChange = onUsernameChange,
                        label = { Text("Frappe Email or Username") },
                        placeholder = { Text("sales@company.com") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        enabled = !authState.isLoggingIn,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        colors = fieldColors,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    OutlinedTextField(
                        value = authState.passwordInput,
                        onValueChange = onPasswordChange,
                        label = { Text("Password") },
                        placeholder = { Text("Enter your Frappe password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("login_toggle_password_button")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) {
                                        stringResource(R.string.cd_hide_password)
                                    } else {
                                        stringResource(R.string.cd_show_password)
                                    },
                                    tint = SecondaryCharcoalInk
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        enabled = !authState.isLoggingIn,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onLoginSubmit()
                            }
                        ),
                        colors = fieldColors,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    if (!authState.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StatusCancelledBg,
                            border = BorderStroke(1.dp, StatusCancelledCrimson.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = StatusCancelledCrimson,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(18.dp)
                                )
                                Text(
                                    text = authState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusCancelledCrimson
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onLoginSubmit()
                        },
                        enabled = !authState.isLoggingIn && isOnline,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlazeOrange,
                            contentColor = PureWhite
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_button")
                    ) {
                        if (authState.isLoggingIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Signing in with Frappe…",
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.login_button),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Security & Multi-User Note
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = PureWhite,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = BlazeOrange,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = "Authenticates directly via Frappe session auth over HTTPS. Orders, deliveries, and permissions are tied to your Frappe user account, and signing out clears cached data on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryCharcoalInk
                    )
                }
            }
        }
    }
}
