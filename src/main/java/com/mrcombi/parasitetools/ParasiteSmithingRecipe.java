package com.mrcombi.parasitetools;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Custom smithing recipe, exactly as Nicola specified:
 *   slot 1 (template) = Parasite Seed
 *   slot 2 (base)     = the player's own sword / pickaxe / axe
 *   slot 3 (addition) = Echo Shard
 * Unlike a vanilla smithing_transform (fixed result item), assemble()
 * copies the base stack whole - enchantments, custom name, damage,
 * every component - and only adds the dormant parasite state.
 */
public class ParasiteSmithingRecipe extends SimpleSmithingRecipe {

    public static final MapCodec<ParasiteSmithingRecipe> MAP_CODEC =
            MapCodec.unit(ParasiteSmithingRecipe::new);
    // NOT StreamCodec.unit(instance): that codec only encodes that
    // exact instance, and the datapack-loaded recipe is a different
    // object, which crashed recipe sync to the client
    // ("Can't encode ... expected ..."). This recipe has no fields,
    // so encode nothing and decode a fresh instance.
    public static final StreamCodec<RegistryFriendlyByteBuf, ParasiteSmithingRecipe> STREAM_CODEC =
            StreamCodec.of((buf, recipe) -> { }, buf -> new ParasiteSmithingRecipe());
    public static final RecipeSerializer<ParasiteSmithingRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public ParasiteSmithingRecipe() {
        super(new Recipe.CommonInfo(true));
    }

    /** Tool kind for a stack, or null when it cannot be grafted. */
    public static String kindOf(ItemStack stack) {
        if (stack.is(ItemTags.SWORDS)) return "sword";
        if (stack.is(ItemTags.PICKAXES)) return "pickaxe";
        if (stack.is(ItemTags.AXES)) return "axe";
        return null;
    }

    public static boolean isGraftable(ItemStack stack) {
        return kindOf(stack) != null
                && stack.get(ParasiteTools.PARASITE_STATE.get()) == null;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return input.template().is(ParasiteTools.PARASITE_SEED.get())
                && isGraftable(input.base())
                && input.addition().is(Items.ECHO_SHARD);
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input) {
        ItemStack result = input.base().copyWithCount(1); // everything preserved
        result.set(ParasiteTools.PARASITE_STATE.get(),
                ParasiteState.dormant(kindOf(input.base())));
        result.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return result;
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        return Optional.of(Ingredient.of(ParasiteTools.PARASITE_SEED.get()));
    }

    @Override
    public Ingredient baseIngredient() {
        // Display ingredient (recipe viewers); matches() accepts any
        // sword/pickaxe/axe from the vanilla tags, modded included.
        return Ingredient.of(Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD,
                Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE,
                Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE);
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return Optional.of(Ingredient.of(Items.ECHO_SHARD));
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.createFromOptionals(
                List.of(templateIngredient(), Optional.of(baseIngredient()), additionIngredient()));
    }

    @Override
    public RecipeSerializer<ParasiteSmithingRecipe> getSerializer() {
        return SERIALIZER;
    }
}
