// Generates the narrowly scoped Creative placement helper for a vanilla or Paper host.
import fs from 'node:fs';
import path from 'node:path';
const root=process.argv[2];
function file(name, text){const loc=path.join(root,name);fs.mkdirSync(path.dirname(loc),{recursive:true});fs.writeFileSync(loc,text);}
function fn(name, lines){file('data/sbs/function/'+name+'.mcfunction',lines.join('\n')+'\n');}
file('pack.mcmeta',JSON.stringify({pack:{description:'SkyBlock Studio 0.3.0 - Creative crew tools',min_format:[107,1],max_format:[107,1]}}));
for(const event of ['tick','load'])file('data/minecraft/tags/function/'+event+'.json',JSON.stringify({values:['sbs:'+event]}));
fn('load',['scoreboard objectives add sbs_actor trigger','scoreboard objectives add sbs_delete trigger','scoreboard objectives add sbs_place trigger','scoreboard objectives add sbs_value dummy']);
fn('tick',[
 'execute as @a[scores={sbs_place=1..}] at @s run function sbs:request',
 'scoreboard players enable @a[gamemode=creative,tag=sbs.editor] sbs_place',
 ...['sbs_actor','sbs_delete'].flatMap(obj=>[
   'execute as @a[gamemode=creative,tag=sbs.editor,scores={'+obj+'=1..36}] at @s run function sbs:request/'+obj,
   'scoreboard players set @a[scores={'+obj+'=1..}] '+obj+' 0',
   'scoreboard players enable @a[gamemode=creative,tag=sbs.editor] '+obj
 ])
]);
fn('request',[
 'execute if entity @s[gamemode=creative,tag=sbs.editor,scores={sbs_place=1..36}] run function sbs:slot',
 'scoreboard players set @s sbs_place 0'
]);
const lookup=[];
for(let i=0;i<36;i++){
 const slot=i<9?'hotbar.'+i:'inventory.'+(i-9);
 lookup.push('execute if score @s sbs_place matches '+(i+1)+' if items entity @s '+slot+' *[minecraft:custom_data~{sbs_staging:1b}] run function sbs:take/'+i);
 fn('take/'+i,[
 'data remove storage sbs:temp item',
 'data modify storage sbs:temp item set from entity @s Inventory[{Slot:'+i+'b}]',
 'execute if data storage sbs:temp item.components."minecraft:custom_data".sbs_staging run function sbs:place',
 'execute if score #placed sbs_value matches 1 run item replace entity @s '+slot+' with minecraft:air',
 'execute if score #placed sbs_value matches 1 run tellraw @s {"text":"Studio prop placed.","color":"green"}',
 'data remove storage sbs:temp item'
 ]);
}
fn('slot',['scoreboard players set #placed sbs_value 0',...lookup]);
fn('place',[
 'execute store result score #size sbs_value run data get storage sbs:temp item.components."minecraft:custom_data".sbs_size 1000',
 'execute store result score #yaw sbs_value run data get storage sbs:temp item.components."minecraft:custom_data".sbs_yaw 1000',
 'data remove storage sbs:temp item.Slot',
 ...['sbs_size','sbs_yaw','sbs_staging'].map(k=>'data remove storage sbs:temp item.components."minecraft:custom_data".'+k),
 'execute if score #size sbs_value matches 100..8000 if score #yaw sbs_value matches -360000..360000 positioned ~ ~1 ~ summon minecraft:item_display run function sbs:configure'
]);
fn('configure',[
 'tag @s add sbs.prop',
 'data merge entity @s {item_display:"fixed",transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[1f,1f,1f]}}',
 'execute store success score #placed sbs_value run data modify entity @s item set from storage sbs:temp item',
 ...[0,1,2].map(n=>'execute store result entity @s transformation.scale['+n+'] float 0.001 run scoreboard players get #size sbs_value'),
 'execute store result entity @s Rotation[0] float 0.001 run scoreboard players get #yaw sbs_value',
 'execute unless score #placed sbs_value matches 1 run kill @s'
]);

// Scene requests come from an editor's Creative slot. Only allowlisted mannequin
// fields reach the entity. UUID selector parameters are cast to integers first.
for(const objective of ['sbs_actor','sbs_delete']){
 const key=objective==='sbs_actor'?'sbs_actor':'sbs_target';
 const route=[];
 for(let i=0;i<36;i++){
  const slot=i<9?'hotbar.'+i:'inventory.'+(i-9);
  route.push('execute if score @s '+objective+' matches '+(i+1)+' run function sbs:crew/'+objective+'/'+i);
  fn('crew/'+objective+'/'+i,[
   'data remove storage sbs:crew ticket',
   'data modify storage sbs:crew ticket set from entity @s Inventory[{Slot:'+i+'b,id:"minecraft:paper"}].components."minecraft:custom_data"',
   'execute unless data storage sbs:crew ticket.'+key+' run return 0',
   'item replace entity @s '+slot+' with air',
   'function sbs:crew/'+(objective==='sbs_actor'?'actor':'delete'),
   'data remove storage sbs:crew ticket'
  ]);
 }
 fn('request/'+objective,route);
}
const fields=['profile','CustomName','CustomNameVisible','description','hide_description','hidden_layers','pose','NoGravity','immovable','Invulnerable','Glowing','Rotation','equipment'];
fn('crew/actor',[
 'data modify storage sbs:crew actor set value {Tags:["sbs.actor"],attributes:[{id:"minecraft:scale",base:1d}]}',
 ...fields.map(f=>'data modify storage sbs:crew actor.'+f+' set from storage sbs:crew ticket.sbs_actor.'+f),
 'scoreboard players set #scale sbs_value 1000',
 'execute store result score #scale sbs_value run data get storage sbs:crew ticket.sbs_actor.attributes[{id:"minecraft:scale"}].base 1000',
 'execute if score #scale sbs_value matches 100..8000 store result storage sbs:crew actor.attributes[0].base double 0.001 run scoreboard players get #scale sbs_value',
 'execute summon minecraft:mannequin run function sbs:crew/dress',
 'data remove storage sbs:crew actor',
 'tellraw @s {"text":"Studio player placed.","color":"green"}'
]);
fn('crew/dress',[
 'data modify entity @s {} merge from storage sbs:crew actor',
 'execute if data storage sbs:crew ticket{sbs_sit:1b} at @s run function sbs:crew/sit'
]);
fn('crew/sit',[
 'summon minecraft:armor_stand ~ ~ ~ {Tags:["sbs.seat","sbs.new_seat"],Invisible:1b,Marker:1b,NoGravity:1b,Invulnerable:1b}',
 'ride @s mount @e[type=armor_stand,tag=sbs.new_seat,distance=..0.01,limit=1,sort=nearest]',
 'execute on vehicle run tag @s remove sbs.new_seat'
]);
fn('crew/delete',[
 'execute unless data storage sbs:crew ticket.sbs_target[3] run return 0',
 ...['a','b','c','d'].map((field,i)=>'execute store result storage sbs:crew uuid.'+field+' int 1 run data get storage sbs:crew ticket.sbs_target['+i+']'),
 'scoreboard players set #removed sbs_value 0',
 'function sbs:crew/selected with storage sbs:crew uuid',
 'execute if score #removed sbs_value matches 1 run tellraw @s {"text":"Studio object deleted.","color":"green"}',
 'execute unless score #removed sbs_value matches 1 run tellraw @s {"text":"Select a Studio-tagged actor or prop within 32 blocks.","color":"yellow"}'
]);
const uuid='nbt={UUID:[I;$(a),$(b),$(c),$(d)]},distance=..32,limit=1';
fn('crew/selected',[
 '$execute as @e[type=mannequin,tag=sbs.actor,'+uuid+'] on vehicle if entity @s[type=armor_stand,tag=sbs.seat] run kill @s',
 ...[['mannequin','sbs.actor'],['item_display','sbs.prop'],['text_display','sbs.prop']].map(([type,tag])=>
 '$execute as @e[type='+type+',tag='+tag+','+uuid+'] store success score #removed sbs_value run kill @s')
]);

