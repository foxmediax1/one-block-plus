# ==================================================
# ДЕРЕВЬЯ В СВОБОДНЫХ ЗОНАХ ДЕРЕВНИ
# ==================================================

place feature minecraft:oak ~-44 ~ ~-10
place feature minecraft:birch ~-29 ~ ~-25
place feature minecraft:fancy_oak ~-29 ~ ~44
place feature minecraft:oak ~16 ~ ~18
place feature minecraft:birch ~42 ~ ~19
place feature minecraft:fancy_oak ~43 ~ ~-35

# ==================================================
# ЗЕЛЁНАЯ ЗОНА НА ЗАПАДЕ
# ==================================================

fill ~-54 ~1 ~-18 ~-50 ~1 ~-13 minecraft:short_grass

setblock ~-53 ~1 ~-20 minecraft:fern
setblock ~-51 ~1 ~-19 minecraft:dandelion
setblock ~-49 ~1 ~-20 minecraft:cornflower

setblock ~-47 ~1 ~-14 minecraft:tall_grass
setblock ~-45 ~1 ~-16 minecraft:fern
setblock ~-48 ~1 ~-18 minecraft:azure_bluet

# ==================================================
# ЦВЕТОЧНАЯ ГРУППА У ЗАПАДНОЙ ДОРОГИ
# ==================================================

setblock ~-37 ~1 ~-12 minecraft:poppy
setblock ~-35 ~1 ~-11 minecraft:oxeye_daisy
setblock ~-33 ~1 ~-13 minecraft:cornflower
setblock ~-31 ~1 ~-12 minecraft:allium
setblock ~-34 ~1 ~-15 minecraft:fern

# ==================================================
# ЮГО-ЗАПАДНАЯ ЗЕЛЁНАЯ ЗОНА
# ==================================================

fill ~-49 ~1 ~17 ~-44 ~1 ~22 minecraft:short_grass

setblock ~-49 ~1 ~16 minecraft:fern
setblock ~-47 ~1 ~18 minecraft:poppy
setblock ~-45 ~1 ~17 minecraft:azure_bluet
setblock ~-43 ~1 ~19 minecraft:oxeye_daisy
setblock ~-46 ~1 ~21 minecraft:tall_grass

# ==================================================
# СЕВЕРНАЯ ЦВЕТОЧНАЯ ЗОНА
# ==================================================

fill ~-10 ~1 ~-46 ~-4 ~1 ~-41 minecraft:short_grass

setblock ~-11 ~1 ~-40 minecraft:fern
setblock ~-9 ~1 ~-43 minecraft:dandelion
setblock ~-7 ~1 ~-45 minecraft:cornflower
setblock ~-5 ~1 ~-42 minecraft:poppy
setblock ~-3 ~1 ~-44 minecraft:azure_bluet

# ==================================================
# ВОСТОЧНАЯ ЗЕЛЁНАЯ ЗОНА
# ==================================================

fill ~41 ~1 ~-12 ~45 ~1 ~-7 minecraft:short_grass

setblock ~40 ~1 ~-14 minecraft:fern
setblock ~42 ~1 ~-13 minecraft:oxeye_daisy
setblock ~44 ~1 ~-11 minecraft:dandelion
setblock ~46 ~1 ~-9 minecraft:cornflower
setblock ~43 ~1 ~-7 minecraft:tall_grass

# ==================================================
# ЮГО-ВОСТОЧНАЯ ЗЕЛЁНАЯ ЗОНА
# ==================================================

fill ~40 ~1 ~34 ~45 ~1 ~39 minecraft:short_grass

setblock ~39 ~1 ~34 minecraft:fern
setblock ~41 ~1 ~36 minecraft:poppy
setblock ~43 ~1 ~37 minecraft:azure_bluet
setblock ~45 ~1 ~35 minecraft:oxeye_daisy
setblock ~44 ~1 ~40 minecraft:tall_grass

# ==================================================
# ДЕКОРАТИВНЫЕ КУСТЫ
# ==================================================

setblock ~-25 ~1 ~-8 minecraft:oak_leaves[persistent=true]
setblock ~-24 ~1 ~-8 minecraft:oak_leaves[persistent=true]
setblock ~-24 ~2 ~-8 minecraft:oak_leaves[persistent=true]

setblock ~-2 ~1 ~-30 minecraft:oak_leaves[persistent=true]
setblock ~-1 ~1 ~-30 minecraft:oak_leaves[persistent=true]
setblock ~-1 ~2 ~-30 minecraft:oak_leaves[persistent=true]

setblock ~24 ~1 ~-4 minecraft:birch_leaves[persistent=true]
setblock ~25 ~1 ~-4 minecraft:birch_leaves[persistent=true]
setblock ~25 ~2 ~-4 minecraft:birch_leaves[persistent=true]

setblock ~-23 ~1 ~31 minecraft:oak_leaves[persistent=true]
setblock ~-22 ~1 ~31 minecraft:oak_leaves[persistent=true]
setblock ~-22 ~2 ~31 minecraft:oak_leaves[persistent=true]

# ==================================================
# МАЛЕНЬКИЕ ЦВЕТОЧНЫЕ ОСТРОВКИ
# ==================================================

setblock ~-17 ~1 ~-6 minecraft:pink_tulip
setblock ~-15 ~1 ~-5 minecraft:orange_tulip
setblock ~-13 ~1 ~-6 minecraft:cornflower

setblock ~8 ~1 ~-8 minecraft:allium
setblock ~10 ~1 ~-9 minecraft:azure_bluet
setblock ~12 ~1 ~-7 minecraft:oxeye_daisy

setblock ~-5 ~1 ~15 minecraft:poppy
setblock ~-3 ~1 ~16 minecraft:blue_orchid
setblock ~-1 ~1 ~14 minecraft:dandelion

setblock ~34 ~1 ~15 minecraft:cornflower
setblock ~36 ~1 ~16 minecraft:allium
setblock ~38 ~1 ~14 minecraft:pink_tulip

# ==================================================
# ДОПОЛНИТЕЛЬНЫЕ ПАПОРОТНИКИ
# ==================================================

setblock ~-55 ~1 ~-3 minecraft:fern
setblock ~-52 ~1 ~-1 minecraft:tall_grass
setblock ~-48 ~1 ~2 minecraft:fern

setblock ~-32 ~1 ~-2 minecraft:fern
setblock ~-29 ~1 ~1 minecraft:tall_grass
setblock ~-27 ~1 ~-2 minecraft:short_grass

setblock ~16 ~1 ~-33 minecraft:fern
setblock ~19 ~1 ~-32 minecraft:tall_grass
setblock ~22 ~1 ~-34 minecraft:short_grass

setblock ~33 ~1 ~-25 minecraft:fern
setblock ~35 ~1 ~-23 minecraft:tall_grass
setblock ~37 ~1 ~-25 minecraft:short_grass

setblock ~-33 ~1 ~31 minecraft:fern
setblock ~-31 ~1 ~33 minecraft:tall_grass
setblock ~-29 ~1 ~31 minecraft:short_grass

setblock ~5 ~1 ~39 minecraft:fern
setblock ~8 ~1 ~41 minecraft:tall_grass
setblock ~11 ~1 ~39 minecraft:short_grass

tellraw @a {"text":"One Block+: растительность и деревья деревни подготовлены.","color":"green"}