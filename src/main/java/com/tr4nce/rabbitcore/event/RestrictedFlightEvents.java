package com.tr4nce.rabbitcore.event;

import com.tr4nce.rabbitcore.Rabbitcore;
import com.tr4nce.rabbitcore.world.RuleAdvancements;
import com.tr4nce.rabbitcore.world.WorldRules;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = Rabbitcore.MODID)
public final class RestrictedFlightEvents {
    private record Attempt(boolean usedFirework, long launchTick) {}

    private static final Attempt BLOCKED_GLIDE = new Attempt(false, 0);
    private static final Map<ServerPlayer, Attempt> ATTEMPTS = new WeakHashMap<>();

    private RestrictedFlightEvents() {}

    public static void recordBlockedGlide(ServerPlayer player) {
        ATTEMPTS.putIfAbsent(player, BLOCKED_GLIDE);
    }

    public static void endAttempt(ServerPlayer player) {
        ATTEMPTS.remove(player);
    }

    public static void onLanding(ServerPlayer player, double verticalMovement) {
        Attempt attempt = ATTEMPTS.get(player);
        // A grounded movement packet can already be in flight when the server sends the launch velocity.
        if (attempt != null && (!attempt.usedFirework() || verticalMovement < 0
                || player.level().getGameTime() - attempt.launchTick() > 5)) {
            endAttempt(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUseFirework(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || WorldRules.allowsElytraFlight(player.level())
                || !event.getItemStack().is(Items.FIREWORK_ROCKET)
                || !player.onGround() || player.isPassenger() || player.isSpectator()
                || player.isFallFlying() || player.getAbilities().flying
                || player.isInWaterOrBubble() || player.isInLava()
                || (ATTEMPTS.containsKey(player) && ATTEMPTS.get(player).usedFirework())
                || !player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player)) {
            return;
        }

        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        player.setDeltaMovement(forward.x * 0.42, 0.95, forward.z * 0.42);
        player.setOnGround(false);
        player.resetFallDistance();
        ATTEMPTS.put(player, new Attempt(true, player.level().getGameTime()));
        player.connection.send(new ClientboundSetEntityMotionPacket(player));

        event.getItemStack().consume(1, player);
        player.awardStat(Stats.ITEM_USED.get(Items.FIREWORK_ROCKET));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.0F);
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFallDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getSource().is(DamageTypes.FALL) || event.getNewDamage() <= 0.0F) {
            return;
        }

        Attempt attempt = ATTEMPTS.remove(player);
        if (attempt != null && !WorldRules.allowsElytraFlight(player.level())) {
            RuleAdvancements.award(player, attempt.usedFirework()
                    ? RuleAdvancements.FIREWORK_FALL : RuleAdvancements.BLOCKED_GLIDE_FALL);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (WorldRules.allowsElytraFlight(player.level()) || !player.isAlive()
                || player.isInWaterOrBubble() || player.onClimbable() || player.isPassenger()
                || player.getAbilities().flying)) {
            endAttempt(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endAttempt(player);
        }
    }
}
