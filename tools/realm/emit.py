"""Writes the Divine Realm into src/main/resources. Run it after changing terrain.py (the shape of the land), land.py (what grows and runs over it) or sites.py (the places)."""
import json,os,shutil,world,nbt,sites,land,terrain
from terrain import SITES,ground,G
M=world.RES+'data/peruna/'
S=land.everything()
CENTRE=dict(world_tree=(0,0),olympus=SITES['olympus'],pyramid=(150,0),celtic=(-150,0),library=SITES['library'],perun_forest=SITES['perun'],baba_yaga=SITES['yaga'],arrival=SITES['arrival'],palace=SITES['palace'],zen=SITES['zen'])
# one owner per block, so it never matters which place the game builds first
own={}
for k in S:                                             # land comes last, so the places win
    for p in list(S[k]):
        if p in own: del S[k][p]
        else: own[p]=k
for k,v in S.items():                                   # air is only needed where it digs into the ground
    for p,q in list(v.items()):
        if q=='air' and p[1]>ground(p[0],p[2]): del v[p]
for p,q in S.pop('land').items():                        # too wide for one structure: the game only looks 8 chunks round its centre
    a,b=(min(3,max(0,(c+320)//160)) for c in(p[0],p[2])); S.setdefault(f'land_{a}{b}',{})[p]=q; CENTRE[f'land_{a}{b}']=(a*160-240,b*160-240)
W={p:q for v in S.values() for p,q in v.items()}
def at(p):
    if p in W: return W[p]
    return 'grass_block' if p[1]<=ground(p[0],p[2]) else 'air'
name=lambda st: st.split('[')[0]
def solid(p):
    n=name(at(p)); 
    if n=='air' or n.endswith('leaves'): return False
    return world.boxes(*world.parse(at(p)))==[(0,0,0,1,1,1)]
SOIL=('grass_block','dirt','moss_block','podzol','coarse_dirt','sand','mud','rooted_dirt'); ROOT=dict(sugar_cane=SOIL,bamboo=SOIL+('gravel',),wheat=('farmland',),lily_pad=('water',))
bad=[]
for v in S.values():
    for p,q in list(v.items()):
        x,y,z=p; n=name(q); below=name(at((x,y-1,z))); above=name(at((x,y+1,z)))
        if n.endswith('_fence') or n.endswith('_wall'):
            c={}
            for d,(a,b) in sites.DV.items():
                m=name(at((x+a,y,z+b))); c[d]=(m.endswith('_fence') and n.endswith('_fence')) or (m.endswith('_wall') and n.endswith('_wall')) or solid((x+a,y,z+b))
            v[p]=n+'['+','.join(f'{d}={("true" if t else "false") if n.endswith("_fence") else ("low" if t else "none")}' for d,t in c.items())+']'
        drop=(n in('lantern','soul_lantern') and (above=='air' if 'hanging=true' in q else below=='air')) or (n in('campfire','soul_campfire','candle','lily_pad') and below=='air') or (n=='hanging_roots' and above=='air') or (n in ROOT and below!=n and below not in ROOT[n])
        if drop: bad.append((p,q,below,above))
assert not bad,('nothing holds these up',bad)
for d in('structure/realm','worldgen/structure/realm'): shutil.rmtree(M+d,ignore_errors=True); os.makedirs(M+d)
def w(f,d): os.makedirs(os.path.dirname(M+f),exist_ok=True); open(M+f,'w').write(json.dumps(d,indent=2)+'\n')
size=0; count=0
for k,v in S.items():
    x0,y0,z0=[min(p[i] for p in v) for i in range(3)]; tiles={}
    for p,q in v.items(): tiles.setdefault(tuple((p[i]-(x0,y0,z0)[i])//48 for i in range(3)),{})[p]=q
    parts=[]; cx,cz=CENTRE[k]
    for i,(t,bl) in enumerate(sorted(tiles.items(),key=lambda a:(a[0][1],a[0][0],a[0][2]))):
        o=[int(min(p[a] for p in bl)) for a in range(3)]; e=[max(p[a] for p in bl) for a in range(3)]
        for a,c in((0,cx),(2,cz)): assert abs(o[a]//16-c//16)<=8 and abs(e[a]//16-c//16)<=8,(k,o,e)
        pal=[];ix={};out=[]
        for p,q in sorted(bl.items(),key=lambda a:(a[0][1],a[0][2],a[0][0])):
            if q not in ix: ix[q]=len(pal); pal.append(world.parse(q))
            out.append((p[0]-o[0],p[1]-o[1],p[2]-o[2],ix[q]))
        d=nbt.structure([e[a]-o[a]+1 for a in range(3)],pal,out); f=f'structure/realm/{k}/{i}.nbt'; os.makedirs(os.path.dirname(M+f),exist_ok=True); open(M+f,'wb').write(d); size+=len(d); count+=len(out)
        parts.append({"template":f"peruna:realm/{k}/{i}","pos":o})
    w(f'worldgen/structure/realm/{k}.json',{"type":"peruna:fixed","biomes":"#peruna:is_divine_realm","step":"surface_structures","spawn_overrides":{},"centre":[cx,G,cz],"parts":parts}); print(k,len(v),'blocks',len(parts),'parts')
ch=[(CENTRE[k][0]//16,CENTRE[k][1]//16) for k in S]; assert len(set(ch))==len(ch)
print('total',count,'blocks',size//1024,'KB')
w('worldgen/structure_set/divine_realm.json',{"structures":[{"structure":f"peruna:realm/{k}","weight":1} for k in S],"placement":{"type":"minecraft:random_spread","spacing":1,"separation":0,"salt":0}})
# --- the realm itself
V='data/data/minecraft/'; end=world.vanilla(V+'worldgen/noise_settings/end.json'); r={k:0.0 for k in end['noise_router']}; r['final_density']=terrain.density_json(); r['temperature']=terrain.temperature_json()
B=lambda n:{"type":"minecraft:block","result_state":{"Name":"minecraft:"+n,**({"Properties":{"snowy":"false"}} if n=='grass_block' else {})}}
C=lambda i,t:{"type":"minecraft:condition","if_true":i,"then_run":t}; Q=lambda *a:{"type":"minecraft:sequence","sequence":list(a)}
depth=lambda off,deep:{"type":"minecraft:stone_depth","offset":off,"add_surface_depth":deep,"secondary_depth_range":0,"surface_type":"floor"}
grad=lambda n,a,b:{"type":"minecraft:not","invert":{"type":"minecraft:vertical_gradient","random_name":"peruna:"+n,"true_at_and_below":{"absolute":a},"false_at_and_above":{"absolute":b}}}
sand={"type":"minecraft:biome","biome_is":["peruna:divine_sands"]}
hills={**sand,"biome_is":["peruna:olympian_hills"]}
rule=Q(C(hills,Q(C(grad('marble',122,136),B('calcite')),C(grad('bare_rock',111,116),B('stone')))),C(depth(0,False),Q(C(sand,B('sand')),B('grass_block'))),C(depth(3,False),Q(C(sand,B('sandstone')),B('dirt'))))
for k,v in terrain.GRIDS().items(): w(f'worldgen/density_function/realm/{k}.json',v)
w('worldgen/noise_settings/divine_realm.json',{**end,"default_block":{"Name":"minecraft:stone"},"default_fluid":{"Name":"minecraft:water","Properties":{"level":"0"}},"disable_mob_generation":False,"legacy_random_source":False,"noise":{"min_y":0,"height":256,"size_horizontal":1,"size_vertical":2},"noise_router":r,"surface_rule":rule})
d=world.vanilla(V+'dimension_type/overworld.json'); d['cloud_height']=48; w('dimension_type/divine_realm.json',d)
NEAR=dict(terrain.BIOMES.values())
P=lambda b,t:{"biome":"peruna:"+b,"parameters":{"temperature":t,"humidity":0.0,"continentalness":0.0,"erosion":0.0,"weirdness":0.0,"depth":0.0,"offset":0.0}}
w('dimension/divine_realm.json',{"type":"peruna:divine_realm","generator":{"type":"minecraft:noise","settings":"peruna:divine_realm","biome_source":{"type":"minecraft:multi_noise","biomes":[P(b,v) for b,v in NEAR.items()]+[P('forest_of_zutibor',terrain.FAR)]}}})
zu=json.load(open(M+'worldgen/biome/forest_of_zutibor.json')); me=world.vanilla(V+'worldgen/biome/meadow.json')
none={k:[] for k in me['spawners']}
PLANTS=['patch_bush','patch_grass_meadow','flower_meadow','wildflowers_meadow','patch_grass_plain','flower_plain','patch_grass_forest','patch_tall_grass_2','flower_cherry','patch_large_fern','patch_grass_taiga_2','patch_berry_common','brown_mushroom_normal','red_mushroom_normal','patch_firefly_bush_near_water']
far_order=[PLANTS.index(q[10:]) for q in zu['features'][9] if q[10:] in PLANTS]; assert far_order==sorted(far_order),'the far forest has these in another order'
herd=lambda *a:[{"type":"minecraft:"+k,"maxCount":4,"minCount":2,"weight":2} for k in a]
def biome(f,plants,animals,temperature=.6,**colours):
    """vanilla's meadow in other colours. The plants stay in the order above: two biomes that disagree on it stop the world from loading"""
    p=sorted(plants,key=PLANTS.index)
    e={**me['effects'],**{k:zu['effects'][k] for k in('sky_color','fog_color','water_color','water_fog_color')},**colours}
    w(f'worldgen/biome/{f}.json',{**me,"temperature":temperature,"has_precipitation":False,"carvers":[],"features":[[]]*9+[['minecraft:'+q for q in p]] if p else [],"spawners":{**none,"creature":herd(*animals)},"effects":e})
biome('divine_meadow',PLANTS[1:4],('sheep','rabbit'))
biome('divine_sands',[],('camel','rabbit'),2.0)
biome('olympian_hills',['patch_grass_plain','flower_plain','patch_bush'],('goat','donkey'),.8,grass_color=0xA9AE5A,foliage_color=0x7E8F45)
biome('celtic_moor',['patch_grass_meadow','flower_meadow','patch_large_fern'],('sheep','horse'),fog_color=0xC4D3D6,grass_color=0x5E9E4C,foliage_color=0x4F8A3E)
biome('zen_hills',['flower_cherry','patch_grass_plain'],('panda','rabbit'),fog_color=0xEBE3E8,grass_color=0x83B86A,foliage_color=0x6FA558,water_color=0x4C9AA0)
biome('dark_wood',['patch_large_fern','patch_grass_taiga_2','patch_berry_common','brown_mushroom_normal','red_mushroom_normal','patch_firefly_bush_near_water'],('wolf','fox','frog'),fog_color=0x77867A,sky_color=0x7C9AA8,water_color=0x4A5B3C,water_fog_color=0x1E2614,grass_color=0x4E6B3C,foliage_color=0x3F5A32)
w('tags/worldgen/biome/is_divine_realm.json',{"values":["peruna:"+b for b in NEAR]+["peruna:forest_of_zutibor"]})
print('checked')
