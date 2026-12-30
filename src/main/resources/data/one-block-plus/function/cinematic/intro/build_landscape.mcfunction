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

# Сначала устанавливаем дома.
function one-block-plus:cinematic/intro/build_village

# Затем ферму, пасеку, парк, жителей и декорации.
function one-block-plus:cinematic/intro/build_gardens

# Удаляем все картины из области кат-сцены.
# Это удаляет именно внутриигровые сущности painting.
kill @e[type=minecraft:painting,x=-112,y=-64,z=-96,dx=192,dy=384,dz=192]

tellraw @a {"text":"One Block+: строительство завершено. Картины удалены.","color":"green"}