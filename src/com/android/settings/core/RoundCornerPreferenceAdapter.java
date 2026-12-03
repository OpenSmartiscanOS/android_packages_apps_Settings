/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.settings.core;

import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.preference.PreferenceViewHolder;

import com.android.settingslib.widget.SettingsThemeHelper;
import com.android.settingslib.widget.theme.R;

import java.util.ArrayList;
import java.util.List;

public class RoundCornerPreferenceAdapter extends PreferenceGroupAdapter {

    private static final int ROUND_CORNER_CENTER = 1;
    private static final int ROUND_CORNER_TOP = 1 << 1;
    private static final int ROUND_CORNER_BOTTOM = 1 << 2;

    private final PreferenceGroup mPreferenceGroup;

    private List<Integer> mRoundCornerMappingList;

    private final Handler mHandler;

    private final Runnable mSyncRunnable = new Runnable() {
        @Override
        public void run() {
            updatePreferences();
        }
    };

    public RoundCornerPreferenceAdapter(@NonNull PreferenceGroup preferenceGroup) {
        super(preferenceGroup);
        mPreferenceGroup = preferenceGroup;
        mHandler = new Handler(Looper.getMainLooper());
        updatePreferences();
    }

    @Override
    public void onPreferenceHierarchyChange(@NonNull Preference preference) {
        super.onPreferenceHierarchyChange(preference);
        mHandler.removeCallbacks(mSyncRunnable);
        mHandler.post(mSyncRunnable);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        updateBackground(holder, position);
    }

    protected @DrawableRes int getRoundCornerDrawableRes(int position, boolean isSelected) {
        if (position < 0 || mRoundCornerMappingList == null
                || position >= mRoundCornerMappingList.size()) {
            return 0;
        }
        int CornerType = mRoundCornerMappingList.get(position);

        if ((CornerType & ROUND_CORNER_CENTER) == 0) {
            return 0;
        }

        if (((CornerType & ROUND_CORNER_TOP) != 0) && ((CornerType & ROUND_CORNER_BOTTOM) == 0)) {
            // the first
            return isSelected
                    ? SettingsThemeHelper.isExpressiveTheme(mPreferenceGroup.getContext())
                            ? R.drawable.settingslib_round_background_top_selected
                            : com.android.settings.R.drawable.round_background_top_selected
                    : R.drawable.settingslib_round_background_top;
        } else if (((CornerType & ROUND_CORNER_BOTTOM) != 0)
                && ((CornerType & ROUND_CORNER_TOP) == 0)) {
            // the last
            return isSelected
                    ? SettingsThemeHelper.isExpressiveTheme(mPreferenceGroup.getContext())
                            ? R.drawable.settingslib_round_background_bottom_selected
                            : com.android.settings.R.drawable.round_background_bottom_selected
                    : R.drawable.settingslib_round_background_bottom;
        } else if (((CornerType & ROUND_CORNER_TOP) != 0)
                && ((CornerType & ROUND_CORNER_BOTTOM) != 0)) {
            // the only one preference
            return isSelected
                    ? SettingsThemeHelper.isExpressiveTheme(mPreferenceGroup.getContext())
                            ? R.drawable.settingslib_round_background_selected
                            : com.android.settings.R.drawable.round_background_selected
                    : R.drawable.settingslib_round_background;
        } else {
            // in the center
            return isSelected
                    ? SettingsThemeHelper.isExpressiveTheme(mPreferenceGroup.getContext())
                            ? R.drawable.settingslib_round_background_center_selected
                            : com.android.settings.R.drawable.round_background_center_selected
                    : R.drawable.settingslib_round_background_center;
        }
    }

    @SuppressWarnings("WeakerAccess") /* synthetic access */
    private void updatePreferences() {
        List<Integer> next = new ArrayList<>();
        mappingPreferenceGroup(next, mPreferenceGroup);
        boolean changed = mRoundCornerMappingList == null || !mRoundCornerMappingList.equals(next);
        mRoundCornerMappingList = next;
        if (changed) {
            notifyDataSetChanged();
        }
    }

    private void mappingPreferenceGroup(List<Integer> visibleList, PreferenceGroup group) {
        int groupSize = group.getPreferenceCount();
        int lastItemIdxInList = -1;
        for (int i = 0; i < groupSize; i++) {
            Preference pref = group.getPreference(i);
            if (!pref.isVisible()) {
                continue;
            }

            int value = 0;
            if (group instanceof PreferenceCategory) {
                if (pref instanceof PreferenceCategory) {
                    visibleList.add(value);
                    lastItemIdxInList = -1;
                    mappingPreferenceGroup(visibleList, (PreferenceCategory) pref);
                } else {
                    if (lastItemIdxInList == -1) {
                        value |= ROUND_CORNER_TOP;
                    } else {
                        visibleList.set(
                                lastItemIdxInList,
                                visibleList.get(lastItemIdxInList) & ~ROUND_CORNER_BOTTOM);
                    }
                    value |= ROUND_CORNER_BOTTOM | ROUND_CORNER_CENTER;
                    lastItemIdxInList = visibleList.size();
                    visibleList.add(value);
                }
            } else {
                if (pref instanceof PreferenceCategory) {
                    boolean hasVisibleChild = hasVisibleChild((PreferenceCategory) pref);
                    visibleList.add(value);
                    if (hasVisibleChild) {
                        mappingPreferenceGroup(visibleList, (PreferenceCategory) pref);
                    }
                } else {
                    visibleList.add(ROUND_CORNER_TOP | ROUND_CORNER_BOTTOM | ROUND_CORNER_CENTER);
                }
            }
        }
    }

    private boolean hasVisibleChild(PreferenceCategory category) {
        for (int i = 0; i < category.getPreferenceCount(); i++) {
            if (category.getPreference(i).isVisible()) {
                return true;
            }
        }
        return false;
    }

    /** handle roundCorner background */
    private void updateBackground(PreferenceViewHolder holder, int position) {
        if (position < 0 || mRoundCornerMappingList == null
                || position >= mRoundCornerMappingList.size()) {
            return;
        }
        @DrawableRes int backgroundRes = getRoundCornerDrawableRes(position, false /* isSelected*/);

        View v = holder.itemView;
        v.setBackgroundResource(backgroundRes);
        if (backgroundRes == 0) {
            Preference item = getItem(position);
            if (item instanceof PreferenceCategory) {
                boolean hasChildren = position > 0 && hasVisibleChild((PreferenceCategory) item);
                v.setVisibility(hasChildren ? View.VISIBLE : View.GONE);
                android.view.ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp != null) {
                    int h = hasChildren
                            ? v.getResources().getDimensionPixelSize(
                                    com.android.settings.R.dimen.smartisan_group_gap)
                            : 0;
                    if (lp.height != h) {
                        lp.height = h;
                        v.setLayoutParams(lp);
                    }
                }
            }
        }
    }
}
