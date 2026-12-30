# --------------------------------------------------
# ВЫБОР СТИЛЯ ДЕРЕВНИ ПО БИОМУ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# --------------------------------------------------
# СТИЛЬ ПО УМОЛЧАНИЮ: PLAINS
# --------------------------------------------------

data modify storage one-block-plus:cinematic village set value {style:"plains",ground:"minecraft:grass_block",road:"minecraft:dirt_path",butcher:"minecraft:village/plains/houses/plains_butcher_shop_1",cartographer:"minecraft:village/plains/houses/plains_cartographer_1",mason:"minecraft:village/plains/houses/plains_masons_house_1",tool:"minecraft:village/plains/houses/plains_tool_smith_1",weapon:"minecraft:village/plains/houses/plains_weaponsmith_1"}

# --------------------------------------------------
# DESERT
# --------------------------------------------------

execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.style set value "desert"
execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.ground set value "minecraft:sand"
execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.road set value "minecraft:smooth_sandstone"
execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.butcher set value "minecraft:village/desert/houses/desert_butcher_shop_1"
execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.cartographer set value "minecraft:village/desert/houses/desert_cartographer_house_1"
execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.mason set value "minecraft:village/desert/houses/desert_mason_1"
execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.tool set value "minecraft:village/desert/houses/desert_tool_smith_1"
execute if biome ~ ~ ~ minecraft:desert run data modify storage one-block-plus:cinematic village.weapon set value "minecraft:village/desert/houses/desert_weaponsmith_1"

# --------------------------------------------------
# BADLANDS
# --------------------------------------------------

execute if biome ~ ~ ~ minecraft:badlands run data modify storage one-block-plus:cinematic village.style set value "desert"
execute if biome ~ ~ ~ minecraft:badlands run data modify storage one-block-plus:cinematic village.ground set value "minecraft:red_sand"
execute if biome ~ ~ ~ minecraft:badlands run data modify storage one-block-plus:cinematic village.road set value "minecraft:red_sandstone"

execute if biome ~ ~ ~ minecraft:eroded_badlands run data modify storage one-block-plus:cinematic village.style set value "desert"
execute if biome ~ ~ ~ minecraft:eroded_badlands run data modify storage one-block-plus:cinematic village.ground set value "minecraft:red_sand"
execute if biome ~ ~ ~ minecraft:eroded_badlands run data modify storage one-block-plus:cinematic village.road set value "minecraft:red_sandstone"

execute if biome ~ ~ ~ minecraft:wooded_badlands run data modify storage one-block-plus:cinematic village.style set value "desert"
execute if biome ~ ~ ~ minecraft:wooded_badlands run data modify storage one-block-plus:cinematic village.ground set value "minecraft:red_sand"
execute if biome ~ ~ ~ minecraft:wooded_badlands run data modify storage one-block-plus:cinematic village.road set value "minecraft:red_sandstone"

# --------------------------------------------------
# SAVANNA
# --------------------------------------------------

execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.style set value "savanna"
execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.ground set value "minecraft:coarse_dirt"
execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.road set value "minecraft:dirt_path"
execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.butcher set value "minecraft:village/savanna/houses/savanna_butchers_shop_1"
execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.cartographer set value "minecraft:village/savanna/houses/savanna_cartographer_1"
execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.mason set value "minecraft:village/savanna/houses/savanna_mason_1"
execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.tool set value "minecraft:village/savanna/houses/savanna_tool_smith_1"
execute if biome ~ ~ ~ #minecraft:is_savanna run data modify storage one-block-plus:cinematic village.weapon set value "minecraft:village/savanna/houses/savanna_weaponsmith_1"

# --------------------------------------------------
# TAIGA
# --------------------------------------------------

execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.style set value "taiga"
execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.ground set value "minecraft:podzol"
execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.road set value "minecraft:dirt_path"
execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.butcher set value "minecraft:village/taiga/houses/taiga_butcher_shop_1"
execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.cartographer set value "minecraft:village/taiga/houses/taiga_cartographer_house_1"
execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.mason set value "minecraft:village/taiga/houses/taiga_masons_house_1"
execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.tool set value "minecraft:village/taiga/houses/taiga_tool_smith_1"
execute if biome ~ ~ ~ #minecraft:is_taiga run data modify storage one-block-plus:cinematic village.weapon set value "minecraft:village/taiga/houses/taiga_weaponsmith_1"

# --------------------------------------------------
# ГОРНЫЕ БИОМЫ
# --------------------------------------------------

execute if biome ~ ~ ~ minecraft:windswept_hills run data modify storage one-block-plus:cinematic village.style set value "taiga"
execute if biome ~ ~ ~ minecraft:windswept_gravelly_hills run data modify storage one-block-plus:cinematic village.style set value "taiga"
execute if biome ~ ~ ~ minecraft:stony_peaks run data modify storage one-block-plus:cinematic village.style set value "taiga"
execute if biome ~ ~ ~ minecraft:jagged_peaks run data modify storage one-block-plus:cinematic village.style set value "taiga"

execute if biome ~ ~ ~ minecraft:stony_peaks run data modify storage one-block-plus:cinematic village.ground set value "minecraft:stone"
execute if biome ~ ~ ~ minecraft:stony_peaks run data modify storage one-block-plus:cinematic village.road set value "minecraft:stone_bricks"

execute if biome ~ ~ ~ minecraft:jagged_peaks run data modify storage one-block-plus:cinematic village.ground set value "minecraft:stone"
execute if biome ~ ~ ~ minecraft:jagged_peaks run data modify storage one-block-plus:cinematic village.road set value "minecraft:stone_bricks"

# --------------------------------------------------
# СНЕЖНЫЕ БИОМЫ
# Эта секция идёт после тайги, чтобы snowy_taiga
# не получила обычные тайговые материалы.
# --------------------------------------------------

execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:frozen_peaks run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:jagged_peaks run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:grove run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:snowy_taiga run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:frozen_river run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:snowy_beach run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:frozen_ocean run data modify storage one-block-plus:cinematic village.style set value "snowy"
execute if biome ~ ~ ~ minecraft:deep_frozen_ocean run data modify storage one-block-plus:cinematic village.style set value "snowy"

execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:frozen_peaks run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:jagged_peaks run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:grove run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:snowy_taiga run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:frozen_river run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:snowy_beach run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:frozen_ocean run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"
execute if biome ~ ~ ~ minecraft:deep_frozen_ocean run data modify storage one-block-plus:cinematic village.ground set value "minecraft:snow_block"

execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:frozen_peaks run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:jagged_peaks run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:grove run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:snowy_taiga run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:frozen_river run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:snowy_beach run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:frozen_ocean run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"
execute if biome ~ ~ ~ minecraft:deep_frozen_ocean run data modify storage one-block-plus:cinematic village.road set value "minecraft:gravel"

execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.butcher set value "minecraft:village/snowy/houses/snowy_butchers_shop_1"
execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.cartographer set value "minecraft:village/snowy/houses/snowy_cartographer_house_1"
execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.mason set value "minecraft:village/snowy/houses/snowy_masons_house_1"
execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.tool set value "minecraft:village/snowy/houses/snowy_tool_smith_1"
execute if biome ~ ~ ~ minecraft:snowy_plains run data modify storage one-block-plus:cinematic village.weapon set value "minecraft:village/snowy/houses/snowy_weapon_smith_1"

# Остальные снежные варианты используют те же шаблоны.
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.butcher set value "minecraft:village/snowy/houses/snowy_butchers_shop_1"
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.cartographer set value "minecraft:village/snowy/houses/snowy_cartographer_house_1"
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.mason set value "minecraft:village/snowy/houses/snowy_masons_house_1"
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.tool set value "minecraft:village/snowy/houses/snowy_tool_smith_1"
execute if biome ~ ~ ~ minecraft:ice_spikes run data modify storage one-block-plus:cinematic village.weapon set value "minecraft:village/snowy/houses/snowy_weapon_smith_1"

execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.butcher set value "minecraft:village/snowy/houses/snowy_butchers_shop_1"
execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.cartographer set value "minecraft:village/snowy/houses/snowy_cartographer_house_1"
execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.mason set value "minecraft:village/snowy/houses/snowy_masons_house_1"
execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.tool set value "minecraft:village/snowy/houses/snowy_tool_smith_1"
execute if biome ~ ~ ~ minecraft:snowy_slopes run data modify storage one-block-plus:cinematic village.weapon set value "minecraft:village/snowy/houses/snowy_weapon_smith_1"

# --------------------------------------------------
# ЗАПУСК МАКРОСА СТРОИТЕЛЬСТВА
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_village$ with storage one-block-plus:cinematic village