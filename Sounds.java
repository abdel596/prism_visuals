package com.abdel.prism.feature;

import com.abdel.prism.config.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public final class Sounds {
    public static void play(SoundEvent sound, float pitch, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
    }

    public static void kill() {
        if (!Config.KILLSOUND.enabled) return;
        SoundEvent sound = switch (Config.KILLSOUND.idx(0)) {
            case 1 -> SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST;
            case 2 -> SoundEvents.BLOCK_BEACON_ACTIVATE;
            default -> SoundEvents.ENTITY_PLAYER_LEVELUP;
        };
        play(sound, 1f, Config.KILLSOUND.get(1));
    }

    public static void click(boolean on) {
        if (Config.CLICKSOUND.enabled) play(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, on ? 1.8f : 1.2f, 0.25f);
    }
}
