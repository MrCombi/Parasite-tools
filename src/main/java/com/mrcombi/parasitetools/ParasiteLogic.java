package com.mrcombi.parasitetools;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/**
 * Thresholds and progression. The first context counter to reach
 * LOCK_AT locks the variant forever; the locked counter then drives
 * Awakened (stage 1) and Apex (stage 2). Effects scale by stage:
 * locked-but-dormant is weak, Awakened is the real bonus/drawback,
 * Apex is stronger both ways.
 */
public final class ParasiteLogic {
    private ParasiteLogic() {}

    public static int lockAt() { return ParasiteConfig.lockAt(); }
    public static int awakenAt() { return ParasiteConfig.awakenAt(); }
    public static int apexAt() { return ParasiteConfig.apexAt(); }

    /** Variant paths per tool kind, specific contexts before totals. */
    public static String[][] paths(String kind) {
        return switch (kind) {
            case "sword" -> new String[][]{
                    {"shadow", "dark"}, {"inferno", "nether"}, {"blood", "total"}};
            case "pickaxe" -> new String[][]{
                    {"depth", "deep"}, {"nether", "nether"}, {"fortune", "rare"}};
            case "axe" -> new String[][]{
                    {"grove", "logs"}, {"inferno", "nether"}, {"blood", "total"}};
            default -> new String[0][];
        };
    }

    public static int counterOf(ParasiteState s, String counter) {
        return switch (counter) {
            case "dark" -> s.dark();
            case "nether" -> s.nether();
            case "total" -> s.total();
            case "deep" -> s.deep();
            case "rare" -> s.rare();
            case "logs" -> s.logs();
            default -> 0;
        };
    }

    public static ParasiteState stateOf(ItemStack stack) {
        return stack.get(ParasiteTools.PARASITE_STATE.get());
    }

    /**
     * Add use to a held parasite tool (server only), lock the variant
     * and raise the stage when thresholds are crossed, telling the
     * player. Returns the new state (also written back to the stack).
     */
    public static ParasiteState addUse(ServerPlayer player, ItemStack stack,
                                       String counter, int amount) {
        ParasiteState s = stateOf(stack);
        if (s == null || amount <= 0) return s;
        s = s.add(counter, amount, player.level().getGameTime());

        if (!s.hasVariant()) {
            for (String[] path : paths(s.kind())) {
                if (counterOf(s, path[1]) >= lockAt()) {
                    s = s.withVariantStage(path[0], s.stage());
                    player.sendOverlayMessage(Component.translatable(
                            "message.parasite_tools.variant_locked",
                            Component.translatable("variant.parasite_tools." + path[0]))
                            .withStyle(ChatFormatting.LIGHT_PURPLE));
                    player.playSound(SoundEvents.WARDEN_HEARTBEAT, 1.0F, 0.8F);
                    ParasiteAdvancements.variantLocked(player, s.kind(), path[0]);
                    break;
                }
            }
        }
        if (s.hasVariant()) {
            int c = s.variantCounter();
            int newStage = c >= apexAt() ? 2 : c >= awakenAt() ? 1 : 0;
            if (newStage > s.stage()) {
                s = s.withVariantStage(s.variant(), newStage);
                player.sendOverlayMessage(Component.translatable(
                        "message.parasite_tools.stage_up",
                        Component.translatable("stage.parasite_tools." + newStage),
                        Component.translatable("variant.parasite_tools." + s.variant()))
                        .withStyle(newStage == 2 ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE));
                player.playSound(SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 1.4F);
                ParasiteAdvancements.stageUp(player, s.kind(), newStage);
            }
        }
        s = applyGeneratedName(stack, s);
        stack.set(ParasiteTools.PARASITE_STATE.get(), s);
        return s;
    }

    /** Effect strength multiplier by stage: locked 0.5, Awakened 1, Apex 1.6. */
    public static double power(ParasiteState s) {
        return switch (s.stage()) { case 2 -> 1.6; case 1 -> 1.0; default -> 0.5; } * ParasiteConfig.bonusMult();
    }

    public static double malusPower(ParasiteState s) {
        return switch (s.stage()) { case 2 -> 1.6; case 1 -> 1.0; default -> 0.5; } * ParasiteConfig.malusMult();
    }

    /** Colored variant name; Apex gets bold title. Never overwrites a player-chosen name. */
    public static ParasiteState applyGeneratedName(ItemStack stack, ParasiteState s) {
        if (!s.hasVariant()) return s;
        if (!s.generatedName() && stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) return s;
        ChatFormatting color = switch (s.variant()) {
            case "shadow" -> ChatFormatting.DARK_PURPLE;
            case "inferno", "nether" -> ChatFormatting.RED;
            case "blood" -> ChatFormatting.DARK_RED;
            case "grove" -> ChatFormatting.GREEN;
            case "depth" -> ChatFormatting.AQUA;
            case "fortune" -> ChatFormatting.GOLD;
            default -> ChatFormatting.LIGHT_PURPLE;
        };
        Component name = Component.translatable("name.parasite_tools." + s.kind() + "." + s.variant());
        if (s.stage() >= 2) name = Component.translatable("name.parasite_tools.apex", name);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                name.copy().withStyle(color, s.stage() >= 2 ? ChatFormatting.BOLD : ChatFormatting.ITALIC));
        return s.withGeneratedName(true);
    }

    public static boolean isLuminous(ParasiteState s) {
        return s.hasVariant() && s.stage() >= 1 && switch (s.variant()) {
            case "inferno", "depth", "fortune", "nether" -> true;
            default -> false;
        };
    }
}
