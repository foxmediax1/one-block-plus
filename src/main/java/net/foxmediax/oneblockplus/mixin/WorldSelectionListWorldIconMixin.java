package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.WelcomeManager;

import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelSummary;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class WorldSelectionListWorldIconMixin {

    @Unique
    private static final Identifier ONEBLOCKPLUS$TRANSPARENT_TEXTURE =
            Identifier.fromNamespaceAndPath(
                    OneBlockPlus.MOD_ID,
                    "textures/gui/transparent.png"
            );

    @Unique
    private static final String ONEBLOCKPLUS$PERSISTENT_MARKER =
            ".one-block-plus-world-icon-hidden";

    @Unique
    private boolean oneblockplus$hideWorldIcon;

    /*
     * Minecraft 26.1.2 передаёт два параметра
     * WorldSelectionList и затем LevelSummary.
     *
     * Первый параметр — ссылка на внешний список,
     * второй — переданный список миров.
     */
    @Inject(
            method = "<init>(Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList;Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList;Lnet/minecraft/world/level/storage/LevelSummary;)V",
            at = @At("TAIL")
    )
    private void oneblockplus$detectOneBlockWorld(
            WorldSelectionList outerList,
            WorldSelectionList list,
            LevelSummary summary,
            CallbackInfo ci
    ) {

        oneblockplus$hideWorldIcon =
                oneblockplus$isOneBlockPlusWorld(summary);
    }

    /*
     * Подменяем только текстуру миниатюры.
     * Оригинальный icon.png не удаляется.
     */
    @Redirect(
            method = "extractContent",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/FaviconTexture;textureLocation()Lnet/minecraft/resources/Identifier;"
            )
    )
    private Identifier oneblockplus$hideWorldPreview(
            FaviconTexture originalTexture
    ) {

        if (oneblockplus$hideWorldIcon) {
            return ONEBLOCKPLUS$TRANSPARENT_TEXTURE;
        }

        return originalTexture.textureLocation();
    }

    /*
     * Определяем, принадлежит ли сохранение One Block+.
     */
    @Unique
    private static boolean oneblockplus$isOneBlockPlusWorld(
            LevelSummary summary
    ) {

        if (summary == null || summary.getIcon() == null) {
            return false;
        }

        Path iconPath = summary.getIcon();

        Path worldDirectory = iconPath.getParent();

        if (worldDirectory == null) {
            return false;
        }

        Path persistentMarker =
                worldDirectory.resolve(
                        ONEBLOCKPLUS$PERSISTENT_MARKER
                );

        if (Files.isRegularFile(persistentMarker)) {
            return true;
        }

        Path welcomeMarker =
                worldDirectory.resolve(
                        WelcomeManager.WORLD_MARKER_FILE
                );

        Path cinematicDimension =
                worldDirectory
                        .resolve("dimensions")
                        .resolve(OneBlockPlus.MOD_ID)
                        .resolve("cinematic_world");

        Path modWorldData =
                worldDirectory
                        .resolve("data")
                        .resolve(OneBlockPlus.MOD_ID);

        boolean isOneBlockPlus =
                Files.isRegularFile(welcomeMarker)
                        || Files.isDirectory(cinematicDimension)
                        || Files.isDirectory(modWorldData);

        if (!isOneBlockPlus) {
            return false;
        }

        try {

            Files.writeString(
                    persistentMarker,
                    "one-block-plus-world-v1",
                    StandardCharsets.UTF_8
            );

        } catch (IOException exception) {

            OneBlockPlus.LOGGER.warn(
                    "Could not save One Block+ world icon marker for {}.",
                    summary.getLevelName(),
                    exception
            );
        }

        return true;
    }
}