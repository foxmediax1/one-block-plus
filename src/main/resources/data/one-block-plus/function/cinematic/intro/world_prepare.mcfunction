# Подготовка времени и погоды отдельного измерения.

time rate 1
time set 1000

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false

weather clear

# Чанки загружает CinematicWorldBuildManager.
# Деревня проверяется и при необходимости
# генерируется целиком стандартным генератором Minecraft.
#
# Здесь не должно быть schedule world_place_village
# и других команд повторного строительства.