package com.mrcombi.parasitetools;

import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Parasite Tools advancements: criteria are minecraft:impossible in
 *  data, every award comes from a real in-game event in code.
 *  Ancestors are awarded first. Multi-criteria advancements
 *  (collection, three Apex) award one criterion per real combo. */
public final class ParasiteAdvancements {
    private ParasiteAdvancements() {}

    private static final Map<String, String> PARENT = Map.ofEntries(
            Map.entry("seed", "root"),
            Map.entry("graft", "seed"),
            Map.entry("first_choice", "graft"),
            Map.entry("awakened", "first_choice"),
            Map.entry("apex", "awakened"),
            Map.entry("variant_shadow", "first_choice"),
            Map.entry("variant_inferno", "first_choice"),
            Map.entry("variant_blood", "first_choice"),
            Map.entry("variant_grove", "first_choice"),
            Map.entry("variant_depth", "first_choice"),
            Map.entry("variant_fortune", "first_choice"),
            Map.entry("variant_nether", "first_choice"),
            Map.entry("collection", "first_choice"),
            Map.entry("three_apex", "apex"),
            Map.entry("fortune_gift", "variant_fortune"),
            Map.entry("lifesteal", "variant_blood"),
            Map.entry("shadow_kill", "variant_shadow"),
            Map.entry("inferno_fire", "variant_inferno"),
            Map.entry("jaw", "graft"),
            Map.entry("hungry", "variant_blood"));

    public static void award(ServerPlayer player, String id) {
        awardCriterion(player, id, "trigger");
    }

    public static void awardCriterion(ServerPlayer player, String id, String criterion) {
        if (player == null) return;
        String parent = PARENT.get(id);
        if (parent != null) award(player, parent);
        Identifier key = Identifier.fromNamespaceAndPath(ParasiteTools.MOD_ID, id);
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(key);
        if (holder != null) player.getAdvancements().award(holder, criterion);
    }

    /** Variant just locked on a tool kind: first choice, the variant
     *  advancement and one collection criterion. */
    public static void variantLocked(ServerPlayer player, String kind, String variant) {
        award(player, "first_choice");
        award(player, "variant_" + variant);
        awardCriterion(player, "collection", kind + "_" + variant);
    }

    /** Stage just raised: Awakened/Apex, plus three-Apex criterion. */
    public static void stageUp(ServerPlayer player, String kind, int stage) {
        if (stage >= 1) award(player, "awakened");
        if (stage >= 2) {
            award(player, "apex");
            awardCriterion(player, "three_apex", kind);
        }
    }
}
