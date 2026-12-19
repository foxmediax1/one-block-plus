
# Copyright: OneBlock by IJAMinecraft
# https://ijaminecraft.com/map/oneblock/

execute unless entity @s[tag=ija-a4-on-join-java-processed] run oneblockplus_internal player_on_join
execute unless entity @s[tag=ija-a4-on-join-java-processed] run function ija-one-block:events/on-join_legacy
tag @s remove ija-a4-on-join-java-processed
