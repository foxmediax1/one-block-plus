# --------------------------------------------------
# ФИКСИРОВАННАЯ ДЕРЕВНЯ ИЗ ШТАТНЫХ ШАБЛОНОВ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# ==================================================
# СЕВЕРО-ЗАПАДНЫЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_small_house_1 ~-40 ~1 ~-26

# ==================================================
# СЕВЕРНЫЙ СРЕДНИЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_medium_house_1 ~-20 ~1 ~-43 clockwise_90

# ==================================================
# СЕВЕРО-ЦЕНТРАЛЬНЫЙ МАЛЕНЬКИЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_small_house_2 ~4 ~1 ~-38

# ==================================================
# СЕВЕРО-ВОСТОЧНАЯ МЯСНАЯ ЛАВКА
# ==================================================

place template minecraft:village/plains/houses/plains_butcher_shop_1 ~26 ~1 ~-31 180

# ==================================================
# ВОСТОЧНЫЙ БОЛЬШОЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_big_house_1 ~40 ~1 ~-16 counterclockwise_90

# ==================================================
# ВОСТОЧНЫЙ ДОМ КАРТОГРАФА
# ==================================================

place template minecraft:village/plains/houses/plains_cartographer_1 ~38 ~1 ~7

# ==================================================
# ЮГО-ВОСТОЧНЫЙ ДОМ КАМЕНЩИКА
# ==================================================

place template minecraft:village/plains/houses/plains_masons_house_1 ~28 ~1 ~29 clockwise_90

# ==================================================
# ЮГО-ЗАПАДНЫЙ ДОМ ЛУЧНИКА
# ==================================================

place template minecraft:village/plains/houses/plains_fletcher_house_1 ~-27 ~1 ~26 180

# ==================================================
# ДОПОЛНИТЕЛЬНЫЙ НЕБОЛЬШОЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_small_house_3 ~-43 ~1 ~-44 180

# ==================================================
# ДОМ ПАСТУХА
# ==================================================

place template minecraft:village/plains/houses/plains_shepherds_house_1 ~-43 ~1 ~4 clockwise_90

# ==================================================
# БИБЛИОТЕКА
# ==================================================

place template minecraft:village/plains/houses/plains_library_1 ~4 ~1 ~30 180

# ==================================================
# НОВЫЙ ДОМ БРОННИКА
# ==================================================

place template minecraft:village/plains/houses/plains_armorer_house_1 ~-44 ~1 ~-10 180

# ==================================================
# ВТОРАЯ МЯСНАЯ ЛАВКА
# ==================================================

place template minecraft:village/plains/houses/plains_butcher_shop_2 ~-3 ~1 ~-24 180

# ==================================================
# УДАЛЕНИЕ СЛУЖЕБНЫХ БЛОКОВ СТРУКТУР
# ==================================================
#
# Служебные блоки удаляются после размещения всех домов.
#
# Область очистки:
# X: -46 ... 65
# Z: -48 ... 47
#
# Каждая команда очищает слой 112 x 3 x 96,
# то есть 32256 блоков.
#
# Это меньше лимита команды fill в 32768 блоков.
#
# Маркер завершения строительства находится за пределами
# этой области: ~88 ~125 ~86.
# ==================================================

# Высота 0–2.
fill ~-46 ~0 ~-48 ~65 ~2 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~0 ~-48 ~65 ~2 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~0 ~-48 ~65 ~2 ~47 minecraft:air replace minecraft:structure_void

# Высота 3–5.
fill ~-46 ~3 ~-48 ~65 ~5 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~3 ~-48 ~65 ~5 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~3 ~-48 ~65 ~5 ~47 minecraft:air replace minecraft:structure_void

# Высота 6–8.
fill ~-46 ~6 ~-48 ~65 ~8 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~6 ~-48 ~65 ~8 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~6 ~-48 ~65 ~8 ~47 minecraft:air replace minecraft:structure_void

# Высота 9–11.
fill ~-46 ~9 ~-48 ~65 ~11 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~9 ~-48 ~65 ~11 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~9 ~-48 ~65 ~11 ~47 minecraft:air replace minecraft:structure_void

# Высота 12–14.
fill ~-46 ~12 ~-48 ~65 ~14 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~12 ~-48 ~65 ~14 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~12 ~-48 ~65 ~14 ~47 minecraft:air replace minecraft:structure_void

# Высота 15–17.
fill ~-46 ~15 ~-48 ~65 ~17 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~15 ~-48 ~65 ~17 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~15 ~-48 ~65 ~17 ~47 minecraft:air replace minecraft:structure_void

# Высота 18–20.
fill ~-46 ~18 ~-48 ~65 ~20 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~18 ~-48 ~65 ~20 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~18 ~-48 ~65 ~20 ~47 minecraft:air replace minecraft:structure_void

# Высота 21–23.
fill ~-46 ~21 ~-48 ~65 ~23 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~21 ~-48 ~65 ~23 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~21 ~-48 ~65 ~23 ~47 minecraft:air replace minecraft:structure_void

# Высота 24–26.
fill ~-46 ~24 ~-48 ~65 ~26 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~24 ~-48 ~65 ~26 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~24 ~-48 ~65 ~26 ~47 minecraft:air replace minecraft:structure_void

# Высота 27–29.
fill ~-46 ~27 ~-48 ~65 ~29 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~27 ~-48 ~65 ~29 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~27 ~-48 ~65 ~29 ~47 minecraft:air replace minecraft:structure_void

# Высота 30–32.
fill ~-46 ~30 ~-48 ~65 ~32 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~30 ~-48 ~65 ~32 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~30 ~-48 ~65 ~32 ~47 minecraft:air replace minecraft:structure_void

# Высота 33–35.
fill ~-46 ~33 ~-48 ~65 ~35 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~33 ~-48 ~65 ~35 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~33 ~-48 ~65 ~35 ~47 minecraft:air replace minecraft:structure_void

# Высота 36–38.
fill ~-46 ~36 ~-48 ~65 ~38 ~47 minecraft:air replace minecraft:jigsaw
fill ~-46 ~36 ~-48 ~65 ~38 ~47 minecraft:air replace minecraft:structure_block
fill ~-46 ~36 ~-48 ~65 ~38 ~47 minecraft:air replace minecraft:structure_void

# ==================================================
# ГЛАВНЫЕ ДОРОГИ
# ==================================================

# Центральная дорога с севера на юг.
fill ~0 ~ ~-42 ~0 ~ ~40 minecraft:dirt_path

# Центральная дорога с запада на восток.
fill ~-40 ~ ~0 ~56 ~ ~0 minecraft:dirt_path

# ==================================================
# ОТВЕТВЛЕНИЯ К СТАРЫМ ДОМАМ
# ==================================================

fill ~-36 ~ ~-24 ~0 ~ ~-24 minecraft:dirt_path
fill ~-20 ~ ~-39 ~0 ~ ~-39 minecraft:dirt_path
fill ~4 ~ ~-38 ~4 ~ ~-24 minecraft:dirt_path
fill ~0 ~ ~-22 ~28 ~ ~-22 minecraft:dirt_path
fill ~36 ~ ~-5 ~40 ~ ~-5 minecraft:dirt_path
fill ~48 ~ ~0 ~48 ~ ~10 minecraft:dirt_path
fill ~30 ~ ~26 ~30 ~ ~29 minecraft:dirt_path
fill ~-20 ~ ~0 ~-20 ~ ~27 minecraft:dirt_path
fill ~-20 ~ ~27 ~30 ~ ~27 minecraft:dirt_path

# ==================================================
# ДОРОЖКИ К ДОПОЛНИТЕЛЬНЫМ ДОМАМ
# ==================================================

# К небольшому северо-западному дому.
fill ~-37 ~ ~-32 ~-37 ~ ~-24 minecraft:dirt_path

# К дому пастуха.
fill ~-37 ~ ~4 ~-37 ~ ~0 minecraft:dirt_path

# К библиотеке.
fill ~4 ~ ~30 ~4 ~ ~35 minecraft:dirt_path
fill ~0 ~ ~35 ~4 ~ ~35 minecraft:dirt_path

# К дому бронника.
fill ~-40 ~ ~-1 ~-40 ~ ~-6 minecraft:dirt_path
fill ~-44 ~ ~-6 ~-40 ~ ~-6 minecraft:dirt_path

# Ко второй мясной лавке.
fill ~0 ~ ~-20 ~0 ~ ~-24 minecraft:dirt_path
fill ~-3 ~ ~-20 ~0 ~ ~-20 minecraft:dirt_path

# ==================================================
# ЦЕНТРАЛЬНАЯ ПЛОЩАДЬ
# ==================================================

fill ~-4 ~ ~-4 ~4 ~ ~4 minecraft:gravel

# Центральный фонарь.
fill ~-3 ~1 ~-2 ~-3 ~4 ~-2 minecraft:oak_fence
setblock ~-3 ~5 ~-2 minecraft:lantern

# Дополнительный фонарь на северной дороге.
fill ~0 ~1 ~-31 ~0 ~4 ~-31 minecraft:oak_fence
setblock ~0 ~5 ~-31 minecraft:lantern

tellraw @a {"text":"One Block+: деревня расширена, служебные блоки структур очищены.","color":"green"}