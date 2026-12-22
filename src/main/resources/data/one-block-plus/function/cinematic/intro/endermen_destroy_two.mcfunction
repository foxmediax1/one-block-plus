# Эффекты разрушения третьего дома.
particle minecraft:portal -23 54 12 1.5 1.0 1.5 0.2 80 force
particle minecraft:large_smoke -23 54 12 1.0 0.8 1.0 0.04 65 force

playsound minecraft:entity.enderman.teleport master @a -23 54 12 1.8 0.6
playsound minecraft:entity.generic.explode master @a -23 54 12 1.2 0.8

# Разрушение крыши третьего дома.
fill -29 54 7 -17 55 17 minecraft:air replace minecraft:spruce_planks

# Разрушение рыночных навесов.
fill -17 52 -11 -13 52 -7 minecraft:air replace minecraft:red_wool
fill -17 52 7 -13 52 11 minecraft:air replace minecraft:white_wool

# Повреждение крыши павильона.
fill 2 53 10 8 53 16 minecraft:air replace minecraft:spruce_slab

# Финальные частицы.
particle minecraft:large_smoke -16 53 8 1.5 1.0 1.5 0.04 80 force
particle minecraft:portal -16 53 8 1.5 1.0 1.5 0.2 70 force

playsound minecraft:entity.generic.explode master @a -16 50 8 1.5 0.7