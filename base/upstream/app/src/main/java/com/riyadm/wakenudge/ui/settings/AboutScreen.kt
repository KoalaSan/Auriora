package com.riyadm.wakenudge.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.riyadm.wakenudge.BuildConfig
import com.riyadm.wakenudge.engine.RingSessionStore
import com.riyadm.wakenudge.missions.ui.findActivity
import com.riyadm.wakenudge.R
import com.riyadm.wakenudge.ui.components.SectionTitle
import com.riyadm.wakenudge.ui.components.SettingRow
import com.riyadm.wakenudge.ui.components.SettingsGroup
import com.riyadm.wakenudge.ui.theme.Blobs
import com.riyadm.wakenudge.ui.theme.PolygonShape
import com.riyadm.wakenudge.ui.update.updatesSection
import com.riyadm.wakenudge.update.ProjectLinks
import dagger.hilt.android.lifecycle.HiltViewModel
import es.koalasan.suite.report.SuiteReports
import javax.inject.Inject

private val Libraries = listOf(
    "AndroidX Core, Activity, Lifecycle, Navigation, DataStore, Room" to "Apache-2.0",
    "Jetpack Compose and Material 3" to "Apache-2.0",
    "AndroidX Graphics Shapes" to "Apache-2.0",
    "AndroidX CameraX" to "Apache-2.0",
    "AndroidX Glance" to "Apache-2.0",
    "Dagger / Hilt" to "Apache-2.0",
    "Kotlin, kotlinx.coroutines, kotlinx.serialization" to "Apache-2.0",
    "ZXing core (barcode decoding)" to "Apache-2.0",
)

@HiltViewModel
class ReportProblemViewModel @Inject constructor(private val ring: RingSessionStore) : ViewModel() {
    fun show(context: Context) {
        if (ring.session.value != null) {
            Toast.makeText(context, R.string.report_alarm_active, Toast.LENGTH_SHORT).show()
            return
        }
        val activity = context.findActivity() ?: return
        SuiteReports.show(activity, "KoalaSan/Auriora")
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val viewModel: ReportProblemViewModel = hiltViewModel()
    AboutContent(onBack = onBack, modifier = modifier, updates = { updatesSection() }, onReportProblem = { viewModel.show(context) })
}

/**
 * The About page. [updates] adds the "Updates" section (UI tests of the links leave it out); [openLink] is how a link row
 * reaches the browser (the default hands the address to the system).
 */
@Composable
internal fun AboutContent(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    openLink: ((String) -> Unit)? = null,
    updates: LazyListScope.() -> Unit = {},
    onReportProblem: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val open: (String) -> Unit = openLink ?: { url -> ProjectLinks.open(context, url) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_about)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back)) } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(128.dp).clip(PolygonShape(Blobs.Sunny)).background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Image(painterResource(R.drawable.auriora_nocturne_art), contentDescription = null, modifier = Modifier.size(112.dp))
                    }
                    Text(stringResource(R.string.about_name), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 16.dp))
                    Text(stringResource(R.string.update_installed_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    Text(stringResource(R.string.about_maintainer), style = MaterialTheme.typography.titleSmall, color = scheme.primary, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp))
                    Text(
                        stringResource(R.string.about_tagline), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp, start = 24.dp, end = 24.dp),
                    )
                }
            }
            item {
                SectionTitle(stringResource(R.string.about_project))
                SettingsGroup {
                    item { shape -> LinkRow(Icons.Outlined.Language, stringResource(R.string.about_website), ProjectLinks.SITE, shape, open) }
                    item { shape -> LinkRow(Icons.Outlined.Code, stringResource(R.string.about_source_code), ProjectLinks.REPO, shape, open) }
                    item { shape ->
                        SettingRow(
                            title = stringResource(R.string.about_report_problem),
                            subtitle = stringResource(R.string.about_report_problem_detail),
                            icon = Icons.Outlined.BugReport,
                            shape = shape,
                            onClick = onReportProblem,
                        )
                    }
                    item { shape -> LinkRow(Icons.Outlined.PrivacyTip, stringResource(R.string.about_privacy_policy), ProjectLinks.PRIVACY_POLICY, shape, open) }
                }
            }
            updates()
            item {
                SectionTitle(stringResource(R.string.about_privacy))
                SettingsGroup {
                    item { shape -> SettingRow(title = stringResource(R.string.about_offline), subtitle = stringResource(R.string.about_offline_body), shape = shape) }
                    item { shape -> SettingRow(title = stringResource(R.string.about_no_tracking), subtitle = stringResource(R.string.about_no_tracking_body), shape = shape) }
                    item { shape -> SettingRow(title = stringResource(R.string.about_permissions), subtitle = stringResource(R.string.about_permissions_body), shape = shape) }
                }
            }
            item {
                SectionTitle(stringResource(R.string.about_credits))
                SettingsGroup {
                    item { shape -> SettingRow(title = stringResource(R.string.about_maintainer), subtitle = stringResource(R.string.about_maintainer_detail), shape = shape) }
                    item { shape -> LinkRow(Icons.Outlined.Code, stringResource(R.string.about_upstream_kalarm), "https://github.com/KoalaSan/Kalarm", shape, open) }
                    item { shape -> LinkRow(Icons.Outlined.Code, stringResource(R.string.about_upstream_wakenudge), "https://github.com/riyadmondol2006/WakeNudge", shape, open) }
                    item { shape -> SettingRow(title = stringResource(R.string.about_upstream_copyright), subtitle = stringResource(R.string.about_upstream_license), shape = shape) }
                }
            }
            item {
                SectionTitle(stringResource(R.string.about_license))
                SettingsGroup {
                    item { shape -> SettingRow(title = stringResource(R.string.about_license_name), subtitle = stringResource(R.string.about_license_body), shape = shape) }
                }
            }
            item {
                SectionTitle(stringResource(R.string.about_libraries))
                SettingsGroup {
                    Libraries.forEach { (name, license) ->
                        item { shape -> SettingRow(title = name, subtitle = license, shape = shape) }
                    }
                }
            }
        }
    }
}

/** A row that opens a web address in the browser; the address is shown so it is never a surprise where it goes. */
@Composable
private fun LinkRow(icon: ImageVector, title: String, url: String, shape: Shape, open: (String) -> Unit) {
    SettingRow(
        title = title, subtitle = ProjectLinks.display(url), icon = icon, shape = shape,
        onClick = { open(url) },
        trailing = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, stringResource(R.string.link_opens_browser), Modifier.size(20.dp)) },
    )
}
