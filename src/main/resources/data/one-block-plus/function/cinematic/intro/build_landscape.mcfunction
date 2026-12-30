# --------------------------------------------------
# СТРОИТЕЛЬСТВО ПОСЕЛЕНИЯ В ОТДЕЛЬНОМ ИЗМЕРЕНИИ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

time set 1000
weather clear

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing true

# --------------------------------------------------
# ДОМА И УЛИЦЫ
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_village

# --------------------------------------------------
# ФЕРМА, ПАСЕКА И ПАРК
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_gardens

# --------------------------------------------------
# ДОПОЛНИТЕЛЬНОЕ ОЗЕЛЕНЕНИЕ
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_village_greenery

tellraw @a {"text":"One Block+: строительство деревни и озеленение завершены.","color":"green"}