
# Главная дорога.
fill -52 49 -4 -12 49 -2 minecraft:dirt_path

# Дополнительная дорога.
fill -34 49 -24 -32 49 -10 minecraft:dirt_path

# Центральная площадь.
fill -29 49 -5 -20 49 4 minecraft:coarse_dirt

# ==================================================
# ДОМ 1
# ==================================================

fill -43 49 -10 -33 49 0 minecraft:spruce_planks

fill -43 50 -10 -33 54 0 minecraft:oak_planks hollow

fill -44 55 -11 -32 55 1 minecraft:spruce_planks
fill -42 56 -9 -34 56 -1 minecraft:spruce_planks

# Дверь.
setblock -38 50 -10 minecraft:oak_door[facing=south,half=lower]
setblock -38 51 -10 minecraft:oak_door[facing=south,half=upper]

# Окна.
setblock -42 52 -10 minecraft:glass_pane
setblock -34 52 -10 minecraft:glass_pane
setblock -43 52 -5 minecraft:glass_pane
setblock -33 52 -5 minecraft:glass_pane

# Рабочее место фермера.
setblock -34 50 1 minecraft:composter

# ==================================================
# ДОМ 2
# ==================================================

fill -27 49 -20 -17 49 -10 minecraft:birch_planks

fill -27 50 -20 -17 54 -10 minecraft:birch_planks hollow

fill -28 55 -21 -16 55 -9 minecraft:birch_planks
fill -26 56 -19 -18 56 -11 minecraft:birch_planks

setblock -22 50 -20 minecraft:oak_door[facing=south,half=lower]
setblock -22 51 -20 minecraft:oak_door[facing=south,half=upper]

setblock -26 52 -20 minecraft:glass_pane
setblock -18 52 -20 minecraft:glass_pane
setblock -27 52 -15 minecraft:glass_pane

# ==================================================
# ДОМ 3
# ==================================================

fill -27 49 6 -17 49 16 minecraft:spruce_planks

fill -27 50 6 -17 54 16 minecraft:oak_planks hollow

fill -28 55 5 -16 55 17 minecraft:spruce_planks
fill -26 56 7 -18 56 15 minecraft:spruce_planks

setblock -22 50 6 minecraft:oak_door[facing=south,half=lower]
setblock -22 51 6 minecraft:oak_door[facing=south,half=upper]

setblock -26 52 6 minecraft:glass_pane
setblock -18 52 6 minecraft:glass_pane

# ==================================================
# ДЕРЕВЕНСКАЯ ПЛОЩАДЬ
# ==================================================

setblock -24 49 0 minecraft:bell

# Колодец.
fill -25 49 2 -21 49 6 minecraft:stone_bricks hollow
fill -24 50 3 -22 50 5 minecraft:water

fill -25 53 2 -21 53 6 minecraft:spruce_planks
fill -24 54 3 -22 54 5 minecraft:spruce_planks

# Сеновал около деревни.
setblock -31 49 4 minecraft:hay_block
setblock -30 49 4 minecraft:hay_block
setblock -31 50 4 minecraft:hay_block

# Переходим к садам и декорациям.
schedule function one-block-plus:cinematic/intro/build_gardens 20t
