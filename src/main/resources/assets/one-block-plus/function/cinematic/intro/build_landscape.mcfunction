
# Помечаем сцену как начатую.
scoreboard players set #intro oneblockplus-intro-state 1

# Пока не запускаем обычный режим OneBlock.
scoreboard players set #mode oneblockplus-mode 0

# Настраиваем окружение.
time set 1000
weather clear

gamerule minecraft:do_daylight_cycle false
gamerule minecraft:do_weather_cycle false
gamerule minecraft:do_mob_spawning false
gamerule minecraft:mob_griefing false

# Загружаем территорию будущей сцены.
forceload add -64 -32 32 32

# Основная поверхность острова.
fill -64 48 -32 28 48 32 minecraft:grass_block

# Нижние слои земли.
fill -64 47 -32 28 47 32 minecraft:dirt
fill -60 46 -28 24 46 28 minecraft:dirt
fill -55 45 -24 19 45 24 minecraft:stone
fill -50 44 -20 14 44 20 minecraft:stone

# Дальние холмы слева.
fill -62 49 -20 -52 49 20 minecraft:dirt
fill -60 50 -18 -52 50 18 minecraft:dirt
fill -58 51 -15 -52 52 15 minecraft:dirt
fill -56 53 -12 -52 55 12 minecraft:dirt
fill -56 56 -12 -52 56 12 minecraft:grass_block

# Дальние холмы справа.
fill 10 49 -28 24 49 -16 minecraft:dirt
fill 12 50 -26 24 50 -18 minecraft:dirt
fill 15 51 -24 24 52 -20 minecraft:dirt
fill 16 53 -23 23 54 -21 minecraft:stone
fill 16 55 -23 23 55 -21 minecraft:grass_block

# Создаём русло реки.
fill -10 48 -24 -8 48 22 minecraft:air

# Песчаные берега.
fill -11 48 -24 -11 48 22 minecraft:sand
fill -7 48 -24 -7 48 22 minecraft:sand

# Вода.
fill -10 48 -24 -8 48 22 minecraft:water

# Через реку будет проходить мост.
fill -12 49 -1 -6 49 1 minecraft:oak_planks

# Переходим к постройке деревни.
schedule function one-block-plus:cinematic/intro/build_village 20t
