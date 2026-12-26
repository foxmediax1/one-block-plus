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

# Сначала устанавливаем штатные дома.
function one-block-plus:cinematic/intro/build_village

# Затем ферму, пасеку, парк, жителей и декорации.
# Все этапы вызываются непосредственно,
# чтобы сохранить исходную позицию строительства.
function one-block-plus:cinematic/intro/build_gardens

tellraw @a {"text":"One Block+: строительство деревни на поверхности завершено.","color":"green"}