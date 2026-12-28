execute unless entity @a run schedule function qa:probe 1s
execute at @a run fill ~-3 ~-1 ~-3 ~3 ~-1 ~3 minecraft:stone
execute at @a run setblock ~1 ~ ~ minecraft:campfire
execute at @a run setblock ~-1 ~ ~ minecraft:soul_campfire
execute at @a run setblock ~ ~ ~1 minecraft:torch
execute at @a run setblock ~ ~ ~-1 minecraft:soul_torch
execute at @a run setblock ~2 ~ ~2 minecraft:stone
execute at @a run setblock ~1 ~ ~2 minecraft:wall_torch[facing=west]
execute at @a run setblock ~2 ~ ~1 minecraft:soul_wall_torch[facing=north]
execute if entity @a run say Ambience test ready
