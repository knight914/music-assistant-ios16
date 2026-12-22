package io.music_assistant.client.ui.compose.settings.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.music_assistant.client.settings.ui.SettingsScreen
import io.music_assistant.client.settings.ui.SettingsSection
import io.music_assistant.client.utils.AppVersion
import musicassistantclient.composeapp.generated.resources.Res
import musicassistantclient.composeapp.generated.resources.settings_credits_title
import musicassistantclient.composeapp.generated.resources.settings_credits_unofficial
import musicassistantclient.composeapp.generated.resources.settings_credits_upstream
import musicassistantclient.composeapp.generated.resources.settings_credits_secondary_author
import musicassistantclient.composeapp.generated.resources.settings_credits_server
import musicassistantclient.composeapp.generated.resources.settings_credits_frameworks
import musicassistantclient.composeapp.generated.resources.settings_credits_license
import musicassistantclient.composeapp.generated.resources.settings_about_learn_more
import musicassistantclient.composeapp.generated.resources.settings_about_music_assistant_description
import musicassistantclient.composeapp.generated.resources.settings_app_documentation
import musicassistantclient.composeapp.generated.resources.settings_app_version_info
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun AboutSettingsScreen(contentPadding: PaddingValues) {
    SettingsScreen(contentPadding = contentPadding) {
        AboutSettingsSection()
    }
}

@Composable
private fun AboutSettingsSection(
    appVersion: AppVersion = koinInject(),
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MusicAssistantDescription()
        AppVersionSection(appVersion)
        CreditsSection()
    }
}

@Composable
private fun MusicAssistantDescription() {
    val uriHandler = LocalUriHandler.current
    SettingsSection {
        Text(
            text = stringResource(Res.string.settings_about_music_assistant_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = stringResource(Res.string.settings_about_learn_more),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { uriHandler.openUri("https://music-assistant.io") },
        )
    }
}

@Composable
private fun AppVersionSection(appVersion: AppVersion) {
    val uriHandler = LocalUriHandler.current
    SettingsSection {
        Text(
            text = stringResource(Res.string.settings_app_version_info, appVersion.name, appVersion.code),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = stringResource(Res.string.settings_app_documentation),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { uriHandler.openUri("https://music-assistant.github.io/mobile-app/") },
        )
    }
}

/** Who wrote what; kept in the app because this build is redistributed unofficially. */
@Composable
private fun CreditsSection() {
    val uriHandler = LocalUriHandler.current
    SettingsSection {
        Text(
            text = stringResource(Res.string.settings_credits_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.settings_credits_unofficial),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        CreditLink(stringResource(Res.string.settings_credits_upstream), "https://github.com/music-assistant/mobile-app")
        CreditLink(stringResource(Res.string.settings_credits_secondary_author), "https://github.com/knight914/music-assistant-ios16")
        CreditLink(stringResource(Res.string.settings_credits_server), "https://github.com/music-assistant/server")
        Text(
            text = stringResource(Res.string.settings_credits_frameworks),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        CreditLink(stringResource(Res.string.settings_credits_license), "https://github.com/music-assistant/mobile-app/blob/main/LICENSE")
    }
}

@Composable
private fun CreditLink(text: String, url: String) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().clickable { uriHandler.openUri(url) }.padding(vertical = 6.dp),
    )
}
