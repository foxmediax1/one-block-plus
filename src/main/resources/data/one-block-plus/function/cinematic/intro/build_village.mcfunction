# --------------------------------------------------
# ФИКСИРОВАННАЯ РАВНИННАЯ ДЕРЕВНЯ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# --------------------------------------------------
# СЕВЕРО-ЗАПАДНАЯ ЧАСТЬ
# --------------------------------------------------

place template minecraft:village/plains/houses/plains_small_house_1 -58 49 -26

fill -60 49 -28 -48 70 -14 minecraft:air replace minecraft:jigsaw

# --------------------------------------------------
# СЕВЕРНАЯ ЧАСТЬ
# --------------------------------------------------

place template minecraft:village/plains/houses/plains_medium_house_1 -38 49 -43

fill -40 49 -45 -22 70 -29 minecraft:air replace minecraft:jigsaw

place template minecraft:village/plains/houses/plains_small_house_2 -14 49 -38

fill -16 49 -40 -4 70 -26 minecraft:air replace minecraft:jigsaw

# --------------------------------------------------
# СЕВЕРО-ВОСТОЧНАЯ ЧАСТЬ
# --------------------------------------------------

place template minecraft:village/plains/houses/plains_small_house_3 8 49 -31

fill 6 49 -33 18 70 -19 minecraft:air replace minecraft:jigsaw

# --------------------------------------------------
# ВОСТОЧНАЯ ЧАСТЬ
# --------------------------------------------------

place template minecraft:village/plains/houses/plains_big_house_1 22 49 -16

fill 20 49 -18 38 70 4 minecraft:air replace minecraft:jigsaw

place template minecraft:village/plains/houses/plains_small_house_4 30 49 7

fill 28 49 5 40 70 21 minecraft:air replace minecraft:jigsaw

# --------------------------------------------------
# ЮЖНАЯ ЧАСТЬ
# --------------------------------------------------

place template minecraft:village/plains/houses/plains_medium_house_2 12 49 29

fill 10 49 27 30 70 43 minecraft:air replace minecraft:jigsaw

place template minecraft:village/plains/houses/plains_small_house_5 -38 49 26

fill -40 49 24 -28 70 38 minecraft:air replace minecraft:jigsaw

# --------------------------------------------------
# ГЛАВНЫЕ ДОРОГИ
# --------------------------------------------------

# Центральная дорога с севера на юг.
fill -18 48 -42 -18 48 40 minecraft:dirt_path

# Центральная дорога с запада на восток.
fill -58 48 0 38 48 0 minecraft:dirt_path

# --------------------------------------------------
# ОТВЕТВЛЕНИЯ К ДОМАМ
# --------------------------------------------------

fill -54 48 -24 -18 48 -24 minecraft:dirt_path

fill -38 48 -39 -18 48 -39 minecraft:dirt_path

fill -14 48 -38 -14 48 -24 minecraft:dirt_path

fill -18 48 -22 10 48 -22 minecraft:dirt_path

fill 18 48 -5 22 48 -5 minecraft:dirt_path

fill 30 48 0 30 48 10 minecraft:dirt_path

fill 12 48 26 12 48 29 minecraft:dirt_path

fill -38 48 0 -38 48 27 minecraft:dirt_path

fill -38 48 27 12 48 27 minecraft:dirt_path

# --------------------------------------------------
# ЦЕНТРАЛЬНАЯ ПЛОЩАДЬ
# --------------------------------------------------

fill -22 48 -4 -14 48 4 minecraft:gravel

# Центральный фонарь.
fill -21 49 -2 -21 52 -2 minecraft:oak_fence
setblock -21 53 -2 minecraft:lantern

# Дополнительный фонарь на северной дороге.
fill -18 49 -31 -18 52 -31 minecraft:oak_fence
setblock -18 53 -31 minecraft:lantern

tellraw @a {"text":"One Block+: фиксированная деревня из штатных домов создана.","color":"green"}