# Эффект перед разрушением.
particle minecraft:portal -23 54 -18 1.5 1.0 1.5 0.2 80 force
particle minecraft:large_smoke -23 54 -18 1.0 0.8 1.0 0.04 65 force

playsound minecraft:entity.enderman.teleport master @a -23 54 -18 1.8 0.6
playsound minecraft:entity.generic.explode master @a -23 54 -18 1.2 0.8

# Разрушение крыши второго дома.
fill -29 54 -23 -17 55 -13 minecraft:air replace minecraft:dark_oak_planks

# Повреждение боковой стены.
fill -28 51 -22 -28 53 -14 minecraft:air replace minecraft:spruce_planks