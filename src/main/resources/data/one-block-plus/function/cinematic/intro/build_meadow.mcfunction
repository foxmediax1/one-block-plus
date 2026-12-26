# ==========================================
# ПАРКОВАЯ ДОРОЖКА
# ==========================================

fill ~1 ~ ~5 ~1 ~ ~18 minecraft:gravel
fill ~1 ~ ~18 ~6 ~ ~18 minecraft:gravel
fill ~6 ~ ~18 ~10 ~ ~18 minecraft:coarse_dirt

# Ответвление к фруктовому саду и пасеке.
fill ~10 ~ ~18 ~25 ~ ~18 minecraft:coarse_dirt
fill ~25 ~ ~18 ~25 ~ ~23 minecraft:gravel

# ==========================================
# НЕБОЛЬШОЙ ПРУД
# ==========================================

fill ~3 ~-1 ~21 ~6 ~-1 ~23 minecraft:stone_bricks

fill ~2 ~ ~20 ~7 ~ ~20 minecraft:mossy_stone_bricks
fill ~2 ~ ~24 ~7 ~ ~24 minecraft:mossy_stone_bricks
fill ~2 ~ ~21 ~2 ~ ~23 minecraft:mossy_stone_bricks
fill ~7 ~ ~21 ~7 ~ ~23 minecraft:mossy_stone_bricks

fill ~3 ~ ~21 ~6 ~ ~23 minecraft:water

setblock ~4 ~1 ~22 minecraft:lily_pad
setblock ~6 ~1 ~21 minecraft:lily_pad

setblock ~1 ~ ~21 minecraft:mossy_cobblestone
setblock ~1 ~ ~23 minecraft:mossy_cobblestone
setblock ~8 ~ ~21 minecraft:mossy_cobblestone
setblock ~8 ~ ~23 minecraft:mossy_cobblestone

# ==========================================
# ДЕРЕВЬЯ ВОКРУГ ПАСЕКИ
# ==========================================

# Дуб в западной части цветочной рощи.
place feature minecraft:oak ~11 ~ ~20

# Берёза в центре рощи.
place feature minecraft:birch ~17 ~ ~24

# Большой дуб за восточной стороной пасеки.
place feature minecraft:fancy_oak ~31 ~ ~20

# ==========================================
# ОГОРОЖЕННАЯ ПАСЕКА
# ==========================================

# Западное ограждение.
fill ~9 ~1 ~19 ~9 ~1 ~29 minecraft:oak_fence

# Восточное ограждение.
fill ~27 ~1 ~19 ~27 ~1 ~29 minecraft:oak_fence

# Северная сторона.
fill ~9 ~1 ~29 ~27 ~1 ~29 minecraft:oak_fence

# Южная сторона с проходом.
fill ~9 ~1 ~19 ~17 ~1 ~19 minecraft:oak_fence
fill ~19 ~1 ~19 ~27 ~1 ~19 minecraft:oak_fence

# Вход с парковой дорожки.
setblock ~18 ~1 ~19 minecraft:oak_fence_gate[facing=south]

fill ~18 ~ ~18 ~18 ~ ~19 minecraft:coarse_dirt

# ==========================================
# ДЕРЕВЯННЫЙ НАВЕС ДЛЯ УЛЬЕВ
# ==========================================

# Четыре опорных столба.
fill ~19 ~1 ~22 ~19 ~4 ~22 minecraft:stripped_oak_log
fill ~25 ~1 ~22 ~25 ~4 ~22 minecraft:stripped_oak_log

fill ~19 ~1 ~26 ~19 ~4 ~26 minecraft:stripped_oak_log
fill ~25 ~1 ~26 ~25 ~4 ~26 minecraft:stripped_oak_log

# Крыша.
fill ~19 ~5 ~22 ~25 ~5 ~26 minecraft:oak_slab[type=bottom]

# Передняя декоративная балка.
fill ~20 ~4 ~22 ~24 ~4 ~22 minecraft:oak_fence

# Задняя декоративная балка.
fill ~20 ~4 ~26 ~24 ~4 ~26 minecraft:oak_fence

# ==========================================
# УЛЬИ ПОД НАВЕСОМ
# ==========================================

setblock ~21 ~4 ~22 minecraft:beehive[facing=south]
setblock ~23 ~4 ~22 minecraft:beehive[facing=south]

setblock ~21 ~4 ~26 minecraft:beehive[facing=north]
setblock ~23 ~4 ~26 minecraft:beehive[facing=north]

# ==========================================
# МЕСТО ДЛЯ РАБОТЫ ПЧЕЛОВОДА
# ==========================================

setblock ~20 ~1 ~24 minecraft:barrel[facing=east]
setblock ~25 ~1 ~24 minecraft:barrel[facing=west]

setblock ~20 ~1 ~25 minecraft:hay_block
setblock ~25 ~1 ~25 minecraft:hay_block

# Костёр создаёт дым под навесом.
setblock ~22 ~1 ~24 minecraft:campfire[lit=true]

# ==========================================
# ОСВЕЩЕНИЕ ПАСЕКИ
# ==========================================

fill ~19 ~6 ~22 ~19 ~6 ~22 minecraft:oak_fence
setblock ~19 ~7 ~22 minecraft:lantern[hanging=true]

fill ~25 ~6 ~26 ~25 ~6 ~26 minecraft:oak_fence
setblock ~25 ~7 ~26 minecraft:lantern[hanging=true]

# ==========================================
# ЦВЕТОЧНЫЕ УЧАСТКИ ПАСЕКИ
# ==========================================

# Северная клумба.
setblock ~11 ~1 ~27 minecraft:poppy
setblock ~12 ~1 ~28 minecraft:dandelion
setblock ~13 ~1 ~27 minecraft:cornflower
setblock ~14 ~1 ~28 minecraft:azure_bluet
setblock ~15 ~1 ~27 minecraft:oxeye_daisy

# Западная клумба.
setblock ~10 ~1 ~22 minecraft:allium
setblock ~10 ~1 ~24 minecraft:pink_tulip
setblock ~11 ~1 ~25 minecraft:blue_orchid

# Южная клумба.
setblock ~14 ~1 ~27 minecraft:orange_tulip
setblock ~16 ~1 ~27 minecraft:poppy
setblock ~17 ~1 ~26 minecraft:cornflower

# Восточная клумба.
setblock ~26 ~1 ~22 minecraft:dandelion
setblock ~26 ~1 ~24 minecraft:azure_bluet
setblock ~26 ~1 ~27 minecraft:oxeye_daisy

# ==========================================
# ПАПОРОТНИКИ И ТРАВА В ПАСЕКЕ
# ==========================================

setblock ~12 ~1 ~23 minecraft:fern
setblock ~13 ~1 ~25 minecraft:short_grass
setblock ~15 ~1 ~23 minecraft:tall_grass
setblock ~16 ~1 ~25 minecraft:fern

setblock ~18 ~1 ~23 minecraft:short_grass
setblock ~18 ~1 ~27 minecraft:fern

setblock ~24 ~1 ~23 minecraft:tall_grass
setblock ~24 ~1 ~27 minecraft:short_grass

# ==========================================
# ЦВЕТОЧНЫЕ УЧАСТКИ ПАРКА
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
# ПАПОРОТНИКИ И ТРАВА В САДУ
# ==========================================

setblock ~7 ~1 ~21 minecraft:fern
setblock ~8 ~1 ~22 minecraft:short_grass
setblock ~13 ~1 ~23 minecraft:fern
setblock ~15 ~1 ~25 minecraft:short_grass
setblock ~18 ~1 ~27 minecraft:fern
setblock ~21 ~1 ~28 minecraft:short_grass
setblock ~24 ~1 ~28 minecraft:fern
setblock ~28 ~1 ~22 minecraft:short_grass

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
# ПЕРЕХОД К ЖИТЕЛЯМ И ЖИВОТНЫМ
# ==========================================

function one-block-plus:cinematic/intro/build_life