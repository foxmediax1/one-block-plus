# Первый метеорит.
particle minecraft:flame -39 86 -7 0.35 0.35 0.35 0.04 65 force
particle minecraft:large_smoke -39 86 -7 0.35 0.35 0.35 0.02 35 force
playsound minecraft:entity.blaze.shoot master @a -39 86 -7 1.4 0.65

# Второй метеорит.
particle minecraft:flame -23 88 12 0.4 0.4 0.4 0.04 65 force
particle minecraft:large_smoke -23 88 12 0.35 0.35 0.35 0.02 35 force
playsound minecraft:entity.blaze.shoot master @a -23 88 12 1.3 0.7

# Третий метеорит.
particle minecraft:flame -15 83 -9 0.4 0.4 0.4 0.04 65 force
particle minecraft:large_smoke -15 83 -9 0.35 0.35 0.35 0.02 35 force

# Следующий этап падения.
schedule function one-block-plus:cinematic/intro/meteor_shower_mid 4t replace