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
# ПЕРВОЕ ДЕРЕВО И ПАСЕКА
# --------------------------------------------------

fill ~-31 ~1 ~-20 ~-31 ~4 ~-20 minecraft:oak_log

fill ~-33 ~4 ~-22 ~-29 ~6 ~-18 minecraft:oak_leaves[persistent=true]
fill ~-32 ~5 ~-21 ~-30 ~7 ~-19 minecraft:oak_leaves[persistent=true]

setblock ~-30 ~4 ~-20 minecraft:beehive[facing=south]

# --------------------------------------------------
# ВТОРОЕ ДЕРЕВО
# --------------------------------------------------

fill ~-23 ~1 ~18 ~-23 ~4 ~18 minecraft:oak_log

fill ~-25 ~4 ~16 ~-21 ~6 ~20 minecraft:oak_leaves[persistent=true]
fill ~-24 ~5 ~17 ~-22 ~7 ~19 minecraft:oak_leaves[persistent=true]

# --------------------------------------------------
# ТРЕТЬЕ ДЕРЕВО
# --------------------------------------------------

fill ~27 ~1 ~18 ~27 ~4 ~18 minecraft:oak_log

fill ~25 ~4 ~16 ~29 ~6 ~20 minecraft:oak_leaves[persistent=true]
fill ~26 ~5 ~17 ~28 ~7 ~19 minecraft:oak_leaves[persistent=true]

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

schedule function one-block-plus:cinematic/intro/build_meadow_in_dimension 20t replace