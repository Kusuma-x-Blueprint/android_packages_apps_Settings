/*
 * Copyright (C) 2026 The Android Open Source Project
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

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;

import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;
import com.android.settingslib.widget.SelectorWithWidgetPreference;

/**
 * Radio preference displaying a pencil edit icon in its right-side extra widget.
 */
public class LimitedStorageRadioPreference extends SelectorWithWidgetPreference {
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
