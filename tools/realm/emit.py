"""Writes the Divine Realm into src/main/resources. Run it after changing terrain.py (the land) or sites.py (the places)."""
import json,os,shutil,world,nbt,sites,terrain
from terrain import SITES,ground,G
M=world.RES+'data/peruna/'
S={k:f() for k,f in sites.ALL.items()}
CENTRE=dict(world_tree=(0,0),olympus=SITES['olympus'],pyramid=(150,0),celtic=(-150,0),library=SITES['library'],perun_forest=SITES['perun'],baba_yaga=SITES['yaga'],arrival=SITES['arrival'],roads=(0,40))
# one owner per block, so it never matters which place the game builds first
own={}
for k in [q for q in S if q!='roads']+['roads']:
    for p in list(S[k]):
        if p in own: del S[k][p]
        else: own[p]=k
for k,v in S.items():                                   # air is only needed where it digs into the ground
    for p,q in list(v.items()):
        if q=='air' and p[1]>ground(p[0],p[2]): del v[p]
W={p:q for v in S.values() for p,q in v.items()}
def at(p):
    if p in W: return W[p]
    return 'grass_block' if p[1]<=ground(p[0],p[2]) else 'air'
name=lambda st: st.split('[')[0]
def solid(p):
    n=name(at(p)); 
    if n=='air' or n.endswith('leaves'): return False
    return world.boxes(*world.parse(at(p)))==[(0,0,0,1,1,1)]
bad=[]
for v in S.values():
    for p,q in list(v.items()):
        x,y,z=p; n=name(q); below=name(at((x,y-1,z))); above=name(at((x,y+1,z)))
        if n.endswith('_fence') or n.endswith('_wall'):
            c={}
            for d,(a,b) in sites.DV.items():
                m=name(at((x+a,y,z+b))); c[d]=(m.endswith('_fence') and n.endswith('_fence')) or (m.endswith('_wall') and n.endswith('_wall')) or solid((x+a,y,z+b))
            v[p]=n+'['+','.join(f'{d}={("true" if t else "false") if n.endswith("_fence") else ("low" if t else "none")}' for d,t in c.items())+']'
        drop=(n in('lantern','soul_lantern') and (above=='air' if 'hanging=true' in q else below=='air')) or (n in('campfire','soul_campfire','candle','lily_pad') and below=='air') or (n=='hanging_roots' and above=='air')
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
        o=[min(p[a] for p in bl) for a in range(3)]; e=[max(p[a] for p in bl) for a in range(3)]
        for a,c in((0,cx),(2,cz)): assert abs(o[a]//16-c//16)<=8 and abs(e[a]//16-c//16)<=8,(k,o,e)
        pal=[];ix={};out=[]
        for p,q in sorted(bl.items(),key=lambda a:(a[0][1],a[0][2],a[0][0])):
            if q not in ix: ix[q]=len(pal); pal.append(world.parse(q))
            out.append((p[0]-o[0],p[1]-o[1],p[2]-o[2],ix[q]))
        d=nbt.structure([e[a]-o[a]+1 for a in range(3)],pal,out); f=f'structure/realm/{k}/{i}.nbt'; os.makedirs(os.path.dirname(M+f),exist_ok=True); open(M+f,'wb').write(d); size+=len(d); count+=len(out)
        parts.append({"template":f"peruna:realm/{k}/{i}","pos":o})
    w(f'worldgen/structure/realm/{k}.json',{"type":"peruna:fixed","biomes":"#peruna:is_divine_realm","step":"surface_structures","spawn_overrides":{},"centre":[cx,G,cz],"parts":parts}); print(k,len(v),'blocks',len(parts),'parts')
ch=[(c[0]//16,c[1]//16) for c in CENTRE.values()]; assert len(set(ch))==len(ch)
print('total',count,'blocks',size//1024,'KB')
w('worldgen/structure_set/divine_realm.json',{"structures":[{"structure":f"peruna:realm/{k}","weight":1} for k in S],"placement":{"type":"minecraft:random_spread","spacing":1,"separation":0,"salt":0}})
# --- the realm itself
V='data/data/minecraft/'; end=world.vanilla(V+'worldgen/noise_settings/end.json'); r={k:0.0 for k in end['noise_router']}; r['final_density']=terrain.density_json(); r['temperature']=terrain.temperature_json()
B=lambda n:{"type":"minecraft:block","result_state":{"Name":"minecraft:"+n,**({"Properties":{"snowy":"false"}} if n=='grass_block' else {})}}
C=lambda i,t:{"type":"minecraft:condition","if_true":i,"then_run":t}; Q=lambda *a:{"type":"minecraft:sequence","sequence":list(a)}
depth=lambda off,deep:{"type":"minecraft:stone_depth","offset":off,"add_surface_depth":deep,"secondary_depth_range":0,"surface_type":"floor"}
grad=lambda n,a,b:{"type":"minecraft:not","invert":{"type":"minecraft:vertical_gradient","random_name":"peruna:"+n,"true_at_and_below":{"absolute":a},"false_at_and_above":{"absolute":b}}}
sand={"type":"minecraft:biome","biome_is":["peruna:divine_sands"]}
rule=Q(C(grad('marble',122,136),B('calcite')),C(grad('bare_rock',111,116),B('stone')),C(depth(0,False),Q(C(sand,B('sand')),B('grass_block'))),C(depth(3,False),Q(C(sand,B('sandstone')),B('dirt'))))
w('worldgen/noise_settings/divine_realm.json',{**end,"default_block":{"Name":"minecraft:stone"},"default_fluid":{"Name":"minecraft:water","Properties":{"level":"0"}},"disable_mob_generation":False,"legacy_random_source":False,"noise":{"min_y":0,"height":256,"size_horizontal":1,"size_vertical":2},"noise_router":r,"surface_rule":rule})
d=world.vanilla(V+'dimension_type/overworld.json'); d['cloud_height']=48; w('dimension_type/divine_realm.json',d)
P=lambda b,t:{"biome":"peruna:"+b,"parameters":{"temperature":t,"humidity":0.0,"continentalness":0.0,"erosion":0.0,"weirdness":0.0,"depth":0.0,"offset":0.0}}
w('dimension/divine_realm.json',{"type":"peruna:divine_realm","generator":{"type":"minecraft:noise","settings":"peruna:divine_realm","biome_source":{"type":"minecraft:multi_noise","biomes":[P('divine_meadow',0.0),P('divine_sands',1.0),P('forest_of_zutibor',-1.0)]}}})
zu=json.load(open(M+'worldgen/biome/forest_of_zutibor.json')); me=world.vanilla(V+'worldgen/biome/meadow.json')
none={k:[] for k in me['spawners']}
m={**me,"has_precipitation":False,"carvers":[],"features":[[]]*9+[["minecraft:patch_grass_meadow","minecraft:flower_meadow","minecraft:wildflowers_meadow"]],"spawners":{**none,"creature":[{"type":"minecraft:sheep","maxCount":4,"minCount":2,"weight":2},{"type":"minecraft:rabbit","maxCount":4,"minCount":2,"weight":2}]}}
m['effects']={**me['effects'],**{k:zu['effects'][k] for k in('sky_color','fog_color','water_color','water_fog_color')}}; w('worldgen/biome/divine_meadow.json',m)
s=json.loads(json.dumps(m)); s.update(features=[],spawners=none,has_precipitation=False,temperature=2.0,downfall=0.0); w('worldgen/biome/divine_sands.json',s)
w('tags/worldgen/biome/is_divine_realm.json',{"values":["peruna:divine_meadow","peruna:divine_sands","peruna:forest_of_zutibor"]})
mine=set(m['features'][9]); assert not mine & {f for st in zu['features'] for f in st}      # a shared feature could make an order cycle, which stops the world loading
print('checked')
