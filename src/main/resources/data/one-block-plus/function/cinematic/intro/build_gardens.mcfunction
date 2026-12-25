# --------------------------------------------------
# ФЕРМЕРСКОЕ ПОЛЕ
# --------------------------------------------------

fill -5 48 -18 5 48 -7 minecraft:farmland[moisture=7]
fill 0 48 -18 0 48 -7 minecraft:water

# --------------------------------------------------
# ПОСЕВЫ
# --------------------------------------------------

fill -5 49 -18 -3 49 -7 minecraft:wheat[age=7]
fill -2 49 -18 -1 49 -7 minecraft:carrots[age=7]
fill 1 49 -18 3 49 -7 minecraft:potatoes[age=7]
fill 4 49 -18 5 49 -7 minecraft:beetroots[age=3]

# --------------------------------------------------
# КОМПОСТЕРЫ
# --------------------------------------------------

setblock -5 49 -7 minecraft:composter
setblock 5 49 -7 minecraft:composter

# --------------------------------------------------
# ПЕРВОЕ ДЕРЕВО И ПАСЕКА
# --------------------------------------------------

fill -49 49 -20 -49 52 -20 minecraft:oak_log
fill -51 52 -22 -47 54 -18 minecraft:oak_leaves[persistent=true]
fill -50 53 -21 -48 55 -19 minecraft:oak_leaves[persistent=true]

setblock -48 52 -20 minecraft:beehive[facing=south]

# --------------------------------------------------
# ВТОРОЕ ДЕРЕВО
# --------------------------------------------------

fill -41 49 18 -41 52 18 minecraft:oak_log

fill -43 52 16 -39 54 20 minecraft:oak_leaves[persistent=true]
fill -42 53 17 -40 55 19 minecraft:oak_leaves[persistent=true]

# --------------------------------------------------
# ТРЕТЬЕ ДЕРЕВО
# --------------------------------------------------

fill 9 49 18 9 52 18 minecraft:oak_log

fill 7 52 16 11 54 20 minecraft:oak_leaves[persistent=true]
fill 8 53 17 10 55 19 minecraft:oak_leaves[persistent=true]

# --------------------------------------------------
# ЦВЕТЫ ВОЗЛЕ ДЕРЕВНИ
# --------------------------------------------------

setblock -47 49 -15 minecraft:poppy
setblock -45 49 -15 minecraft:dandelion

setblock -32 49 -8 minecraft:cornflower
setblock -30 49 -8 minecraft:azure_bluet

setblock -33 49 9 minecraft:oxeye_daisy
setblock -30 49 10 minecraft:allium

setblock -16 49 8 minecraft:dandelion

setblock 7 49 -5 minecraft:poppy
setblock 9 49 -5 minecraft:cornflower

# --------------------------------------------------
# ЗАГОН ДЛЯ ЖИВОТНЫХ
# --------------------------------------------------

fill 12 49 5 20 49 5 minecraft:oak_fence
fill 12 49 14 20 49 14 minecraft:oak_fence

fill 12 49 5 12 49 14 minecraft:oak_fence
fill 20 49 5 20 49 14 minecraft:oak_fence

setblock 16 49 5 minecraft:oak_fence_gate[facing=south]
setblock 16 49 14 minecraft:oak_fence_gate[facing=north]

# --------------------------------------------------
# ПЕРЕХОД К ПАРКУ И ФРУКТОВОМУ САДУ
# --------------------------------------------------

schedule function one-block-plus:cinematic/intro/build_meadow_in_dimension 20t replace