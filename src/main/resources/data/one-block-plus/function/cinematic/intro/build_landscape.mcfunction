# --------------------------------------------------
# СТРОИТЕЛЬСТВО ПОСЕЛЕНИЯ НА ПОВЕРХНОСТИ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

time set 1000
weather clear

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing true

# Область камеры остаётся загруженной.
forceload add -112 -112 96 96

# Строительство выполняется относительно точки:
# X=-18, Y=фактическая высота поверхности, Z=0.
#
# Сначала устанавливаем штатные дома.
function one-block-plus:cinematic/intro/build_village

# Затем ферму, пасеку, парк и сад.
function one-block-plus:cinematic/intro/build_gardens

tellraw @a {"text":"One Block+: строительство деревни на поверхности началось.","color":"green"}