# --------------------------------------------------
# ФИНАЛЬНАЯ МОЛНИЯ
# --------------------------------------------------

# Мощный поток частиц вокруг одиночного блока.
particle minecraft:end_rod 64.5 180.5 0.5 0.8 0.8 0.8 0.035 96 force

particle minecraft:enchant 64.5 180.5 0.5 1.0 1.0 1.0 0.025 64 force

particle minecraft:portal 64.5 180.5 0.5 1.0 1.0 1.0 0.2 80 force

particle minecraft:electric_spark 64.5 180.5 0.5 0.9 0.9 0.9 0.15 60 force

# Звуковое оформление.
playsound minecraft:block.beacon.activate master @a 64.5 180.5 0.5 1.0 1.2

playsound minecraft:entity.lightning_bolt.thunder master @a 64.5 180.5 0.5 2.0 0.7

# Камера в последнем кадре находится около
# координат 52 176 -18.
# Молния появляется рядом с камерой.
summon minecraft:lightning_bolt 53 176 -18