# --------------------------------------------------
# ПРОГУЛОЧНЫЕ ДОРОЖКИ
# --------------------------------------------------

fill ~14 ~ ~3 ~21 ~ ~3 minecraft:gravel
fill ~21 ~ ~3 ~21 ~ ~10 minecraft:gravel
fill ~21 ~ ~10 ~23 ~ ~10 minecraft:gravel

fill ~1 ~ ~-5 ~5 ~ ~-5 minecraft:gravel
fill ~1 ~ ~5 ~5 ~ ~5 minecraft:gravel

# --------------------------------------------------
# РЫНОК — ПАЛАТКА №1
# --------------------------------------------------

setblock ~1 ~1 ~-11 minecraft:oak_fence
setblock ~5 ~1 ~-11 minecraft:oak_fence
setblock ~1 ~1 ~-7 minecraft:oak_fence
setblock ~5 ~1 ~-7 minecraft:oak_fence

fill ~1 ~2 ~-11 ~1 ~3 ~-11 minecraft:oak_fence
fill ~5 ~2 ~-11 ~5 ~3 ~-11 minecraft:oak_fence
fill ~1 ~2 ~-7 ~1 ~3 ~-7 minecraft:oak_fence
fill ~5 ~2 ~-7 ~5 ~3 ~-7 minecraft:oak_fence

fill ~1 ~4 ~-11 ~1 ~4 ~-7 minecraft:red_wool
fill ~2 ~4 ~-11 ~2 ~4 ~-7 minecraft:white_wool
fill ~3 ~4 ~-11 ~3 ~4 ~-7 minecraft:red_wool
fill ~4 ~4 ~-11 ~4 ~4 ~-7 minecraft:white_wool
fill ~5 ~4 ~-11 ~5 ~4 ~-7 minecraft:red_wool

setblock ~3 ~1 ~-9 minecraft:barrel[facing=north]
setblock ~3 ~1 ~-8 minecraft:hay_block

# --------------------------------------------------
# РЫНОК — ПАЛАТКА №2
# --------------------------------------------------

setblock ~1 ~1 ~7 minecraft:oak_fence
setblock ~5 ~1 ~7 minecraft:oak_fence
setblock ~1 ~1 ~11 minecraft:oak_fence
setblock ~5 ~1 ~11 minecraft:oak_fence

fill ~1 ~2 ~7 ~1 ~3 ~7 minecraft:oak_fence
fill ~5 ~2 ~7 ~5 ~3 ~7 minecraft:oak_fence
fill ~1 ~2 ~11 ~1 ~3 ~11 minecraft:oak_fence
fill ~5 ~2 ~11 ~5 ~3 ~11 minecraft:oak_fence

fill ~1 ~4 ~7 ~1 ~4 ~11 minecraft:white_wool
fill ~2 ~4 ~7 ~2 ~4 ~11 minecraft:lime_wool
fill ~3 ~4 ~7 ~3 ~4 ~11 minecraft:white_wool
fill ~4 ~4 ~7 ~4 ~4 ~11 minecraft:lime_wool
fill ~5 ~4 ~7 ~5 ~4 ~11 minecraft:white_wool

setblock ~3 ~1 ~9 minecraft:barrel[facing=north]
setblock ~3 ~1 ~10 minecraft:composter

# --------------------------------------------------
# ФОНАРНЫЕ СТОЛБЫ
# --------------------------------------------------

fill ~-2 ~1 ~-5 ~-2 ~3 ~-5 minecraft:oak_fence
setblock ~-2 ~4 ~-5 minecraft:lantern

fill ~-2 ~1 ~5 ~-2 ~3 ~5 minecraft:oak_fence
setblock ~-2 ~4 ~5 minecraft:lantern

fill ~-15 ~1 ~-1 ~-15 ~3 ~-1 minecraft:oak_fence
setblock ~-15 ~4 ~-1 minecraft:lantern

fill ~-15 ~1 ~7 ~-15 ~3 ~7 minecraft:oak_fence
setblock ~-15 ~4 ~7 minecraft:lantern

# --------------------------------------------------
# ПАВИЛЬОН ОТДЫХА
# --------------------------------------------------

fill ~21 ~1 ~11 ~21 ~4 ~11 minecraft:oak_fence
fill ~25 ~1 ~11 ~25 ~4 ~11 minecraft:oak_fence
fill ~21 ~1 ~15 ~21 ~4 ~15 minecraft:oak_fence
fill ~25 ~1 ~15 ~25 ~4 ~15 minecraft:oak_fence

fill ~20 ~5 ~10 ~26 ~5 ~16 minecraft:spruce_slab

setblock ~23 ~4 ~13 minecraft:lantern

setblock ~22 ~1 ~12 minecraft:oak_stairs[facing=east]
setblock ~24 ~1 ~12 minecraft:oak_stairs[facing=west]
setblock ~22 ~1 ~14 minecraft:oak_stairs[facing=east]
setblock ~24 ~1 ~14 minecraft:oak_stairs[facing=west]

# --------------------------------------------------
# КЛУМБЫ ВОЗЛЕ ПАВИЛЬОНА
# --------------------------------------------------

fill ~17 ~ ~6 ~19 ~ ~8 minecraft:dirt

setblock ~17 ~1 ~6 minecraft:poppy
setblock ~18 ~1 ~6 minecraft:dandelion
setblock ~19 ~1 ~6 minecraft:cornflower

setblock ~17 ~1 ~7 minecraft:azure_bluet
setblock ~19 ~1 ~7 minecraft:oxeye_daisy

setblock ~17 ~1 ~8 minecraft:allium
setblock ~18 ~1 ~8 minecraft:pink_tulip
setblock ~19 ~1 ~8 minecraft:blue_orchid

fill ~27 ~ ~6 ~29 ~ ~8 minecraft:dirt

setblock ~27 ~1 ~6 minecraft:poppy
setblock ~28 ~1 ~6 minecraft:orange_tulip
setblock ~29 ~1 ~6 minecraft:dandelion

setblock ~27 ~1 ~7 minecraft:cornflower
setblock ~29 ~1 ~7 minecraft:azure_bluet

setblock ~28 ~1 ~8 minecraft:oxeye_daisy

# --------------------------------------------------
# ШТАТНОЕ БЕРЁЗОВОЕ ДЕРЕВО
# --------------------------------------------------

place feature minecraft:birch ~-32 ~ ~5

# --------------------------------------------------
# ЦВЕТОЧНАЯ ЛУЖАЙКА
# --------------------------------------------------

setblock ~-29 ~1 ~5 minecraft:poppy
setblock ~-28 ~1 ~5 minecraft:dandelion
setblock ~-27 ~1 ~6 minecraft:cornflower
setblock ~-29 ~1 ~7 minecraft:azure_bluet
setblock ~-26 ~1 ~8 minecraft:oxeye_daisy
setblock ~-28 ~1 ~9 minecraft:pink_tulip

setblock ~-34 ~1 ~8 minecraft:fern
setblock ~-33 ~1 ~10 minecraft:short_grass
setblock ~-31 ~1 ~11 minecraft:fern
setblock ~-26 ~1 ~11 minecraft:short_grass

# --------------------------------------------------
# ДЕКОР ФЕРМЫ
# --------------------------------------------------

setblock ~25 ~1 ~-10 minecraft:hay_block
setblock ~26 ~1 ~-10 minecraft:hay_block
setblock ~25 ~1 ~-9 minecraft:barrel[facing=west]
setblock ~26 ~1 ~-9 minecraft:composter

fill ~25 ~1 ~-5 ~25 ~2 ~-5 minecraft:oak_fence
setblock ~25 ~3 ~-5 minecraft:lantern

fill ~28 ~1 ~-5 ~28 ~2 ~-5 minecraft:oak_fence
setblock ~28 ~3 ~-5 minecraft:lantern

tellraw @a {"text":"One Block+: дополнительные украшения деревни готовы.","color":"green"}

# --------------------------------------------------
# МАРКЕР ЗАВЕРШЕНИЯ МАКЕТА
# --------------------------------------------------

# Центр площадки: X=-18, Z=0.
# Маркер располагается на 125 блоков выше
# рассчитанной высоты поверхности.

setblock ~88 ~125 ~86 minecraft:structure_void