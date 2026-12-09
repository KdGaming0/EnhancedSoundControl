package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayLog;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Set;

/**
 * How the list is ordered. Sounds the sort can't place (not heard, or no position for Nearest) go after
 * the ones it can; ties and the rest fall back to name order.
 */
public enum SoundSort {
    LAST_PLAYED(true),
    MOST_PLAYED(true),
    NEAREST(true),
    EDITED_FIRST(false),
    NAME(false);

    private final boolean usesPlays;

    SoundSort(boolean usesPlays) {
        this.usesPlays = usesPlays;
    }

    public boolean usesPlays() {
        return usesPlays;
    }

    public boolean usesSettings() {
        return this == EDITED_FIRST;
    }

    /**
     * @param edited the sounds with a setting in the active mode
     * @param player where Nearest measures from; null puts every sound in the "can't place" group
     */
    public Comparator<CatalogEntry> comparator(PlayLog log, Set<Identifier> edited, @Nullable Player player) {
        Comparator<CatalogEntry> order = switch (this) {
            case LAST_PLAYED -> heardFirst(log, Comparator.comparingLong((HeardSound heard) -> heard.last().time())
                    .reversed());
            case MOST_PLAYED -> heardFirst(log, Comparator.comparingInt(HeardSound::count).reversed()
                    .thenComparing(Comparator.comparingLong((HeardSound heard) -> heard.last().time()).reversed()));
            case NEAREST -> Comparator.comparingDouble(entry -> distanceSqr(log, log.heard(entry.id()), player));
            case EDITED_FIRST -> Comparator.comparing((CatalogEntry entry) -> !edited.contains(entry.id()));
            case NAME -> SoundCatalog.ORDER;
        };
        return order.thenComparing(SoundCatalog.ORDER);
    }

    /**
     * Heard sounds in {@code order}, then the rest.
     */
    private static Comparator<CatalogEntry> heardFirst(PlayLog log, Comparator<HeardSound> order) {
        return (a, b) -> {
            HeardSound heardA = log.heard(a.id());
            HeardSound heardB = log.heard(b.id());
            if (heardA == null || heardB == null) {
                return Boolean.compare(heardA == null, heardB == null);
            }
            return order.compare(heardA, heardB);
        };
    }

    /**
     * Squared distance from the player to where the sound last played in this world; infinite when unknown.
     */
    private static double distanceSqr(PlayLog log, @Nullable HeardSound heard, @Nullable Player player) {
        if (heard == null || player == null || !log.isHere(heard.last())) {
            return Double.POSITIVE_INFINITY;
        }
        return heard.last().position().distanceToSqr(player.position());
    }
}
