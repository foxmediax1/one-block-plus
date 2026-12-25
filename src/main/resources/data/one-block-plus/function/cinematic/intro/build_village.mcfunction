# --------------------------------------------------
# ДОРОГИ И ЦЕНТРАЛЬНАЯ ПЛОЩАДЬ
# --------------------------------------------------

fill -46 48 -1 -14 48 1 minecraft:gravel
fill -36 48 -5 -18 48 5 minecraft:gravel
fill -28 48 -13 -21 48 -4 minecraft:coarse_dirt
fill -28 48 5 -21 48 12 minecraft:coarse_dirt

# --------------------------------------------------
# ДОМ №1
# --------------------------------------------------

fill -44 49 -11 -34 53 -3 minecraft:oak_planks hollow

fill -44 49 -11 -44 53 -11 minecraft:oak_log
fill -34 49 -11 -34 53 -11 minecraft:oak_log
fill -44 49 -3 -44 53 -3 minecraft:oak_log
fill -34 49 -3 -34 53 -3 minecraft:oak_log

fill -45 54 -12 -33 54 -2 minecraft:spruce_planks
fill -43 55 -10 -35 55 -4 minecraft:spruce_planks
fill -43 48 -10 -35 48 -4 minecraft:spruce_planks

setblock -39 49 -3 minecraft:oak_door[facing=south,half=lower]
setblock -39 50 -3 minecraft:oak_door[facing=south,half=upper]

setblock -44 51 -7 minecraft:glass_pane
setblock -34 51 -7 minecraft:glass_pane
setblock -42 51 -3 minecraft:glass_pane
setblock -36 51 -3 minecraft:glass_pane

setblock -39 52 -7 minecraft:lantern

# --------------------------------------------------
# ДОМ №2
# --------------------------------------------------

fill -28 49 -22 -18 53 -14 minecraft:spruce_planks hollow

fill -28 49 -22 -28 53 -22 minecraft:spruce_log
fill -18 49 -22 -18 53 -22 minecraft:spruce_log
fill -28 49 -14 -28 53 -14 minecraft:spruce_log
fill -18 49 -14 -18 53 -14 minecraft:spruce_log

fill -29 54 -23 -17 54 -13 minecraft:dark_oak_planks
fill -27 55 -21 -19 55 -15 minecraft:dark_oak_planks
fill -27 48 -21 -19 48 -15 minecraft:spruce_planks

setblock -23 49 -14 minecraft:oak_door[facing=south,half=lower]
setblock -23 50 -14 minecraft:oak_door[facing=south,half=upper]

setblock -28 51 -18 minecraft:glass_pane
setblock -18 51 -18 minecraft:glass_pane

setblock -23 52 -18 minecraft:lantern

# --------------------------------------------------
# ДОМ №3
# --------------------------------------------------

fill -28 49 8 -18 53 16 minecraft:oak_planks hollow

fill -28 49 8 -28 53 8 minecraft:oak_log
fill -18 49 8 -18 53 8 minecraft:oak_log
fill -28 49 16 -28 53 16 minecraft:oak_log
fill -18 49 16 -18 53 16 minecraft:oak_log

fill -29 54 7 -17 54 17 minecraft:spruce_planks
fill -27 55 9 -19 55 15 minecraft:spruce_planks
fill -27 48 9 -19 48 15 minecraft:oak_planks

setblock -23 49 8 minecraft:oak_door[facing=north,half=lower]
setblock -23 50 8 minecraft:oak_door[facing=north,half=upper]

setblock -28 51 12 minecraft:glass_pane
setblock -18 51 12 minecraft:glass_pane

setblock -23 52 12 minecraft:lantern

# --------------------------------------------------
# КОЛОДЕЦ
# --------------------------------------------------

fill -33 49 1 -29 50 5 minecraft:cobblestone hollow

setblock -31 49 3 minecraft:water

fill -34 51 0 -28 51 6 minecraft:oak_fence

# --------------------------------------------------
# ЦЕНТРАЛЬНЫЙ КОЛОКОЛ
# --------------------------------------------------

setblock -22 49 3 minecraft:bell

# --------------------------------------------------
# ОСВЕЩЕНИЕ
# --------------------------------------------------

fill -36 49 3 -36 51 3 minecraft:oak_fence
setblock -36 52 3 minecraft:lantern

fill -18 49 3 -18 51 3 minecraft:oak_fence
setblock -18 52 3 minecraft:lantern

# --------------------------------------------------
# ПЕРЕХОД К ФЕРМАМ И САДАМ
# --------------------------------------------------

schedule function one-block-plus:cinematic/intro/build_gardens_in_dimension 20t replace