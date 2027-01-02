/*
 * *****************************************************************************
 * Copyright 2027 PA Biodiesel Supply
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * ****************************************************************************
 */

package com.github.wdkapps.fillup;

import android.app.Activity;
import android.app.Application;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * DESCRIPTION:
 * Keeps every screen clear of the status bar, navigation bar, camera cutout
 * and on-screen keyboard.<p>
 *
 * From Android 15, an app targeting API 35 or higher is drawn edge-to-edge:
 * behind the system bars, with no way to opt out at API 36. This app's
 * layouts date from 2014 and assume the old behaviour, so instead of editing
 * every layout, the content area of each Activity is padded by the system
 * insets. Registered once, in App.onCreate().<p>
 *
 * Only applied on Android 15 and higher, where edge-to-edge is enforced;
 * older versions already keep content out of the system bars.
 */
public class EdgeToEdge implements Application.ActivityLifecycleCallbacks {

	/// Android 15 (API 35), the first version that enforces edge-to-edge
	private static final int VANILLA_ICE_CREAM = 35;

	/**
	 * DESCRIPTION:
	 * Pads the Activity's content area by the system insets, once.
	 */
	@Override
	public void onActivityStarted(Activity activity) {

		if (Build.VERSION.SDK_INT < VANILLA_ICE_CREAM) return;

		View content = activity.findViewById(android.R.id.content);
		if ((content == null) || (content.getTag(R.id.edge_to_edge_applied) != null)) return;
		content.setTag(R.id.edge_to_edge_applied, Boolean.TRUE);

		ViewCompat.setOnApplyWindowInsetsListener(content, new OnApplyWindowInsetsListener() {
			@Override
			public WindowInsetsCompat onApplyWindowInsets(View view, WindowInsetsCompat insets) {
				Insets bars = insets.getInsets(
						WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
				Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
				view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
				return WindowInsetsCompat.CONSUMED;
			}
		});
		ViewCompat.requestApplyInsets(content);
	}

	@Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
	@Override public void onActivityResumed(Activity activity) {}
	@Override public void onActivityPaused(Activity activity) {}
	@Override public void onActivityStopped(Activity activity) {}
	@Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
	@Override public void onActivityDestroyed(Activity activity) {}
}
