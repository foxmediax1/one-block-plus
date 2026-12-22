# Третий метеорит — третий дом.
summon minecraft:falling_block -23 85 12 {BlockState:{Name:"minecraft:magma_block"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_three"]}
summon minecraft:falling_block -24 85 12 {BlockState:{Name:"minecraft:blackstone"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_three"]}
summon minecraft:falling_block -22 85 12 {BlockState:{Name:"minecraft:netherrack"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_three"]}
summon minecraft:falling_block -23 85 11 {BlockState:{Name:"minecraft:basalt"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_three"]}
summon minecraft:falling_block -23 86 13 {BlockState:{Name:"minecraft:magma_block"},Time:1,DropItem:0b,CancelDrop:1b,Motion:[0.0d,-0.75d,0.0d],Tags:["oneblockplus_intro_meteor","oneblockplus_meteor_three"]}

particle minecraft:flame -23 85 12 0.8 0.5 0.8 0.06 45 force
particle minecraft:large_smoke -23 85 12 0.5 0.5 0.5 0.04 25 force

playsound minecraft:entity.blaze.shoot master @a -23 85 12 2.0 0.45

schedule function one-block-plus:cinematic/intro/meteor_trail 2t replace

schedule function one-block-plus:cinematic/intro/meteor_impact_three 30t replace