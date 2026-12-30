package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyCode
import com.example.data.Shop
import com.example.data.ThemePreference
import com.example.data.sync.SyncPhase
import com.example.ui.components.BoutiqBadge
import com.example.ui.components.FilterChipRow
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    shop: Shop?,
    isSignedIn: Boolean,
    userEmail: String?,
    isOnline: Boolean,
    syncPhase: SyncPhase,
    pendingSyncCount: Int,
    lastSyncMillis: Long,
    themePreference: ThemePreference,
    isBusy: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSaveShop: (String, CurrencyCode, String, String) -> Unit,
    onChangeTheme: (ThemePreference) -> Unit,
    onRequestSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember(shop?.name) { mutableStateOf(shop?.name ?: "Ma Boutique") }
    var phone by remember(shop?.phone) { mutableStateOf(shop?.phone ?: "") }
    var address by remember(shop?.address) { mutableStateOf(shop?.address ?: "") }
    var currency by remember(shop?.currency) { mutableStateOf(shop?.currencyEnum ?: CurrencyCode.XAF) }

    val formattedLastSync = remember(lastSyncMillis) {
        if (lastSyncMillis <= 0L) {
            "Jamais synchronisé"
        } else {
            val fmt = SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE)
            "Dernière sauvegarde : ${fmt.format(Date(lastSyncMillis))}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column {
                Text("Paramètres", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Configuration de BoutikManage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Cloud Auto-Sync Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_cloud_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when {
                                    !isSignedIn -> Icons.Rounded.CloudUpload
                                    syncPhase == SyncPhase.SYNCED -> Icons.Rounded.CloudDone
                                    syncPhase == SyncPhase.SYNCING -> Icons.Rounded.Sync
                                    else -> Icons.Rounded.CloudOff
                                },
                                contentDescription = null,
                                tint = when {
                                    syncPhase == SyncPhase.SYNCED -> ProfitGreen
                                    syncPhase == SyncPhase.ERROR -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Sauvegarde automatique cloud",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val badgeLabel: String
                    val badgeBg: androidx.compose.ui.graphics.Color
                    val badgeFg: androidx.compose.ui.graphics.Color
                    when {
                        !isSignedIn -> {
                            badgeLabel = "Local uniquement"
                            badgeBg = MaterialTheme.colorScheme.secondaryContainer
                            badgeFg = MaterialTheme.colorScheme.onSecondaryContainer
                        }
                        syncPhase == SyncPhase.SYNCING -> {
                            badgeLabel = "Synchronisation en cours…"
                            badgeBg = MaterialTheme.colorScheme.primaryContainer
                            badgeFg = MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        syncPhase == SyncPhase.SYNCED -> {
                            badgeLabel = "Sauvegardé automatiquement"
                            badgeBg = ProfitGreenBg
                            badgeFg = ProfitGreen
                        }
                        syncPhase == SyncPhase.ERROR -> {
                            badgeLabel = "Nouvel essai auto bientôt"
                            badgeBg = MaterialTheme.colorScheme.errorContainer
                            badgeFg = MaterialTheme.colorScheme.onErrorContainer
                        }
                        else -> {
                            badgeLabel = if (isOnline) "En attente d'envoi" else "Hors ligne • en attente"
                            badgeBg = MaterialTheme.colorScheme.secondaryContainer
                            badgeFg = MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    }

                    BoutiqBadge(
                        label = badgeLabel,
                        containerColor = badgeBg,
                        contentColor = badgeFg
                    )

                    Spacer(Modifier.height(10.dp))

                    if (!isSignedIn) {
                        val countSuffix = if (pendingSyncCount > 0) {
                            " ($pendingSyncCount élément(s) enregistré(s))."
                        } else {
                            "."
                        }
                        Text(
                            text = "Toutes vos données fonctionnent hors ligne sur cet appareil$countSuffix Connectez votre compte Google pour activer la fusion et la sauvegarde automatique dès que vous avez Internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onRequestSignIn,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("settings_connect_google_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Continuer avec Google",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = userEmail ?: "Compte Google connecté",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formattedLastSync,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (pendingSyncCount > 0) {
                                "$pendingSyncCount modification(s) en attente de transfert automatique."
                            } else {
                                "Vos nouvelles données sont transférées automatiquement dès que la connexion est active."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onSyncNow,
                                enabled = syncPhase != SyncPhase.SYNCING,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_sync_now_button")
                            ) {
                                if (syncPhase == SyncPhase.SYNCING) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Synchroniser", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Se déconnecter",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "La déconnexion conserve toutes vos données sur ce téléphone.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Shop profile card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Informations de la boutique", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nom de la boutique *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Téléphone (optionnel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Quartier / Adresse (optionnel)") },
                        placeholder = { Text("Ex. Bacongo, Brazzaville") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Devise principale", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FilterChipRow(
                        options = CurrencyCode.entries.map { it.label },
                        selectedOption = currency.label,
                        onSelect = { label ->
                            currency = CurrencyCode.entries.first { it.label == label }
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveShop(name, currency, phone, address) },
                        enabled = !isBusy && name.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Enregistrer les paramètres")
                    }
                }
            }

            // Appearance card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Apparence", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = themePreference == pref,
                                onClick = { onChangeTheme(pref) },
                                label = { Text(pref.label) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
