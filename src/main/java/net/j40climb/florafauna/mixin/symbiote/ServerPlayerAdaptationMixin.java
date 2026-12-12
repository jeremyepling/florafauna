package net.j40climb.florafauna.mixin.symbiote;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.j40climb.florafauna.common.block.husk.HuskDeathHandler;
import net.j40climb.florafauna.common.block.husk.HuskRecoveryService;
import net.j40climb.florafauna.common.symbiote.abilities.DashPayload;
import net.j40climb.florafauna.common.symbiote.onboarding.SymbioteOnboarding;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerAdaptationMixin {
    @Unique
    private boolean florafauna$dashLanding;

    // Both loaders have resolved their death veto before vanilla starts distributing the drops.
    @Inject(method = "die", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void florafauna$storeInventory(DamageSource source, CallbackInfo info) {
        HuskDeathHandler.onPlayerDeath((ServerPlayer) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void florafauna$repairMarkers(CallbackInfo info) {
        var player = (ServerPlayer) (Object) this;
        if (player.isAlive() && player.tickCount % 100 == 1) HuskRecoveryService.repairMarkers(player);
    }

//? if >1.21.1 {
    @WrapMethod(method = "checkFallDamage")
    private void florafauna$landAfterDash(double dy, boolean onGround, BlockState state, BlockPos pos,
                                          Operation<Void> original) {
        if (!onGround || !DashPayload.consumeLanding((ServerPlayer) (Object) this)) {
            original.call(dy, onGround, state, pos);
            return;
        }
        florafauna$dashLanding = true;
        try {
            original.call(dy, onGround, state, pos);
        } finally {
            florafauna$dashLanding = false;
        }
    }
//?} else {
/*    @WrapMethod(method = "doCheckFallDamage")
    private void florafauna$landAfterDash(double dx, double dy, double dz, boolean onGround,
                                          Operation<Void> original) {
        if (!onGround || !DashPayload.consumeLanding((ServerPlayer) (Object) this)) {
            original.call(dx, dy, dz, onGround);
            return;
        }
        florafauna$dashLanding = true;
        try {
            original.call(dx, dy, dz, onGround);
        } finally {
            florafauna$dashLanding = false;
        }
    }
*///?}

    @Inject(method = "awardStat(Lnet/minecraft/stats/Stat;I)V", at = @At("RETURN"))
    private void florafauna$trackSprintDistance(Stat<?> stat, int count, CallbackInfo info) {
        if (stat.getType() == Stats.CUSTOM && Stats.SPRINT_ONE_CM.equals(stat.getValue())) {
            SymbioteOnboarding.onSprintDistance((ServerPlayer) (Object) this, count);
        }
    }

//? if >1.21.1 {
    @WrapMethod(method = "hurtServer")
    private boolean florafauna$trackDamagingLanding(ServerLevel level, DamageSource source, float damage,
                                                     Operation<Boolean> original) {
        if (!source.is(DamageTypeTags.IS_FALL)) return original.call(level, source, damage);
//?} else {
/*    @WrapMethod(method = "hurt")
    private boolean florafauna$trackDamagingLanding(DamageSource source, float damage, Operation<Boolean> original) {
        if (!source.is(DamageTypeTags.IS_FALL)) return original.call(source, damage);
*///?}

        if (florafauna$dashLanding) return false;

        var player = (ServerPlayer) (Object) this;
        float before = player.getHealth();
//? if >1.21.1 {
        boolean hurt = original.call(level, source, damage);
//?} else {
/*        boolean hurt = original.call(source, damage);
*///?}
        // Observe the outcome after armor, absorption and existing Feather Falling have run.
        if (hurt && player.isAlive() && player.getHealth() < before) {
            SymbioteOnboarding.onSurvivedDamagingLanding(player);
        }
        return hurt;
    }
}
