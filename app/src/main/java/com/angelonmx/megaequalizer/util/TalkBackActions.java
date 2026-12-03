package com.angelonmx.megaequalizer.util;

import android.os.Bundle;
import android.view.View;

import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.core.view.AccessibilityDelegateCompat;

import java.util.HashMap;
import java.util.Map;

/**
 * Adds entries to the TalkBack actions menu of a view (the menu opened with
 * the three-finger gesture, navigated with swipe up/down and run with a
 * double-tap). Each action is a label plus a callback.
 */
public final class TalkBackActions {

    private TalkBackActions() {
    }

    public static void apply(View view, CharSequence[] labels, Runnable[] handlers) {
        int count = Math.min(labels.length, handlers.length);
        int[] ids = new int[count];
        Map<Integer, Runnable> actions = new HashMap<>();
        for (int i = 0; i < count; i++) {
            ids[i] = View.generateViewId();
            actions.put(ids[i], handlers[i]);
        }
        ViewCompat.setAccessibilityDelegate(view, new AccessibilityDelegateCompat() {
            @Override
            public void onInitializeAccessibilityNodeInfo(
                    View host,
                    AccessibilityNodeInfoCompat info
            ) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                for (int i = 0; i < count; i++) {
                    info.addAction(new AccessibilityNodeInfoCompat.AccessibilityActionCompat(
                            ids[i],
                            labels[i]
                    ));
                }
            }

            @Override
            public boolean performAccessibilityAction(View host, int action, Bundle args) {
                Runnable handler = actions.get(action);
                if (handler != null) {
                    handler.run();
                    return true;
                }
                return super.performAccessibilityAction(host, action, args);
            }
        });
    }
}
