# --------------------------------------------------
# ФИНАЛЬНАЯ МОЛНИЯ В ОСНОВНОМ МИРЕ
# --------------------------------------------------

particle minecraft:end_rod 0.5 61.5 0.5 0.8 0.8 0.8 0.035 96 force
particle minecraft:enchant 0.5 61.5 0.5 1.0 1.0 1.0 0.025 64 force
particle minecraft:portal 0.5 61.5 0.5 1.0 1.0 1.0 0.2 80 force
particle minecraft:electric_spark 0.5 61.5 0.5 0.9 0.9 0.9 0.15 60 force

playsound minecraft:block.beacon.activate master @a 0.5 61.5 0.5 1.0 1.2
playsound minecraft:entity.lightning_bolt.thunder master @a 3 64 -5 2.0 0.7

# Молния появляется рядом со стартовым блоком.
summon minecraft:lightning_bolt 3 64 -5
