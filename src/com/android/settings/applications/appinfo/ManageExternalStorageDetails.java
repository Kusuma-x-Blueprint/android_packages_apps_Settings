/*
 * Copyright (C) 2020 The Android Open Source Project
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
package com.android.settings.applications.appinfo;

import android.app.AppOpsManager;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settings.applications.AppInfoWithHeader;
import com.android.settings.applications.AppStateAppOpsBridge.PermissionState;
import com.android.settings.applications.AppStateManageExternalStorageBridge;
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.applications.ApplicationsState.AppEntry;
import com.android.settingslib.core.instrumentation.MetricsFeatureProvider;
import com.android.settingslib.widget.SelectorWithWidgetPreference;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Class for displaying app info related to {@link AppOpsManager#OP_MANAGE_EXTERNAL_STORAGE},
 * with support for Allow, Allow limited access (with edit pencil icon), and Don't allow.
 */
public class ManageExternalStorageDetails extends AppInfoWithHeader
        implements SelectorWithWidgetPreference.OnClickListener {

    private static final String KEY_ALLOW_RADIO = "allow_all_files_radio";
    private static final String KEY_ALLOW_LIMITED_RADIO = "allow_limited_files_radio";
    private static final String KEY_DENY_RADIO = "deny_all_files_radio";

    private static final String SETTING_LIMITED_STORAGE_PACKAGES =
            "limited_storage_access_packages";
    private static final String ACTION_MANAGE_LIMITED_STORAGE_ACCESS =
            "android.settings.ACTION_MANAGE_LIMITED_STORAGE_ACCESS";

    private AppStateManageExternalStorageBridge mBridge;
    private AppOpsManager mAppOpsManager;
    private SelectorWithWidgetPreference mAllowPref;
    private LimitedStorageRadioPreference mAllowLimitedPref;
    private SelectorWithWidgetPreference mDenyPref;
    private PermissionState mPermissionState;
    private MetricsFeatureProvider mMetricsFeatureProvider;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Context context = getActivity();
        mBridge = new AppStateManageExternalStorageBridge(context, mState, null);
        mAppOpsManager = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);

        // initialize preferences
        addPreferencesFromResource(R.xml.manage_external_storage_permission_details);
        mAllowPref = findPreference(KEY_ALLOW_RADIO);
        mAllowLimitedPref = findPreference(KEY_ALLOW_LIMITED_RADIO);
        mDenyPref = findPreference(KEY_DENY_RADIO);

        mAllowPref.setOnClickListener(this);
        mAllowLimitedPref.setOnClickListener(this);
        mDenyPref.setOnClickListener(this);

        mMetricsFeatureProvider =
                FeatureFactory.getFeatureFactory().getMetricsFeatureProvider();
    }

    @Override
    public View onCreateView(LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {
        // if we don't have a package info, show a page saying this is unsupported
        if (mPackageInfo == null) {
            return inflater.inflate(R.layout.manage_applications_apps_unsupported, null);
        }
        return super.onCreateView(inflater, container, savedInstanceState);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mBridge.release();
    }

    @Override
    public void onRadioButtonClicked(SelectorWithWidgetPreference emiter) {
        if (mPermissionState == null || !mPermissionState.permissionDeclared) {
            return;
        }
        final Context context = getActivity();
        if (context == null) {
            return;
        }
        if (emiter == mAllowPref) {
            setLimitedStorageEnabled(context, mPackageName, false);
            setManageExternalStorageState(true);
        } else if (emiter == mAllowLimitedPref) {
            setManageExternalStorageState(false);
            setLimitedStorageEnabled(context, mPackageName, true);
        } else if (emiter == mDenyPref) {
            setLimitedStorageEnabled(context, mPackageName, false);
            setManageExternalStorageState(false);
        }
        refreshUi();
    }

    private void openLimitedStorageAccessSettings() {
        final Context context = getActivity();
        if (context == null || TextUtils.isEmpty(mPackageName)) {
            return;
        }
        final Intent intent = new Intent(ACTION_MANAGE_LIMITED_STORAGE_ACCESS);
        intent.putExtra(Intent.EXTRA_PACKAGE_NAME, mPackageName);
        intent.putExtra(Intent.EXTRA_USER, UserHandle.of(mUserId));
        startActivity(intent);
    }

    /**
     * Toggles {@link AppOpsManager#OP_MANAGE_EXTERNAL_STORAGE} for the app.
     */
    private void setManageExternalStorageState(boolean newState) {
        logSpecialPermissionChange(newState, mPackageName);
        mAppOpsManager.setUidMode(AppOpsManager.OP_MANAGE_EXTERNAL_STORAGE,
                mPackageInfo.applicationInfo.uid, newState
                        ? AppOpsManager.MODE_ALLOWED : AppOpsManager.MODE_ERRORED);
    }

    private void logSpecialPermissionChange(boolean newState, String packageName) {
        int logCategory = newState ? SettingsEnums.APP_SPECIAL_PERMISSION_MANAGE_EXT_STRG_ALLOW
                : SettingsEnums.APP_SPECIAL_PERMISSION_MANAGE_EXT_STRG_DENY;

        mMetricsFeatureProvider.action(
                mMetricsFeatureProvider.getAttribution(getActivity()),
                logCategory,
                getMetricsCategory(),
                packageName,
                0 /* value */);
    }

    @Override
    protected boolean refreshUi() {
        if (mPackageInfo == null) {
            return true;
        }

        final Context context = getActivity();
        mPermissionState = mBridge.getManageExternalStoragePermState(mPackageName,
                mPackageInfo.applicationInfo.uid);

        final boolean enabled = mPermissionState.permissionDeclared;
        final boolean fullAllowed = mPermissionState.isPermissible();
        final boolean limitedAllowed = !fullAllowed
                && context != null && isLimitedStorageEnabled(context, mPackageName);

        mAllowPref.setEnabled(enabled);
        mAllowLimitedPref.setEnabled(enabled);
        mDenyPref.setEnabled(enabled);

        mAllowPref.setChecked(fullAllowed);
        mAllowLimitedPref.setChecked(limitedAllowed);
        mDenyPref.setChecked(!fullAllowed && !limitedAllowed);

        if (limitedAllowed) {
            mAllowLimitedPref.setExtraWidgetOnClickListener(
                    v -> openLimitedStorageAccessSettings());
        } else {
            mAllowLimitedPref.setExtraWidgetOnClickListener(null);
        }

        return true;
    }

    @Override
    protected AlertDialog createDialog(int id, int errorCode) {
        return null;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.MANAGE_EXTERNAL_STORAGE;
    }

    private static boolean isLimitedStorageEnabled(Context context, String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        final String raw = Settings.Secure.getString(
                context.getContentResolver(), SETTING_LIMITED_STORAGE_PACKAGES);
        if (TextUtils.isEmpty(raw)) {
            return false;
        }
        for (String pkg : raw.split(":")) {
            if (packageName.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    private static void setLimitedStorageEnabled(Context context, String packageName,
            boolean enabled) {
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        final String raw = Settings.Secure.getString(
                context.getContentResolver(), SETTING_LIMITED_STORAGE_PACKAGES);
        final Set<String> pkgs = new LinkedHashSet<>();
        if (!TextUtils.isEmpty(raw)) {
            for (String pkg : raw.split(":")) {
                if (!TextUtils.isEmpty(pkg)) {
                    pkgs.add(pkg);
                }
            }
        }
        final boolean changed = enabled ? pkgs.add(packageName) : pkgs.remove(packageName);
        if (changed) {
            Settings.Secure.putString(
                    context.getContentResolver(),
                    SETTING_LIMITED_STORAGE_PACKAGES,
                    TextUtils.join(":", pkgs));
        }
    }

    /**
     * Returns the string that states whether the app has access to
     * {@link AppOpsManager#OP_MANAGE_EXTERNAL_STORAGE}.
     */
    public static CharSequence getSummary(Context context, AppEntry entry) {
        final PermissionState state;
        if (entry.extraInfo instanceof PermissionState) {
            state = (PermissionState) entry.extraInfo;
        } else {
            state = new AppStateManageExternalStorageBridge(context, null, null)
                    .getManageExternalStoragePermState(entry.info.packageName, entry.info.uid);
        }

        return getSummary(context, entry.info.packageName, state);
    }

    private static CharSequence getSummary(Context context, String packageName,
            PermissionState state) {
        if (state.isPermissible()) {
            return context.getString(R.string.app_permission_summary_allowed);
        }
        if (isLimitedStorageEnabled(context, packageName)) {
            return context.getString(R.string.manage_external_storage_summary_limited);
        }
        return context.getString(R.string.app_permission_summary_not_allowed);
    }

    /**
     * Radio preference displaying a pencil edit icon in its right-side extra widget.
     */
    public static class LimitedStorageRadioPreference extends SelectorWithWidgetPreference {
        public LimitedStorageRadioPreference(Context context, AttributeSet attrs) {
            super(context, attrs);
        }

        public LimitedStorageRadioPreference(Context context) {
            super(context);
        }

        @Override
        public void onBindViewHolder(PreferenceViewHolder holder) {
            super.onBindViewHolder(holder);
            final View extraWidget = holder.findViewById(
                    com.android.settingslib.widget.preference.selector.R.id.selector_extra_widget);
            if (extraWidget instanceof ImageView) {
                ((ImageView) extraWidget).setImageResource(R.drawable.ic_edit);
            }
        }
    }
}
