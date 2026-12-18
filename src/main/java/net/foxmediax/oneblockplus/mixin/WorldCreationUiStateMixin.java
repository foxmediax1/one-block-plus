package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import net.minecraft.world.level.levelgen.presets.WorldPreset;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalLong;

@Mixin(WorldCreationUiState.class)
public abstract class WorldCreationUiStateMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void oneblockplus$selectOneBlockPreset(
            Path savesFolder,
            WorldCreationContext settings,
            Optional<ResourceKey<WorldPreset>> preset,
            OptionalLong seed,
            CallbackInfo ci
    ) {

        Registry<WorldPreset> registry =
                settings.worldgenLoadContext()
                        .lookupOrThrow(Registries.WORLD_PRESET);

        ResourceKey<WorldPreset> presetKey =
                ResourceKey.create(
                        Registries.WORLD_PRESET,
                        Identifier.fromNamespaceAndPath(
                                OneBlockPlus.MOD_ID,
                                "one_block_plus"
                        )
                );

        WorldPreset registeredPreset = registry.getOptional(presetKey)
                .orElseThrow(() -> new IllegalStateException(
                        "World preset one-block-plus:one_block_plus not found!"
                ));

        Holder<WorldPreset> presetHolder =
                registry.wrapAsHolder(registeredPreset);

        WorldCreationUiState state =
                (WorldCreationUiState) (Object) this;

        // Принудительно выбираем One Block+.
        state.setWorldType(
                new WorldCreationUiState.WorldTypeEntry(
                        presetHolder
                )
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ world preset selected."
        );
    }
}