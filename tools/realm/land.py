"""What joins the places up: water, bridges, roads, the aqueduct, the Roman wall, fields and trees. It goes round whatever sites.py has built."""
import numpy as np, math, sites, statues
from statues import carve
from sites import *
from terrain import RIVER,RIVERS,ROAD,LIMES,SITES,WATER,HALF,GROUND,KINDS,PEOPLE,FX,FZ,curve,kind,noise,spline
def build(places):
    s=Site(); r=R(41); taken=np.zeros(GROUND.shape,bool)
    for v in places.values():
        for x,y,z in v: taken[x+HALF,z+HALF]=True
    grow=lambda a,n:grow(a|np.roll(a,1,0)|np.roll(a,-1,0)|np.roll(a,1,1)|np.roll(a,-1,1),n-1) if n else a
    near=grow(taken,4)
    water(s,r,taken); [falls(s,r,*p) for p in((40,-116,60,-102),(-36,-118,-54,-92))]
    for k,l in ROAD.items(): road(s,r,k,l,taken)
    colossi(s,r); ring(s,r,taken); limes(s,r); aqueduct(s,r); fields(s,r,near); nile(s,r,near); patches(s,r,taken); woods(s,r,near)
    return s
def water(s,r,taken):
    bed=dict(sands=mix(r,('sand',5),('clay',1)),zen=mix(r,('gravel',3),('stone',1),('mossy_cobblestone',1)),wood=mix(r,('mud',3),('clay',1),('dirt',1))); other=mix(r,('gravel',4),('sand',2),('clay',1),('stone',1))
    W=(GROUND>0)&(GROUND<WATER)&~taken
    for i,j in np.argwhere(W):
        x,z,g=i-HALF,j-HALF,GROUND[i,j]; s[(x,g,z)]=bed.get(kind(x,z),other)()
        for y in range(g+1,WATER+1): s[(x,y,z)]='water'
        for dx,dz in DV.values():
            if ground(x+dx,z+dz)<0:                                         # over the edge of the world
                for y in range(48,WATER+1): s.keep(x+dx,y,z+dz,'water[level=%d]'%(1 if y==WATER else 8))
    for i,j in np.argwhere(W): 
        if kind(i-HALF,j-HALF) in('wood','zen') and r.rand()<.06 and s.get((i-HALF,WATER,j-HALF))=='water': s.keep(i-HALF,WATER+1,j-HALF,'lily_pad')
def falls(s,r,x0,z0,x1,z1):
    """the spring under Olympus, running down the rock into the river"""
    L=math.hypot(x1-x0,z1-z0); ux,uz=(x1-x0)/L,(z1-z0)/L; level=None; done={}
    for i in range(int(L*2)+1):
        x,z=x0+ux*i/2,z0+uz*i/2; g=max(WATER,ground(I(x),I(z))); level=g if level is None else min(level,g)
        for k in np.arange(-3,3.1,.5):
            p=(I(x-uz*k),I(z+ux*k))
            if p in done: continue
            done[p]=(level,abs(k)<=1.2,level)
    for (x,z),(y,wet,_) in done.items():
        up=max([done[q][0] for q in((x+a,z+b) for a,b in((0,1),(1,0),(0,-1),(-1,0))) if q in done and done[q][1]]+[y])
        for q in range(ground(x,z),y): s[(x,q,z)]='stone'
        if wet:
            s[(x,y,z)]='water'; s[(x,y-1,z)]='stone'
            for q in range(y+1,up+1): s[(x,q,z)]='water[level=8]'
            for q in range(up+1,ground(x,z)+1): s[(x,q,z)]='air'
        elif y>WATER or ground(x,z)>=WATER:
            top=max(y,up)+(r.rand()<.3)
            for q in range(ground(x,z)+1,top+1): s[(x,q,z)]='mossy_cobblestone' if r.rand()<.4 else 'stone'
STYLE=dict(rome=('stone_brick','stone_bricks','stone_brick_wall'),zen=('mangrove','mangrove_planks','mangrove_fence'),pyramid=('smooth_sandstone','cut_sandstone','sandstone_wall'),muses=(None,'smooth_quartz','stone_brick_wall'))
def road(s,r,name,line,taken):
    paving=dict(rome=mix(r,('polished_andesite',4),('stone_bricks',3),('andesite',2)),zen=mix(r,('stone',3),('moss_block',2),('andesite',2)),pyramid=mix(r,('cut_sandstone',3),('dirt_path',2),('smooth_sandstone',1)),library=mix(r,('cut_sandstone',3),('dirt_path',2),('gravel',1)),muses=mix(r,('calcite',2),('dirt_path',3),('gravel',2)),
        yaga=mix(r,('dirt_path',3),('podzol',3),('coarse_dirt',2))).get(name) or mix(r,('dirt_path',5),('gravel',2),('cobblestone',1),('mossy_cobblestone',1))
    w=2.5 if name in('rome','north') else 2; T=np.gradient(line,axis=0); T/=np.hypot(*T.T)[:,None]+1e-9; wet=[0<ground(*p)<WATER for p in line]; last=0
    for i,((x,z),(tx,tz)) in enumerate(zip(line,T)):
        nx,nz=line[min(i+1,len(line)-1)]
        for t in(0,.34,.67):
            for k in np.arange(-w,w+.1,.5):
                a,b=I(x+(nx-x)*t-tz*k),I(z+(nz-z)*t+tx*k); g=ground(a,b)
                if g<WATER or taken[a+HALF,b+HALF] or (abs(k)==w and r.rand()<.35): continue
                s[(a,g,b)]=paving()
        if i-last>=6 and not any(wet[max(0,i-5):i+6]):                       # a lamp every 18 blocks, left and right in turn
            last=i; sd=1 if (i//6)%2 else -1; a,b=I(x-tz*sd*(w+1.6)),I(z+tx*sd*(w+1.6)); g=ground(a,b)
            if g>=G-1 and not taken[a+HALF,b+HALF]: lamp(s,a,g,b,abs(tz)>abs(tx))
    if any(wet): bridge(s,line[wet.index(True)],line[len(wet)-1-wet[::-1].index(True)],*STYLE.get(name,('cobblestone','cobblestone','cobblestone_wall')))
def lamp(s,x,g,z,along_x):
    """a wooden post on a stone foot, with a lantern hung from each end of its arm"""
    s.b(x,g+1,z,'stone_bricks'); s.b(x,g+2,z,'stone_brick_wall')
    for y in(3,4,5): s.b(x,g+y,z,'spruce_fence')
    s.b(x,g+6,z,slab('spruce'))
    for sd in(-1,1):
        X_,Z_=(x+sd,z) if along_x else (x,z+sd)
        if ground(X_,Z_)<g+3: s.keep(X_,g+5,Z_,'spruce_fence'); s.keep(X_,g+4,Z_,'lantern[hanging=true]')
def bridge(s,p,q,m,full,rail):
    p,q=np.array(p),np.array(q); u=(q-p)/np.hypot(*(q-p)); p=p-u*6; q=q+u*6; L=np.hypot(*(q-p)); m=m or 'smooth_quartz'; cells={}
    for t in np.arange(0,L+.1,.3):
        for k in np.arange(-3,3.1,.4):
            c=(I(p[0]+u[0]*t-u[1]*k),I(p[1]+u[1]*t+u[0]*k)); d=(c[0]-p[0])*u[0]+(c[1]-p[1])*u[1]; e=abs((c[0]-p[0])*-u[1]+(c[1]-p[1])*u[0]); cells[c]=(min(max(d/L,0),1),e)
    for (x,z),(t,e) in cells.items():
        h=int(2*3.4*math.sin(math.pi*t)+.5); y=G+h//2; edge=e>2.3                          # half blocks, so it can be walked without jumping
        if edge: s[(x,y,z)]=full; s[(x,y+1,z)]=full if h%2 else rail; h%2 and s.__setitem__((x,y+2,z),rail)
        else: s[(x,y,z)]=full; h%2 and s.__setitem__((x,y+1,z),slab(m))
        if .12<t<.88: s[(x,y-1,z)]=full                                                    # the arch below: thick at the feet
        foot=2.2*(1/max(.12,math.sin(math.pi*t))-1)
        for q in range(max(ground(x,z)+1,I(y-1-foot)),y): s[(x,q,z)]=full
def colossi(s,r):
    """Poseidon astride the river below Olympus, and Ceres among her wheat by the Nile"""
    st=mix(r,('stone_bricks',4),('mossy_stone_bricks',2),('andesite',1)); x,z=62,-84
    for sd in(-1,1):
        for a in range(-3,4):
            for b in range(-3,5):
                X_,Z_=x+sd*7+a,z+b; g=ground(X_,Z_); e=max(abs(a),abs(b-.5)-.5)==3
                for y in range(min(g,G),G+(1 if e else 2)): s[(X_,y,Z_)]=st()
                for y in range(G+2,g+1): s[(X_,y,Z_)]='air'
    carve(s,statues.poseidon(),35,(x,G+2,z))
    x,z=118,45
    for a in range(-13,14):
        for b in range(-13,14):
            d=math.hypot(a,b); g=ground(x+a,z+b); m=max(abs(a),abs(b))
            if d>13+r.uniform(-1,.6) or g<G-1: continue
            if m<=5: s.box(x+a,min(g,G),z+b,x+a,G+(3 if m<=3 else 1 if m==4 else 0),z+b,'smooth_stone' if m in(5,3) else st)
            elif abs(a)<=1 and b>0: s[(x+a,g,z+b)]='andesite' if a==0 else 'smooth_stone'
            elif g==G and (abs(a)==abs(b) or 8.5<d<9.5): s[(x+a,g,z+b)]='water'; s[(x+a,g-1,z+b)]='clay'
            elif g==G: s[(x+a,g,z+b)]='farmland[moisture=7]'; s[(x+a,g+1,z+b)]='wheat[age=7]'
    for a in range(-1,2): s[(x+a,G+2,z+4)]=stair('stone_brick','north')
    for a,b in((-3,3),(3,3),(-3,-3),(3,-3)): s[(x+a,G+4,z+b)]='lantern'
    carve(s,statues.ceres(),27,(x,G+4,z))
def ring(s,r,taken):
    m=mix(r,('dirt_path',5),('gravel',2),('cobblestone',1),('mossy_cobblestone',1))
    for x in range(-55,56):
        for z in range(-55,56):
            if 50<=math.hypot(x,z)<=54 and not taken[x+HALF,z+HALF]: s.keep(x,ground(x,z),z,m())
def limes(s,r):
    """Rome's wall against the north, turned to face the Celts, with a tower every so often and a gate for the road"""
    st=mix(r,('stone_bricks',5),('cobblestone',2),('mossy_stone_bricks',2),('andesite',1)); line=curve(LIMES,1); line=np.array([p for p in line if ground(*p)>0][:-4]); g=np.array([ground(*p) for p in line],float)
    top=np.array([g[max(0,i-9):i+10].max() for i in range(len(g))]); top=np.round(np.convolve(np.pad(top,8,'edge'),np.ones(17)/17,'valid')).astype(int)+6; T=np.gradient(line,axis=0); T/=np.hypot(*T.T)[:,None]
    road_=ROAD['rome']; cells={}
    for i,((x,z),(tx,tz)) in enumerate(zip(line,T)):
        for t in(0,.5):
            for k in np.arange(-2,2.1,.5): cells.setdefault((I(x+tx*t-tz*k),I(z+tz*t+tx*k)),(i,k))
    for (x,z),(i,k) in cells.items():
        y1=top[i]; gate=np.hypot(road_[:,0]-x,road_[:,1]-z).min(); y0=ground(x,z)
        for y in range(y0+1,y1+1):
            if gate<3 and y<y0+6-(gate>2): continue
            s[(x,y,z)]=st()
        if abs(k)>=1.5: s[(x,y1+1,z)]=st(); (x+z)%3 and s.__setitem__((x,y1+2,z),st())
    for i in range(0,len(line),7):                                          # buttresses and a string course, so it is not one flat face
        (x,z),(tx,tz)=line[i],T[i]
        for k in(-3,3):
            a,b=I(x-tz*k),I(z+tx*k); g0=ground(a,b)
            if np.hypot(road_[:,0]-a,road_[:,1]-b).min()<5: continue
            for y in range(g0+1,top[i]-1): s.keep(a,y,b,st())
            s.keep(a,top[i]-1,b,'stone_brick_slab')
    for i in range(14,len(line)-6,44):
        x,z=I(line[i][0]),I(line[i][1])
        if np.hypot(road_[:,0]-x,road_[:,1]-z).min()<9: continue
        for a in range(-4,5):
            for b in range(-4,5):
                e=max(abs(a),abs(b)); g0=ground(x+a,z+b)
                for y in range(g0+1,top[i]+6): s[(x+a,y,z+b)]=st() if e==4 or y in(top[i],top[i]+5) or y<=G else 'air'
                if e==4 and (a+b)%2==0: s[(x+a,top[i]+6,z+b)]=st()
        for a,b in((0,4),(0,-4),(4,0),(-4,0)):
            for y in(1,2): s[(x+a,top[i]+y,z+b)]='air'
        s.b(x,top[i]+6,z,'campfire[lit=true]'); s.b(x+2,top[i]+1,z+2,'lantern')
def aqueduct(s,r):
    st=mix(r,('stone_bricks',4),('polished_andesite',2),('cracked_stone_bricks',1),('mossy_stone_bricks',1)); x0=SITES['palace'][0]; z1=SITES['palace'][1]-32; y1=G+27
    z0=next(z for z in range(z1,-300,-1) if ground(x0,z)>=y1)               # as far back as the mountains are high enough
    for z in range(z0-1,z1+1):
        k=(z1-z)%9; o=abs(k-4.5) if k else 4.5; pier=k in(0,1)
        for x in(x0-1,x0,x0+1):
            for y in range(max(1,ground(x,z)+1),y1-1):
                mid=y1-9; hole=not pier and ((y<mid-1 and y<mid-1-(o>2.6)-(o>3.2)) or (mid<y<y1-3-(o>2.6)))
                s[(x,y,z)]=st() if not hole else s.get((x,y,z),'air')
            s[(x,y1-1,z)]=st()
        for x in(x0-1,x0+1): s[(x,y1,z)]=st()
        s[(x0,y1,z)]='water'
        for y in range(y1+1,ground(x0,z)+1): 
            if z>=z0-1: s[(x0,y,z)]='air'
    for x in range(x0-3,x0+4):                                              # the end: water drops into a stone basin behind the palace
        for z in range(z1-3,z1):
            for y in range(ground(x,z)+1,G+7): s[(x,y,z)]=st() if x in(x0-3,x0+3) or z==z1-3 or y<G+6 else 'water'
    for y in range(G+6,y1+1): s[(x0,y,z1-1)]='water[level=8]' if y<y1 else 'water'
    s[(x0,y1,z1)]=st()
    for x in(x0-1,x0+1):
        for y in range(G+7,y1): s[(x,y,z1-1)]=st()
def fields(s,r,near):
    """dry stone walls over the moor, with gaps where the sheep go through"""
    m=mix(r,('cobblestone_wall',3),('mossy_cobblestone_wall',2))
    for p in([(-236,-30),(-232,10),(-246,44),(-238,86)],[(-262,30),(-240,34),(-226,46)],[(-118,42),(-140,66),(-168,72),(-184,50)],[(-168,72),(-164,96)],[(-100,20),(-104,44),(-118,42),(-128,58)],[(-236,86),(-216,78),(-200,86)],[(-264,-30),(-236,-30),(-222,-44)],[(-104,-14),(-112,-34),(-132,-42)]):
        for i,(x,z) in enumerate(curve(p,1)):
            x,z=I(x),I(z); g=ground(x,z)
            if g<G or i%31<3 or near[x+HALF,z+HALF] or (x,g,z) in s: continue
            s.keep(x,g+1,z,m())
            if i%31 in(3,30): s.keep(x,g+2,z,m())
def nile(s,r,near):
    """black earth and reeds along the river where it crosses the desert, and a boat"""
    line=RIVER['east']; line=line[(line[:,1]>-32)&(line[:,1]<76)]
    for x in range(70,160):
        for z in range(-36,84):
            g=ground(x,z)
            if g<WATER or near[x+HALF,z+HALF] or (x,g,z) in s: continue
            shore=any(s.get((x+a,WATER,z+b))=='water' for a,b in DV.values()); d=np.hypot(line[:,0]-x,line[:,1]-z).min()
            if shore and g==G-1+(g>=G):
                if g==WATER or g==G:
                    s[(x,g,z)]='grass_block'
                    if g==WATER and r.rand()<.7:
                        for q in range(1,r.randint(3,5)): s.keep(x,g+q,z,'sugar_cane')
            elif d<11 and g==G and x>88 and 14<z<62 and z%12>1: s[(x,g,z)]='farmland[moisture=7]'; s.keep(x,g+1,z,'wheat[age=7]')
    for x,z,h in((80,22,7),(78,-12,8),(80,40,6),(104,20,7),(104,-18,8),(126,52,7),(120,82,6),(98,60,7),(146,58,8),(76,6,6)):
        if not near[x+HALF,z+HALF] and ground(x,z)>=G: palm(s,x,z,h,ground(x,z))
    x,z=90,24                                                              # a felucca
    for q in range(-5,6):
        w=0 if abs(q)==5 else 1 if abs(q)>2 else 1
        for a in range(-w,w+1): s[(x+a,WATER,z+q)]='spruce_planks'; s[(x+a,G,z+q)]=slab('spruce') if abs(a)<w or w==0 else 'spruce_slab[type=top]'
    for y in range(1,10): s[(x,G+y,z-1)]='stripped_birch_log'
    for y in range(2,10):
        for q in range(0,10-y): s[(x,G+y,z+q)]='white_wool'
def patches(s,r,taken):
    """the ground itself: moss, leaf mould, bare earth, in drifts"""
    n=noise(51,17,FX.astype(float),FZ.astype(float)); m=noise(52,11,FX.astype(float),FZ.astype(float)); H=GROUND
    pick=dict(wood=(('podzol',n>.12),('mud',(n<-.5)),('coarse_dirt',m>.5)),oaks=(('podzol',(n>.5)),('coarse_dirt',m>.72)),moor=(('moss_block',n>.45),('stone',m>.68)),zen=(('moss_block',n>.0),('stone',m>.7)),hills=(('coarse_dirt',(n>.55)&(H<111)),('gravel',(m>.72)&(H<111))),meadow=(('moss_block',(n>.66)),))
    for k,v in pick.items():
        for b,mask in v:
            for i,j in np.argwhere(mask&(KINDS==PEOPLE.index(k))&(H>=G)&~taken): s.keep(i-HALF,H[i,j],j-HALF,b)
def ball_tree(log_,leaf,h0,h1,rad):
    def f(s,x,z,g,r):
        h=r.randint(h0,h1+1); s.line((x,g+1,z),(x,g+h,z),log_); w=rad*r.uniform(.85,1.15)
        for k in range(3): a=k*2.1+r.rand()*2; e=(x+math.cos(a)*w*.7,g+h-r.uniform(0,1.5),z+math.sin(a)*w*.7); s.line((x,g+h-2,z),e,log_); s.ball(*e,w*.8,w*.55,w*.8,leaf+'[persistent=true]',keep=True,rough=.25,rnd=r)
        s.ball(x,g+h+.6,z,w,w*.65,w,leaf+'[persistent=true]',keep=True,rough=.25,rnd=r)
    return f
def boulder(s,x,z,g,r):
    w=r.uniform(1.2,2.6); s.ball(x,g+.6,z,w,w*.8,w*.9,mix(r,('stone',3),('andesite',2),('mossy_cobblestone',2)),rough=.2,rnd=r)
def grove(s,x,z,g,r,near):
    for _ in range(34):
        a,d=r.uniform(0,6.28),r.uniform(0,5); X_,Z_=I(x+math.cos(a)*d),I(z+math.sin(a)*d); q=ground(X_,Z_)
        if q>=G and not near[X_+HALF,Z_+HALF] and s.get((X_,q,Z_),'moss_block') in('moss_block','grass_block'): bamboo(s,X_,Z_,q,r)
def log_down(s,x,z,g,r):
    d=r.rand()<.5
    for q in range(r.randint(4,8)):
        X_,Z_=(x+q,z) if d else (x,z+q); y=ground(X_,Z_)
        if y>=G: s.keep(X_,y+1,Z_,'spruce_log[axis=%s]'%('x' if d else 'z')); r.rand()<.25 and s.keep(X_,y+2,Z_,'moss_carpet')
def woods(s,r,near):
    """trees and stones, thick in some places and open in others, each kind where it belongs"""
    olive=ball_tree('oak_log','oak_leaves',3,4,2.4); oak_=ball_tree('oak_log','oak_leaves',6,9,3.6); birch=ball_tree('birch_log','birch_leaves',7,10,2.6); thorn=ball_tree('oak_log','flowering_azalea_leaves',3,4,2.3)
    cyp=lambda s,x,z,g,r:cypress(s,x,z,g,r.randint(8,14)); fir=lambda s,x,z,g,r:spruce(s,x,z,r.randint(11,21)); pin=lambda s,x,z,g,r:pine(s,x,z,g,r,r.randint(6,10)); sac=lambda s,x,z,g,r:oak(s,x,z,r); che=cherry; plm=lambda s,x,z,g,r:palm(s,x,z,r.randint(6,9),g)
    #        region  how many, spacing, what may grow there
    plan=dict(meadow=(70,8,(oak_,birch,birch,che,boulder)),hills=(150,7,(cyp,cyp,olive,olive,boulder,fir)),sands=(16,12,(boulder,plm)),moor=(62,9,(thorn,oak_,boulder,boulder)),zen=(170,6,(pin,che,grove,grove,che,boulder,birch)),wood=(210,5.4,(fir,fir,fir,fir,log_down,boulder)),oaks=(90,8.5,(sac,sac,sac,oak_,birch,boulder)))
    clump=noise(61,60,FX.astype(float),FZ.astype(float)); all_=[]; late=[]
    for k,(n,gap,what) in plan.items():
        spots=np.argwhere((KINDS==PEOPLE.index(k))&(GROUND>=G)&(GROUND<142)&~near); r.shuffle(spots); got=0
        for i,j in spots:
            if got>=n: break
            x,z=i-HALF,j-HALF
            if clump[i,j]<r.uniform(-.7,.5) or not dry(x,z,4) or (x,GROUND[i,j]+1,z) in s: continue
            if s.get((x,GROUND[i,j],z)) in('mud','farmland[moisture=7]') or max(abs(ground(x+a,z+b)-GROUND[i,j]) for a,b in DV.values())>2: continue
            if any((x-a)**2+(z-b)**2<gap*gap for a,b in all_): continue
            if np.hypot(x+108,min(0,z+150) if z<-150 else max(0,z+150) if z>-150 else 0)<5: continue        # not in the aqueduct
            f=what[r.randint(len(what))]
            if f is fir and k=='hills' and GROUND[i,j]<112: f=cyp
            if f in(cyp,olive) and GROUND[i,j]>=116: f=fir
            all_.append((x,z)); late.append((x,z,GROUND[i,j])) if f is grove else f(s,x,z,GROUND[i,j],r); got+=1
    for p in late: grove(s,*p,r,near)                                           # last, so no branch cuts a stem in two
def everything():
    S={k:f() for k,f in sites.ALL.items()}; S['land']=build(S); return S
