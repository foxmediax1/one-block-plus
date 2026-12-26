# --------------------------------------------------
# ПРОГУЛОЧНЫЕ ДОРОЖКИ
# --------------------------------------------------

fill -4 48 3 3 48 3 minecraft:gravel
fill 3 48 3 3 48 10 minecraft:gravel
fill 3 48 10 5 48 10 minecraft:gravel

fill -17 48 -5 -13 48 -5 minecraft:gravel
fill -17 48 5 -13 48 5 minecraft:gravel

# --------------------------------------------------
# РЫНОК — ПАЛАТКА №1
# --------------------------------------------------

setblock -17 49 -11 minecraft:oak_fence
setblock -13 49 -11 minecraft:oak_fence
setblock -17 49 -7 minecraft:oak_fence
setblock -13 49 -7 minecraft:oak_fence

fill -17 50 -11 -17 51 -11 minecraft:oak_fence
fill -13 50 -11 -13 51 -11 minecraft:oak_fence
fill -17 50 -7 -17 51 -7 minecraft:oak_fence
fill -13 50 -7 -13 51 -7 minecraft:oak_fence

fill -17 52 -11 -17 52 -7 minecraft:red_wool
fill -16 52 -11 -16 52 -7 minecraft:white_wool
fill -15 52 -11 -15 52 -7 minecraft:red_wool
fill -14 52 -11 -14 52 -7 minecraft:white_wool
fill -13 52 -11 -13 52 -7 minecraft:red_wool

setblock -15 49 -9 minecraft:barrel[facing=north]
setblock -15 49 -8 minecraft:hay_block

# --------------------------------------------------
# РЫНОК — ПАЛАТКА №2
# --------------------------------------------------

setblock -17 49 7 minecraft:oak_fence
setblock -13 49 7 minecraft:oak_fence
setblock -17 49 11 minecraft:oak_fence
setblock -13 49 11 minecraft:oak_fence

fill -17 50 7 -17 51 7 minecraft:oak_fence
fill -13 50 7 -13 51 7 minecraft:oak_fence
fill -17 50 11 -17 51 11 minecraft:oak_fence
fill -13 50 11 -13 51 11 minecraft:oak_fence

fill -17 52 7 -17 52 11 minecraft:white_wool
fill -16 52 7 -16 52 11 minecraft:lime_wool
fill -15 52 7 -15 52 11 minecraft:white_wool
fill -14 52 7 -14 52 11 minecraft:lime_wool
fill -13 52 7 -13 52 11 minecraft:white_wool

setblock -15 49 9 minecraft:barrel[facing=north]
setblock -15 49 10 minecraft:composter

# --------------------------------------------------
# ФОНАРНЫЕ СТОЛБЫ
# --------------------------------------------------

fill -20 49 -5 -20 51 -5 minecraft:oak_fence
setblock -20 52 -5 minecraft:lantern

fill -20 49 5 -20 51 5 minecraft:oak_fence
setblock -20 52 5 minecraft:lantern

fill -33 49 -1 -33 51 -1 minecraft:oak_fence
setblock -33 52 -1 minecraft:lantern

fill -33 49 7 -33 51 7 minecraft:oak_fence
setblock -33 52 7 minecraft:lantern

# --------------------------------------------------
# ПАВИЛЬОН ОТДЫХА
# --------------------------------------------------

fill 3 49 11 3 52 11 minecraft:oak_fence
fill 7 49 11 7 52 11 minecraft:oak_fence
fill 3 49 15 3 52 15 minecraft:oak_fence
fill 7 49 15 7 52 15 minecraft:oak_fence

fill 2 53 10 8 53 16 minecraft:spruce_slab

setblock 5 52 13 minecraft:lantern

setblock 4 49 12 minecraft:oak_stairs[facing=east]
setblock 6 49 12 minecraft:oak_stairs[facing=west]
setblock 4 49 14 minecraft:oak_stairs[facing=east]
setblock 6 49 14 minecraft:oak_stairs[facing=west]

# --------------------------------------------------
# КЛУМБЫ ВОЗЛЕ ПАВИЛЬОНА
# --------------------------------------------------

fill -1 48 6 1 48 8 minecraft:dirt

setblock -1 49 6 minecraft:poppy
setblock 0 49 6 minecraft:dandelion
setblock 1 49 6 minecraft:cornflower

setblock -1 49 7 minecraft:azure_bluet
setblock 1 49 7 minecraft:oxeye_daisy

setblock -1 49 8 minecraft:allium
setblock 0 49 8 minecraft:pink_tulip
setblock 1 49 8 minecraft:blue_orchid

# Вторая клумба
fill 9 48 6 11 48 8 minecraft:dirt

setblock 9 49 6 minecraft:poppy
setblock 10 49 6 minecraft:orange_tulip
setblock 11 49 6 minecraft:dandelion

setblock 9 49 7 minecraft:cornflower
setblock 11 49 7 minecraft:azure_bluet

setblock 10 49 8 minecraft:oxeye_daisy

# --------------------------------------------------
# ДОПОЛНИТЕЛЬНОЕ ДЕРЕВО И ЦВЕТОЧНАЯ ЛУЖАЙКА
# --------------------------------------------------

fill -50 49 5 -50 52 5 minecraft:birch_log

fill -52 52 3 -48 54 7 minecraft:birch_leaves[persistent=true]
fill -51 53 4 -49 55 6 minecraft:birch_leaves[persistent=true]

setblock -47 49 5 minecraft:poppy
setblock -46 49 5 minecraft:dandelion
setblock -45 49 6 minecraft:cornflower
setblock -47 49 7 minecraft:azure_bluet
setblock -44 49 8 minecraft:oxeye_daisy
setblock -46 49 9 minecraft:pink_tulip

# --------------------------------------------------
# ДЕКОР ФЕРМЫ
# --------------------------------------------------

setblock 7 49 -10 minecraft:hay_block
setblock 8 49 -10 minecraft:hay_block
setblock 7 49 -9 minecraft:barrel[facing=west]
setblock 8 49 -9 minecraft:composter

# Небольшие декоративные фонари
fill 7 49 -5 7 50 -5 minecraft:oak_fence
setblock 7 51 -5 minecraft:lantern

fill 10 49 -5 10 50 -5 minecraft:oak_fence
setblock 10 51 -5 minecraft:lantern

tellraw @a {"text":"One Block+: дополнительные украшения деревни построены.","color":"green"}

# --------------------------------------------------
# МАРКЕР ЗАВЕРШЕНИЯ МАКЕТА
# --------------------------------------------------

# Этот блок создаётся только после завершения
# строительства домов, фермы, пасеки, сада и декора.
#
# CinematicWorldBuildManager ожидает именно эту позицию.

setblock 70 300 86 minecraft:structure_void