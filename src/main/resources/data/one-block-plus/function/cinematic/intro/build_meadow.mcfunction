# ==========================================
# ПАРКОВАЯ ДОРОЖКА
# ==========================================

fill -17 48 5 -17 48 18 minecraft:gravel
fill -17 48 18 -12 48 18 minecraft:gravel
fill -12 48 18 -8 48 18 minecraft:coarse_dirt

# Ответвление к фруктовому саду
fill -8 48 18 7 48 18 minecraft:coarse_dirt
fill 7 48 18 7 48 23 minecraft:gravel

# ==========================================
# НЕБОЛЬШОЙ ПРУД
# ==========================================

# Каменное основание
fill -15 47 21 -12 47 23 minecraft:stone_bricks

# Каменная окантовка
fill -16 48 20 -11 48 20 minecraft:mossy_stone_bricks
fill -16 48 24 -11 48 24 minecraft:mossy_stone_bricks
fill -16 48 21 -16 48 23 minecraft:mossy_stone_bricks
fill -11 48 21 -11 48 23 minecraft:mossy_stone_bricks

# Вода
fill -15 48 21 -12 48 23 minecraft:water

# Водяные лилии
setblock -14 49 22 minecraft:lily_pad
setblock -12 49 21 minecraft:lily_pad

# Камни вокруг пруда
setblock -17 48 21 minecraft:mossy_cobblestone
setblock -17 48 23 minecraft:mossy_cobblestone
setblock -10 48 21 minecraft:mossy_cobblestone
setblock -10 48 23 minecraft:mossy_cobblestone

# ==========================================
# ФРУКТОВЫЙ САД — ДЕРЕВО №1
# ==========================================

fill -7 49 20 -7 53 20 minecraft:oak_log

fill -9 52 18 -5 54 22 minecraft:oak_leaves[persistent=true]
fill -8 53 19 -6 55 21 minecraft:oak_leaves[persistent=true]

setblock -6 52 20 minecraft:beehive[facing=east]

# ==========================================
# ФРУКТОВЫЙ САД — ДЕРЕВО №2
# ==========================================

fill -1 49 24 -1 53 24 minecraft:oak_log

fill -3 52 22 1 54 26 minecraft:oak_leaves[persistent=true]
fill -2 53 23 0 55 25 minecraft:oak_leaves[persistent=true]

# ==========================================
# ФРУКТОВЫЙ САД — ДЕРЕВО №3
# ==========================================

fill 5 49 21 5 53 21 minecraft:oak_log

fill 3 52 19 7 54 23 minecraft:oak_leaves[persistent=true]
fill 4 53 20 6 55 22 minecraft:oak_leaves[persistent=true]

# ==========================================
# ЦВЕТОЧНЫЕ УЧАСТКИ
# ==========================================

setblock -10 49 19 minecraft:poppy
setblock -9 49 20 minecraft:dandelion
setblock -8 49 21 minecraft:cornflower
setblock -10 49 23 minecraft:azure_bluet
setblock -9 49 24 minecraft:oxeye_daisy

setblock -4 49 19 minecraft:pink_tulip
setblock -3 49 20 minecraft:allium
setblock -2 49 19 minecraft:blue_orchid

setblock 0 49 19 minecraft:orange_tulip
setblock 1 49 20 minecraft:poppy
setblock 2 49 19 minecraft:cornflower
setblock 3 49 24 minecraft:dandelion
setblock 4 49 24 minecraft:azure_bluet

setblock 7 49 24 minecraft:oxeye_daisy
setblock 8 49 23 minecraft:allium
setblock 8 49 25 minecraft:pink_tulip

# ==========================================
# СКАМЕЙКИ
# ==========================================

setblock -10 49 17 minecraft:oak_stairs[facing=east]
setblock -9 49 17 minecraft:oak_stairs[facing=west]

setblock 1 49 17 minecraft:spruce_stairs[facing=east]
setblock 2 49 17 minecraft:spruce_stairs[facing=west]

# ==========================================
# ФОНАРИ В ПАРКЕ
# ==========================================

fill -18 49 12 -18 51 12 minecraft:oak_fence
setblock -18 52 12 minecraft:lantern

fill -12 49 18 -12 51 18 minecraft:oak_fence
setblock -12 52 18 minecraft:lantern

fill 7 49 16 7 51 16 minecraft:oak_fence
setblock 7 52 16 minecraft:lantern

# ==========================================
# ПЧЁЛЫ В САДУ
# ==========================================

summon minecraft:bee -6 50 20
summon minecraft:bee -5 50 21

tellraw @a {"text":"One Block+: парковая зона и фруктовый сад готовы!","color":"green"}

# Начинаем появление жителей и животных.
schedule function one-block-plus:cinematic/intro/build_life_in_dimension 20t replace