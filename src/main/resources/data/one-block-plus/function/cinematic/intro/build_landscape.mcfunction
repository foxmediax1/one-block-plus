# --------------------------------------------------
# ГЕНЕРАЦИЯ СУХОЙ РАВНИНЫ И ДЕРЕВНИ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

time set 1000
weather clear

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing true

# Загружаем территорию.
forceload add -112 -112 96 96

# Размещаем полноценную деревню Minecraft.
function one-block-plus:cinematic/intro/build_village

# Строим ферму, цветы, пасеку и сад.
# Далее функция автоматически запускает:
# meadow -> life -> details.
function one-block-plus:cinematic/intro/build_gardens

tellraw @a {"text":"One Block+: подготовка кинематографической деревни началась.","color":"green"}