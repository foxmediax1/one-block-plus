# --------------------------------------------------
# ФЕРМЕРСКОЕ ПОЛЕ
# --------------------------------------------------

fill ~13 ~ ~-18 ~23 ~ ~-7 minecraft:farmland[moisture=7]
fill ~18 ~ ~-18 ~18 ~ ~-7 minecraft:water

# --------------------------------------------------
# ПОСЕВЫ
# --------------------------------------------------

fill ~13 ~1 ~-18 ~15 ~1 ~-7 minecraft:wheat[age=7]
fill ~16 ~1 ~-18 ~17 ~1 ~-7 minecraft:carrots[age=7]
fill ~19 ~1 ~-18 ~21 ~1 ~-7 minecraft:potatoes[age=7]
fill ~22 ~1 ~-18 ~23 ~1 ~-7 minecraft:beetroots[age=3]

# --------------------------------------------------
# КОМПОСТЕРЫ
# --------------------------------------------------

setblock ~13 ~1 ~-7 minecraft:composter
setblock ~23 ~1 ~-7 minecraft:composter

# --------------------------------------------------
# БЕРЁЗА
# --------------------------------------------------

place feature minecraft:birch ~-23 ~ ~18

# --------------------------------------------------
# БОЛЬШОЙ ДУБ
# --------------------------------------------------

place feature minecraft:fancy_oak ~27 ~ ~18

# --------------------------------------------------
# РАСТИТЕЛЬНОСТЬ ВОЗЛЕ ДОРОЖЕК
# --------------------------------------------------

setblock ~-36 ~1 ~-18 minecraft:fern
setblock ~-35 ~1 ~-16 minecraft:short_grass
setblock ~-34 ~1 ~-19 minecraft:dandelion
setblock ~-33 ~1 ~-17 minecraft:azure_bluet

setblock ~-19 ~1 ~14 minecraft:fern
setblock ~-18 ~1 ~16 minecraft:short_grass
setblock ~-17 ~1 ~15 minecraft:poppy

setblock ~30 ~1 ~20 minecraft:short_grass
setblock ~31 ~1 ~21 minecraft:fern
setblock ~32 ~1 ~19 minecraft:oxeye_daisy
setblock ~29 ~1 ~22 minecraft:cornflower

# --------------------------------------------------
# ДОПОЛНИТЕЛЬНЫЕ ЗЕЛЁНЫЕ УЧАСТКИ
# --------------------------------------------------

# Западная часть деревни.
setblock ~-45 ~1 ~20 minecraft:fern
setblock ~-42 ~1 ~22 minecraft:tall_grass
setblock ~-39 ~1 ~19 minecraft:short_grass
setblock ~-37 ~1 ~22 minecraft:poppy
setblock ~-40 ~1 ~24 minecraft:azure_bluet

# Пространство между северными домами.
setblock ~-12 ~1 ~-17 minecraft:fern
setblock ~-9 ~1 ~-16 minecraft:tall_grass
setblock ~-6 ~1 ~-18 minecraft:dandelion
setblock ~-10 ~1 ~-20 minecraft:short_grass

# Восточная часть фермерской зоны.
setblock ~25 ~1 ~-17 minecraft:fern
setblock ~27 ~1 ~-15 minecraft:tall_grass
setblock ~29 ~1 ~-13 minecraft:short_grass
setblock ~30 ~1 ~-17 minecraft:poppy

# --------------------------------------------------
# ЦВЕТЫ ВОЗЛЕ ДЕРЕВНИ
# --------------------------------------------------

setblock ~-29 ~1 ~-15 minecraft:poppy
setblock ~-27 ~1 ~-15 minecraft:dandelion

setblock ~-14 ~1 ~-8 minecraft:cornflower
setblock ~-12 ~1 ~-8 minecraft:azure_bluet

setblock ~-15 ~1 ~9 minecraft:oxeye_daisy
setblock ~-12 ~1 ~10 minecraft:allium

setblock ~2 ~1 ~8 minecraft:dandelion

setblock ~25 ~1 ~-5 minecraft:poppy
setblock ~27 ~1 ~-5 minecraft:cornflower

# --------------------------------------------------
# ЗЕЛЁНАЯ ЗОНА У НОВОГО ДОМА ПАСТУХА
# --------------------------------------------------

setblock ~-46 ~1 ~8 minecraft:fern
setblock ~-45 ~1 ~11 minecraft:short_grass
setblock ~-42 ~1 ~18 minecraft:poppy
setblock ~-40 ~1 ~17 minecraft:cornflower
setblock ~-38 ~1 ~19 minecraft:azure_bluet

# --------------------------------------------------
# ЗАГОН ДЛЯ ЖИВОТНЫХ
# --------------------------------------------------

fill ~30 ~1 ~5 ~38 ~1 ~5 minecraft:oak_fence
fill ~30 ~1 ~14 ~38 ~1 ~14 minecraft:oak_fence

fill ~30 ~1 ~5 ~30 ~1 ~14 minecraft:oak_fence
fill ~38 ~1 ~5 ~38 ~1 ~14 minecraft:oak_fence

setblock ~34 ~1 ~5 minecraft:oak_fence_gate[facing=south]
setblock ~34 ~1 ~14 minecraft:oak_fence_gate[facing=north]

# --------------------------------------------------
# ПЕРЕХОД К ПАРКУ И ПАСЕКЕ
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_meadow