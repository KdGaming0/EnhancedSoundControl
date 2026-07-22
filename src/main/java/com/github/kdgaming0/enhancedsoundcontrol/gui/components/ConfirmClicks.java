package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

/**
 * Multi-click confirmation for destructive buttons: N clicks within a time
 * window, re-arming on timeout. Used by "Reset all" and "Remove all overrides".
 */
final class ConfirmClicks {

    private final int requiredClicks;
    private final long windowMillis;
    private final Runnable onStateChanged;

    private int clicksLeft;
    private long lastClickMillis;

    ConfirmClicks(int requiredClicks, long windowMillis, Runnable onStateChanged) {
        this.requiredClicks = requiredClicks;
        this.windowMillis = windowMillis;
        this.onStateChanged = onStateChanged;
        this.clicksLeft = requiredClicks;
    }

    /**
     * Registers a click; returns true when the action is confirmed and should fire.
     */
    boolean click() {
        long now = System.currentTimeMillis();
        if (now - lastClickMillis > windowMillis) {
            clicksLeft = requiredClicks;
        }
        lastClickMillis = now;
        clicksLeft--;
        boolean confirmed = clicksLeft <= 0;
        if (confirmed) {
            clicksLeft = requiredClicks;
        }
        onStateChanged.run();
        return confirmed;
    }

    /**
     * Call every frame; disarms once the window has elapsed.
     */
    void tickTimeout() {
        if (isArmed() && System.currentTimeMillis() - lastClickMillis > windowMillis) {
            clicksLeft = requiredClicks;
            onStateChanged.run();
        }
    }

    /**
     * Force disarm (e.g. when the target list becomes empty).
     */
    void disarm() {
        if (isArmed()) {
            clicksLeft = requiredClicks;
            onStateChanged.run();
        }
    }

    boolean isArmed() {
        return clicksLeft < requiredClicks;
    }

    int clicksLeft() {
        return clicksLeft;
    }
}
