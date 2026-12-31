package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets =
        "net.foxmediax.oneblockplus.core.CinematicWideWorldCorruptionManager$SpreadSession"
)
public interface CinematicWideWorldCorruptionSessionAccessor {

    @Accessor("level")
    ServerLevel oneblockplus$getLevel();
}