package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

/**
 * Multi-click confirmation for buttons whose effect is drastic enough to want a
 * second thought: N clicks within a time window, re-arming on timeout. Used by
 * "Reset all", "Remove all overrides" and switching into silent mode.
 */
public final class ConfirmClicks {

    private final int requiredClicks;
    private final long windowMillis;
    private final Runnable onStateChanged;

    private int clicksLeft;
    private long lastClickMillis;

    public ConfirmClicks(int requiredClicks, long windowMillis, Runnable onStateChanged) {
        this.requiredClicks = requiredClicks;
        this.windowMillis = windowMillis;
        this.onStateChanged = onStateChanged;
        this.clicksLeft = requiredClicks;
    }

    /**
     * Registers a click; returns true when the action is confirmed and should fire.
     */
    public boolean click() {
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
    public void tickTimeout() {
        if (isArmed() && System.currentTimeMillis() - lastClickMillis > windowMillis) {
            clicksLeft = requiredClicks;
            onStateChanged.run();
        }
    }

    /**
     * Force disarm (e.g. when the target list becomes empty).
     */
    public void disarm() {
        if (isArmed()) {
            clicksLeft = requiredClicks;
            onStateChanged.run();
        }
    }

    public boolean isArmed() {
        return clicksLeft < requiredClicks;
    }

    public int clicksLeft() {
        return clicksLeft;
    }
}
