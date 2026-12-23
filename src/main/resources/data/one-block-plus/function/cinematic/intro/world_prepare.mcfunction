# Начальное состояние нового измерения.
time rate 1
time set 1000

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false

weather clear

# Загружаем область вокруг будущей деревни.
forceload add -112 -112 96 96

# Даём время на загрузку и генерацию чанков.
execute unless entity @e[type=minecraft:marker,tag=oneblockplus_cinematic_world_ready,limit=1] run schedule function one-block-plus:cinematic/intro/world_place_village 20t replace

# Освобождаем принудительно загруженные чанки.
schedule function one-block-plus:cinematic/intro/world_release_forceload 200t replace