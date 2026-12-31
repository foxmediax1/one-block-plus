package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
        targets = "net.foxmediax.oneblockplus.core.CinematicWorldBuildManager$BuildSession"
)
public interface CinematicWorldBuildSessionAccessor {

    @Accessor("level")
    ServerLevel oneblockplus$getLevel();
}