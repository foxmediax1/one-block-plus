package net.foxmediax.oneblockplus.mixin;

import com.mojang.datafixers.util.Pair;
import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.world.OneBlockWorldInstaller;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {

    @Shadow
    private Pair<Path, PackRepository> getDataPackSelectionSettings(
            WorldDataConfiguration dataConfiguration
    ) {
        throw new AssertionError("Shadow method was not transformed.");
    }

    @Shadow
    private void tryApplyNewDataPacks(
            PackRepository packRepository,
            boolean isDataPackScreen,
            Consumer<WorldDataConfiguration> onAbort
    ) {
        throw new AssertionError("Shadow method was not transformed.");
    }

    @Inject(
            method = "onCreate",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$prepareWorld(CallbackInfo ci) {
        CreateWorldScreen screen =
                (CreateWorldScreen) (Object) this;

        WorldCreationUiState uiState = screen.getUiState();
        String worldFolderName = uiState.getTargetFolder();

        try {
            // Подготавливаем файлы оригинальной карты.
            OneBlockWorldInstaller.prepareNewWorld(worldFolderName);

            // Получаем временную папку и репозиторий
            // датапаков самого экрана создания мира.
            WorldDataConfiguration currentConfiguration =
                    uiState.getSettings().dataConfiguration();

            Pair<Path, PackRepository> selectionSettings =
                    this.getDataPackSelectionSettings(currentConfiguration);

            if (selectionSettings == null) {
                throw new IOException(
                        "Minecraft did not create temporary datapack settings."
                );
            }

            Path temporaryDataPackDirectory =
                    selectionSettings.getFirst();

            PackRepository packRepository =
                    selectionSettings.getSecond();

            // Копируем оригинальный ZIP в папку,
            // из которой Minecraft загружает датапаки при создании мира.
            OneBlockWorldInstaller.stageOriginalDataPack(
                    worldFolderName,
                    temporaryDataPackDirectory
            );

            // Перечитываем репозиторий, чтобы Minecraft обнаружил ZIP.
            List<String> selectedPackIds =
                    new ArrayList<>(packRepository.getSelectedIds());

            packRepository.reload();

            if (!packRepository.isAvailable(
                    OneBlockWorldInstaller.DATAPACK_ID
            )) {
                throw new IOException(
                        "Original OneBlock datapack was not discovered: "
                                + OneBlockWorldInstaller.DATAPACK_ID
                );
            }

            // Сохраняем уже выбранные паки и добавляем OneBlock.
            if (!selectedPackIds.contains(
                    OneBlockWorldInstaller.DATAPACK_ID
            )) {
                selectedPackIds.add(
                        OneBlockWorldInstaller.DATAPACK_ID
                );
            }

            packRepository.setSelected(selectedPackIds);

            // Важно: запускаем штатную загрузку ресурсов Minecraft.
            // После неё функции OneBlock попадут в ресурсы создаваемого мира.
            this.tryApplyNewDataPacks(
                    packRepository,
                    false,
                    ignored -> {
                    }
            );

            OneBlockPlus.LOGGER.info(
                    "Original OneBlock datapack loaded for new world: {}",
                    worldFolderName
            );

        } catch (IOException | RuntimeException exception) {
            OneBlockPlus.LOGGER.error(
                    "Failed to prepare the original OneBlock datapack.",
                    exception
            );

            ci.cancel();
        }
    }
}