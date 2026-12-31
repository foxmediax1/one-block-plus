package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class CinematicSafeHeightLookupMixin {

    @Inject(
            method = "getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$avoidBlockingChunkHeightLookup(
            Heightmap.Types type,
            int x,
            int z,
            CallbackInfoReturnable<Integer> cir
    ) {

        Level currentLevel =
                (Level) (Object) this;

        if (!(currentLevel instanceof ServerLevel level)) {
            return;
        }

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        int chunkX =
                Math.floorDiv(x, 16);

        int chunkZ =
                Math.floorDiv(z, 16);

        /*
         * getChunkNow не запускает синхронную генерацию.
         * Если чанк уже загружен, высота читается напрямую
         * из его Heightmap.
         */
        LevelChunk chunk =
                level.getChunkSource().getChunkNow(
                        chunkX,
                        chunkZ
                );

        if (chunk == null) {

            /*
             * Не ждём загрузку чанка из серверного потока.
             * Для незагруженного чанка возвращаем безопасную
             * нижнюю границу измерения.
             */
            cir.setReturnValue(
                    level.getMinY()
            );

            return;
        }

        cir.setReturnValue(
                chunk.getHeight(
                        type,
                        x & 15,
                        z & 15
                )
        );
    }
}