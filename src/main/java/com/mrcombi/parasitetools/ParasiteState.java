package com.mrcombi.parasitetools;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Persistent parasite state living on the grafted tool stack itself
 * (a registered data component, so it survives save, drop, chest and
 * death exactly like enchantments and custom names do).
 *
 * kind:    "sword" | "pickaxe" | "axe"
 * variant: "" while truly dormant, then the locked path id
 *          (shadow/inferno/blood, depth/nether/fortune, grove/inferno/blood)
 * stage:   0 Dormant, 1 Awakened, 2 Apex
 * counters are per-context use counts, server-side only.
 */
public record ParasiteState(String kind, String variant, int stage,
                            int dark, int nether, int total,
                            int deep, int rare, int logs,
                            long lastKill, boolean generatedName) {

    public static final Codec<ParasiteState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("kind", "sword").forGetter(ParasiteState::kind),
            Codec.STRING.optionalFieldOf("variant", "").forGetter(ParasiteState::variant),
            Codec.INT.optionalFieldOf("stage", 0).forGetter(ParasiteState::stage),
            Codec.INT.optionalFieldOf("dark", 0).forGetter(ParasiteState::dark),
            Codec.INT.optionalFieldOf("nether", 0).forGetter(ParasiteState::nether),
            Codec.INT.optionalFieldOf("total", 0).forGetter(ParasiteState::total),
            Codec.INT.optionalFieldOf("deep", 0).forGetter(ParasiteState::deep),
            Codec.INT.optionalFieldOf("rare", 0).forGetter(ParasiteState::rare),
            Codec.INT.optionalFieldOf("logs", 0).forGetter(ParasiteState::logs),
            Codec.LONG.optionalFieldOf("last_kill", 0L).forGetter(ParasiteState::lastKill),
            Codec.BOOL.optionalFieldOf("generated_name", false).forGetter(ParasiteState::generatedName)
    ).apply(i, ParasiteState::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ParasiteState> STREAM_CODEC =
            StreamCodec.of(
                    (buf, s) -> {
                        buf.writeUtf(s.kind); buf.writeUtf(s.variant); buf.writeVarInt(s.stage);
                        buf.writeVarInt(s.dark); buf.writeVarInt(s.nether); buf.writeVarInt(s.total);
                        buf.writeVarInt(s.deep); buf.writeVarInt(s.rare); buf.writeVarInt(s.logs);
                        buf.writeLong(s.lastKill); buf.writeBoolean(s.generatedName);
                    },
                    buf -> new ParasiteState(buf.readUtf(), buf.readUtf(), buf.readVarInt(),
                            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readLong(), buf.readBoolean()));

    public static ParasiteState dormant(String kind) {
        return new ParasiteState(kind, "", 0, 0, 0, 0, 0, 0, 0, 0L, false);
    }

    public boolean hasVariant() { return variant != null && !variant.isEmpty(); }

    /** Counter that drives the locked variant (or the leading one). */
    public int variantCounter() {
        return switch (variant) {
            case "shadow" -> dark;
            case "inferno", "nether" -> nether;
            case "blood" -> total;
            case "depth" -> deep;
            case "fortune" -> rare;
            case "grove" -> logs;
            default -> 0;
        };
    }

    public ParasiteState withVariantStage(String v, int st) {
        return new ParasiteState(kind, v, st, dark, nether, total, deep, rare, logs, lastKill, generatedName);
    }

    public ParasiteState add(String counter, int amount, long gameTime) {
        return new ParasiteState(kind, variant, stage,
                dark + ("dark".equals(counter) ? amount : 0),
                nether + ("nether".equals(counter) ? amount : 0),
                total + ("total".equals(counter) ? amount : 0),
                deep + ("deep".equals(counter) ? amount : 0),
                rare + ("rare".equals(counter) ? amount : 0),
                logs + ("logs".equals(counter) ? amount : 0),
                "total".equals(counter) ? gameTime : lastKill, generatedName);
    }

    public ParasiteState withGeneratedName(boolean g) {
        return new ParasiteState(kind, variant, stage, dark, nether, total, deep, rare, logs, lastKill, g);
    }

    /** Numeric code for the item-model range_dispatch property. */
    public float visualCode() {
        if (!hasVariant()) return 1.0F; // dormant: closed eye, thin vein
        int base = switch (variant) {
            case "shadow" -> 2;
            case "inferno" -> 5;
            case "blood" -> 8;
            case "depth" -> 11;
            case "nether" -> 14;
            case "fortune" -> 17;
            case "grove" -> 20;
            default -> 1;
        };
        return base + Math.max(0, Math.min(2, stage));
    }
}

