package com.github.kdgaming0.enhancedsoundcontrol.catalog;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

import java.util.Set;

/**
 * One sound as the menu shows it.
 *
 * @param id         the sound event id, e.g. {@code minecraft:entity.cow.ambient}
 * @param name       its subtitle, or the id when it has none
 * @param categories the categories the chips filter on; never empty
 */
public record CatalogEntry(Identifier id, Component name, Set<SoundSource> categories) {
}
