package com.mrcombi.parasitetools.client;

import com.mojang.serialization.MapCodec;
import com.mrcombi.parasitetools.ParasiteLogic;
import com.mrcombi.parasitetools.ParasiteState;
import com.mrcombi.parasitetools.ParasiteTools;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Client only: the range_dispatch item-model property that switches
 * the grafted vanilla tool's model by variant/stage (eye, veins,
 * glow colour; no tentacles), plus the parasite tooltip lines.
 */
public final class ParasiteClient {
    private ParasiteClient() {}

    public record VisualProperty() implements RangeSelectItemModelProperty {
        public static final MapCodec<VisualProperty> MAP_CODEC = MapCodec.unit(VisualProperty::new);

        @Override
        public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
            ParasiteState s = ParasiteLogic.stateOf(stack);
            return s == null ? 0.0F : s.visualCode();
        }

        @Override
        public MapCodec<? extends RangeSelectItemModelProperty> type() {
            return MAP_CODEC;
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterRangeSelectItemModelPropertyEvent event) ->
                event.register(ParasiteTools.id("parasite_visual"), VisualProperty.MAP_CODEC));
        NeoForge.EVENT_BUS.addListener(ParasiteClient::tooltip);
    }

    private static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        if (stack.is(ParasiteTools.PARASITE_SEED.get())) {
            lines.add(Component.translatable("tooltip.parasite_tools.seed")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.translatable("tooltip.parasite_tools.seed_use")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        ParasiteState s = ParasiteLogic.stateOf(stack);
        if (s == null) return;
        lines.add(Component.translatable("tooltip.parasite_tools.header",
                        Component.translatable("stage.parasite_tools." + s.stage()))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        if (!s.hasVariant()) {
            lines.add(Component.translatable("tooltip.parasite_tools.dormant")
                    .withStyle(ChatFormatting.GRAY));
            for (String[] path : ParasiteLogic.paths(s.kind())) {
                lines.add(Component.translatable("tooltip.parasite_tools.progress",
                                Component.translatable("variant.parasite_tools." + path[0]),
                                ParasiteLogic.counterOf(s, path[1]), ParasiteLogic.lockAt())
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
            return;
        }
        lines.add(Component.translatable("tooltip.parasite_tools.variant",
                        Component.translatable("variant.parasite_tools." + s.variant()))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        int next = s.stage() == 0 ? ParasiteLogic.awakenAt()
                : s.stage() == 1 ? ParasiteLogic.apexAt() : -1;
        if (next > 0)
            lines.add(Component.translatable("tooltip.parasite_tools.next_stage",
                            s.variantCounter(), next)
                    .withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("bonus.parasite_tools." + s.variant())
                .withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable("drawback.parasite_tools." + s.variant())
                .withStyle(ChatFormatting.RED));
    }
}
