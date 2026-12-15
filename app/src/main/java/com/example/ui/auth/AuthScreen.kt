package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.util.Log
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.core.SeaStrings
import com.example.data.BotDirectory
import com.example.data.UserPrivate
import com.example.ui.components.AnimatedOceanBackdrop
import com.example.ui.components.AvatarCatalog
import com.example.ui.components.AvatarLabeledChip
import com.example.ui.components.SeaWaveLogo
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SeaFoam
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Konfigurasi Google Sign-In belum ditemukan (default_web_client_id)")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context as Activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipe kredensial tidak dikenali")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Login gagal")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    strings: SeaStrings,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AnimatedOceanBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite.copy(alpha = 0.96f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SeaWaveLogo(size = 84.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.displaySmall,
                        color = com.example.ui.theme.PureBlack
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.theme.PureBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))

                    Surface(
                        color = SeaFoam.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Keamanan satu akun",
                                tint = OceanBlue
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.singleAccountNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = com.example.ui.theme.PureBlack
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            color = com.example.ui.theme.PureBlack,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Button(
                        onClick = {
                            isLoading = true
                            errorMsg = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LagoonCyan,
                            contentColor = com.example.ui.theme.PureBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = com.example.ui.theme.PureBlack,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = strings.signInGoogle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = com.example.ui.theme.PureBlack
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneVerificationScreen(
    strings: SeaStrings,
    onVerified: (String) -> Unit
) {
    var phone by remember { mutableStateOf("+62") }
    var otpSent by remember { mutableStateOf(false) }
    var generatedCode by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AnimatedOceanBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = "Verifikasi nomor telepon",
                        tint = AquaTurquoise,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.phoneVerifyTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = com.example.ui.theme.PureBlack
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.phoneVerifySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = com.example.ui.theme.PureBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.phoneHint) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phone_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    if (!otpSent) {
                        Button(
                            onClick = {
                                val cleaned = phone.trim()
                                if (cleaned.length < 9 || !cleaned.any { it.isDigit() }) {
                                    errorText = "Masukkan nomor telepon aktif dengan kode negara (mis. +62812...)"
                                } else {
                                    errorText = null
                                    generatedCode = (100000..999999).random().toString()
                                    otpSent = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("send_otp_button")
                        ) {
                            Text(strings.sendOtp)
                        }
                    } else {
                        Surface(
                            color = LagoonCyan.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = OceanBlue)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Kode verifikasi Sea Anda: $generatedCode",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = com.example.ui.theme.PureBlack
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { if (it.length <= 6) otpInput = it },
                            label = { Text(strings.otpHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_input")
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (otpInput == generatedCode) {
                                    errorText = null
                                    onVerified(phone.trim())
                                } else {
                                    errorText = "Kode OTP belum sesuai."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("verify_otp_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.verifyNow)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                generatedCode = (100000..999999).random().toString()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kirim Ulang Kode")
                        }
                    }

                    if (errorText != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(errorText!!, color = com.example.ui.theme.PureBlack, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileAvatarSetupScreen(
    strings: SeaStrings,
    user: UserPrivate,
    onSave: (
        displayName: String,
        gender: String,
        preferredGender: String,
        avatarId: String,
        bio: String,
        country: String,
        interests: List<String>
    ) -> Unit
) {
    var displayName by remember(user.displayName) { mutableStateOf(user.displayName) }
    var gender by remember { mutableStateOf(if (user.gender == "FEMALE") "FEMALE" else "MALE") }
    var avatarId by remember(gender) {
        mutableStateOf(
            if (gender == "FEMALE") AvatarCatalog.femaleAvatars.first().id
            else AvatarCatalog.maleAvatars.first().id
        )
    }
    var country by remember { mutableStateOf(user.country.ifBlank { "Indonesia" }) }
    var bio by remember { mutableStateOf(user.bio) }
    var selectedInterests by remember { mutableStateOf(user.interests.ifEmpty { listOf("Musik", "Travel") }) }
    var interestsDropdownExpanded by remember { mutableStateOf(false) }

    val avatarPool = if (gender == "FEMALE") AvatarCatalog.femaleAvatars else AvatarCatalog.maleAvatars

    AnimatedOceanBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = strings.setupProfileTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = com.example.ui.theme.PureBlack
                    )
                    Text(
                        text = strings.chooseAvatarHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = com.example.ui.theme.PureBlack
                    )
                    Spacer(Modifier.height(16.dp))

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = gender == "MALE",
                            onClick = {
                                gender = "MALE"
                                avatarId = AvatarCatalog.maleAvatars.first().id
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("gender_male_button")
                        ) {
                            Text(strings.male)
                        }
                        SegmentedButton(
                            selected = gender == "FEMALE",
                            onClick = {
                                gender = "FEMALE"
                                avatarId = AvatarCatalog.femaleAvatars.first().id
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("gender_female_button")
                        ) {
                            Text(strings.female)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        avatarPool.forEach { spec ->
                            AvatarLabeledChip(
                                spec = spec,
                                selected = avatarId == spec.id,
                                onClick = { avatarId = spec.id }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(strings.nameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(strings.countryLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("setup_country_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(strings.bioLabel) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(14.dp))
                    ExposedDropdownMenuBox(
                        expanded = interestsDropdownExpanded,
                        onExpandedChange = { interestsDropdownExpanded = !interestsDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedInterests.joinToString(", ").ifBlank { "Pilih minat & hobi" },
                            onValueChange = {},
                            readOnly = true,
                            label = {
                                Text(
                                    "${strings.interestsLabel} (1-6)",
                                    color = com.example.ui.theme.PureBlack
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = interestsDropdownExpanded)
                            },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("setup_interests_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = interestsDropdownExpanded,
                            onDismissRequest = { interestsDropdownExpanded = false }
                        ) {
                            BotDirectory.allInterests.forEach { tag ->
                                val isSelected = tag in selectedInterests
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = null
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(tag, color = com.example.ui.theme.PureBlack)
                                        }
                                    },
                                    onClick = {
                                        selectedInterests = if (isSelected && selectedInterests.size > 1) {
                                            selectedInterests - tag
                                        } else if (!isSelected && selectedInterests.size < 6) {
                                            selectedInterests + tag
                                        } else selectedInterests
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            onSave(
                                displayName,
                                gender,
                                "OPPOSITE",
                                avatarId,
                                bio,
                                country,
                                selectedInterests
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_setup_profile_button")
                    ) {
                        Text(strings.saveContinue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
