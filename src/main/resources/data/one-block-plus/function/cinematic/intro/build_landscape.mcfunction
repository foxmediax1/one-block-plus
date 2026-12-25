# --------------------------------------------------
# НАЧАЛО ПОСТРОЕНИЯ ОСТРОВА
# --------------------------------------------------

summon minecraft:marker 0 49 0 {Tags:["oneblockplus_intro_built"]}

time set 1000
weather clear

gamerule minecraft:advance_time false
gamerule minecraft:advance_weather false
gamerule minecraft:spawn_mobs false
gamerule minecraft:mob_griefing false

forceload add -64 -32 32 32

# --------------------------------------------------
# КАМЕННОЕ ОСНОВАНИЕ
# --------------------------------------------------

fill -52 36 -22 20 45 22 minecraft:stone
fill -46 36 -28 14 45 28 minecraft:stone
fill -58 40 -16 26 45 16 minecraft:stone

# --------------------------------------------------
# СЛОЙ ЗЕМЛИ
# --------------------------------------------------

fill -52 46 -22 20 47 22 minecraft:dirt
fill -46 46 -28 14 47 22 minecraft:dirt
fill -58 46 -16 26 47 16 minecraft:dirt

# --------------------------------------------------
# ТРАВЯНОЙ ПОКРОВ
# --------------------------------------------------

fill -52 48 -22 20 48 22 minecraft:grass_block
fill -46 48 -28 14 48 28 minecraft:grass_block
fill -58 48 -16 26 48 16 minecraft:grass_block

# --------------------------------------------------
# ВОДНАЯ ЗОНА
# --------------------------------------------------

fill -12 48 -20 -12 48 20 minecraft:stone_bricks
fill -6 48 -20 -6 48 20 minecraft:stone_bricks
fill -11 48 -19 -7 48 19 minecraft:water

# --------------------------------------------------
# МОСТ
# --------------------------------------------------

fill -14 48 -2 -4 48 2 minecraft:oak_planks

fill -14 49 -2 -14 50 2 minecraft:oak_fence
fill -4 49 -2 -4 50 2 minecraft:oak_fence

# --------------------------------------------------
# ДОПОЛНИТЕЛЬНЫЕ ТРАВЯНЫЕ ПЛОЩАДКИ
# --------------------------------------------------

fill -49 49 -20 -45 50 -16 minecraft:grass_block
fill -41 49 17 -38 51 20 minecraft:grass_block
fill 8 49 17 11 50 20 minecraft:grass_block

# --------------------------------------------------
# ФОРМИРОВАНИЕ ЕСТЕСТВЕННОГО КОНТУРА ОСТРОВА
# --------------------------------------------------

function one-block-plus:cinematic/intro/build_cliffs

# --------------------------------------------------
# НАЧАЛО СТРОИТЕЛЬСТВА ДЕРЕВНИ
# --------------------------------------------------

schedule function one-block-plus:cinematic/intro/build_village_in_dimension 20t replace