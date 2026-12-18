package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayLog;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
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
        if (this == NAME) {
            return SoundCatalog.ORDER;
        }
        return switch (this) {
            case LAST_PLAYED -> (a, b) -> {
                HeardSound heardA = log.heard(a.id());
                HeardSound heardB = log.heard(b.id());
                if (heardA == null || heardB == null) {
                    int cmp = Boolean.compare(heardA == null, heardB == null);
                    return cmp != 0 ? cmp : SoundCatalog.ORDER.compare(a, b);
                }
                int cmp = Long.compare(heardB.last().time(), heardA.last().time());
                return cmp != 0 ? cmp : SoundCatalog.ORDER.compare(a, b);
            };
            case MOST_PLAYED -> (a, b) -> {
                HeardSound heardA = log.heard(a.id());
                HeardSound heardB = log.heard(b.id());
                if (heardA == null || heardB == null) {
                    int cmp = Boolean.compare(heardA == null, heardB == null);
                    return cmp != 0 ? cmp : SoundCatalog.ORDER.compare(a, b);
                }
                int cmp = Integer.compare(heardB.count(), heardA.count());
                if (cmp != 0) return cmp;
                cmp = Long.compare(heardB.last().time(), heardA.last().time());
                return cmp != 0 ? cmp : SoundCatalog.ORDER.compare(a, b);
            };
            case NEAREST -> {
                Vec3 from = player != null ? player.position() : null;
                yield (a, b) -> {
                    int cmp = Double.compare(distanceSqr(log, log.heard(a.id()), from),
                            distanceSqr(log, log.heard(b.id()), from));
                    return cmp != 0 ? cmp : SoundCatalog.ORDER.compare(a, b);
                };
            }
            case EDITED_FIRST -> (a, b) -> {
                int cmp = Boolean.compare(!edited.contains(a.id()), !edited.contains(b.id()));
                return cmp != 0 ? cmp : SoundCatalog.ORDER.compare(a, b);
            };
            case NAME -> SoundCatalog.ORDER;
        };
    }

    /**
     * Squared distance from the player to where the sound last played in this world; infinite when unknown.
     */
    private static double distanceSqr(PlayLog log, @Nullable HeardSound heard, @Nullable Vec3 from) {
        if (heard == null || from == null || !log.isHere(heard.last())) {
            return Double.POSITIVE_INFINITY;
        }
        return heard.last().position().distanceToSqr(from);
    }
}
