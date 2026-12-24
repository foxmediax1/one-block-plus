# Создаём одинокий парящий блок травы.
setblock 64 180 0 minecraft:grass_block

# Звук активации последнего блока.
playsound minecraft:block.beacon.activate master @a 64.5 180.5 0.5 1.0 0.7

# Первая вспышка.
particle minecraft:end_rod 64.5 180.5 0.5 0.9 0.9 0.9 0.025 80 force

# Магические частицы вокруг блока.
particle minecraft:enchant 64.5 180.5 0.5 1.2 1.2 1.2 0.15 120 force

# Через 180 тиков создаём вторую вспышку.
schedule function one-block-plus:cinematic/intro/reveal_one_block_pulse 180t replace