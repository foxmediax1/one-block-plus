# --------------------------------------------------
# ПОДГОТОВКА КИНЕМАТОГРАФИЧЕСКОГО ИЗМЕРЕНИЯ
# --------------------------------------------------

# Запрещаем строительство вне отдельного измерения кат-сцены.
execute unless dimension one-block-plus:cinematic_world run return 0

time rate 1
time set 1000

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing false

weather clear

# --------------------------------------------------
# ОЧИСТКА ПРЕДЫДУЩЕГО МАКЕТА
# --------------------------------------------------

function one-block-plus:cinematic/intro/reset_fixed_layout

# --------------------------------------------------
# ПОСТРОЕНИЕ НОВОГО МАКЕТА
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_landscape