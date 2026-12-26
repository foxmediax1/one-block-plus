# ==========================================
# ПАРКОВАЯ ДОРОЖКА
# ==========================================

fill ~1 ~ ~5 ~1 ~ ~18 minecraft:gravel
fill ~1 ~ ~18 ~6 ~ ~18 minecraft:gravel
fill ~6 ~ ~18 ~10 ~ ~18 minecraft:coarse_dirt

# Ответвление к фруктовому саду.
fill ~10 ~ ~18 ~25 ~ ~18 minecraft:coarse_dirt
fill ~25 ~ ~18 ~25 ~ ~23 minecraft:gravel

# ==========================================
# НЕБОЛЬШОЙ ПРУД
# ==========================================

# Каменное основание.
fill ~3 ~-1 ~21 ~6 ~-1 ~23 minecraft:stone_bricks

# Каменная окантовка.
fill ~2 ~ ~20 ~7 ~ ~20 minecraft:mossy_stone_bricks
fill ~2 ~ ~24 ~7 ~ ~24 minecraft:mossy_stone_bricks
fill ~2 ~ ~21 ~2 ~ ~23 minecraft:mossy_stone_bricks
fill ~7 ~ ~21 ~7 ~ ~23 minecraft:mossy_stone_bricks

# Вода.
fill ~3 ~ ~21 ~6 ~ ~23 minecraft:water

# Водяные лилии.
setblock ~4 ~1 ~22 minecraft:lily_pad
setblock ~6 ~1 ~21 minecraft:lily_pad

# Камни вокруг пруда.
setblock ~1 ~ ~21 minecraft:mossy_cobblestone
setblock ~1 ~ ~23 minecraft:mossy_cobblestone
setblock ~8 ~ ~21 minecraft:mossy_cobblestone
setblock ~8 ~ ~23 minecraft:mossy_cobblestone

# ==========================================
# ФРУКТОВЫЙ САД — ДЕРЕВО №1
# ==========================================

fill ~11 ~1 ~20 ~11 ~5 ~20 minecraft:oak_log

fill ~9 ~4 ~18 ~13 ~6 ~22 minecraft:oak_leaves[persistent=true]
fill ~10 ~5 ~19 ~12 ~7 ~21 minecraft:oak_leaves[persistent=true]

setblock ~12 ~4 ~20 minecraft:beehive[facing=east]

# ==========================================
# ФРУКТОВЫЙ САД — ДЕРЕВО №2
# ==========================================

fill ~17 ~1 ~24 ~17 ~5 ~24 minecraft:oak_log

fill ~15 ~4 ~22 ~19 ~6 ~26 minecraft:oak_leaves[persistent=true]
fill ~16 ~5 ~23 ~18 ~7 ~25 minecraft:oak_leaves[persistent=true]

# ==========================================
# ФРУКТОВЫЙ САД — ДЕРЕВО №3
# ==========================================

fill ~23 ~1 ~21 ~23 ~5 ~21 minecraft:oak_log

fill ~21 ~4 ~19 ~25 ~6 ~23 minecraft:oak_leaves[persistent=true]
fill ~22 ~5 ~20 ~24 ~7 ~22 minecraft:oak_leaves[persistent=true]

# ==========================================
# ЦВЕТОЧНЫЕ УЧАСТКИ
# ==========================================

setblock ~8 ~1 ~19 minecraft:poppy
setblock ~9 ~1 ~20 minecraft:dandelion
setblock ~10 ~1 ~21 minecraft:cornflower
setblock ~8 ~1 ~23 minecraft:azure_bluet
setblock ~9 ~1 ~24 minecraft:oxeye_daisy

setblock ~14 ~1 ~19 minecraft:pink_tulip
setblock ~15 ~1 ~20 minecraft:allium
setblock ~16 ~1 ~19 minecraft:blue_orchid

setblock ~18 ~1 ~19 minecraft:orange_tulip
setblock ~19 ~1 ~20 minecraft:poppy
setblock ~20 ~1 ~19 minecraft:cornflower
setblock ~21 ~1 ~24 minecraft:dandelion
setblock ~22 ~1 ~24 minecraft:azure_bluet

setblock ~25 ~1 ~24 minecraft:oxeye_daisy
setblock ~26 ~1 ~23 minecraft:allium
setblock ~26 ~1 ~25 minecraft:pink_tulip

# ==========================================
# СКАМЕЙКИ
# ==========================================

setblock ~8 ~1 ~17 minecraft:oak_stairs[facing=east]
setblock ~9 ~1 ~17 minecraft:oak_stairs[facing=west]

setblock ~19 ~1 ~17 minecraft:spruce_stairs[facing=east]
setblock ~20 ~1 ~17 minecraft:spruce_stairs[facing=west]

# ==========================================
# ФОНАРИ В ПАРКЕ
# ==========================================

fill ~0 ~1 ~12 ~0 ~3 ~12 minecraft:oak_fence
setblock ~0 ~4 ~12 minecraft:lantern

fill ~6 ~1 ~18 ~6 ~3 ~18 minecraft:oak_fence
setblock ~6 ~4 ~18 minecraft:lantern

fill ~25 ~1 ~16 ~25 ~3 ~16 minecraft:oak_fence
setblock ~25 ~4 ~16 minecraft:lantern

# ==========================================
# ПЧЁЛЫ В САДУ
# ==========================================

summon minecraft:bee ~12 ~2 ~20
summon minecraft:bee ~13 ~2 ~21

tellraw @a {"text":"One Block+: парковая зона и фруктовый сад готовы!","color":"green"}

# Не используем schedule:
# следующий этап сохраняет исходную точку строительства.
function one-block-plus:cinematic/intro/build_life