package com.github.kdgaming0.enhancedsoundcontrol.menu;

/**
 * Which sounds the list shows.
 */
public enum SoundView {
    RECENT(SoundSort.LAST_PLAYED),
    ALL(SoundSort.NAME),
    EDITED(SoundSort.NAME);

    private final SoundSort defaultSort;

    SoundView(SoundSort defaultSort) {
        this.defaultSort = defaultSort;
    }

    public SoundSort defaultSort() {
        return defaultSort;
    }
}
