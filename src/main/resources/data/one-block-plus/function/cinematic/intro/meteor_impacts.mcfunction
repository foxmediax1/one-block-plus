# Вспышка первого удара.
particle minecraft:explosion_emitter -39 50 -7 0 0 0 0 1 force
particle minecraft:flame -39 50 -7 1.4 0.9 1.4 0.08 100 force
particle minecraft:large_smoke -39 50 -7 1.1 0.8 1.1 0.04 70 force

playsound minecraft:entity.generic.explode master @a -39 50 -7 2.0 0.75

# Повреждение крыши первого дома.
fill -45 54 -12 -33 55 -2 minecraft:air replace minecraft:spruce_planks
fill -44 51 -11 -44 53 -3 minecraft:air replace minecraft:oak_planks

# Второй удар.
particle minecraft:explosion_emitter -23 50 12 0 0 0 0 1 force
particle minecraft:flame -23 50 12 1.4 0.9 1.4 0.08 100 force
particle minecraft:large_smoke -23 50 12 1.1 0.8 1.1 0.04 70 force

playsound minecraft:entity.generic.explode master @a -23 50 12 2.0 0.7

# Третий удар возле рынка.
particle minecraft:explosion_emitter -15 50 -9 0 0 0 0 1 force
particle minecraft:flame -15 50 -9 1.3 0.9 1.3 0.08 90 force
particle minecraft:large_smoke -15 50 -9 1.0 0.8 1.0 0.04 60 force

playsound minecraft:entity.generic.explode master @a -15 50 -9 1.8 0.7