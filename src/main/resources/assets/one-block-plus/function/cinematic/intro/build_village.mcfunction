
# Главная дорога.
fill -52 48 -4 -12 48 -2 minecraft:dirt_path

# Дополнительная дорога.
fill -34 48 -24 -32 48 -10 minecraft:dirt_path

# Центральная площадь.
fill -29 48 -5 -20 48 4 minecraft:coarse_dirt

# ==================================================
# ДОМ 1
# ==================================================

fill -43 48 -10 -33 48 0 minecraft:spruce_planks
fill -43 49 -10 -33 53 0 minecraft:oak_planks hollow

fill -44 54 -11 -32 54 1 minecraft:spruce_planks
fill -42 55 -9 -34 55 -1 minecraft:spruce_planks

setblock -38 49 -10 minecraft:oak_door[facing=south,half=lower]
setblock -38 50 -10 minecraft:oak_door[facing=south,half=upper]

setblock -42 51 -10 minecraft:glass_pane
setblock -34 51 -10 minecraft:glass_pane
setblock -43 51 -5 minecraft:glass_pane
setblock -33 51 -5 minecraft:glass_pane

setblock -34 49 1 minecraft:composter

# ==================================================
# ДОМ 2
# ==================================================

fill -27 48 -20 -17 48 -10 minecraft:birch_planks
fill -27 49 -20 -17 53 -10 minecraft:birch_planks hollow

fill -28 54 -21 -16 54 -9 minecraft:birch_planks
fill -26 55 -19 -18 55 -11 minecraft:birch_planks

setblock -22 49 -20 minecraft:oak_door[facing=south,half=lower]
setblock -22 50 -20 minecraft:oak_door[facing=south,half=upper]

setblock -26 51 -20 minecraft:glass_pane
setblock -18 51 -20 minecraft:glass_pane
setblock -27 51 -15 minecraft:glass_pane

# ==================================================
# ДОМ 3
# ==================================================

fill -27 48 6 -17 48 16 minecraft:spruce_planks
fill -27 49 6 -17 53 16 minecraft:oak_planks hollow

fill -28 54 5 -16 54 17 minecraft:spruce_planks
fill -26 55 7 -18 55 15 minecraft:spruce_planks

setblock -22 49 6 minecraft:oak_door[facing=south,half=lower]
setblock -22 50 6 minecraft:oak_door[facing=south,half=upper]

setblock -26 51 6 minecraft:glass_pane
setblock -18 51 6 minecraft:glass_pane

# ==================================================
# ДЕРЕВЕНСКАЯ ПЛОЩАДЬ
# ==================================================

setblock -24 48 0 minecraft:bell

# Колодец.
fill -25 48 2 -21 48 6 minecraft:stone_bricks hollow
fill -24 48 3 -22 48 5 minecraft:water

fill -25 52 2 -21 52 6 minecraft:spruce_planks
fill -24 53 3 -22 53 5 minecraft:spruce_planks

# Сеновал.
setblock -31 49 4 minecraft:hay_block
setblock -30 49 4 minecraft:hay_block
setblock -31 50 4 minecraft:hay_block

# Переходим к садам.
schedule function one-block-plus:cinematic/intro/build_gardens 20t
