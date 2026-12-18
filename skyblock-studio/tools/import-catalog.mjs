import fs from 'node:fs';
import path from 'node:path';
const root=path.resolve(process.argv[2] || '..');
const rows=JSON.parse(fs.readFileSync(path.join(root,'dist/catalog.json'),'utf8'));
const api=new Map(JSON.parse(fs.readFileSync(path.join(root,'sources/hypixel-items.json'),'utf8')).items.map(i=>[i.id,i]));
const tiers={COMMON:'white',UNCOMMON:'green',RARE:'blue',EPIC:'dark_purple',LEGENDARY:'gold',MYTHIC:'light_purple',DIVINE:'aqua',SPECIAL:'red',VERY_SPECIAL:'red'};
const looks=new Map();
for(const row of rows) {
    if(looks.has(row.id))continue;
    const key=row.id.toLowerCase().replace(/[^a-z0-9_./-]/g,'_');
    const file=path.join(root,'build/datapack/data/studio/function/catalog',key+'.mcfunction');
    const raw=fs.readFileSync(file,'utf8').split('item set value ')[1];
    let source=JSON.parse(raw);
    if(source.components['minecraft:custom_data'].studio_id!==row.id){
        // The previous exporter mapped both LOG:2 and LOG_2 to log_2.mcfunction.
        const material={LOG_2:'acacia_log',LEAVES_2:'acacia_leaves'}[row.id];
        if(!material)throw new Error('Missing material for '+row.id);
        source={id:'minecraft:'+material,components:{}};
    }
    const c=source.components;
    const profile=c['minecraft:profile'];
    if(profile && typeof profile.id==='string'){
        const bytes=Buffer.from(profile.id.replaceAll('-',''),'hex');
        profile.id=[0,4,8,12].map(offset=>bytes.readInt32BE(offset));
        profile.name='StudioProp';
    }
    c['minecraft:custom_data']={id:row.id};
    delete c['minecraft:lore'];
    const a=api.get(row.id);
    c['minecraft:custom_name']={text:row.name,italic:false,color:tiers[a?.tier]||'white'};
    const appearance=row.appearance.startsWith('vanilla material')?'Base material':row.appearance.includes('head')?'Head texture':row.appearance.includes('official')?'Pack model':'Vanilla model';
    looks.set(row.id,{id:row.id,name:row.name,material:source.id,appearance,components:c});
}
const out=new URL('../src/main/resources/studio-catalog.json',import.meta.url);
fs.writeFileSync(out,JSON.stringify([...looks.values()]));
console.log(looks.size+' distinct looks');
