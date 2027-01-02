# --------------------------------------------------
# ПОЯВЛЕНИЕ ОДИНОЧНОГО БЛОКА В ОСНОВНОМ МИРЕ
# --------------------------------------------------

# Визуальный блок создаётся через CinematicOneBlockAnimationManager.

playsound minecraft:block.beacon.activate master @a 0.5 61.5 0.5 1.0 0.7

particle minecraft:end_rod 0.5 61.5 0.5 0.9 0.9 0.9 0.025 80 force
particle minecraft:enchant 0.5 61.5 0.5 1.2 1.2 1.2 0.15 120 force
particle minecraft:portal 0.5 61.5 0.5 1.0 1.0 1.0 0.2 80 force

# Через 180 тиков создаём вторую вспышку.
schedule function one-block-plus:cinematic/intro/reveal_one_block_pulse 180t replace
