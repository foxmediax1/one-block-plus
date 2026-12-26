# --------------------------------------------------
# СТАНДАРТНАЯ РАВНИННАЯ ДЕРЕВНЯ MINECRAFT
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# Размещаем штатную деревню на травяной поверхности Y=48.
place structure minecraft:village_plains -18 49 0

tellraw @a {"text":"One Block+: стандартные дома, дороги и постройки деревни созданы.","color":"green"}