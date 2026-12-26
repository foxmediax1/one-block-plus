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
# ПЕРВОЕ ШТАТНОЕ ДЕРЕВО И ПАСЕКА
# --------------------------------------------------

place feature minecraft:oak ~-31 ~ ~-20
setblock ~-30 ~4 ~-20 minecraft:beehive[facing=south]

# --------------------------------------------------
# ВТОРОЕ ШТАТНОЕ ДЕРЕВО
# --------------------------------------------------

place feature minecraft:birch ~-23 ~ ~18

# --------------------------------------------------
# ТРЕТЬЕ ШТАТНОЕ ДЕРЕВО
# --------------------------------------------------

place feature minecraft:fancy_oak ~27 ~ ~18

# --------------------------------------------------
# ДОПОЛНИТЕЛЬНЫЕ РАСТЕНИЯ ВОЗЛЕ ДОРОЖЕК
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
# ЗАГОН ДЛЯ ЖИВОТНЫХ
# --------------------------------------------------

fill ~30 ~1 ~5 ~38 ~1 ~5 minecraft:oak_fence
fill ~30 ~1 ~14 ~38 ~1 ~14 minecraft:oak_fence

fill ~30 ~1 ~5 ~30 ~1 ~14 minecraft:oak_fence
fill ~38 ~1 ~5 ~38 ~1 ~14 minecraft:oak_fence

setblock ~34 ~1 ~5 minecraft:oak_fence_gate[facing=south]
setblock ~34 ~1 ~14 minecraft:oak_fence_gate[facing=north]

# --------------------------------------------------
# ПЕРЕХОД К ПАРКУ И ФРУКТОВОМУ САДУ
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_meadow