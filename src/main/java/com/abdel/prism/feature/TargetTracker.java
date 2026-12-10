package com.abdel.prism.feature;

import com.abdel.prism.config.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

/** Цель: тот, по кому ударил или на кого навёл прицел. Через стены не ищет. */
public final class TargetTracker {
    private static LivingEntity target;
    private static int ticksLeft;
    private static int fadeTicks, prevFadeTicks;
    private static final int FADE = 6;

    public static void attacked(LivingEntity entity) { select(entity); }

    private static void select(LivingEntity entity) {
        if (entity != target) { fadeTicks = 0; prevFadeTicks = 0; }
        target = entity;
        ticksLeft = Config.ESP.idx(5) * 20;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) { target = null; return; }
        if (client.targetedEntity instanceof LivingEntity living && !living.isInvisible()) select(living);
        if (target == null) return;

        boolean gone = target.isRemoved() || !target.isAlive() || target.getWorld() != client.world
                || target.isInvisible() || client.player.squaredDistanceTo(target) > 32 * 32;
        if (gone) { target = null; return; }

        prevFadeTicks = fadeTicks;
        if (ticksLeft > 0) {
            ticksLeft--;
            fadeTicks = Math.min(FADE, fadeTicks + 1);
        } else {
            fadeTicks--;
            if (fadeTicks <= 0) target = null;
        }
    }

    public static LivingEntity target() { return target; }

    public static float fade(float delta) {
        float f = (prevFadeTicks + (fadeTicks - prevFadeTicks) * delta) / FADE;
        return Math.max(0f, Math.min(1f, f));
    }
}
