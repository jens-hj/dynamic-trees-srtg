"""Build DT tree packs and resource references from the local SRTG dependency."""
import json, sys, zipfile, statistics
from pathlib import Path
from PIL import Image, ImageDraw

out=Path(sys.argv[2])
jar=zipfile.ZipFile(sys.argv[1])
ns='dynamictrees_srtg'
lang={}
trees=f'trees/{ns}'
assets=f'assets/{ns}'
loot=f'data/{ns}/loot_table'
def save(path,data):
    f=out/(path+'.json')
    f.parent.mkdir(parents=True,exist_ok=True)
    f.write_text(json.dumps(data,indent=2)+'\n')

def drop(name,fn=None,chance=None):
    item={'type':'minecraft:item','name':name}
    if fn: item['functions']=[{'function':'dynamictrees:'+fn}]
    if chance: item['conditions']=[{'condition':'minecraft:random_chance','chance':chance}]
    return {'rolls':1,'entries':[item]}

for path in sorted(jar.namelist()):
    if not path.startswith('tree_library/') or not path.endswith('.json'): continue
    t=json.loads(jar.read(path))
    name=t['species']
    if name=='saguaro':continue
    key=ns+':'+name
    variants=t['variants']
    palette=variants[0]['palette']
    wood=next(p.split(':')[1].split('_branch')[0] for p in palette if '_branch' in p)
    leaf=next(p.split('[')[0] for p in palette if '_foliage' in p)
    family='birch' if wood in ('pale_oak','poplar') else wood
    log='minecraft:'+family+'_log'
    height=statistics.median(max(v['blocks'][1::4])+1 for v in variants)
    conifer=any(x in name for x in ('pine','spruce','fir','redwood','larch','deodar','sugi','cypress'))
    palm='palm' in name
    stripped='minecraft:stripped_'+family+'_log'
    save(f'{trees}/families/{name}',dict(common_species=key,common_leaves=key,primitive_log=log,primitive_stripped_log=stripped,max_branch_radius=8))
    save(f'{trees}/leaves_properties/{name}',dict(primitive_leaves=leaf))
    spec=dict(family=key,leaves_properties=key,primitive_sapling='terraintool:'+name+'_sapling',
              signal_energy=float(max(5,min(48,height*1.25))),growth_rate=0.9,tapering=0.24 if conifer else 0.32,
              lowest_branch_height=max(1,int(height*(.65 if palm else .23))),up_probability=4 if conifer or palm else 2,
              climate_tolerance=1.0,acceptable_soils=['dirt_like','sand_like'] if palm or 'mangrove' in name else ['dirt_like'])
    if conifer:spec['growth_logic_kit']='dynamictrees:conifer'
    if palm:spec['growth_logic_kit']='dynamictrees:palm'
    save(f'{trees}/species/{name}',spec)
    bark='minecraft:block/'+family+'_log'
    model=ns+':block/'+name
    leaves=json.loads(jar.read('assets/terraintool/blockstates/'+leaf.split(':')[1]+'.json'))
    variants=list(leaves.get('variants',{}).values())
    models=[x for a in variants for x in (a if isinstance(a,list) else [a])]
    assert models,leaf
    texture=json.loads(jar.read('assets/terraintool/models/'+models[0]['model'].split(':')[1]+'.json'))['textures']
    texture=texture.get('particle',next(iter(texture.values())))
    save(f'{assets}/models/block/{name}_branch',dict(loader='dynamictrees:branch',textures=dict(bark=bark,rings=bark+'_top')))
    inside='minecraft:block/stripped_'+family+'_log'
    save(f'{assets}/models/block/stripped_{name}_branch',dict(loader='dynamictrees:branch',textures=dict(bark=inside,rings=inside+'_top')))
    save(f'{assets}/blockstates/stripped_{name}_branch',{'variants':{'':dict(model=ns+':block/stripped_'+name+'_branch')}})
    save(f'{assets}/models/item/stripped_{name}_branch',dict(parent=inside))
    save(f'{loot}/trees/branches/stripped_{name}',dict(type='minecraft:block',pools=[drop(stripped,'multiply_logs_count'),drop('minecraft:stick','multiply_sticks_count')]))
    save(f'{assets}/models/block/{name}_sapling',dict(parent='dynamictrees:block/smartmodel/sapling',render_type='minecraft:cutout_mipped',textures=dict(leaves=texture,log=bark)))
    for kind in ['branch','leaves','sapling']:
        save(f'{assets}/blockstates/{name}_{kind}',{'variants':{'':models if kind=='leaves' else dict(model=model+'_'+kind)}})
        lang[f'block.{ns}.{name}_{kind}']=t['name']+' '+kind.title()
    save(f'{assets}/models/item/{name}_branch',dict(parent=bark))
    save(f'{assets}/models/item/{name}_seed',dict(parent='minecraft:item/generated',textures={'layer0':ns+':item/'+name+'_seed'}))
    img=Image.new('RGBA',(16,16))
    pen=ImageDraw.Draw(img)
    pen.ellipse((4,6,11,14),fill='#b37738',outline='#512e19')
    pen.line((6,9,6,11),fill='#fed788')
    pen.polygon([(7,7),(9,3),(14,2),(12,6)],fill='#669536')
    dest=out/assets/'textures/item'/f'{name}_seed.png'
    dest.parent.mkdir(parents=True,exist_ok=True)
    img.save(dest)
    lang[f'item.{ns}.{name}_seed']=t['name']+' Seed'
    for kind,pools in [('branches',[drop(log,'multiply_logs_count'),drop('minecraft:stick','multiply_sticks_count')]),('leaves',[drop(key+'_seed',chance=.035)]),('voluntary',[drop(key+'_seed')])]:
        save(f'{loot}/trees/{kind}/{name}',dict(type='minecraft:block',pools=pools))
    save(f'{loot}/blocks/{name}_leaves',dict(type='minecraft:block',pools=[drop(key+'_seed',chance=.035)]))
assert len(lang)==240
save(assets+'/lang/en_us',lang)

for soil in ('grass','dirt','coarse_dirt','sand','red_sand','podzol','mud','moss'):
    name=soil+'_layer'
    soil_type='sand_like' if 'sand' in soil else 'dirt_like'
    save(f'{trees}/soil_properties/{name}',dict(primitive_soil='terraintool:'+name,acceptable_soils=[soil_type]))
    model={'grass':'grass_block','moss':'moss_block'}.get(soil,soil)
    save(f'{assets}/blockstates/rooty_{name}',dict(multipart=[
        dict(apply=dict(model='minecraft:block/'+model)),
        dict(apply=dict(model='dynamictrees:block/roots'))]))
