"""The shape of the Divine Realm's land. It is worked out here on a grid, 4 blocks apart, and saved for the game to read,
so the game's land and the pictures are the same land. Nothing depends on the world's seed."""
import numpy as np, base64
G=100      # y of the grass on level ground; heights below are counted from there
WATER=99   # the top water block of every river and pond
HALF=328; N=HALF//2+1; AX=np.arange(N)*4-HALF; X,Z=np.meshgrid(AX.astype(float),AX.astype(float),indexing='ij')
SITES=dict(tree=(0,0),olympus=(0,-140),pyramid=(150,0),celtic=(-150,0),perun=(-110,125),yaga=(115,125),arrival=(0,205),library=(98,-98),palace=(-108,-118),zen=(208,100),colosseum=(188,-132),labyrinth=(-84,46))
# ---------- tools
def lerp(a,b,t): return a+(b-a)*t
def smooth(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def noise(seed,wave,x=X,z=Z,octaves=3):
    """soft random hills between about -1 and 1; the same every time for the same seed"""
    r=np.random.RandomState(seed); out=0; top=0
    for o in range(octaves):
        g=r.uniform(-1,1,(64,64)); u=x/(wave/2**o)+1000.5; v=z/(wave/2**o)+1000.5; i=np.floor(u).astype(int); j=np.floor(v).astype(int); a=smooth(0,1,u-i); b=smooth(0,1,v-j); q=lambda m,n:g[m%64,n%64]
        out=out+lerp(lerp(q(i,j),q(i+1,j),a),lerp(q(i,j+1),q(i+1,j+1),a),b)/2**o; top+=.62/2**o
    return out/top
def curve(pts,step=3):
    """a smooth line through the points"""
    p=np.array([pts[0]]+list(pts)+[pts[-1]],float); out=[]
    for a,b,c,d in zip(p,p[1:],p[2:],p[3:]):
        n=max(2,int(np.hypot(*(c-b))/step))
        for t in np.arange(n)/n: out.append(.5*((2*b)+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return np.array(out+[p[-1]])
def away(line,x=X,z=Z):
    """distance to a line"""
    d=np.full(np.shape(x),1e9)
    for (a,b),(c,e) in zip(line,line[1:]):
        t=np.clip(((x-a)*(c-a)+(z-b)*(e-b))/max(1e-9,(c-a)**2+(e-b)**2),0,1); d=np.minimum(d,np.hypot(x-a-t*(c-a),z-b-t*(e-b)))
    return d
def blur(a,n):
    for _ in range(n): p=np.pad(a,1,'edge'); a=(p[1:-1,1:-1]*4+2*(p[:-2,1:-1]+p[2:,1:-1]+p[1:-1,:-2]+p[1:-1,2:])+p[:-2,:-2]+p[2:,2:]+p[:-2,2:]+p[2:,:-2])/16
    return a
def spline(pts,x):
    x=np.asarray(x,float); out=np.where(x<=pts[0][0],pts[0][1],pts[-1][1]).astype(float)
    for (a,u),(b,v) in zip(pts,pts[1:]): out=np.where((x>a)&(x<=b),lerp(u,v,smooth(a,b,x)),out)
    return out
# ---------- the plan: two rivers from Olympus, the roads, the walls
RIVERS=dict(east=([(60,-104),(62,-78),(73,-50),(85,-25),(88,8),(91,36),(110,60),(138,70),(157,92),(162,125),(163,160),(182,198),(212,245)],5.5),
            west=([(-54,-92),(-60,-66),(-84,-47),(-118,-55),(-152,-74),(-196,-60),(-218,-20),(-212,28),(-190,66),(-180,108),(-186,160),(-206,232)],5))
PONDS=[(-212,24,20,13),(-84,-47,9,7),(135,178,13,9),(72,150,10,8),(98,188,9,7),(150,205,8,6),(188,82,8,6),(-34,150,11,8)]
ROADS=dict(south=[(0,53),(9,86),(-8,132),(0,170),(0,194)],north=[(0,-50),(0,-60)],pyramid=[(53,0),(74,4),(88,1),(104,0)],celtic=[(-53,0),(-84,-7),(-104,4),(-121,0)],
           perun=[(-38,38),(-50,74),(-66,112),(-88,125)],yaga=[(38,38),(62,62),(96,80),(115,104)],library=[(99,0),(102,-20),(97,-42),(98,-62)],muses=[(4,-59),(36,-66),(62,-60),(90,-63)],
           rome=[(-37,-37),(-54,-45),(-76,-60),(-95,-61),(-107,-66),(-108,-74),(-108,-82)],zen=[(98,81),(122,86),(158,98),(173,100)],
           games=[(101,-60),(124,-60),(148,-74),(172,-90),(187,-99)],labyrinth=[(-45,58),(-56,53),(-69,47)])
LIMES=[(-66,-76),(-90,-68),(-122,-72),(-154,-92),(-205,-84),(-252,-104),(-284,-112)]     # the Roman wall
RIVER={k:curve(p) for k,(p,_) in RIVERS.items()}; ROAD={k:curve(p) for k,p in ROADS.items()}
RIVER_D=np.min([away(RIVER[k])/RIVERS[k][1] for k in RIVERS],0)    # 1 at the bank
ROAD_D=np.min([away(l) for l in ROAD.values()],0)
# ---------- regions
PEOPLE=['meadow','hills','sands','moor','zen','wood','oaks']
SEEDS=[('meadow',(0,0)),('meadow',(0,210)),('meadow',(48,60)),('meadow',(-45,60)),('hills',(0,-150)),('hills',(-90,-190)),('hills',(-112,-112)),('hills',(-190,-150)),('hills',(90,-190)),('hills',(98,-112)),('hills',(190,-150)),
       ('sands',(165,0)),('sands',(225,-40)),('sands',(130,12)),('sands',(190,-75)),('zen',(212,100)),('zen',(262,60)),('zen',(215,170)),('wood',(112,132)),('wood',(80,180)),('wood',(135,190)),
       ('oaks',(-112,128)),('oaks',(-60,195)),('oaks',(-150,200)),('moor',(-160,0)),('moor',(-235,-35)),('moor',(-225,60)),('moor',(-240,-90))]
wx,wz=X+20*noise(1,70),Z+20*noise(2,70)
KIND=np.array([PEOPLE.index(k) for k,_ in SEEDS])[np.argmin([np.hypot(wx-a,wz-b) for _,(a,b) in SEEDS],0)]
SHARE={k:blur((KIND==i).astype(float),14) for i,k in enumerate(PEOPLE)}
# ---------- heights
MOUNT=[(0,46),(34,46),(80,0)]
def crags():
    r=np.random.RandomState(12); out=[]; ox,oz=SITES['olympus']
    for k in range(15):                       # round the mountain, tallest behind the temple, none on the stairs
        a=np.pi*(-0.36+1.72*k/14); dx,dz=np.cos(a),-np.sin(a); back=max(0,-dz)
        d=r.uniform(44,58); out.append((round(ox+dx*d),round(oz+dz*d),int(r.uniform(9,16)+30*back**2),int(r.uniform(15,20))))
    return out
HILLS=crags(); r0=np.hypot(X,Z)
def cone(x,z,h,w,p=1.6): return h*np.clip(1-np.hypot(X-x,Z-z)/w,0,1)**p
ridge=1-np.abs(noise(3,46)); n1,n2=noise(4,80),noise(5,34)
land=dict(meadow=2.2+3.2*n1+1.2*n2, hills=5+6*n1+4*n2, sands=1+8.5*np.clip(1-np.abs(noise(6,44,X*.6+Z*.5,Z*1.5))*1.9,0,1), moor=6+9*n1+2.5*n2+9*smooth(225,275,r0), zen=6+9*n1+6*n2, wood=2+4.5*n2, oaks=5.5+7.5*n1+2*n2)
H=sum(SHARE[k]*np.clip(v,0,None) for k,v in land.items())
RANGE=curve([(-262,-92),(-215,-158),(-150,-212),(-80,-240),(0,-250),(80,-240),(150,-208),(210,-150)])
H=H+np.exp(-(away(RANGE)/30)**2)*(16+42*ridge**2)*(.75+.5*noise(7,120))
for c in((250,104,50,38),(262,72,30,30),(238,142,36,30),(214,158,22,26),(262,28,18,30),(196,52,9,20)): H=H+cone(*c)      # the misty hills behind the temple
for c in((-246,2,17,26),(-196,-28,11,18),(-236,84,14,30),(236,-62,9,34)): H=H+cone(*c)
FLATS=[(0,0,54,0),(160,0,46,0),(180,-40,11,0),(184,40,10,0),(116,0,18,0),(116,-28,10,0),(150,30,30,0),(150,-30,30,0),(-150,0,31,0),(-156,-41,20,0),(-152,38,8,0),(-126,27,6,0),(-110,125,24,0),(115,125,20,0),(0,205,17,0),(0,194,8,0),
       (98,-98,38,0),(98,-70,22,0),(-108,-104,33,5),(-108,-134,33,5),(184,100,17,0),(214,90,22,5),(214,112,22,5),(224,59,13,9),(118,45,14,0),(188,-132,38,0),(-83,46,15,0)]
def flatten(H):
    for x,z,r,h in FLATS: H=lerp(h,H,smooth(r+1,r+24,np.hypot(X-x,Z-z)))
    return H
H=flatten(H)
H=lerp(blur(H,10),H,smooth(5,16,ROAD_D)); H=flatten(H)                                   # roads take the gentle way
do=np.hypot(X-SITES['olympus'][0],Z-SITES['olympus'][1]); O=spline(MOUNT,do)
for x,z,h,w in HILLS: O=O+spline([(0,h),(w,0)],np.hypot(X-x,Z-z))
H=np.where(do<104,lerp(np.maximum(O,0),np.maximum(H,O),smooth(76,104,do)),H)
H=lerp(0,H,smooth(1.2,4.6,RIVER_D))                                                      # valleys, then the water in them
H=np.where(RIVER_D<1.35,np.minimum(H,-5.5+6*np.clip(RIVER_D/1.2,0,1)**2.2),H)
for x,z,a,b in PONDS: q=np.hypot((X-x)/a,(Z-z)/b)+.12*n2; H=np.where(H>0,lerp(0,H,smooth(1.1,2.2,q)),H); H=np.where(q<1.2,np.minimum(H,-4.5+5*np.clip(q/1.1,0,1)**2),H)
RIM=284+15*np.clip(noise(8,95),-1,1)+5*np.clip(noise(9,30),-1,1); inside=RIM-r0                                      # how far in from the edge
DEEP=spline([(-14,-110),(0,-1),(14,17),(45,34),(120,52),(290,74)],inside)*(1+.16*noise(10,40)*smooth(0,30,inside))+7*np.clip(noise(11,18),0,1)*smooth(8,40,inside)
q=lambda a:np.round(a*64)/64
TOP=q(np.clip(G+.5+H,0,250)); BOTTOM=q(np.clip(G+.5-DEEP,4,250))
wet=(np.min([away(RIVER['east'])],0)<17)&(KIND==PEOPLE.index('sands'))                   # the Nile's green banks
KIND=np.where(wet|((KIND==PEOPLE.index('sands'))&(X<88)),0,KIND)
# ---------- questions the builders ask
def on_grid(a,x,z):
    """the game works out the shape every 4 blocks and draws straight lines between, so this does too"""
    x=np.clip(np.asarray(x,float),-HALF,HALF-.01); z=np.clip(np.asarray(z,float),-HALF,HALF-.01); i=np.floor((x+HALF)/4).astype(int); j=np.floor((z+HALF)/4).astype(int); u=(x+HALF)/4-i; v=(z+HALF)/4-j
    return a[i,j]*(1-u)*(1-v)+a[i+1,j]*u*(1-v)+a[i,j+1]*(1-u)*v+a[i+1,j+1]*u*v
FX,FZ=np.meshgrid(np.arange(-HALF,HALF),np.arange(-HALF,HALF),indexing='ij'); FT,FB=on_grid(TOP,FX,FZ),on_grid(BOTTOM,FX,FZ)
GROUND=np.where(FT-FB>1.5,np.ceil(FT)-1,-1).astype(int); KINDS=KIND[(FX+HALF)//4,(FZ+HALF)//4]
def ground(x,z):
    """y of the highest solid block, or -1 over the void"""
    x,z=int(np.floor(x)),int(np.floor(z)); return int(GROUND[x+HALF,z+HALF]) if -HALF<=x<HALF and -HALF<=z<HALF else -1
def kind(x,z): return PEOPLE[KINDS[int(np.floor(x))+HALF,int(np.floor(z))+HALF]]
# ---------- JSON
BIOMES=dict(meadow=('divine_meadow',0.),oaks=('divine_meadow',0.),hills=('olympian_hills',.6),sands=('divine_sands',1.),moor=('celtic_moor',-.3),zen=('zen_hills',.3),wood=('dark_wood',-.6))
FAR=-1.    # forest_of_zutibor, on the far islands
def grid(a,scale,outside): return {"type":"peruna:grid","scale":scale,"outside":outside,"values":base64.b64encode(np.round(a/scale).astype('>i2').tobytes()).decode()}
GRIDS=lambda:dict(top=grid(TOP,1/64,-64.),bottom=grid(BOTTOM,1/64,320.),region=grid(np.array([BIOMES[k][1] for k in PEOPLE])[KIND],.1,FAR))
def add(*a):
    r=a[0]
    for b in a[1:]: r={"type":"minecraft:add","argument1":r,"argument2":b}
    return r
mul=lambda a,b:{"type":"minecraft:mul","argument1":a,"argument2":b}
flat=lambda a:{"type":"minecraft:flat_cache","argument":a}
rough=lambda s:{"type":"minecraft:noise","noise":"minecraft:surface","xz_scale":s,"y_scale":0.0}
Y={"type":"minecraft:y_clamped_gradient","from_y":0,"to_y":256,"from_value":0.0,"to_value":256.0}
NEGY={**Y,"to_value":-256.0}
def density_json():
    island={"type":"minecraft:min","argument1":add(flat("peruna:realm/top"),NEGY),"argument2":add(Y,mul(-1.0,flat("peruna:realm/bottom")))}
    far={"type":"minecraft:spline","spline":{"coordinate":{"type":"peruna:distance","x":0,"z":0},"points":[{"location":a,"value":v,"derivative":0.0} for a,v in((600.,-100.),(720.,0.))]}}
    OT=flat(add(98.0,mul(14.0,rough(0.35)))); TH=flat(add(mul(60.0,rough(0.6)),-16.0,far))
    outer={"type":"minecraft:min","argument1":add(OT,NEGY),"argument2":add(Y,mul(-1.0,OT),TH)}
    return {"type":"minecraft:interpolated","argument":{"type":"minecraft:max","argument1":island,"argument2":outer}}
def temperature_json(): return "peruna:realm/region"
