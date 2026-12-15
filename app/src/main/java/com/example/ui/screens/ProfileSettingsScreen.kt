package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.AppLang
import com.example.core.SeaStrings
import com.example.data.BotDirectory
import com.example.data.UserPrivate
import com.example.ui.MainViewModel
import com.example.ui.auth.signOutUser
import com.example.ui.components.AvatarCatalog
import com.example.ui.components.AvatarLabeledChip
import com.example.ui.components.MinimalistAvatar
import com.example.ui.theme.EmeraldKelp
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SeaFoam

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    strings: SeaStrings,
    currentLang: AppLang,
    user: UserPrivate,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var displayName by remember(user.displayName) { mutableStateOf(user.displayName) }
    var gender by remember(user.gender) { mutableStateOf(if (user.gender == "FEMALE") "FEMALE" else "MALE") }
    var avatarId by remember(user.avatarId) { mutableStateOf(user.avatarId) }
    var bio by remember(user.bio) { mutableStateOf(user.bio) }
    var country by remember(user.country) { mutableStateOf(user.country) }
    var selectedInterests by remember(user.interests) { mutableStateOf(user.interests) }
    var interestsDropdownExpanded by remember { mutableStateOf(false) }
    var languageDropdownExpanded by remember { mutableStateOf(false) }

    val avatarPool = if (gender == "FEMALE") AvatarCatalog.femaleAvatars else AvatarCatalog.maleAvatars

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SeaFoam,
                    titleContentColor = PureBlack
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = PureBlack)
                    }
                },
                title = { Text(strings.profileSettingsTitle, color = PureBlack) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalistAvatar(avatarId = avatarId, size = 64.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(user.displayName, style = MaterialTheme.typography.titleLarge, color = PureBlack)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = PureBlack)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Verified, null, tint = EmeraldKelp)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${user.phoneNumber} (Terverifikasi)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureBlack
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = gender == "MALE",
                            onClick = {
                                gender = "MALE"
                                if (!avatarId.startsWith("male_")) avatarId = AvatarCatalog.maleAvatars.first().id
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) { Text(strings.male) }
                        SegmentedButton(
                            selected = gender == "FEMALE",
                            onClick = {
                                gender = "FEMALE"
                                if (!avatarId.startsWith("female_")) avatarId = AvatarCatalog.femaleAvatars.first().id
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) { Text(strings.female) }
                    }

                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        avatarPool.forEach { spec ->
                            AvatarLabeledChip(
                                spec = spec,
                                selected = avatarId == spec.id,
                                onClick = { avatarId = spec.id }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(strings.nameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(strings.countryLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(strings.bioLabel) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    ExposedDropdownMenuBox(
                        expanded = interestsDropdownExpanded,
                        onExpandedChange = { interestsDropdownExpanded = !interestsDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedInterests.joinToString(", ").ifBlank { "Pilih minat & hobi" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("${strings.interestsLabel} (1-6)", color = PureBlack) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = interestsDropdownExpanded)
                            },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("interests_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = interestsDropdownExpanded,
                            onDismissRequest = { interestsDropdownExpanded = false }
                        ) {
                            BotDirectory.allInterests.forEach { tag ->
                                val selected = tag in selectedInterests
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = selected,
                                                onCheckedChange = null
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(tag, color = PureBlack)
                                        }
                                    },
                                    onClick = {
                                        selectedInterests = if (selected && selectedInterests.size > 1) {
                                            selectedInterests - tag
                                        } else if (!selected && selectedInterests.size < 6) {
                                            selectedInterests + tag
                                        } else selectedInterests
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            viewModel.saveProfile(
                                displayName = displayName,
                                gender = gender,
                                preferredGender = user.preferredGender,
                                avatarId = avatarId,
                                bio = bio,
                                country = country,
                                interests = selectedInterests,
                                latitude = user.latitude,
                                longitude = user.longitude
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_settings_button")
                    ) {
                        Text("Simpan Perubahan", fontWeight = FontWeight.Bold, color = PureBlack)
                    }
                }
            }

            // Language Settings Card (Dropdown)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = PureBlack)
                    Spacer(Modifier.height(10.dp))
                    ExposedDropdownMenuBox(
                        expanded = languageDropdownExpanded,
                        onExpandedChange = { languageDropdownExpanded = !languageDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = currentLang.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.languageLabel, color = PureBlack) },
                            leadingIcon = { Icon(Icons.Rounded.Language, null, tint = PureBlack) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageDropdownExpanded)
                            },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("language_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = languageDropdownExpanded,
                            onDismissRequest = { languageDropdownExpanded = false }
                        ) {
                            AppLang.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang.label, color = PureBlack) },
                                    onClick = {
                                        viewModel.updateLanguage(lang)
                                        languageDropdownExpanded = false
                                    },
                                    modifier = Modifier.testTag("lang_option_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    signOutUser(credentialManager, scope)
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureBlack),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOutBtn, fontWeight = FontWeight.Bold, color = PureBlack)
            }
        }
    }
}
