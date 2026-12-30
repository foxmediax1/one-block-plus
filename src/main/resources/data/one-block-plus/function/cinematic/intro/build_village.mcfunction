# --------------------------------------------------
# ВЫБОР СТИЛЯ ДЕРЕВНИ ПО БИОМУ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# --------------------------------------------------
# PLAINS — СТИЛЬ ПО УМОЛЧАНИЮ
# --------------------------------------------------

data modify storage one-block-plus:cinematic village set value {style:"plains",ground:"minecraft:grass_block",road:"minecraft:dirt_path",butcher:"minecraft:village/plains/houses/plains_butcher_shop_1",cartographer:"minecraft:village/plains/houses/plains_cartographer_1",mason:"minecraft:village/plains/houses/plains_masons_house_1",tool:"minecraft:village/plains/houses/plains_tool_smith_1",weapon:"minecraft:village/plains/houses/plains_weaponsmith_1"}

# --------------------------------------------------
# DESERT И BADLANDS
# --------------------------------------------------

execute if biome ~ ~ ~ minecraft:desert run function one-block-plus:cinematic/intro/select_village_desert
execute if biome ~ ~ ~ minecraft:badlands run function one-block-plus:cinematic/intro/select_village_desert
execute if biome ~ ~ ~ minecraft:eroded_badlands run function one-block-plus:cinematic/intro/select_village_desert
execute if biome ~ ~ ~ minecraft:wooded_badlands run function one-block-plus:cinematic/intro/select_village_desert

# --------------------------------------------------
# SAVANNA
# --------------------------------------------------

execute if biome ~ ~ ~ #minecraft:is_savanna run function one-block-plus:cinematic/intro/select_village_savanna

# --------------------------------------------------
# TAIGA
# --------------------------------------------------

execute if biome ~ ~ ~ #minecraft:is_taiga run function one-block-plus:cinematic/intro/select_village_taiga

execute if biome ~ ~ ~ minecraft:windswept_hills run function one-block-plus:cinematic/intro/select_village_taiga
execute if biome ~ ~ ~ minecraft:windswept_gravelly_hills run function one-block-plus:cinematic/intro/select_village_taiga

# --------------------------------------------------
# SNOWY BIOMES
# --------------------------------------------------

execute if biome ~ ~ ~ minecraft:snowy_plains run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:ice_spikes run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:snowy_slopes run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:frozen_peaks run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:jagged_peaks run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:grove run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:snowy_taiga run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:frozen_river run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:snowy_beach run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:frozen_ocean run function one-block-plus:cinematic/intro/select_village_snowy
execute if biome ~ ~ ~ minecraft:deep_frozen_ocean run function one-block-plus:cinematic/intro/select_village_snowy

# --------------------------------------------------
# КАМЕННЫЕ ВЕРШИНЫ
# --------------------------------------------------

execute if biome ~ ~ ~ minecraft:stony_peaks run function one-block-plus:cinematic/intro/select_village_taiga
execute if biome ~ ~ ~ minecraft:stony_peaks run data modify storage one-block-plus:cinematic village.ground set value "minecraft:stone"
execute if biome ~ ~ ~ minecraft:stony_peaks run data modify storage one-block-plus:cinematic village.road set value "minecraft:stone_bricks"

# --------------------------------------------------
# ЗАПУСК ФУНКЦИИ РАЗМЕЩЕНИЯ ДОМОВ
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_village_placements with storage one-block-plus:cinematic village