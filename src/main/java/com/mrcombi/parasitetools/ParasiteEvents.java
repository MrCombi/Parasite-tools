package com.mrcombi.parasitetools;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * All parasite mechanics, server-side only: use counters, variant
 * bonuses and real drawbacks. Nothing here is tooltip-only.
 */
public final class ParasiteEvents {
    private ParasiteEvents() {}

    private static final TagKey<Block> COMMON_ORES = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath("c", "ores"));

    private static boolean inNether(Level level) {
        return level.dimension() == Level.NETHER;
    }

    private static int brightness(Level level, BlockPos pos) {
        return level.getMaxLocalRawBrightness(pos);
    }

    private static boolean isDark(Level level, BlockPos pos) {
        return brightness(level, pos) <= 7;
    }

    private static boolean isRareOre(BlockState state) {
        if (state.is(COMMON_ORES)) return true;
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.endsWith("_ore") || path.startsWith("ore_")
                || path.equals("ancient_debris");
    }


    // ---- variant sounds (vanilla, low volume, not every action) ----

    private static void variantSound(ServerPlayer player, ParasiteState s, float chance) {
        if (!s.hasVariant()) return;
        if (player.getRandom().nextFloat() >= chance) return;
        SoundEvent sound; float volume; float pitch;
        switch (s.variant()) {
            case "inferno", "nether" -> { sound = SoundEvents.FIRECHARGE_USE; volume = 0.35F; pitch = 1.3F; }
            case "shadow" -> { sound = SoundEvents.SCULK_CLICKING; volume = 0.4F; pitch = 0.7F; }
            case "blood" -> { sound = SoundEvents.WARDEN_HEARTBEAT; volume = 0.5F; pitch = 1.2F; }
            case "grove" -> { sound = SoundEvents.GRASS_BREAK; volume = 0.4F; pitch = 0.8F; }
            case "depth" -> { sound = SoundEvents.SCULK_CLICKING; volume = 0.4F; pitch = 0.5F; }
            case "fortune" -> { sound = SoundEvents.AMETHYST_BLOCK_CHIME; volume = 0.35F; pitch = 1.4F; }
            default -> { return; }
        }
        player.level().playSound(null, player.blockPosition(), sound,
                SoundSource.PLAYERS, volume, pitch);
    }

    // ---- counters -------------------------------------------------

    public static void livingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        ItemStack held = player.getMainHandItem();
        ParasiteState s = ParasiteLogic.stateOf(held);
        if (s == null || !(s.kind().equals("sword") || s.kind().equals("axe"))) return;
        Level level = player.level();
        BlockPos pos = event.getEntity().blockPosition();
        // One kill feeds ONE path, most specific context first:
        // Nether kill -> Inferno, dark kill -> Shadow, any other
        // kill -> Blood. (Before, a zombified piglin in the dark
        // Nether fed all three counters at once and Shadow would
        // have locked before Inferno.)
        variantSound(player, s, 1.0F);
        if (s.variant().equals("shadow") && s.stage() >= 1 && isDark(level, pos))
            ParasiteAdvancements.award(player, "shadow_kill");
        if (s.variant().equals("inferno") && inNether(level) && player.isOnFire())
            ParasiteAdvancements.award(player, "inferno_fire");
        if (inNether(level)) ParasiteLogic.addUse(player, held, "nether", 1);
        else if (isDark(level, pos)) ParasiteLogic.addUse(player, held, "dark", 1);
        else ParasiteLogic.addUse(player, held, "total", 1);
    }

    public static void blockBreak(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemStack held = player.getMainHandItem();
        ParasiteState s = ParasiteLogic.stateOf(held);
        if (s == null) return;
        Level level = player.level();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        variantSound(player, s, 0.25F);
        if (s.kind().equals("pickaxe")) {
            var data = ((net.neoforged.neoforge.common.extensions.IEntityExtension) player).getPersistentData();
            int broken = data.getIntOr("parasite_pickaxe_blocks", 0) + 1;
            data.putInt("parasite_pickaxe_blocks", broken);
            if (broken >= 500) ParasiteAdvancements.award(player, "jaw");
        }
        if (s.kind().equals("pickaxe")) {
            // One block feeds ONE path: rare ore first, then
            // Nether, then deep Overworld.
            if (isRareOre(state)) ParasiteLogic.addUse(player, held, "rare", 1);
            else if (inNether(level)) ParasiteLogic.addUse(player, held, "nether", 1);
            else if (pos.getY() < 0) ParasiteLogic.addUse(player, held, "deep", 1);
        } else if (s.kind().equals("axe")) {
            // One block feeds ONE path: Nether blocks -> Inferno,
            // logs elsewhere -> Grove.
            if (inNether(level)) ParasiteLogic.addUse(player, held, "nether", 1);
            else if (state.is(BlockTags.LOGS)) ParasiteLogic.addUse(player, held, "logs", 1);
        }
    }

    // ---- combat bonuses / drawbacks --------------------------------

    public static void livingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        ItemStack held = player.getMainHandItem();
        ParasiteState s = ParasiteLogic.stateOf(held);
        if (s == null || !s.hasVariant()) return;
        if (!(s.kind().equals("sword") || s.kind().equals("axe"))) return;
        LivingEntity victim = event.getEntity();
        Level level = player.level();
        double power = ParasiteLogic.power(s);
        float damage = event.getNewDamage();

        switch (s.variant()) {
            case "shadow" -> {
                if (isDark(level, victim.blockPosition()))
                    damage *= (float) (1.0 + 0.20 * power);          // +10/20/32% in darkness
                else if (brightness(level, player.blockPosition()) >= 13
                        && level.canSeeSky(player.blockPosition()))
                    damage *= (float) (1.0 - 0.15 * ParasiteLogic.malusPower(s));          // weak in full sunlight
            }
            case "inferno" -> {
                if (player.isInWaterOrRain()) {
                    damage *= (float) (1.0 - 0.20 * ParasiteLogic.malusPower(s));          // quenched
                } else {
                    damage *= (float) (1.0 + 0.10 * power);
                    victim.igniteForTicks((int) (60 * power));       // sets target on fire
                }
            }
            case "blood" -> {
                // Lifesteal now, hunger pays for it in playerTick.
                float healed = (float) (damage * 0.12 * power);
                player.heal(healed);
                var data = ((net.neoforged.neoforge.common.extensions.IEntityExtension) player).getPersistentData();
                float total = data.getFloatOr("parasite_lifesteal", 0.0F) + healed;
                data.putFloat("parasite_lifesteal", total);
                if (total >= 40.0F) ParasiteAdvancements.award(player, "lifesteal");
            }
            case "grove" -> {
                // Grove is a tool path; in combat it only feeds.
                player.getFoodData().addExhaustion(0.05F * (float) power);
            }
            default -> { }
        }
        variantSound(player, s, 0.35F);
        event.setNewDamage(damage);
    }

    // ---- fortune pickaxe extra drops --------------------------------

    public static void blockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        ParasiteState s = ParasiteLogic.stateOf(event.getTool());
        if (s == null || !s.variant().equals("fortune") || !isRareOre(event.getState()))
            return;
        double chance = 0.15 * ParasiteLogic.power(s); // 7.5/15/24%
        if (player.getRandom().nextDouble() >= chance) return;
        List<ItemEntity> drops = event.getDrops();
        if (drops.isEmpty()) return;
        ItemEntity first = drops.get(0);
        ItemStack extra = first.getItem().copyWithCount(1);
        ServerLevel level = event.getLevel();
        drops.add(new ItemEntity(level, first.getX(), first.getY(), first.getZ(), extra));
        ParasiteAdvancements.award(player, "fortune_gift");
        level.playSound(null, event.getPos(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.5F, 1.5F);
    }

    // ---- held effects, hunger, mob attraction, mining speed ---------

    public static void playerTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (!(p instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return; // once a second
        ItemStack held = player.getMainHandItem();
        ParasiteState s = ParasiteLogic.stateOf(held);
        // Inventory scan for root/seed/graft awards: every 5 seconds,
        // stops as soon as both items are found (awards are idempotent).
        if (player.tickCount % 100 == 0) {
            ParasiteAdvancements.award(player, "root");
            if (!player.isCreative()) {
                boolean foundSeed = false, foundGraft = false;
                for (ItemStack stack : player.getInventory()) {
                    if (!foundSeed && stack.is(ParasiteTools.PARASITE_SEED.get())) {
                        ParasiteAdvancements.award(player, "seed"); foundSeed = true;
                    }
                    if (!foundGraft && ParasiteLogic.stateOf(stack) != null) {
                        ParasiteAdvancements.award(player, "graft"); foundGraft = true;
                    }
                    if (foundSeed && foundGraft) break;
                }
            }
        }
        if (s == null || !s.hasVariant()) return;
        if (s.variant().equals("blood") && s.stage() >= 1 && s.lastKill() > 0
                && player.level().getGameTime() - s.lastKill() > 6000)
            ParasiteAdvancements.award(player, "hungry");
        double power = ParasiteLogic.power(s);
        ServerLevel level = (ServerLevel) player.level();

        if (s.stage() >= 1 && s.variant().equals("shadow"))
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
        if (s.stage() >= 1 && s.variant().equals("inferno") && !player.isInWaterOrRain())
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0, true, false));

        // The parasite feeds: hunger drain while held at high stages,
        // blood variant always, and starving blood tools bite harder.
        float exhaustion = 0.0F;
        if (s.stage() == 2) exhaustion += 0.10F;
        if (s.variant().equals("blood")) {
            exhaustion += 0.08F * (float) power;
            long sinceKill = level.getGameTime() - s.lastKill();
            if (s.stage() >= 1 && s.lastKill() > 0 && sinceKill > 6000) // 5 minutes
                exhaustion += 0.25F; // it starts eating you instead
        }
        if (exhaustion > 0 && !player.isCreative())
            player.getFoodData().addExhaustion(exhaustion);

        // Luminous variants attract hostile mobs: checked every 2
        // seconds, at most 8 mobs redirected per check, only mobs
        // with no current target and beyond normal aggro range.
        if (ParasiteLogic.isLuminous(s) && player.tickCount % 40 == 0) {
            double radius = s.stage() == 2 ? 32.0 : 24.0;
            AABB box = player.getBoundingBox().inflate(radius);
            int redirected = 0;
            for (Monster mob : level.getEntitiesOfClass(Monster.class, box,
                    m -> m.getTarget() == null && m.distanceToSqr(player) > 64.0)) {
                mob.setTarget(player);
                if (++redirected >= 8) break;
            }
        }

        // Variant-coloured motes around the held tool (no tentacles).
        int colour = switch (s.variant()) {
            case "inferno", "nether" -> 0xFF7A1A;
            case "blood" -> 0xD81F2A;
            case "fortune" -> 0xF2C230;
            case "grove" -> 0x4FC94F;
            case "depth" -> 0x2FD8E8;
            default -> 0x9B4DFF; // shadow
        };
        level.sendParticles(new DustParticleOptions(colour, 0.8F),
                player.getX(), player.getY() + 1.0, player.getZ(),
                2 + s.stage() * 2, 0.35, 0.35, 0.35, 0.01);
    }

    /**
     * Digging speed, per block actually being broken - NOT a blanket
     * attribute. Grove axe is faster only on logs, Depth pickaxe only
     * on pickaxe blocks below Y0, and so on.
     */
    public static void breakSpeed(PlayerEvent.BreakSpeed event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ParasiteState s = stateOfHeld(player);
        if (s == null || !s.hasVariant()) return;
        double power = ParasiteLogic.power(s);
        Level level = player.level();
        BlockState state = event.getState();
        int y = event.getPosition().map(BlockPos::getY).orElse(player.blockPosition().getY());
        double amount = 0.0;
        switch (s.variant()) {
            case "depth" -> { if (y < 0 && state.is(BlockTags.MINEABLE_WITH_PICKAXE)) amount = 0.30 * power; }
            case "nether" -> { if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) amount = inNether(level) ? 0.35 * power : -0.15 * ParasiteLogic.malusPower(s); }
            case "fortune" -> { if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) amount = 0.10 * power; }
            case "grove" -> { if (state.is(BlockTags.LOGS)) amount = 0.30 * power; }
            case "inferno" -> { if (s.kind().equals("axe") && inNether(level) && state.is(BlockTags.MINEABLE_WITH_AXE)) amount = 0.25 * power; }
            default -> { }
        }
        if (amount != 0.0) event.setNewSpeed(event.getNewSpeed() * (float) (1.0 + amount));
    }

    private static ParasiteState stateOfHeld(ServerPlayer player) {
        return ParasiteLogic.stateOf(player.getMainHandItem());
    }
}
