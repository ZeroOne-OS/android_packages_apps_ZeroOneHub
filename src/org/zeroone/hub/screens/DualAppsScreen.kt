/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.hub.screens

import android.content.Context
import android.content.Intent
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.internal.dualapps.AxDualAppsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.zeroone.hub.R
import org.zeroone.hub.ui.HubPage
import org.zeroone.hub.ui.InfoBannerCard
import org.zeroone.hub.ui.SettingSwitch

private data class DualApp(val pkg: String, val label: String, val uid: Int, val cloned: Boolean)

/**
 * Whether Settings > Apps > Cloned Apps made a clone profile before Dual Apps was the one way to do
 * it. Android allows one, so Dual Apps can't have its space until that one is deleted.
 */
private fun hasOlderClones(context: Context): Boolean {
    val users = context.getSystemService(UserManager::class.java) ?: return false
    return users.getProfiles(UserHandle.myUserId())
        .any { it.isCloneProfile && it.id != AxDualAppsManager.DUAL_APPS_USER_ID }
}

/** A second copy of an app in the dual apps space (system_server's AxDualAppsService). */
@Composable
fun DualAppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember { AxDualAppsManager.getInstance() }
    var apps by remember { mutableStateOf<List<DualApp>?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<DualApp?>(null) }
    var failed by remember { mutableStateOf(false) }
    var olderClones by remember { mutableStateOf(false) }

    suspend fun load() {
        olderClones = withContext(Dispatchers.IO) { hasOlderClones(context) }
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val cloned = manager.queryAllowPackages().toSet()
            (manager.queryRecommendedAppList(launcher, 0).orEmpty() +
                manager.queryAvailableAppList(launcher, 0).orEmpty())
                .mapNotNull { it.activityInfo }
                .distinctBy { it.packageName }
                .map {
                    DualApp(
                        pkg = it.packageName,
                        label = it.applicationInfo.loadLabel(pm).toString(),
                        uid = it.applicationInfo.uid,
                        cloned = it.packageName in cloned,
                    )
                }
                .sortedBy { it.label.lowercase() }
        }
    }

    fun done(success: Boolean) {
        scope.launch {
            failed = !success
            busy = null
            load()
        }
    }

    fun install(app: DualApp) {
        scope.launch {
            withContext(Dispatchers.IO) { manager.installApp(app.pkg, app.uid) }
            done(true)
        }
    }

    fun enable(app: DualApp) {
        busy = app.pkg
        failed = false
        if (manager.isDualSpaceInitialized) {
            install(app)
            return
        }
        // The first app creates the space
        manager.prepareDualSpace(object : AxDualAppsManager.DualSpaceCreationCallback() {
            override fun onPrepareDone() = install(app)
            override fun onFailure(errorCode: Int) = done(false)
        })
    }

    fun remove(app: DualApp) {
        busy = app.pkg
        manager.uninstallApp(app.pkg, app.uid, object : AxDualAppsManager.DualAppDeletionCallback() {
            override fun onAppDeleted(packageName: String, code: Int) = done(true)
        })
    }

    LaunchedEffect(Unit) { load() }

    HubPage(title = stringResource(R.string.dual_apps_title), onBack = onBack) {
        item { InfoBannerCard(stringResource(R.string.dual_apps_hint)) }
        if (olderClones) {
            item { InfoBannerCard(stringResource(R.string.dual_apps_older_clones)) }
        } else if (failed) {
            item { InfoBannerCard(stringResource(R.string.dual_apps_failed)) }
        }
        val list = apps
        if (list == null) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(list.size, key = { list[it].pkg }) { index ->
                val app = list[index]
                SettingSwitch(
                    title = app.label,
                    subtitle = if (busy == app.pkg) stringResource(R.string.dual_apps_working) else app.pkg,
                    checked = app.cloned,
                    icon = Icons.Rounded.ContentCopy,
                    enabled = busy == null,
                ) { on -> if (on) enable(app) else removing = app }
            }
        }
    }

    removing?.let { app ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.dual_apps_remove_title, app.label)) },
            text = { Text(stringResource(R.string.dual_apps_remove_message)) },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    remove(app)
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}
