import json,os,ctypes,math,subprocess,re,threading,numpy as np
from PIL import Image
HERE=os.path.dirname(os.path.abspath(__file__))+'/'; H=HERE+'cache/'; RES=HERE+'../../src/main/resources/'; os.makedirs(H+'tex',exist_ok=True)
MCMETA='https://raw.githubusercontent.com/misode/mcmeta/1.21.8-'
def vanilla(path):
    """one of Minecraft's own JSON files, downloaded once"""
    f=H+path.replace('/','_')
    if not os.path.exists(f): subprocess.run(['curl','-sSf',MCMETA+path,'-o',f],check=True)
    return json.load(open(f))
B=vanilla('summary/blocks/data.json')
OWN={'peruna:sacred_oak_log':({'axis':['x','y','z']},{'axis':'y'}),'peruna:sacred_oak_planks':({},{}),
 'peruna:sacred_oak_leaves':({'distance':[str(i) for i in range(1,8)],'persistent':['true','false'],'waterlogged':['true','false']},{'distance':'7','persistent':'false','waterlogged':'false'}),
 'peruna:sacred_oak_idol':({'facing':['north','south','east','west'],'half':['upper','lower']},{'facing':'north','half':'lower'}),'peruna:bronze_block':({},{}),'peruna:altar':({},{}),'peruna:arena_gong':({},{})}
_c={}
def parse(s):
    """'oak_stairs[facing=east]' -> (full name, every property), refusing anything the game doesn't have"""
    if s in _c: return _c[s]
    m=re.fullmatch(r'([\w:]+)(?:\[(.*)\])?',s); n=m[1]; P,Df=OWN[n] if n in OWN else B[n] if n in B else (None,None)
    assert P is not None,'no such block: '+s
    p=dict(Df)
    for kv in (m[2] or '').split(','):
        if kv: k,v=kv.split('='); assert k in P and v in P[k],s; p[k]=v
    _c[s]=(n if ':' in n else 'minecraft:'+n,p); return _c[s]
# ---- textures
TEX={};DATA=[]
RA=MCMETA+'assets/assets/minecraft/textures/block/'
MOD=RES+'assets/peruna/textures/block/'
TINT={'grass_block_top':(150,190,100),'oak_leaves':(105,145,60),'dark_oak_leaves':(80,115,50),'spruce_leaves':(75,110,75),'jungle_leaves':(95,150,50),'vine':(90,130,55),'short_grass':(140,185,95),'fern':(130,175,95),'lily_pad':(60,130,60),'birch_leaves':(128,167,85),'water_still':(70,140,190)}
def tex(n):
    if n in TEX: return TEX[n]
    f=H+'tex/'+n+'.png' if not os.path.exists(MOD+n+'.png') else MOD+n+'.png'
    if not os.path.exists(f): subprocess.run(['curl','-sSf','-m','30',RA+n+'.png','-o',f],stderr=subprocess.DEVNULL)
    if not os.path.exists(f): TEX[n]=None; return None
    a=np.array(Image.open(f).convert('RGBA'))[:16,:16].copy()
    if a.shape!=(16,16,4): a=np.array(Image.open(f).convert('RGBA').crop((0,0,16,16)))
    if n in TINT: a[...,:3]=(a[...,:3].astype(float)*np.array(TINT[n])/ (200 if n=='grass_block_top' else 150)).clip(0,255)
    if n=='water_still': a[...,3]=255
    DATA.append(a); TEX[n]=len(DATA)-1; return TEX[n]
ALT={'wheat':('wheat_stage7',)*3,'farmland':('farmland_moist','dirt','dirt'),'bamboo':('bamboo_stalk',)*3,'waxed_cut_copper':('cut_copper',)*3,'waxed_copper_block':('copper_block',)*3,'waxed_cut_copper_stairs':('cut_copper',)*3,'waxed_cut_copper_slab':('cut_copper',)*3,'stripped_oak_wood':('stripped_oak_log',)*3,'bamboo_mosaic':('bamboo_mosaic',)*3,'bell':('gold_block',)*3,'smooth_quartz_slab':('quartz_block_bottom',)*3,'grass_block':('grass_block_top','grass_block_side','dirt'),'water':('water_still',)*3,'dirt_path':('dirt_path_top','dirt_path_side','dirt'),'smooth_quartz':('quartz_block_bottom',)*3,'quartz_block':('quartz_block_top','quartz_block_side','quartz_block_bottom'),
 'smooth_sandstone':('sandstone_top',)*3,'smooth_red_sandstone_slab':('red_sandstone_top',)*3,'player':('stone',)*3,'smooth_red_sandstone':('red_sandstone_top',)*3,'campfire':('campfire_fire','campfire_log_lit','campfire_log'),'soul_campfire':('soul_campfire_fire','soul_campfire_log_lit','campfire_log'),
 'snow_block':('snow',)*3,'moss_carpet':('moss_block',)*3,'peruna:sacred_oak_idol':('sacred_oak_idol',)*3,'peruna:altar':('polished_diorite',)*3,'magma_block':('magma',)*3,'skeleton_skull':('bone_block_side',)*3,'skeleton_wall_skull':('bone_block_side',)*3,'cauldron':('cauldron_top','cauldron_side','cauldron_side'),'iron_chain':('chain',)*3,'chain':('chain',)*3,'podzol':('podzol_top','podzol_side','dirt'),'white_bed':('white_wool',)*3,'red_bed':('red_wool',)*3,'player_head':('bone_block_side',)*3}
def faces(n):
    s=n.replace('minecraft:',''); 
    if s in ALT: return [tex(t) if tex(t) is not None else tex('stone') for t in ALT[s]]
    s=s.replace('peruna:',''); b=re.sub(r'_(stairs|slab|wall|fence|fence_gate|carpet|trapdoor|button|pressure_plate)$','',s); w=b
    c=[s] if tex(s) is not None else []
    if b!=s and not c:
        for q in (b,b+'s',b+'_planks',b+'_block',b.replace('smooth_quartz','quartz_block_bottom'),b.replace('smooth_sandstone','sandstone_top'),b+'_wool',b+'_block_side','quartz_block_side' if b=='quartz' else b):
            if tex(q) is not None: c=[q]; break
    if s.endswith('_wood'): c=[s[:-5]+'_log']
    if not c:
        for q in (s+'_side',s+'_front',s+'_top',s+'_0'):
            if tex(q) is not None: c=[q]; break
    side=tex(c[0]) if c else (print('no texture',n) or tex('stone')); base=c[0] if c else 'stone'
    top=tex(s+'_top') if tex(s+'_top') is not None else tex(base+'_top') if tex(base+'_top') is not None else side
    bot=tex(s+'_bottom') if tex(s+'_bottom') is not None else top
    return [top,side,bot]
def boxes(n,p):
    s=n.split(':')[1]
    if s.endswith('_stairs'):
        y=(0,.5) if p['half']=='bottom' else (.5,1); o=[(0,y[0],0,1,y[1],1)]; z=(.5,1) if y[0]==0 else (0,.5)
        f=dict(north=(0,0,1,.5),south=(0,.5,1,1),west=(0,0,.5,1),east=(.5,0,1,1))[p['facing']]; 
        if p['shape']!='straight':                                          # corners: a quarter more, or a quarter only
            import statues; q=statues._corners(p['half'],p['facing'],p['shape']); lo=0 if y[0]==0 else 1; return o+[(X/2,z[0],Z/2,X/2+.5,z[1],Z/2+.5) for X,Y_,Z in q if Y_!=lo]
        return o+[(f[0],z[0],f[1],f[2],z[1],f[3])]
    if s.endswith('_slab'): return [dict(bottom=(0,0,0,1,.5,1),top=(0,.5,0,1,1,1),double=(0,0,0,1,1,1))[p['type']]]
    if s.endswith('_wall') or s.endswith('_fence'):
        a=.25 if s.endswith('_wall') else .375; r=[(a,0,a,1-a,1,1-a)]
        for d,q in dict(north=(.4,.35,0,.6,.9,.5),south=(.4,.35,.5,.6,.9,1),west=(0,.35,.4,.5,.9,.6),east=(.5,.35,.4,1,.9,.6)).items():
            if p.get(d) not in (None,'none','false'): r.append(q)
        return r
    if s.endswith('_carpet') or s=='lily_pad' or s=='moss_carpet': return [(0,0,0,1,.07,1)]
    if 'lantern' in s and s not in('sea_lantern','jack_o_lantern'): return [(.3,.05 if p.get('hanging')!='true' else .1,.3,.7,.55,.7)]
    if s.endswith('campfire'): return [(0,0,0,1,.4,1),(.3,.4,.3,.7,.9,.7)]
    if s.endswith('trapdoor'):
        if p['open']=='false': return [(0,0,0,1,.19,1) if p['half']=='bottom' else (0,.81,0,1,1,1)]
        return [dict(north=(0,0,.81,1,1,1),south=(0,0,0,1,1,.19),west=(.81,0,0,1,1,1),east=(0,0,0,.19,1,1))[p['facing']]]
    if s.endswith('_door'): return [dict(north=(0,0,.81,1,1,1),south=(0,0,0,1,1,.19),west=(.81,0,0,1,1,1),east=(0,0,0,.19,1,1))[p['facing']]]
    if s.endswith('skull') or s.endswith('_head'): return [(.25,0,.25,.75,.5,.75)]
    if s in('chain','iron_chain','end_rod','lightning_rod','pointed_dripstone','hanging_roots') or s in('bamboo','bell') or s.endswith('candle'): return [(.42,0,.42,.58,1 if 'candle' not in s else .4,.58)]
    if s in('ladder',): return [(0,0,0,1,1,.1)]
    if s=='dirt_path': return [(0,0,0,1,.94,1)]
    if s=='water': return [(0,0,0,1,.88,1)]
    if s=='sacred_oak_idol': return [(.15,0,.15,.85,1,.85)]
    if s in('short_grass','fern','poppy','dandelion','cornflower','allium','azure_bluet','oxeye_daisy','brown_mushroom','red_mushroom','vine','cobweb','dead_bush','glow_lichen','wheat','sugar_cane'): return [(.3,0,.49,.7,.7,.51),(.49,0,.3,.51,.7,.7)]
    if s.endswith('_bed'): return [(0,.1,0,1,.55,1)]
    return [(0,0,0,1,1,1)]
class Volume:
    def __init__(s,x0,y0,z0,x1,y1,z1):
        s.o=(x0,y0,z0); s.n=(x1-x0,y1-y0,z1-z0); s.v=np.zeros((s.n[1],s.n[2],s.n[0]),np.uint16); s.ids={'air':0}; s.first=[0];s.count=[0];s.box=[];s.tx=[]
    def id(s,st):
        if st in s.ids: return s.ids[st]
        n,p=parse(st); 
        if n in('minecraft:air','minecraft:cave_air','minecraft:barrier','minecraft:light'): s.ids[st]=0; return 0
        b=boxes(n,p); f=faces(n); i=len(s.first); s.first.append(len(s.box)); s.count.append(len(b)); s.box+=b; s.tx+=[f]*len(b); s.ids[st]=i; return i
    def put(s,blocks):
        for (x,y,z),st in blocks.items():
            a,b,c=x-s.o[0],y-s.o[1],z-s.o[2]
            if 0<=a<s.n[0] and 0<=b<s.n[1] and 0<=c<s.n[2]: s.v[b,c,a]=s.id(st)
    def terrain(s):
        import terrain as t
        X,Z=np.meshgrid(np.arange(s.n[0])+s.o[0],np.arange(s.n[2])+s.o[2]); i,j=np.clip(X+t.HALF,0,2*t.HALF-1),np.clip(Z+t.HALF,0,2*t.HALF-1); T,Bt,K=t.FT[i,j],t.FB[i,j],t.KINDS[i,j]; sand=K==t.PEOPLE.index('sands'); rocky=K==t.PEOPLE.index('hills')
        gi,di,si,sn,sst,ca=[s.id(q) for q in('grass_block','dirt','stone','sand','sandstone','calcite')]
        for b in range(s.n[1]):
            y=b+s.o[1]; sol=(y<T)&(y>Bt); d=np.floor(T)-y
            g1=np.random.RandomState(y).rand(*T.shape); m=np.where(rocky&((y-122)/14>g1),ca,np.where(rocky&((y-111)/5>g1),si,np.where(d==0,np.where(sand,sn,gi),np.where(d<=3,np.where(sand,sst,di),si))))
            s.v[b]=np.where(sol,m,0)
    def render(s,path,target,yaw,pitch,scale,w=1400,h=900,ss=2):
        so=H+'ray.so'
        if not os.path.exists(so): subprocess.run(['gcc','-O3','-march=native','-ffast-math','-shared','-fPIC',HERE+'ray.c','-o',so,'-lm'],check=True)
        L=ctypes.CDLL(so); y,p=math.radians(yaw),math.radians(pitch)
        d=np.array([-math.sin(y)*math.cos(p),-math.sin(p),-math.cos(y)*math.cos(p)],np.float32); r=np.array([math.cos(y),0,-math.sin(y)],np.float32); u=-np.cross(d,r).astype(np.float32); u=u if u[1]>0 else -u
        e=(np.array(target,np.float32)-np.array(s.o,np.float32))-d*900
        first=np.array(s.first,np.int32);count=np.array(s.count,np.int32);box=np.array(s.box,np.float32).ravel().astype(np.float32);tx=np.array(s.tx,np.int32).ravel().astype(np.int32);data=np.stack(DATA).astype(np.uint8); out=np.zeros((h,w,3),np.uint8)
        P=lambda a:a.ctypes.data_as(ctypes.c_void_p); v=np.ascontiguousarray(s.v)
        def go(a,b): L.render(s.n[0],s.n[1],s.n[2],P(v),P(first),P(count),P(box),P(tx),P(data),P(e.astype(np.float32)),P(r),P(u.astype(np.float32)),P(d),ctypes.c_float(scale),w,h,ss,P(out),a,b)
        th=[threading.Thread(target=go,args=(h*k//4,h*(k+1)//4)) for k in range(4)]; [t.start() for t in th]; [t.join() for t in th]
        Image.fromarray(out).save(path)
