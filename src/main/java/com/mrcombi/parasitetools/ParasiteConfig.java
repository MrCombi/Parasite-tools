package com.mrcombi.parasitetools;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config: thresholds, seed loot chances, bonus/malus strength. */
public final class ParasiteConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue LOCK_AT, AWAKEN_AT, APEX_AT;
    public static final ModConfigSpec.DoubleValue LOOT_ANCIENT, LOOT_DUNGEON_FORTRESS,
            LOOT_TRIAL, LOOT_MINESHAFT_BASTION, BONUS_MULT, MALUS_MULT;
    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("progression");
        LOCK_AT = b.comment("Uses in one context to lock the variant").defineInRange("lock_at", 25, 1, 100000);
        AWAKEN_AT = b.comment("Uses to reach Awakened").defineInRange("awaken_at", 75, 1, 100000);
        APEX_AT = b.comment("Uses to reach Apex").defineInRange("apex_at", 200, 1, 100000);
        b.pop(); b.push("seed_loot_chance");
        LOOT_ANCIENT = b.defineInRange("ancient_city", 0.25, 0.0, 1.0);
        LOOT_DUNGEON_FORTRESS = b.defineInRange("dungeon_and_nether_fortress", 0.08, 0.0, 1.0);
        LOOT_TRIAL = b.defineInRange("trial_chambers", 0.06, 0.0, 1.0);
        LOOT_MINESHAFT_BASTION = b.defineInRange("mineshaft_and_bastion", 0.04, 0.0, 1.0);
        b.pop(); b.push("effects");
        BONUS_MULT = b.comment("Multiplier on all parasite bonuses").defineInRange("bonus_multiplier", 1.0, 0.0, 10.0);
        MALUS_MULT = b.comment("Multiplier on all parasite drawbacks").defineInRange("malus_multiplier", 1.0, 0.0, 10.0);
        b.pop();
        SPEC = b.build();
    }
    private ParasiteConfig() {}
    public static int lockAt() { try { return LOCK_AT.get(); } catch (Exception e) { return 25; } }
    public static int awakenAt() { try { return AWAKEN_AT.get(); } catch (Exception e) { return 75; } }
    public static int apexAt() { try { return APEX_AT.get(); } catch (Exception e) { return 200; } }
    public static double bonusMult() { try { return BONUS_MULT.get(); } catch (Exception e) { return 1.0; } }
    public static double malusMult() { try { return MALUS_MULT.get(); } catch (Exception e) { return 1.0; } }
    public static double lootChance(String key) {
        try {
            return switch (key) {
                case "ancient_city" -> LOOT_ANCIENT.get();
                case "dungeon_fortress" -> LOOT_DUNGEON_FORTRESS.get();
                case "trial" -> LOOT_TRIAL.get();
                default -> LOOT_MINESHAFT_BASTION.get();
            };
        } catch (Exception e) {
            return switch (key) { case "ancient_city" -> 0.25; case "dungeon_fortress" -> 0.08;
                    case "trial" -> 0.06; default -> 0.04; };
        }
    }
}
