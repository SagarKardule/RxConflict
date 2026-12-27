package com.rxconflict.rxconflict;

import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

final class ViewMotion {
    private ViewMotion() {}

    static void enter(View... views) {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            return;
        }

        DecelerateInterpolator easing = new DecelerateInterpolator();
        for (int i = 0; i < views.length; i++) {
            View view = views[i];
            view.setAlpha(0f);
            view.setTranslationY(8 * view.getResources().getDisplayMetrics().density);
            view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setInterpolator(easing)
                    .setDuration(200)
                    .setStartDelay(i * 40L)
                    .start();
        }
    }
}
