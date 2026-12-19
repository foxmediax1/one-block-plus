
# Copyright: OneBlock by IJAMinecraft
# https://ijaminecraft.com/map/oneblock/

execute as @a[tag=!ija-a4-joined] at @s run function ija-one-block:events/on-load
scoreboard players add @a ija-a4-first-join-since-reload 0
execute as @a[scores={ija-a4-first-join-since-reload=0}] run function ija-one-block:events/on-join
execute as @a[scores={ija-a4-left-game=1..}] run function ija-one-block:events/on-join
execute as @a[scores={ija-a4-trigger=1..}] at @s run oneblockplus_internal player_trigger
execute as @e[tag=ija-a4-block] at @s run function ija-one-block:infinite-block/manager

oneblockplus_internal player_death_tick

effect give @a[scores={ija-a4-tempdeath=1..}] minecraft:resistance 7 4 true

execute positioned .5 60.5 .5 if block ~ ~ ~ minecraft:air unless entity @e[tag=ija-a4-block] run function ija-one-block:infinite-block/create
