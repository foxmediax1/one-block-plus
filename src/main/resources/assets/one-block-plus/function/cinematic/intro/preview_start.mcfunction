
scoreboard objectives add oneblockplus-intro-state dummy

execute if score #intro oneblockplus-intro-state matches 1.. run tellraw @s {"text":"Сцена уже была подготовлена в этом мире.","color":"yellow"}

execute unless score #intro oneblockplus-intro-state matches 1.. run function one-block-plus:cinematic/intro/build_landscape
