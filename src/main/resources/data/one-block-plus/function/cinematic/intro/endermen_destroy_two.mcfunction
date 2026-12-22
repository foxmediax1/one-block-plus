particle minecraft:portal -15 52 9 1.5 1.0 1.5 0.2 80 force
particle minecraft:large_smoke -15 52 9 1.0 0.8 1.0 0.04 65 force

playsound minecraft:entity.enderman.teleport master @a -15 52 9 1.8 0.6
playsound minecraft:entity.generic.explode master @a -15 52 9 1.5 0.7

# Эндермены разрушают рыночные навесы.
fill -17 52 -11 -13 52 -7 minecraft:air replace minecraft:red_wool
fill -17 52 7 -13 52 11 minecraft:air replace minecraft:white_wool

# Разрушают опоры павильона.
fill 3 49 11 3 52 11 minecraft:air replace minecraft:oak_fence
fill 7 49 11 7 52 11 minecraft:air replace minecraft:oak_fence
fill 3 49 15 3 52 15 minecraft:air replace minecraft:oak_fence
fill 7 49 15 7 52 15 minecraft:air replace minecraft:oak_fence