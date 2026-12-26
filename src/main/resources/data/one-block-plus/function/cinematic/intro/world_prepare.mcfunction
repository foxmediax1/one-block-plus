# --------------------------------------------------
# ПОДГОТОВКА ОТДЕЛЬНОГО ИЗМЕРЕНИЯ КАТ-СЦЕНЫ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# Если предыдущая подготовка уже завершилась,
# повторно не запускаем цепочку строительства.
execute if block 70 300 86 minecraft:structure_void run return 0

time rate 1
time set 1000

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing true

weather clear

# Подготовка служебных маркеров.
function one-block-plus:cinematic/intro/reset_fixed_layout

# Загружаем территорию будущей деревни и камеры.
forceload add -112 -112 96 96

# Даём время на загрузку чанков.
schedule function one-block-plus:cinematic/intro/build_landscape_in_dimension 40t replace