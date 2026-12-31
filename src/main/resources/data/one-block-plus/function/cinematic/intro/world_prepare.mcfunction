# --------------------------------------------------
# ПОДГОТОВКА ОТДЕЛЬНОГО ИЗМЕРЕНИЯ КАТ-СЦЕНЫ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

time rate 1
time set 1000

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing true

# Наблюдатель должен загружать окружающие чанки.
gamerule minecraft:spectators_generate_chunks true

weather clear

# Удаляем прежние служебные маркеры.
function one-block-plus:cinematic/intro/reset_fixed_layout

tellraw @a {"text":"One Block+: кинематографическое измерение подготовлено.","color":"green"}