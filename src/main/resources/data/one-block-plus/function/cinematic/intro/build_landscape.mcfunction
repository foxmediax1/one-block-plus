# --------------------------------------------------
# ГЕНЕРАЦИЯ ДЕРЕВНИ НА ЕСТЕСТВЕННОЙ ПОВЕРХНОСТИ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

time set 1000
weather clear

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing false

# Загружаем область структуры.
forceload add -112 -112 96 96

# Размещаем стандартную деревню Minecraft.
function one-block-plus:cinematic/intro/build_village

# Контрольный маркер завершения строительства.
# Он находится высоко в небе и не затрагивает рельеф.
setblock 70 300 86 minecraft:structure_void

tellraw @a {"text":"One Block+: стандартная деревня Minecraft успешно размещена.","color":"green"}