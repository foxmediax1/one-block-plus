package net.foxmediax.oneblockplus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets =
        "net.foxmediax.oneblockplus.core.CinematicWideWorldCorruptionManager$ChunkCoordinate"
)
public interface CinematicWideWorldCorruptionChunkAccessor {

    @Accessor("x")
    int oneblockplus$getX();

    @Accessor("z")
    int oneblockplus$getZ();
}