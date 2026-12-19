
# Copyright: OneBlock by IJAMinecraft
# https://ijaminecraft.com/map/oneblock/

execute unless entity @s[tag=ija-a4-on-load-java-processed] run oneblockplus_internal player_on_load
execute unless entity @s[tag=ija-a4-on-load-java-processed] run function ija-one-block:events/on-load_legacy
tag @s remove ija-a4-on-load-java-processed
