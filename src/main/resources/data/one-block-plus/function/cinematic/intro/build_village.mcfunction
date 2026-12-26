# --------------------------------------------------
# ФИКСИРОВАННАЯ ДЕРЕВНЯ ИЗ ШТАТНЫХ ШАБЛОНОВ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# ==================================================
# СЕВЕРО-ЗАПАДНЫЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_small_house_1 ~-40 ~1 ~-26

fill ~-40 ~1 ~-26 ~-29 ~16 ~-15 minecraft:air replace minecraft:jigsaw
fill ~-40 ~1 ~-26 ~-29 ~16 ~-15 minecraft:air replace minecraft:structure_block

# ==================================================
# СЕВЕРНЫЙ СРЕДНИЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_medium_house_1 ~-20 ~1 ~-43 clockwise_90

fill ~-20 ~1 ~-43 ~-3 ~22 ~-26 minecraft:air replace minecraft:jigsaw
fill ~-20 ~1 ~-43 ~-3 ~22 ~-26 minecraft:air replace minecraft:structure_block

# ==================================================
# СЕВЕРО-ЦЕНТРАЛЬНЫЙ МАЛЕНЬКИЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_small_house_2 ~4 ~1 ~-38

fill ~4 ~1 ~-38 ~15 ~16 ~-27 minecraft:air replace minecraft:jigsaw
fill ~4 ~1 ~-38 ~15 ~16 ~-27 minecraft:air replace minecraft:structure_block

# ==================================================
# СЕВЕРО-ВОСТОЧНАЯ МЯСНАЯ ЛАВКА
# ==================================================

place template minecraft:village/plains/houses/plains_butcher_shop_1 ~26 ~1 ~-31 180

fill ~26 ~1 ~-31 ~43 ~22 ~-14 minecraft:air replace minecraft:jigsaw
fill ~26 ~1 ~-31 ~43 ~22 ~-14 minecraft:air replace minecraft:structure_block

# ==================================================
# ВОСТОЧНЫЙ БОЛЬШОЙ ДОМ
# ==================================================

place template minecraft:village/plains/houses/plains_big_house_1 ~40 ~1 ~-16 counterclockwise_90

fill ~40 ~1 ~-16 ~57 ~25 ~2 minecraft:air replace minecraft:jigsaw
fill ~40 ~1 ~-16 ~57 ~25 ~2 minecraft:air replace minecraft:structure_block

# ==================================================
# ВОСТОЧНЫЙ ДОМ КАРТОГРАФА
# ==================================================

place template minecraft:village/plains/houses/plains_cartographer_1 ~38 ~1 ~7

fill ~38 ~1 ~7 ~54 ~22 ~23 minecraft:air replace minecraft:jigsaw
fill ~38 ~1 ~7 ~54 ~22 ~23 minecraft:air replace minecraft:structure_block

# ==================================================
# ЮГО-ВОСТОЧНЫЙ ДОМ КАМЕНЩИКА
# ==================================================

place template minecraft:village/plains/houses/plains_masons_house_1 ~28 ~1 ~29 clockwise_90

fill ~28 ~1 ~29 ~45 ~22 ~46 minecraft:air replace minecraft:jigsaw
fill ~28 ~1 ~29 ~45 ~22 ~46 minecraft:air replace minecraft:structure_block

# ==================================================
# ЮГО-ЗАПАДНЫЙ ДОМ ЛУЧНИКА
# ==================================================

place template minecraft:village/plains/houses/plains_fletcher_house_1 ~-27 ~1 ~26 180

fill ~-27 ~1 ~26 ~-10 ~22 ~44 minecraft:air replace minecraft:jigsaw
fill ~-27 ~1 ~26 ~-10 ~22 ~44 minecraft:air replace minecraft:structure_block

# ==================================================
# ГЛАВНЫЕ ДОРОГИ
# ==================================================

# Центральная дорога с севера на юг.
fill ~0 ~ ~-42 ~0 ~ ~40 minecraft:dirt_path

# Центральная дорога с запада на восток.
fill ~-40 ~ ~0 ~56 ~ ~0 minecraft:dirt_path

# --------------------------------------------------
# ОТВЕТВЛЕНИЯ К ДОМАМ
# --------------------------------------------------

fill ~-36 ~ ~-24 ~0 ~ ~-24 minecraft:dirt_path
fill ~-20 ~ ~-39 ~0 ~ ~-39 minecraft:dirt_path
fill ~4 ~ ~-38 ~4 ~ ~-24 minecraft:dirt_path
fill ~0 ~ ~-22 ~28 ~ ~-22 minecraft:dirt_path
fill ~36 ~ ~-5 ~40 ~ ~-5 minecraft:dirt_path
fill ~48 ~ ~0 ~48 ~ ~10 minecraft:dirt_path
fill ~30 ~ ~26 ~30 ~ ~29 minecraft:dirt_path
fill ~-20 ~ ~0 ~-20 ~ ~27 minecraft:dirt_path
fill ~-20 ~ ~27 ~30 ~ ~27 minecraft:dirt_path

# --------------------------------------------------
# ЦЕНТРАЛЬНАЯ ПЛОЩАДЬ
# --------------------------------------------------

fill ~-4 ~ ~-4 ~4 ~ ~4 minecraft:gravel

# Центральный фонарь.
fill ~-3 ~1 ~-2 ~-3 ~4 ~-2 minecraft:oak_fence
setblock ~-3 ~5 ~-2 minecraft:lantern

# Дополнительный фонарь на северной дороге.
fill ~0 ~1 ~-31 ~0 ~4 ~-31 minecraft:oak_fence
setblock ~0 ~5 ~-31 minecraft:lantern

tellraw @a {"text":"One Block+: штатные дома деревни размещены, служебные блоки очищены.","color":"green"}