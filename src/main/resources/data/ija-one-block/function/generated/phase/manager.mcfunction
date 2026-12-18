execute if entity @s[tag=ija-a4-java-managed] run oneblockplus_internal phase
execute unless entity @s[tag=ija-a4-phase-java-processed] run function ija-one-block:generated/phase/manager_legacy
tag @s remove ija-a4-phase-java-processed