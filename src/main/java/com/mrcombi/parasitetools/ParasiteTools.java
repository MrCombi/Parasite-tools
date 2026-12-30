package com.mrcombi.parasitetools;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Parasite Tools: living tools that evolve from how you use them,
 * with real bonuses and real drawbacks. No tentacles: eye, veins
 * and a glow in the variant colour.
 */
@Mod(ParasiteTools.MOD_ID)
public class ParasiteTools {
    public static final String MOD_ID = "parasite_tools";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    /** The parasite state component carried by the grafted tool itself. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ParasiteState>>
            PARASITE_STATE = COMPONENTS.registerComponentType("parasite_state",
                    builder -> builder.persistent(ParasiteState.CODEC)
                            .networkSynchronized(ParasiteState.STREAM_CODEC)
                            .cacheEncoding());

    /** Found in structure loot; grafted onto a tool at the smithing table. */
    public static final DeferredItem<Item> PARASITE_SEED =
            ITEMS.registerItem("parasite_seed", Item::new,
                    () -> new Item.Properties().rarity(Rarity.RARE).stacksTo(16));

    /** Hidden advancement icon items (models only, not in creative tab). */
    static {
        for (String name : new String[]{"root", "seed", "graft", "first_choice",
                "awakened", "apex", "variant_shadow", "variant_inferno",
                "variant_blood", "variant_grove", "variant_depth",
                "variant_fortune", "variant_nether", "collection",
                "three_apex", "fortune_gift", "lifesteal", "shadow_kill",
                "inferno_fire", "jaw", "hungry"})
            ITEMS.registerItem("icon_" + name, Item::new, () -> new Item.Properties());
    }

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ParasiteSmithingRecipe>>
            PARASITE_SMITHING = RECIPE_SERIALIZERS.register("parasite_smithing",
                    () -> ParasiteSmithingRecipe.SERIALIZER);

    /** Example grafted tool for the creative tab (real state, usable). */
    private static ItemStack example(Item item, String kind, String variant, int stage, int counter) {
        ItemStack stack = new ItemStack(item);
        ParasiteState state = ParasiteState.dormant(kind);
        String counterName = switch (variant) {
            case "shadow" -> "dark"; case "inferno", "nether" -> "nether";
            case "blood" -> "total"; case "depth" -> "deep";
            case "fortune" -> "rare"; case "grove" -> "logs"; default -> "";
        };
        if (!counterName.isEmpty()) state = state.add(counterName, counter, 0L);
        if (!variant.isEmpty()) state = state.withVariantStage(variant, stage);
        stack.set(PARASITE_STATE.get(), state);
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    /** Dedicated creative page: seed plus every variant/stage to try. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PARASITE_TAB =
            CREATIVE_TABS.register("parasite_tools", () -> CreativeModeTab
                    .builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.parasite_tools"))
                    .icon(() -> new ItemStack(PARASITE_SEED.get()))
                    .build());

    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.predicates.LootItemCondition>> LOOT_CONDITIONS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.LOOT_CONDITION_TYPE, MOD_ID);
    static { LOOT_CONDITIONS.register("config_chance", () -> ConfigChanceCondition.CODEC); }

    public ParasiteTools(IEventBus modBus, ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SYNCED, ParasiteConfig.SPEC);
        LOOT_CONDITIONS.register(modBus);
        ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);
        COMPONENTS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.INGREDIENTS)
                event.accept(PARASITE_SEED.get());
            if (event.getTab() == PARASITE_TAB.get()) {
                event.accept(PARASITE_SEED.get());
                event.accept(Items.ECHO_SHARD);
                // Dormant examples
                event.accept(example(Items.DIAMOND_SWORD, "sword", "", 0, 0));
                event.accept(example(Items.DIAMOND_PICKAXE, "pickaxe", "", 0, 0));
                event.accept(example(Items.DIAMOND_AXE, "axe", "", 0, 0));
                // Sword variants: Awakened then Apex
                for (String v : new String[]{"shadow", "inferno", "blood"}) {
                    event.accept(example(Items.DIAMOND_SWORD, "sword", v, 1, 75));
                    event.accept(example(Items.DIAMOND_SWORD, "sword", v, 2, 200));
                }
                // Pickaxe variants
                for (String v : new String[]{"depth", "nether", "fortune"}) {
                    event.accept(example(Items.DIAMOND_PICKAXE, "pickaxe", v, 1, 75));
                    event.accept(example(Items.DIAMOND_PICKAXE, "pickaxe", v, 2, 200));
                }
                // Axe variants
                for (String v : new String[]{"grove", "inferno", "blood"}) {
                    event.accept(example(Items.DIAMOND_AXE, "axe", v, 1, 75));
                    event.accept(example(Items.DIAMOND_AXE, "axe", v, 2, 200));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(ParasiteEvents::livingDeath);
        NeoForge.EVENT_BUS.addListener(ParasiteEvents::livingDamage);
        NeoForge.EVENT_BUS.addListener(ParasiteEvents::blockBreak);
        NeoForge.EVENT_BUS.addListener(ParasiteEvents::blockDrops);
        NeoForge.EVENT_BUS.addListener(ParasiteEvents::playerTick);
        NeoForge.EVENT_BUS.addListener(ParasiteEvents::breakSpeed);
        NeoForge.EVENT_BUS.addListener(ParasiteCommand::register);
        if (FMLEnvironment.getDist() == Dist.CLIENT)
            com.mrcombi.parasitetools.client.ParasiteClient.register(modBus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static Component tr(String key, Object... args) {
        return Component.translatable(key, args);
    }
}
