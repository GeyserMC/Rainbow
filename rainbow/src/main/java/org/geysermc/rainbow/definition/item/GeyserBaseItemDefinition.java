/*
 * Copyright (c) 2026 GeyserMC. https://geysermc.org
 *
 * This file is part of Rainbow.
 *
 * Rainbow is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Lesser General Public License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * Rainbow is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR
 * PURPOSE. See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with
 * Rainbow. If not, see <https://www.gnu.org/licenses/>.
 */

package org.geysermc.rainbow.definition.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import org.geysermc.rainbow.Rainbow;
import org.geysermc.rainbow.definition.item.predicate.GeyserPredicate;

import java.util.List;
import java.util.Optional;

// TODO other keys, etc.
// TODO display name can be a literal text component
public record GeyserBaseItemDefinition(Identifier bedrockIdentifier, Optional<String> displayName,
                                       List<GeyserPredicate> predicates, BedrockOptions bedrockOptions, DataComponentPatch components) {
    private static final List<DataComponentType<?>> SUPPORTED_COMPONENTS = List.of(DataComponents.CONSUMABLE, DataComponents.EQUIPPABLE, DataComponents.FOOD,
            DataComponents.MAX_DAMAGE, DataComponents.MAX_STACK_SIZE, DataComponents.USE_COOLDOWN, DataComponents.ENCHANTABLE, DataComponents.ENCHANTMENT_GLINT_OVERRIDE,
            DataComponents.ATTACK_RANGE, DataComponents.KINETIC_WEAPON, DataComponents.PIERCING_WEAPON, DataComponents.USE_EFFECTS,
            DataComponents.ATTACK_ANIMATION, DataComponents.COMPOSTABLE, DataComponents.COOKING_FUEL);

    private static final MapCodec<DataComponentPatch> FILTERED_COMPONENT_MAP_CODEC = DataComponentPatch.CODEC.optionalFieldOf("components")
            .xmap(optional -> optional.orElse(DataComponentPatch.EMPTY), patch -> {
                DataComponentPatch.Builder filtered = DataComponentPatch.builder();

                DataComponentPatch.SplitResult splitPatch = patch.split();
                splitPatch.added().stream()
                        .filter(component -> SUPPORTED_COMPONENTS.contains(component.type()))
                        .forEach(filtered::set);
                splitPatch.removed().forEach(filtered::remove);

                DataComponentPatch built = filtered.build();
                return built.isEmpty() ? Optional.empty() : Optional.of(built);
            });

    public static final MapCodec<GeyserBaseItemDefinition> MAP_CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Identifier.CODEC.fieldOf("bedrock_identifier").forGetter(GeyserBaseItemDefinition::bedrockIdentifier),
                    Codec.STRING.optionalFieldOf("display_name").forGetter(GeyserBaseItemDefinition::displayName),
                    GeyserPredicate.LIST_CODEC.optionalFieldOf("predicate", List.of()).forGetter(GeyserBaseItemDefinition::predicates),
                    BedrockOptions.CODEC.optionalFieldOf("bedrock_options", BedrockOptions.DEFAULT).forGetter(GeyserBaseItemDefinition::bedrockOptions),
                    FILTERED_COMPONENT_MAP_CODEC.forGetter(GeyserBaseItemDefinition::components)
            ).apply(instance, GeyserBaseItemDefinition::new)
    );

    public boolean conflictsWith(GeyserBaseItemDefinition other) {
        if (predicates.size() == other.predicates.size()) {
            boolean predicatesAreEqual = true;
            for (GeyserPredicate predicate : predicates) {
                if (!other.predicates.contains(predicate)) {
                    predicatesAreEqual = false;
                    break;
                }
            }
            return predicatesAreEqual;
        }
        return false;
    }

    public String textureName() {
        return bedrockOptions.icons.defaultIcon.orElse(Rainbow.bedrockSafeIdentifier(bedrockIdentifier));
    }

    public record BedrockOptions(BedrockIcons icons, boolean allowOffhand, boolean displayHandheld, int protectionValue, List<Identifier> tags,
                                 Optional<Integer> dyeable) {
        public static final Codec<BedrockOptions> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        BedrockIcons.CODEC.optionalFieldOf("icons", BedrockIcons.EMPTY).forGetter(BedrockOptions::icons),
                        Codec.BOOL.optionalFieldOf("allow_offhand", true).forGetter(BedrockOptions::allowOffhand),
                        Codec.BOOL.optionalFieldOf("display_handheld", false).forGetter(BedrockOptions::displayHandheld),
                        Codec.INT.optionalFieldOf("protection_value", 0).forGetter(BedrockOptions::protectionValue),
                        Identifier.CODEC.listOf().optionalFieldOf("tags", List.of()).forGetter(BedrockOptions::tags),
                        Codec.INT.fieldOf("default_color").codec().optionalFieldOf("dyeable").forGetter(BedrockOptions::dyeable)
                ).apply(instance, BedrockOptions::new)
        );
        public static final BedrockOptions DEFAULT = new BedrockOptions(BedrockIcons.EMPTY, true, false, 0, List.of(), Optional.empty());
    }

    public record BedrockIcons(Optional<String> defaultIcon, Optional<String> dyed) {
        public static final Codec<BedrockIcons> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.STRING.optionalFieldOf("default").forGetter(BedrockIcons::defaultIcon),
                        Codec.STRING.optionalFieldOf("dyed").forGetter(BedrockIcons::dyed)
                ).apply(instance, BedrockIcons::new)
        );
        public static final BedrockIcons EMPTY = new BedrockIcons(Optional.empty(), Optional.empty());

        public static BedrockIcons ofDefault(String icon) {
            return new BedrockIcons(Optional.of(icon), Optional.empty());
        }
    }
}
