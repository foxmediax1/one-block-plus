# --------------------------------------------------
# ПОДГОТОВКА ЛАНДШАФТА И ДЕРЕВНИ КАТ-СЦЕНЫ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

time set 1000
weather clear

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing true

# Загружаем территорию кат-сцены.
forceload add -112 -112 96 96

# Создаём горы, холмы и лесные массивы
# за пределами площадки поселения.
function one-block-plus:cinematic/intro/build_surrounding_landscape

# Строим фиксированную деревню
# из штатных шаблонов Minecraft.
function one-block-plus:cinematic/intro/build_village

# Строим фермерское поле, пасеку,
# цветы, парк и фруктовый сад.
#
# Далее сохраняется существующая цепочка:
# build_gardens -> build_meadow -> build_life -> build_details.
function one-block-plus:cinematic/intro/build_gardens

tellraw @a {"text":"One Block+: ландшафт и фиксированная деревня подготовлены.","color":"green"}