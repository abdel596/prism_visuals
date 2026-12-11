package com.abdel.prism.feature;

import com.abdel.prism.config.Config;
import com.abdel.prism.hud.Notify;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Метки, точка смерти и предупреждения. */
public final class Watcher {
    public record Point(Vec3d pos, String dimension, boolean death) {}

    private static final List<Point> POINTS = new ArrayList<>();
    private static boolean wasDead, warnedTool, warnedFull, wasOnGround = true;
    private static int lowTimer;
    private static long restFrom = System.currentTimeMillis();

    private static String dimension(MinecraftClient client) {
        return client.world.getRegistryKey().getValue().toString();
    }

    /** Метки текущего измерения, включённые в настройках. */
    public static List<Point> visible(MinecraftClient client) {
        if (client.world == null) return List.of();
        String here = dimension(client);
        return POINTS.stream()
                .filter(p -> p.dimension().equals(here))
                .filter(p -> p.death() ? Config.DEATHPOINT.enabled : Config.WAYPOINT.enabled)
                .toList();
    }

    public static void toggleWaypoint(MinecraftClient client) {
        if (!Config.WAYPOINT.enabled || client.player == null || client.world == null) return;
        String here = dimension(client);
        Vec3d pos = client.player.getPos();
        boolean removed = POINTS.removeIf(p -> !p.death() && p.dimension().equals(here)
                && p.pos().squaredDistanceTo(pos) < 16);
        if (!removed) POINTS.add(new Point(pos, here, false));
        Notify.push(removed ? "Метка убрана" : "Метка поставлена");
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (client.world == null || player == null) {
            POINTS.clear();
            wasDead = false;
            return;
        }

        boolean dead = player.getHealth() <= 0;
        if (dead && !wasDead && Config.DEATHPOINT.enabled) {
            POINTS.removeIf(Point::death);
            POINTS.add(new Point(player.getPos(), dimension(client), true));
            if (!Config.STREAMER.enabled) {
                Notify.push("Смерть: " + player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ());
            }
        }
        wasDead = dead;
        if (dead) return;

        ItemStack tool = player.getMainHandStack();
        boolean worn = tool.isDamageable()
                && (tool.getMaxDamage() - tool.getDamage()) * 100 < tool.getMaxDamage() * Config.DURABILITY.idx(0);
        if (Config.DURABILITY.enabled && worn && !warnedTool) Notify.push("Инструмент почти сломан!");
        warnedTool = worn;

        boolean full = true;
        for (int i = 0; i < 36 && full; i++) full = !player.getInventory().getStack(i).isEmpty();
        if (Config.FULLINV.enabled && full && !warnedFull) Notify.push("Инвентарь полон");
        warnedFull = full;

        if (lowTimer > 0) lowTimer--;
        if (Config.LOWSOUND.enabled && player.getHealth() <= Config.LOWSOUND.get(0) && lowTimer == 0) {
            Sounds.play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1f);
            lowTimer = 30;
        }

        boolean onGround = player.isOnGround();
        if (Config.JUMPSOUND.enabled && wasOnGround && !onGround && player.getVelocity().y > 0.1) {
            Sounds.play(SoundEvents.ENTITY_CHICKEN_EGG, 1.6f, 0.4f);
        }
        wasOnGround = onGround;

        long now = System.currentTimeMillis();
        if (!Config.REST.enabled) {
            restFrom = now;
        } else if (now - restFrom > Config.REST.idx(0) * 60_000L) {
            Notify.push("Пора сделать перерыв");
            restFrom = now;
        }
    }
}
