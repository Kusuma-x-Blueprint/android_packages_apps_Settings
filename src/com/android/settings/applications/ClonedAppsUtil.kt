/*
 * Copyright (C) 2023 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.applications

import android.content.Context
import android.content.pm.PackageInfo
import android.os.UserHandle

object ClonedAppsUtil {
    @JvmStatic
    fun getCloneableAppList(context: Context): List<PackageInfo> {
        val packageList: List<PackageInfo> =
            context.packageManager.getInstalledPackagesAsUser(/* flags= */ 0, UserHandle.myUserId())
        val cloneableApps: Set<String> =
            context.resources.getStringArray(com.android.internal.R.array.cloneable_apps).toSet()

        return packageList.filter { pkg ->
            val appInfo = pkg.applicationInfo
            val packageName = appInfo?.packageName
            val isSystemApp = appInfo?.isSystemApp()
            val isResourceOverlay = appInfo?.isResourceOverlay()

            cloneableApps.contains(packageName) ||
                (isSystemApp == false && isResourceOverlay == false)
        }
    }

    @JvmStatic
    fun getCloneableAppListStr(context: Context): List<String> =
        getCloneableAppList(context).map { it.packageName }
}
