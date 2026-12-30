package com.mrcombi.parasitetools;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Random chance read from the server config (seed loot). */
public record ConfigChanceCondition(String key) implements LootItemCondition {
    public static final MapCodec<ConfigChanceCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("key").forGetter(ConfigChanceCondition::key)
    ).apply(i, ConfigChanceCondition::new));
    @Override public MapCodec<? extends LootItemCondition> codec() { return CODEC; }
    @Override public boolean test(LootContext context) {
        return context.getRandom().nextFloat() < ParasiteConfig.lootChance(key);
    }
}
