
package net.foxmediax.oneblockplus.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.TagValueInput;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class FloatingTextManager {

    private static final String TEXT_TAG = "ija-a4-text";

    private static final Identifier LANGUAGE_STORAGE =
            Identifier.fromNamespaceAndPath(
                    "ija-one-block",
                    "lang"
            );

    private static final String[] LANGUAGE_ORDER = {
            "auto",
            "cs",
            "da",
            "de",
            "en",
            "es",
            "fa",
            "fr",
            "he",
            "hu",
            "it",
            "ja",
            "ko",
            "nl",
            "pl",
            "pt",
            "ru",
            "sk",
            "tr",
            "uk",
            "zhs"
    };

    private static final String DEFAULT_LANGUAGE = "zht";

    private static final Set<Integer> FACE_TEXT_COUNTERS =
            Set.of(1, 15, 33, 46);

    private static final Vec3 FACE_TARGET =
            new Vec3(-0.5D, 59.5D, 0.5D);

    private static final double FACE_DISTANCE_SQUARED =
            120.0D * 120.0D;

    private static final JsonObject MESSAGES = loadMessages();

    private FloatingTextManager() {
    }

    /**
     * Обновляет обучающий текст после добычи блока.
     *
     * Вызывается после увеличения счётчика блока.
     */
    public static void onBlockMined(
            ServerLevel level,
            Entity blockMarker,
            int counter
    ) {

        // Удаляем предыдущие обучающие сообщения.
        removePreviousTexts(level);

        // Исходная функция прекращает показ текста с 47 блока.
        if (counter >= 47) {
            return;
        }

        JsonObject messageData =
                MESSAGES.getAsJsonObject(
                        Integer.toString(counter)
                );

        if (messageData == null) {
            return;
        }

        String language = getLanguage(level);

        Component message =
                getLocalizedMessage(messageData, language);

        if (message == null) {
            return;
        }

        spawnTextDisplay(
                level,
                blockMarker,
                message,
                counter
        );

        // Четыре сообщения требуют повернуть игрока
        // лицом к центру карты.
        if (FACE_TEXT_COUNTERS.contains(counter)) {
            rotateNearbyPlayers(level, blockMarker);
        }
    }

    /**
     * Удаляет все предыдущие обучающие text_display.
     */
    private static void removePreviousTexts(ServerLevel level) {

        List<Entity> entitiesToRemove = new ArrayList<>();

        for (Entity entity : level.getAllEntities()) {

            if (entity == null) {
                continue;
            }

            if (entity.entityTags().contains(TEXT_TAG)) {
                entitiesToRemove.add(entity);
            }
        }

        for (Entity entity : entitiesToRemove) {
            entity.discard();
        }
    }

    /**
     * Читает текущий язык из хранилища мира.
     */
    private static String getLanguage(ServerLevel level) {

        CompoundTag languageData =
                level.getServer()
                        .getCommandStorage()
                        .get(LANGUAGE_STORAGE);

        for (String language : LANGUAGE_ORDER) {

            if (languageData.contains(language)) {
                return language;
            }
        }

        return DEFAULT_LANGUAGE;
    }

    /**
     * Создаёт локализованный компонент сообщения.
     */
    private static Component getLocalizedMessage(
            JsonObject messageData,
            String language
    ) {

        JsonElement selected = messageData.get(language);

        if (selected == null) {
            selected = messageData.get(DEFAULT_LANGUAGE);
        }

        if (selected == null) {
            return null;
        }

        // Автоматический язык использует настоящий
        // translatable-компонент Minecraft.
        if ("auto".equals(language) && selected.isJsonObject()) {

            JsonObject autoData = selected.getAsJsonObject();

            String translationKey =
                    autoData.get("translate").getAsString();

            String fallback =
                    autoData.get("fallback").getAsString();

            return Component.translatableWithFallback(
                    translationKey,
                    fallback
            );
        }

        // Остальные языки используют исходные переводы
        // с цветами §6, §a, §d, §c и сбросом §r.
        return parseLegacyText(selected.getAsString());
    }

    /**
     * Преобразует исходный текст с цветами § в Component.
     */
    private static Component parseLegacyText(String text) {

        MutableComponent result = Component.empty();

        StringBuilder segment = new StringBuilder();

        Style style = Style.EMPTY;

        for (int i = 0; i < text.length(); i++) {

            char current = text.charAt(i);

            if (current == '§' && i + 1 < text.length()) {

                appendSegment(result, segment, style);

                char code =
                        Character.toLowerCase(text.charAt(++i));

                style = switch (code) {
                    case '6' -> Style.EMPTY.withColor(ChatFormatting.GOLD);
                    case 'a' -> Style.EMPTY.withColor(ChatFormatting.GREEN);
                    case 'd' -> Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE);
                    case 'c' -> Style.EMPTY.withColor(ChatFormatting.RED);
                    case 'r' -> Style.EMPTY;
                    default -> style;
                };

            } else {
                segment.append(current);
            }
        }

        appendSegment(result, segment, style);

        return result;
    }

    private static void appendSegment(
            MutableComponent result,
            StringBuilder segment,
            Style style
    ) {

        if (segment.isEmpty()) {
            return;
        }

        result.append(
                Component.literal(segment.toString())
                        .withStyle(style)
        );

        segment.setLength(0);
    }

    /**
     * Создаёт text_display с исходными параметрами карты.
     */
    private static void spawnTextDisplay(
            ServerLevel level,
            Entity marker,
            Component text,
            int counter
    ) {

        TextDisplay display =
                new TextDisplay(EntityType.TEXT_DISPLAY, level);

        CompoundTag data = new CompoundTag();

        // Текст.
        data.put(
                "text",
                ComponentSerialization.CODEC
                        .encodeStart(NbtOps.INSTANCE, text)
                        .getOrThrow()
        );

        // Выравнивание и расположение камеры.
        data.putString("alignment", "center");
        data.putString("billboard", "center");

        // Отображение сквозь блоки.
        data.putBoolean("see_through", true);

        // Полная яркость.
        CompoundTag brightness = new CompoundTag();
        brightness.putInt("block", 15);
        brightness.putInt("sky", 15);

        data.put("brightness", brightness);

        // Исходная трансформация:
        // масштаб 0.85, без поворота и смещения.
        CompoundTag transformation = new CompoundTag();

        transformation.put(
                "left_rotation",
                floatList(0.0F, 0.0F, 0.0F, 1.0F)
        );

        transformation.put(
                "right_rotation",
                floatList(0.0F, 0.0F, 0.0F, 1.0F)
        );

        transformation.put(
                "translation",
                floatList(0.0F, 0.0F, 0.0F)
        );

        transformation.put(
                "scale",
                floatList(0.85F, 0.85F, 0.85F)
        );

        data.put("transformation", transformation);

        // Загружаем настройки в TextDisplay.
        display.load(
                TagValueInput.create(
                        ProblemReporter.DISCARDING,
                        level.registryAccess(),
                        data
                )
        );

        // Исходные относительные координаты:
        // ~-1.1 ~.8 ~
        display.setPos(
                marker.getX() - 1.1D,
                marker.getY() + 0.8D,
                marker.getZ()
        );

        display.addTag(TEXT_TAG);

        if (!level.addFreshEntity(display)) {
            OneBlockPlus.LOGGER.warn(
                    "Failed to spawn One Block+ floating text. Counter: {}",
                    counter
            );
        }
    }

    /**
     * Создаёт NBT-список чисел с плавающей точкой.
     */
    private static ListTag floatList(float... values) {

        ListTag list = new ListTag();

        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }

        return list;
    }

    /**
     * Поворачивает игроков в радиусе 120 блоков
     * лицом к центру карты.
     */
    private static void rotateNearbyPlayers(
            ServerLevel level,
            Entity marker
    ) {

        for (ServerPlayer player : level.players()) {

            if (player.distanceToSqr(marker) > FACE_DISTANCE_SQUARED) {
                continue;
            }

            player.lookAt(
                    EntityAnchorArgument.Anchor.FEET,
                    FACE_TARGET
            );
        }
    }

    private static String getCounterForLog(Component ignored) {
        return "unknown";
    }

    /**
     * Загружает переводы из JSON в ресурсах мода.
     */
    private static JsonObject loadMessages() {

        String resourcePath =
                "/data/one-block-plus/floating_texts.json";

        try (InputStream input =
                     FloatingTextManager.class.getResourceAsStream(resourcePath)) {

            if (input == null) {
                throw new IllegalStateException(
                        "Missing resource: " + resourcePath
                );
            }

            try (InputStreamReader reader =
                         new InputStreamReader(
                                 input,
                                 StandardCharsets.UTF_8
                         )) {

                return JsonParser.parseReader(reader)
                        .getAsJsonObject();
            }

        } catch (Exception exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to load One Block+ floating text translations.",
                    exception
            );

            return new JsonObject();
        }
    }
}
