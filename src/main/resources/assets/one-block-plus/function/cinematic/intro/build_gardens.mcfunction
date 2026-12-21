
# ==================================================
# ФЕРМА
# ==================================================

fill -7 49 -15 -3 49 -9 minecraft:farmland[moisture=7]
fill -6 50 -14 -4 50 -10 minecraft:wheat[age=7]

setblock -8 49 -12 minecraft:water

# Дополнительные грядки.
fill -5 49 -22 -2 49 -19 minecraft:farmland[moisture=7]
fill -4 50 -21 -3 50 -20 minecraft:carrots[age=7]

# ==================================================
# ПАСЕКА
# ==================================================

# Стойки для ульев.
setblock -54 49 12 minecraft:oak_fence
setblock -50 49 12 minecraft:oak_fence
setblock -54 50 12 minecraft:oak_fence
setblock -50 50 12 minecraft:oak_fence

# Ульи.
setblock -54 51 12 minecraft:beehive[facing=east,honey_level=0]
setblock -50 51 12 minecraft:beehive[facing=west,honey_level=0]

# Цветочное поле.
setblock -57 49 10 minecraft:dandelion
setblock -56 49 12 minecraft:poppy
setblock -57 49 14 minecraft:cornflower
setblock -56 49 16 minecraft:oxeye_daisy
setblock -53 49 17 minecraft:allium
setblock -51 49 16 minecraft:pink_tulip
setblock -48 49 15 minecraft:poppy
setblock -48 49 11 minecraft:dandelion
setblock -52 49 9 minecraft:azure_bluet

# ==================================================
# ДЕРЕВЬЯ
# ==================================================

# Большой дуб слева.
fill -59 49 -25 -59 56 -25 minecraft:oak_log[axis=y]
fill -62 54 -28 -56 56 -22 minecraft:oak_leaves[persistent=true]
fill -61 57 -27 -57 57 -23 minecraft:oak_leaves[persistent=true]

# Второй дуб.
fill -46 49 21 -46 54 21 minecraft:oak_log[axis=y]
fill -49 53 18 -43 55 24 minecraft:oak_leaves[persistent=true]

# Берёза на дальнем участке.
fill 19 49 -23 19 55 -23 minecraft:birch_log[axis=y]
fill 16 53 -26 22 56 -20 minecraft:birch_leaves[persistent=true]

# Дуб около третьего дома.
fill -13 49 21 -13 54 21 minecraft:oak_log[axis=y]
fill -16 53 18 -10 55 24 minecraft:oak_leaves[persistent=true]

# ==================================================
# ЗАГОН ДЛЯ ЖИВОТНЫХ
# ==================================================

fill 2 49 10 16 49 25 minecraft:oak_fence hollow

# Ворота загона.
setblock 9 49 10 minecraft:oak_fence_gate[facing=south]

# Сеновал внутри загона.
setblock 4 49 22 minecraft:hay_block
setblock 5 49 22 minecraft:hay_block
setblock 4 50 22 minecraft:hay_block

# Поилка.
fill 7 49 15 9 49 15 minecraft:water

# ==================================================
# ДОПОЛНИТЕЛЬНЫЕ ЦВЕТЫ И ДЕТАЛИ
# ==================================================

setblock -38 49 5 minecraft:poppy
setblock -36 49 6 minecraft:dandelion
setblock -33 49 8 minecraft:azure_bluet
setblock -30 49 9 minecraft:cornflower
setblock -15 49 -3 minecraft:allium
setblock -13 49 -5 minecraft:pink_tulip

# Небольшие каменные декоративные участки.
setblock -46 49 -17 minecraft:mossy_cobblestone
setblock -45 49 -17 minecraft:mossy_cobblestone
setblock -44 49 -17 minecraft:stone_bricks

# Переходим к заселению деревни.
schedule function one-block-plus:cinematic/intro/build_life 20t
