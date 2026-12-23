# Результат размещения структуры.
scoreboard objectives add obpcine dummy

scoreboard players set #place obpcine 0

execute store success score #place obpcine run place structure minecraft:village_plains -18 64 0

# Если размещение прошло успешно, создаём центральную метку деревни.
execute if score #place obpcine matches 1 positioned -18 0 0 positioned over motion_blocking_no_leaves run summon minecraft:marker ~ ~ ~ {Tags:["oneblockplus_village_anchor","oneblockplus_cinematic_world_ready"]}

# Сообщения о результате.
execute if score #place obpcine matches 1 run tellraw @a {"text":"One Block+: стандартная деревня успешно сгенерирована.","color":"green"}

execute unless score #place obpcine matches 1 run tellraw @a {"text":"One Block+: не удалось разместить стандартную деревню. Проверь latest.log.","color":"red"}