# Первый метеорит — первый дом.
summon minecraft:falling_block -39 83 -7 {BlockState:{Name:"minecraft:magma_block"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_one"]}
summon minecraft:falling_block -40 83 -7 {BlockState:{Name:"minecraft:blackstone"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_one"]}
summon minecraft:falling_block -38 83 -7 {BlockState:{Name:"minecraft:netherrack"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_one"]}
summon minecraft:falling_block -39 83 -8 {BlockState:{Name:"minecraft:basalt"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_one"]}
summon minecraft:falling_block -39 84 -6 {BlockState:{Name:"minecraft:magma_block"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_one"]}

# Начальные огненные вспышки.
particle minecraft:flame -39 83 -7 0.8 0.5 0.8 0.06 45 force
particle minecraft:large_smoke -39 83 -7 0.5 0.5 0.5 0.04 25 force

playsound minecraft:entity.blaze.shoot master @a -39 83 -7 2.0 0.45

# Запускаем след метеорита.
schedule function one-block-plus:cinematic/intro/meteor_trail 2t replace

# Первый удар через 28 тиков.
schedule function one-block-plus:cinematic/intro/meteor_impacts 28t replace

# Второй метеорит появляется через 30 тиков.
schedule function one-block-plus:cinematic/intro/meteor_shower_mid 30t replace