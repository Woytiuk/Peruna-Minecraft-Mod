"""The places of the Divine Realm, block by block. Coordinates are the realm's own; the ground is y=100."""
import numpy as np, math, statues
from statues import carve
from terrain import SITES,ROAD,ground,G
R=np.random.RandomState
O=['north','east','south','west']; DV=dict(north=(0,-1),east=(1,0),south=(0,1),west=(-1,0)); OPP=dict(north='south',south='north',east='west',west='east')
LEAF='peruna:sacred_oak_leaves[persistent=true]'; LOG='peruna:sacred_oak_log'
DATA={}; MOBS=[]                         # what is in the chests, and who lives here
def I(v): return int(math.floor(v+.5))   # not round(), which sends .5 to the nearest even number and leaves stripes
class Site(dict):
    def b(s,x,y,z,st): s[(I(x),I(y),I(z))]=st
    def keep(s,x,y,z,st): s.setdefault((I(x),I(y),I(z)),st)
    def box(s,x0,y0,z0,x1,y1,z1,st):
        for x in range(min(x0,x1),max(x0,x1)+1):
            for y in range(min(y0,y1),max(y0,y1)+1):
                for z in range(min(z0,z1),max(z0,z1)+1): s[(x,y,z)]=st(x,y,z) if callable(st) else st
    def disc(s,cx,y,cz,r,st,r0=-1):
        n=int(r+1)
        for x in range(-n,n+1):
            for z in range(-n,n+1):
                d=math.hypot(x,z)
                if r0<d<=r: s[(cx+x,y,cz+z)]=st(cx+x,y,cz+z) if callable(st) else st
    def cyl(s,cx,y0,y1,cz,r,st,r0=-1):
        for y in range(y0,y1+1): s.disc(cx,y,cz,r,st,r0)
    def ball(s,cx,cy,cz,rx,ry,rz,st,keep=False,rough=0,rnd=None,hollow=0):
        for x in range(int(-rx-1),int(rx+2)):
            for y in range(int(-ry-1),int(ry+2)):
                for z in range(int(-rz-1),int(rz+2)):
                    d=(x/rx)**2+(y/ry)**2+(z/rz)**2
                    if rough: d+=rnd.uniform(-rough,rough)
                    if hollow<d<=1:
                        q=(I(cx+x),I(cy+y),I(cz+z))
                        if keep and q in s: continue
                        s[q]=st(*q) if callable(st) else st
    def line(s,p,q,st,r=0,r1=None):
        p=np.array(p,float);q=np.array(q,float);n=int(np.abs(q-p).max()*1.5)+1; r1=r if r1 is None else r1
        for i in range(n+1):
            c=p+(q-p)*i/n; k=r+(r1-r)*i/n
            if k<.6: s.b(*c,st(c) if callable(st) else st)
            else: s.ball(*c,k,k,k,(lambda *_:st(c)) if callable(st) else st)
def log(d): d=np.abs(np.array(d,float)); return LOG+'[axis=%s]'%'xyz'[int(d.argmax())]
def stair(m,f,half='bottom',shape='straight'): return f'{m}_stairs[facing={f},half={half},shape={shape}]'
def slab(m,t='bottom'): return f'{m}_slab[type={t}]'
def mix(rnd,*opts):
    n=[o for o,_ in opts]; w=np.array([k for _,k in opts],float); w/=w.sum(); return lambda *_: n[rnd.choice(len(n),p=w)]
ROADS=np.concatenate(list(ROAD.values()))
def dry(x,z,d=3):
    """room for a tree: on land, not by the water and d blocks from any road"""
    return all(ground(x+a,z+b)>=G for a,b in((0,0),(3,0),(-3,0),(0,3),(0,-3))) and np.hypot(ROADS[:,0]-x,ROADS[:,1]-z).min()>d
def palm(s,x0,z0,h,g=G):
    for y in range(h): s.b(x0+(y>h//2),g+1+y,z0,'jungle_log')
    x1=x0+1; y=g+1+h; s.b(x1,y,z0,'jungle_leaves[persistent=true]')
    for dx,dz in((1,0),(-1,0),(0,1),(0,-1),(1,1),(-1,-1),(1,-1),(-1,1)):
        for q in range(1,4): s.b(x1+dx*q,y+(1 if q==1 else 0 if q==2 else -1),z0+dz*q,'jungle_leaves[persistent=true]')
def spruce(s,x,z,h):
    y=ground(x,z)+1
    for q in range(h): s.b(x,y+q,z,'spruce_log')
    for q in range(4,h+3):
        w=min((h+2-q)*.24+(.9 if q%3==0 else -.2 if q%3==2 else .3),4.2)
        for a in range(-5,6):
            for b in range(-5,6):
                if math.hypot(a,b)<=w and (a or b or q>=h): s.keep(x+a,y+q,z+b,'spruce_leaves[persistent=true]')
def pillar(s,x,z,y0,y1,m='smooth_quartz',shaft='quartz_pillar[axis=y]'):
    """a column two blocks thick on x..x+1, z..z+1, with a wide foot and a wide head"""
    for a in range(-1,3):
        for c in range(-1,3):
            e=(a in(-1,2))+(c in(-1,2))
            if e==0: s.box(x+a,y0,z+c,x+a,y1,z+c,lambda _,y,__:m if y in(y0,y1) else shaft)
            else: s[(x+a,y0,z+c)]=slab(m); s[(x+a,y1,z+c)]=slab(m,'top') if e==2 else stair(m,'east' if a==-1 else 'west' if a==2 else 'south' if c==-1 else 'north','top')
def dentils(s,x0,z0,x1,z1,y,m='smooth_quartz'):
    """the row of teeth under a cornice"""
    for x in range(x0+1,x1):
        if (x-x0)%2: s[(x,y,z0)]=stair(m,'south','top'); s[(x,y,z1)]=stair(m,'north','top')
    for z in range(z0+1,z1):
        if (z-z0)%2: s[(x0,y,z)]=stair(m,'east','top'); s[(x1,y,z)]=stair(m,'west','top')
def brazier(s,x,y,z,base='chiseled_quartz_block',soul=False): s.b(x,y,z,base); s.b(x,y+1,z,('soul_' if soul else '')+'campfire[lit=true]')

# =====================================================================================================
def world_tree():
    """The Slavic world tree. Crown: Prav, the gods, with the falcon. Trunk: Yav, the living. Roots: Nav, the dead, with the serpent."""
    s=Site(); r=R(3)
    # --- Nav: the cavern under the roots
    stone=mix(r,('deepslate',5),('cobbled_deepslate',3),('tuff',2),('mossy_cobblestone',1))
    s.ball(0,82,0,25,11,25,stone); s.ball(0,82,0,23,9.6,23,'air')
    s.cyl(0,72,75,0,22,stone); s.disc(0,75,0,21.5,mix(r,('deepslate',4),('moss_block',3),('mud',2),('tuff',2)))
    for px,pz,rim,bed in((-13,6,'prismarine','sea_lantern'),(12,8,'polished_blackstone','blackstone')):      # the living water and the dead water
        s.disc(px,75,pz,4.6,rim); s.disc(px,75,pz,3.4,'water'); s.disc(px,74,pz,4.6,bed)
    for k in range(26):
        a=r.uniform(0,2*math.pi); d=r.uniform(8,20); y=82+int(9.6*math.sqrt(max(0,1-(d/23)**2))); n=r.randint(1,4)
        for q in range(n): s.b(math.cos(a)*d,y-q,math.sin(a)*d,'hanging_roots' if q==n-1 and n>1 else 'rooted_dirt')
    # --- trunk
    def rad(y): return 6.6+7*math.exp(-(y-100)/7.0)-max(0,(y-150))*.045
    for y in range(76,206):
        rr=rad(y) if y>=100 else 5.2+3*math.exp(-(y-76)/4)
        for x in range(-16,17):
            for z in range(-16,17):
                d=math.hypot(x,z); a=math.atan2(z,x); lim=rr*(1+.10*math.sin(5*a+y*.05)+.05*math.sin(9*a-y*.09))
                if d<=lim: s[(x,y,z)]=LOG if d>3.6 or y>200 else 'air'
    # --- roots above and below ground
    for k in range(11):
        a=k*2*math.pi/11+r.uniform(-.18,.18); L=r.uniform(20,31); p=np.array([math.cos(a)*7,104,math.sin(a)*7]); h=r.uniform(3.5,6)
        for t in np.linspace(0,1,46):
            a2=a+.55*math.sin(t*3+k)*t; d=7+L*t; y=101+h*(1-t)**1.6-5*max(0,t-.72)*4+1.3*math.sin(t*9+k)*(1-t); w=3.0*(1-t)+.8
            q=np.array([math.cos(a2)*d,y,math.sin(a2)*d]); s.ball(*q,w,w,w,log((math.cos(a2),.2,math.sin(a2))))
        a=k*2*math.pi/11+.3
        for t in np.linspace(0,1,34):                                      # down through the cavern
            d=5+15*t+2*math.sin(t*5+k); y=96-20*t**1.2; s.ball(math.cos(a+t)*d,y,math.sin(a+t)*d,1.6-t*.7,1.6,1.6-t*.7,log((math.cos(a),.6,math.sin(a))))
    # --- the way in: a door between the roots facing the road (south), and one down below
    for y in range(101,107):
        w=2 if y<105 else 1
        for x in range(-w,w+1):
            for z in range(3,20): s[(x,y,z)]='air'
    for z in range(3,21): 
        for x in(-2,-1,0,1,2): s[(x,100,z)]='polished_diorite' if abs(x)<2 else 'peruna:bronze_block'
    for x in(-3,3): s[(x,103,15)]='shroomlight'
    for y in range(76,80):
        for x in(-1,0,1):
            for z in range(3,14): s[(x,y,z)]='air'
    # --- branches and crown
    ends=[]
    for k in range(13):
        a=k*2.399; y0=150+k*3.6; L=34-k*1.15+r.uniform(-3,3); up=r.uniform(8,16)
        pts=[np.array([math.cos(a+.35*t)*(4+L*t),y0+up*t**1.3,math.sin(a+.35*t)*(4+L*t)]) for t in np.linspace(0,1,9)]
        for i in range(8): s.line(pts[i],pts[i+1],lambda c,v=pts[i+1]-pts[i]:log(v),3.2-2.2*i/8,3.2-2.2*(i+1)/8)
        ends.append(pts[-1]); ends.append(pts[5]+np.array([0,3,0]))
        for sgn in(-1,1):
            e=pts[5]+np.array([math.cos(a+sgn*1.1)*9,5,math.sin(a+sgn*1.1)*9]); s.line(pts[5],e,log(e-pts[5]),1.2,.7); ends.append(e)
    leaf=lambda *_: LEAF
    for e in ends:
        w=r.uniform(6.5,9); s.ball(*e,w,w*.52,w,leaf,keep=True,rough=.16,rnd=r,hollow=.30)
    for k in range(9):
        a=k*2.4; s.ball(math.cos(a)*9,207+3*math.sin(k),math.sin(a)*9,9,5.5,9,leaf,keep=True,rough=.16,rnd=r,hollow=.30)
    for e in ends[::3]: s.b(e[0],e[1]-5,e[2],'shroomlight'); 
    for y in range(76,199):                                                 # branches and roots must not block the stair
        for x in range(-3,4):
            for z in range(-3,4):
                if math.hypot(x,z)<=3.6 and s.get((x,y,z),'').startswith((LOG,LEAF[:20])): s[(x,y,z)]='air'
    # --- winding stair inside, from the roots to the crown
    for i in range(0,4*(199-76)+3):
        a=i*math.pi/8; y=76+i/4
        for d in(2.2,3.2):
            x,z=round(math.cos(a)*d),round(math.sin(a)*d); yy=int(math.floor(y)); top=(y-yy)>=.5
            if math.hypot(x,z)<=3.7: s[(x,yy,z)]=slab('spruce','top' if top else 'bottom')
    for y in range(76,199): s[(0,y,0)]='spruce_log'
    for y in range(80,198,7):
        a=y*1.9; x,z=round(math.cos(a)*4),round(math.sin(a)*4); s[(x,y,z)]='shroomlight'
    # --- Prav: a deck in the crown with a golden altar ring, open to the sky
    s.disc(0,199,0,12,'peruna:sacred_oak_planks',3.7); s.disc(0,199,0,12.6,'peruna:bronze_block',11.4)
    for y in range(200,207): s.disc(0,y,0,11.4,'air',0)
    s.disc(0,199,0,3.7,lambda x,y,z:s.get((x,y,z),'air'))
    for y in range(200,203):
        for k in range(24):
            a=k*math.pi/12; 
            if y==200: s.b(math.cos(a)*12,y,math.sin(a)*12,'spruce_fence')
    for y in range(206,214): s.disc(0,y,0,5.5,'air')                       # a window to the sky
    # --- the falcon, wings spread, on a pole that rises from the deck through the top of the crown
    s.box(0,199,0,0,218,0,LOG); fx,fy,fz=0,222,0; g,g2='gold_block','raw_gold_block'
    s.ball(fx,fy,fz-1,2.6,2.8,4.6,g); s.ball(fx,fy+3.4,fz+3.4,2,2,2.2,g); s.box(fx,fy+3,fz+6,fx,fy+3,fz+7,'orange_terracotta'); s.b(fx,fy+2,fz+7,'orange_terracotta')
    for x in(-2,2): s.b(fx+x,fy+4,fz+4,'black_concrete')
    for x in(-1,1): s.box(fx+x,fy-4,fz,fx+x,fy-3,fz,'orange_terracotta'); s.b(fx+x,fy-4,fz+1,'orange_terracotta')
    for sd in(-1,1):
        for i in range(2,17):
            y=fy+1+6*math.sin(i/16*2.0); n=int(7.5-abs(i-6)*.42)
            for q in range(n): s.b(fx+sd*i,y-(q*.35),fz+2-q-(i>8)*(i-8)*.35,g if q<2 else g2 if (q+i)%4 else 'yellow_terracotta')
    for q in range(6):
        w=1+q//2; s.box(fx-w,fy-1-q//3,fz-5-q,fx+w,fy-1-q//3,fz-5-q,g2 if q%2 else g)
    # --- the serpent, coiled round the roots below
    P=[]
    for t in np.linspace(0,1,150):
        a=.6+t*3.4*math.pi; d=9+6.5*t if t<.85 else 9+6.5*.85-(t-.85)*10; P.append((math.cos(a)*d,77.4+(1.2*math.sin(t*17) if t<.8 else (t-.8)*32),math.sin(a)*d))
    for i,(x,y,z) in enumerate(P):
        w=.8+1.2*math.sin(min(1,i/70)*math.pi/2); s.ball(x,y,z,w,w,w,'dark_prismarine' if (i//3)%3 else 'prismarine_bricks')
    hx,hy,hz=P[-1]; s.ball(hx,hy+.6,hz,2.6,1.8,2.6,'dark_prismarine'); n=math.hypot(hx,hz); ux,uz=hx/n,hz/n
    for q in range(2,5): s.b(hx+ux*q,hy,hz+uz*q,'dark_prismarine'); s.b(hx+ux*q-uz,hy,hz+uz*q+ux,'dark_prismarine')
    for q in(-1,1): s.b(hx+ux*2-uz*q*1.6,hy+1.7,hz+uz*2+ux*q*1.6,'redstone_block'); s.b(hx-uz*q*1.5,hy+2.6,hz+ux*q*1.5,'gold_block')
    s.b(hx+ux*5,hy,hz+uz*5,'red_concrete')
    # stone ring round the foot: Yav, the world of people
    for k in range(16):
        a=(k+.5)*math.pi/8
        if abs(math.sin(a)-1)<.05: continue
        x,z=round(math.cos(a)*41),round(math.sin(a)*41); s.box(x,101,z,x,103,z,'mossy_cobblestone_wall'); s.b(x,104,z,'lantern')
    return s

# =====================================================================================================
def olympus():
    s=Site(); r=R(5); cx,cz=SITES['olympus']; Y=146
    marble=mix(r,('polished_diorite',3),('calcite',3),('smooth_quartz',4))
    s.disc(cx,Y,cz,33,lambda x,y,z:'smooth_quartz' if (x+z)%6 and (x-z)%6 else 'polished_diorite')
    s.disc(cx,Y,cz,33.4,'peruna:bronze_block',32.2)
    # --- the great temple: 8 columns by 13, gables north and south
    hw,hl=13,20; zc=cz-6
    for k in range(3): s.box(cx-hw-2+k,Y+1+k,zc-hl-2+k,cx+hw+2-k,Y+1+k,zc+hl+2-k,'smooth_quartz')
    for k in range(3):
        y=Y+1+k; a,b,c,d=cx-hw-3+k,cx+hw+3-k,zc-hl-3+k,zc+hl+3-k
        for x in range(a+1,b): s.b(x,y,c,stair('smooth_quartz','south')); s.b(x,y,d,stair('smooth_quartz','north'))
        for z in range(c+1,d): s.b(a,y,z,stair('smooth_quartz','east')); s.b(b,y,z,stair('smooth_quartz','west'))
    f=Y+4; ct=f+10
    s.box(cx-hw,f-1,zc-hl,cx+hw,f-1,zc+hl,lambda x,y,z:'smooth_quartz' if (x//2+z//2)%2 else 'polished_andesite')
    def col(x,z,y0,y1):
        s.box(x,y0,z,x,y0,z,'chiseled_quartz_block'); s.box(x,y0+1,z,x,y1-1,z,'quartz_pillar[axis=y]'); s.b(x,y1,z,'chiseled_quartz_block')
    for x in(-13,-8,-3,2,7,12):
        for z in(-20,19): pillar(s,cx+x,zc+z,f,ct-1)
    for z in(-14,-8,-3,2,7,13):
        for x in(-13,12): pillar(s,cx+x,zc+z,f,ct-1)
    # entablature: beam, bronze frieze, cornice
    def ring(y,o,st,t=1):
        for k in range(t): 
            a,b,c,d=cx-hw-o+k,cx+hw+o-k,zc-hl-o+k,zc+hl+o-k
            s.box(a,y,c,b,y,c,st); s.box(a,y,d,b,y,d,st); s.box(a,y,c,a,y,d,st); s.box(b,y,c,b,y,d,st)
    ring(ct,0,'smooth_quartz',2); ring(ct+1,0,lambda x,y,z:'peruna:bronze_block' if (x+z)%3 else 'lapis_block'); ring(ct+2,1,'smooth_quartz',2); dentils(s,cx-hw-1,zc-hl-1,cx+hw+1,zc+hl+1,ct+1)
    s.box(cx-hw+1,ct+2,zc-hl+1,cx+hw-1,ct+2,zc+hl-1,'smooth_quartz'); s.box(cx-6,ct+2,zc-12,cx+6,ct+2,zc+12,'air')
    # roof
    for k in range(0,15):
        y=ct+3+k//2; 
        for z in range(zc-hl-1,zc+hl+2):
            for sd in(-1,1):
                x=cx+sd*(hw+1-k); top='bottom' if k%2==0 else 'top'
                s.b(x,y,z,slab('smooth_red_sandstone',top))
        for z in(zc-hl,zc+hl):                                             # gable walls
            for x in range(cx-hw-1+k+1,cx+hw+1-k): s.b(x,y,z,'gold_block' if (abs(x-cx)+k)%7==0 and k<9 else 'deepslate_tiles')
    for z in range(zc-hl-1,zc+hl+2): s.b(cx,ct+10,z,slab('smooth_red_sandstone')); 
    for k in range(15):                                                     # a white edge to each gable, standing out from the dark behind it
        for z in(zc-hl-1,zc+hl+1):
            for sd in(-1,1): s.b(cx+sd*(hw+1-k),ct+3+k//2,z,'smooth_quartz' if k%2 else slab('smooth_quartz'))
    s.box(cx,ct+10,zc-hl-1,cx,ct+11,zc-hl-1,'gold_block'); s.box(cx,ct+10,zc+hl+1,cx,ct+11,zc+hl+1,'gold_block')
    # inner hall with a door to the south
    a,b,c,d=cx-8,cx+8,zc-15,zc+14
    for y in range(f,ct+2):
        w='chiseled_tuff_bricks' if y in(f+1,ct-1) else 'polished_tuff' if y==f+6 else 'tuff_bricks'                                  # a dark core, so the white columns stand clear of it
        s.box(a,y,c,b,y,c,w); s.box(a,y,d,b,y,d,w); s.box(a,y,c,a,y,d,w); s.box(b,y,c,b,y,d,w)
    s.box(cx-2,f,d,cx+2,f+6,d,'air'); s.box(cx-3,f,d,cx-3,f+7,d,'gold_block'); s.box(cx+3,f,d,cx+3,f+7,d,'gold_block'); s.box(cx-2,f+7,d,cx+2,f+7,d,'gold_block')
    s.box(cx-1,f-1,c+4,cx+1,f-1,d+5,'red_concrete')
    s.box(a+1,f,c+1,b-1,ct+1,d-1,'air')
    # eleven thrones along the walls, and Zeus himself at the end, in ivory and gold as he sat at Olympia
    cols=['blue','pink','red','white','orange','lime','light_blue','brown','cyan','yellow','purple']
    for i in range(11):
        z=zc-8+(i//2)*4; e=i%2; x=cx+(6 if e else -6); fc='west' if e else 'east'
        s.b(x,f,z,stair('quartz',OPP[fc])); s.box(x+(1 if e else -1),f,z,x+(1 if e else -1),f+2,z,cols[i]+'_wool'); s.b(x+(1 if e else -1),f+3,z,'gold_block')
        for q in(-1,1): s.b(x,f,z+q,'quartz_block'); s.b(x+(1 if e else -1),f,z+q,'quartz_block')
    s.box(cx-5,f,c+1,cx+5,f,c+4,'smooth_quartz'); 
    for x in range(cx-5,cx+6): s.b(x,f,c+5,stair('smooth_quartz','north'))
    s.box(cx-6,ct+2,c+1,cx+6,ct+2,zc-12,'air')
    s.box(cx-4,f+1,c+1,cx+4,f+4,c+3,'polished_blackstone_bricks'); s.box(cx-4,f+5,c+1,cx+4,f+13,c+1,'polished_blackstone_bricks'); s.box(cx-3,f+6,c+1,cx+3,f+12,c+1,'dark_oak_planks')
    for x in(-4,4): s.box(cx+x,f+5,c+2,cx+x,f+6,c+4,'polished_blackstone_bricks'); s.b(cx+x,f+14,c+1,'gold_block'); s.b(cx+x,f+7,c+4,'gold_block')
    carve(s,statues.zeus(),15,(cx,f+1,c+4),neck=.675,head=1.45)
    for z in range(zc-10,zc+13,5):
        for x in(cx-7,cx+7): s.b(x,f+6,z,'lantern[hanging=true]'); s.b(x,f+7,z,'gold_block')
    s.disc(cx,f-1,zc+2,2.6,'gold_block'); s.b(cx,f-1,zc+2,'chiseled_quartz_block'); s.b(cx,f,zc+2,'campfire[lit=true]')
    # two round temples in front, and braziers
    for sd in(-1,1):
        x0,z0=cx+sd*23,cz+13; 
        s.disc(x0,Y+1,z0,6,'smooth_quartz'); s.disc(x0,Y+2,z0,5.2,lambda x,y,z:'polished_andesite' if (x+z)%2 else 'smooth_quartz')
        for k in range(8):
            a=k*math.pi/4+math.pi/8; col(x0+round(math.cos(a)*4.4),z0+round(math.sin(a)*4.4),Y+3,Y+9)
        s.disc(x0,Y+10,z0,5.6,'smooth_quartz',2.9); s.disc(x0,Y+11,z0,5.2,'smooth_red_sandstone',1.5); s.disc(x0,Y+12,z0,3.8,'smooth_red_sandstone',1); s.disc(x0,Y+13,z0,2.4,'smooth_red_sandstone'); s.b(x0,Y+14,z0,'gold_block')
        s.b(x0,Y+3,z0,'chiseled_quartz_block'); s.b(x0,Y+4,z0,'lightning_rod' if sd<0 else 'sea_lantern')
        for z in(cz+20,cz+29): brazier(s,cx+sd*6,Y+1,z)
    # --- the stair down the south face
    zt=cz+33
    for k in range(47):
        y=Y-k; z=zt+k
        for x in range(cx-4,cx+5):
            edge=abs(x-cx)==4; s.b(x,y,z,'smooth_quartz' if edge else (stair('smooth_quartz','north') if k else 'smooth_quartz'))
            for q in range(1,7): 
                if y+q<=ground(x,z): s.b(x,y+q,z,'air')
            for q in range(y-1,min(y-1,ground(x,z))-1,-1): s.b(x,q,z,marble())
            for q in range(ground(x,z),y): s.b(x,q,z,marble())
            if edge: s.b(x,y+1,z,'quartz_block' if k%8 else 'chiseled_quartz_block'); 
            if edge and k%8==0: s.b(x,y+2,z,'lantern')
    return s

# =====================================================================================================
def pyramid():
    s=Site(); r=R(7); cx,cz=SITES['pyramid']; cx+=10; H=29
    skin=mix(r,('smooth_sandstone',8),('cut_sandstone',2),('sandstone',1))
    for k in range(H):
        w=H-k; y=G+1+k; m='gold_block' if k>=H-5 else None
        for x in range(-w,w+1):
            for z in range(-w,w+1):
                e=max(abs(x),abs(z))
                if e<w-2 and k<H-5: continue                                # hollow, so the game has less to place; the filling is below
                if e==w and not m:
                    f='east' if x==-w and abs(z)<w else 'west' if x==w and abs(z)<w else 'south' if z==-w and abs(x)<w else 'north' if z==w and abs(x)<w else None
                    s[(cx+x,y,cz+z)]=stair('smooth_sandstone',f) if f and k%2==0 else skin()
                else: s[(cx+x,y,cz+z)]=m or skin()
    # --- inside: the way in, then the hall of the weighing of the heart
    s.box(cx-14,G,cz-10,cx+14,G,cz+10,lambda x,y,z:'polished_blackstone' if (x+z)%2 else 'cut_sandstone')
    for y in range(G+1,G+13):
        for x in(-15,15): s.box(cx+x,y,cz-11,cx+x,y,cz+11,skin)
        for z in(-11,11): s.box(cx-15,y,cz+z,cx+15,y,cz+z,skin)
    s.box(cx-15,G+13,cz-11,cx+15,G+13,cz+11,skin); s.box(cx-14,G+1,cz-10,cx+14,G+12,cz+10,'air')
    for x in range(cx-14,cx+15,4):
        for z in(cz-6,cz+6): s.box(x,G+1,z,x,G+1,z,'chiseled_sandstone'); s.box(x,G+2,z,x,G+10,z,lambda a,y,c:'lapis_block' if y in(G+3,G+9) else 'gold_block' if y==G+10 else 'cut_sandstone'); s.box(x-1,G+11,z-1,x+1,G+11,z+1,'chiseled_sandstone'); s.b(x,G+12,z,'cut_sandstone')
        for z in(cz-10,cz+10): s.b(x+2,G+5,z,'chiseled_sandstone'); s.b(x+2,G+7,z,'lapis_block'); s.b(x+2,G+6,z,'shroomlight')
    s.box(cx-8,G+13,cz-6,cx+8,G+20,cz+6,skin); s.box(cx-7,G+12,cz-5,cx+7,G+19,cz+5,'air')
    for x in(cx-7,cx+7): s.box(x,G+16,cz-3,x,G+16,cz+3,'lapis_block'); s.b(x,G+16,cz,'shroomlight')
    s.box(cx-32,G+1,cz-1,cx-15,G+4,cz+1,'air'); s.box(cx-32,G,cz-2,cx-15,G,cz+2,'cut_sandstone')
    for x in range(cx-28,cx-15):
        s.box(x,G+1,cz-2,x,G+5,cz-2,'cut_sandstone'); s.box(x,G+1,cz+2,x,G+5,cz+2,'cut_sandstone'); s.box(x,G+5,cz-1,x,G+5,cz+1,'cut_sandstone')
        if x%5==0: s.b(x,G+3,cz-2,'shroomlight'); s.b(x,G+3,cz+2,'shroomlight')
    # gateway
    for z in(-4,-3,3,4): s.box(cx-32,G+1,cz+z,cx-29,G+9-abs(abs(z)-3),cz+z,'cut_sandstone')
    s.box(cx-32,G+6,cz-4,cx-29,G+8,cz+4,'cut_sandstone'); s.box(cx-33,G+9,cz-5,cx-29,G+9,cz+5,'smooth_sandstone'); s.box(cx-33,G+7,cz-2,cx-33,G+7,cz+2,'lapis_block'); s.b(cx-33,G+7,cz,'gold_block'); s.box(cx-32,G+1,cz-2,cx-29,G+5,cz+2,'air')
    # the scales: a heart against a feather
    x0=cx-5; s.box(x0-1,G+1,cz-3,x0+1,G+1,cz+3,'smooth_sandstone'); s.box(x0,G+2,cz,x0,G+6,cz,'gold_block'); s.box(x0,G+7,cz-3,x0,G+7,cz+3,'gold_block')
    for z,p,y in((-3,'redstone_block',4),(3,'white_wool',4)): s.box(x0,G+5,cz+z,x0,G+6,cz+z,'chain[axis=y]'); s.b(x0,G+y,cz+z,slab('smooth_sandstone','top')); s.b(x0,G+y+1,cz+z,p); 
    # Anubis stands over it
    s.box(cx+1,G+1,cz-3,cx+7,G+1,cz+3,'cut_sandstone'); s.box(cx+1,G+1,cz-3,cx+1,G+1,cz+3,'lapis_block'); carve(s,statues.anubis(),15,(cx+4,G+2,cz),-90,head=1.25)
    for z in(-8,8):                                                        # sarcophagi
        s.box(cx-6,G+1,cz+z-1,cx-2,G+1,cz+z+1,'gold_block'); s.box(cx-6,G+2,cz+z,cx-2,G+2,cz+z,'lapis_block'); s.b(cx-6,G+2,cz+z,'gold_block')
    # --- the avenue: obelisks and sphinxes
    for sd in(-1,1):
        z=cz+sd*9; x=cx-38; s.box(x-1,G+1,z-1,x+1,G+1,z+1,'cut_sandstone'); s.box(x,G+2,z,x,G+13,z,lambda a,y,c:'chiseled_sandstone' if y%3==0 else 'cut_sandstone'); s.b(x,G+14,z,'gold_block'); s.b(x,G+15,z,'end_rod[facing=up]')
        for x in(cx-45,cx-53):
            z=cz+sd*7
            s.box(x-2,G+1,z-3,x+2,G+1,z+3,'cut_sandstone'); carve(s,statues.sphinx(),9,(x,G+2,z),180 if sd>0 else 0)
    # two small pyramids behind, and palms
    for x0,z0,n in((cx+20,cz-40,8),(cx+24,cz+40,7)):
        for k in range(n): 
            w=n-k-1; s.box(x0-w,G+1+k,z0-w,x0+w,G+1+k,z0+w,skin if k<n-2 else 'gold_block')
    for x0,z0,h in((cx-40,cz-24,7),(cx-34,cz+27,8),(cx-49,cz+20,6),(cx-26,cz-37,7),(cx-52,cz-17,7)):
        palm(s,x0,z0,h)
    # the pool
    for x in range(cx-50,cx-41):
        for z in range(cz-33,cz-26): e=x in(cx-50,cx-42) or z in(cz-33,cz-27); s.b(x,G,z,'cut_sandstone' if e else 'water'); s.b(x,G-1,z,'cut_sandstone'); 
    for x,z in((-48,-31),(-45,-29)): s.b(cx+x,G+1,cz+z,'lily_pad')
    return s

# =====================================================================================================
def library():
    """The Library of Alexandria: a Greek hall behind an Egyptian gate, as the Ptolemies mixed them. u is east, v is south, from the middle."""
    s=Site(); r=R(23); cx,cz=SITES['library']; SQ='smooth_quartz'; CU='oxidized_cut_copper'
    B=lambda u0,y0,v0,u1,y1,v1,st: s.box(cx+u0,G+y0,cz+v0,cx+u1,G+y1,cz+v1,st)
    b=lambda u,y,v,st: s.b(cx+u,G+y,cz+v,st)
    wall=mix(r,('smooth_sandstone',8),('cut_sandstone',3),('sandstone',1)); band=lambda x,y,z:('lapis_block','gold_block','red_terracotta')[(x+z)%3]
    B(-23,0,-29,23,0,30,lambda x,y,z:SQ if (x//2+z//2)%2 else 'cut_sandstone')
    for u in(-23,23): B(u,0,-29,u,0,30,'peruna:bronze_block')
    for v in(-29,30): B(-23,0,v,23,0,v,'peruna:bronze_block')
    # --- the great hall
    s.cyl(cx,G,G+2,cz-27,9,SQ); B(-19,1,-28,19,2,7,SQ)
    for u in range(-18,19): b(u,2,8,stair(SQ,'north')); b(u,1,8,SQ); b(u,1,9,stair(SQ,'north'))
    B(-16,2,-26,16,2,1,lambda x,y,z:'lapis_block' if (abs(x-cx)+abs(z-cz))%8==0 else 'polished_diorite' if (abs(x-cx)+abs(z-cz))%8==4 else SQ)
    for u in(-17,17):
        B(u,3,-27,u,16,2,wall)
        for v in range(-27,3,5): B(u+(1 if u>0 else -1),3,v,u+(1 if u>0 else -1),16,v,'quartz_pillar[axis=y]'); b(u+(1 if u>0 else -1),16,v,'chiseled_quartz_block')
        e=u+(1 if u>0 else -1)
        for v in range(-26,2): 
            if (v+27)%5: b(e,3,v,SQ); b(e,4,v,slab(SQ)); b(e,12,v,slab(SQ,'top')); b(e,16,v,stair(SQ,'west' if u>0 else 'east','top'))
        for v in range(-25,2,5): B(u,13,v,u,15,v+1,'light_blue_stained_glass'); B(u,6,v,u,10,v+1,'chiseled_sandstone')
    for v in(-27,2): B(-17,3,v,17,16,v,wall)
    B(-16,3,-26,16,16,1,'air')
    B(-18,17,-28,18,17,7,band); B(-16,17,-26,16,17,1,lambda x,y,z:'glowstone' if (x*7+z*13)%41==0 else 'gold_block' if (x*5+z*11)%17==0 else 'blue_concrete')
    B(-17,17,3,17,17,5,SQ); B(-19,18,-29,19,18,8,SQ)                       # the painted band, the star ceiling, the cornice
    for u in(-17,-11,-5,4,10,16):
        pillar(s,cx+u,cz+5,G+3,G+16); B(u,5,5,u+1,5,6,'lapis_block'); B(u,14,5,u+1,14,6,'gold_block'); B(u,15,5,u+1,15,6,'oxidized_copper')
    dentils(s,cx-19,cz-29,cx+19,cz+8,G+17)
    for k in range(0,20):                                                   # the green copper roof, with a winged sun in the gable
        y=19+k//2
        for v in range(-29,9):
            for sd in(-1,1): b(sd*(19-k),y,v,slab(CU,'bottom' if k%2==0 else 'top'))
        for v in(-27,6): B(-18+k,y,v,18-k,y,v,'deepslate_tiles') if k<18 else None
        for sd in(-1,1): b(sd*(19-k),y,8,SQ if k%2 else slab(SQ)); b(sd*(19-k),y,-29,SQ if k%2 else slab(SQ))
    B(-1,21,7,1,23,7,'gold_block'); b(0,22,7,'red_terracotta')
    for sd in(-1,1): B(sd*2,22,7,sd*8,22,7,'lapis_block'); B(sd*2,21,7,sd*6,21,7,'oxidized_copper'); B(sd*2,20,7,sd*4,20,7,'red_terracotta')
    for v in(-29,8): b(0,29,v,'gold_block'); b(0,30,v,'gold_block')
    B(-3,3,2,3,9,2,'air')
    for u in(-4,4): B(u,3,2,u,10,2,'gold_block')
    B(-3,10,2,3,10,2,'gold_block'); B(-2,11,2,2,11,2,'lapis_block'); b(0,11,2,'gold_block')
    # the shelves: books, and the ends of rolled papyrus
    def shelf(ax): return lambda x,y,z: 'bookshelf' if r.rand()<.65 else 'stripped_birch_log[axis=%s]'%ax if r.rand()<.8 else 'birch_planks'
    for sd in(-1,1):
        B(sd*16,3,-26,sd*16,6,1,shelf('x')); B(sd*16,7,-26,sd*16,7,1,'dark_oak_planks')
        B(sd*10,8,-26,sd*16,8,1,'spruce_planks'); B(sd*9,8,-26,sd*9,8,1,SQ)      # the gallery
        B(sd*16,9,-26,sd*16,12,1,shelf('x'))
        for v in range(-26,2): b(sd*15,13,v,slab('dark_oak')); b(sd*9,9,v,'spruce_fence')
        for v in(-24,-19,-14,-9,-4,1):
            B(sd*9,3,v,sd*9,3,v,'chiseled_sandstone'); B(sd*9,4,v,sd*9,16,v,'quartz_pillar[axis=y]'); B(sd*9,7,v,sd*9,8,v,'chiseled_quartz_block'); b(sd*9,16,v,'gold_block'); b(sd*9,5,v,'lapis_block')
            for y in range(3,7): b(sd*16,y,v,'dark_oak_log')
            for y in range(9,13): b(sd*16,y,v,'dark_oak_log')
        for v in(-24,-19,-14,-9):
            B(sd*12,3,v,sd*15,5,v,shelf('z')); B(sd*12,6,v,sd*15,6,v,slab('dark_oak')); B(sd*12,3,v,sd*12,5,v,'dark_oak_log')
        for v in(-26,-21,-16,-11,-6,-1): b(sd*12,7,v,'lantern[hanging=true]'); b(sd*12,16,v,'lantern[hanging=true]')
        for v in(-21,-11): b(sd*11,9,v,'lectern[facing=%s]'%('west' if sd>0 else 'east'))
        B(sd*14,8,-5,sd*15,8,1,'air')                                       # the way up
        for k in range(6):
            for u in(14,15): b(sd*u,3+k,-k,stair('spruce','north')); B(sd*u,3,-k,sd*u,2+k,-k,'spruce_planks') if k else None
        for v in range(-4,2): b(sd*13,9,v,'spruce_fence')
    # reading tables down the nave
    for sd in(-1,1):
        for v0 in(-24,-6):
            for v in range(v0,v0+4):
                b(sd*5,3,v,slab('dark_oak','top'))
                for q in(-1,1): b(sd*5+q,3,v,stair('spruce','west' if q<0 else 'east'))
            b(sd*5,4,v0+1,'candle[candles=3,lit=true]'); b(sd*5,4,v0+3,'lantern')
        b(sd*3,3,-1,'lectern[facing=south]')
    # Eratosthenes measured the whole Earth from here
    B(-1,3,-15,1,3,-13,'polished_blackstone'); B(0,4,-14,0,5,-14,'peruna:bronze_block')
    s.ball(cx,G+9,cz-14,3.4,3.4,3.4,lambda x,y,z:'green_concrete' if math.sin(x*1.1+1)+math.sin(y*1.3)+math.sin(z*.9+x*.5)>.7 else 'light_blue_concrete')
    for k in range(60): a=k*math.pi/30; b(math.cos(a)*4.6,9+math.sin(a)*4.6,-14,'peruna:bronze_block')
    # --- the apse, with Serapis, the god the Ptolemies made from Osiris and Zeus
    for y in range(3,17):
        for u in range(-9,10):
            for v in range(-36,-26):
                d=math.hypot(u,v+27)
                if d<=9 and (v<-27 or abs(u)<=7) and (v<-27 or y<15): b(u,y,v,wall() if d>8 and v<-27 else 'air')
    for u in(-8,8): B(u,3,-27,u,15,-27,'gold_block')
    B(-7,15,-27,7,15,-27,'air'); B(-8,16,-27,8,16,-27,'gold_block')
    s.cyl(cx,G+17,G+17,cz-27,9.4,lambda x,y,z:band(x,y,z) if z<cz-28 else s.get((x,y,z),SQ))
    for y in range(18,25):
        w=9.4*math.sqrt(max(0,1-((y-18)/7)**2))
        for u in range(-10,11):
            for v in range(-37,-28):
                if math.hypot(u,v+27)<=w: s.keep(cx+u,G+y,cz+v,CU)
    B(-3,3,-34,3,4,-30,SQ); B(-3,4,-30,3,4,-30,'lapis_block')
    B(-4,3,-34,4,8,-34,'gold_block'); B(-4,9,-34,4,9,-34,slab('polished_blackstone')); carve(s,statues.serapis(),12,(cx,G+4,cz-32),neck=.675,head=1.4)
    for u in(-6,6): brazier(s,cx+u,G+3,cz-30)
    # --- the court: covered walks either side of a pool
    for sd in(-1,1):
        B(sd*22,1,9,sd*22,11,25,wall); B(sd*22,8,9,sd*22,8,25,band); B(sd*19,1,8,sd*22,9,8,wall); B(sd*19,1,25,sd*22,9,25,wall)
        for v in range(10,25):
            for k in range(8): b(sd*(15+k),9+k//2,v,slab(CU,'bottom' if k%2==0 else 'top'))
            b(sd*21,1,v,stair(SQ,'east' if sd>0 else 'west'))
        B(sd*16,8,10,sd*16,8,24,SQ)
        for v in(11,15,19,23): B(sd*16,1,v,sd*16,1,v,'chiseled_quartz_block'); B(sd*16,2,v,sd*16,6,v,'quartz_pillar[axis=y]'); b(sd*16,7,v,'chiseled_quartz_block'); b(sd*19,8,v,'lantern[hanging=true]'); b(sd*19,9,v,'dark_oak_log[axis=x]'); B(sd*20,9,v,sd*21,9,v,'dark_oak_log[axis=x]'); B(sd*17,9,v,sd*18,9,v,'dark_oak_log[axis=x]')
        for v,h in((12,6),(22,7)): B(sd*9-1,0,v-1,sd*9+1,0,v+1,'grass_block'); palm(s,cx+sd*9,cz+v,h)
    B(-4,0,12,4,0,22,'cut_sandstone'); B(-4,-1,12,4,-1,22,'prismarine'); B(-3,0,13,3,0,21,'water')
    for u,v in((-2,14),(2,16),(-1,19),(3,20)): b(u,1,v,'lily_pad')
    # --- the gate: two Egyptian towers with a Greek gable between them
    for y in range(1,21):
        o=20-y//7; st=band if y in(4,19) else wall
        for sd in(-1,1): B(sd*5,y,25,sd*o,y,29-y//11,st)
    for sd in(-1,1):
        B(sd*4,21,24,sd*19,21,29,SQ); B(sd*4,22,24,sd*19,22,29,slab('smooth_sandstone'))
        for u in(8,15):
            B(sd*u,1,30,sd*u,26,30,'stripped_spruce_log'); B(sd*u+1,23,30,sd*u+3,25,30,'cyan_wool' if u==8 else 'white_wool'); B(sd*u+1,24,30,sd*u+3,24,30,'yellow_wool')
        for u in(11,12): B(sd*u,8,29,sd*u,10,29,'lapis_block' if u==11 else 'red_terracotta'); B(sd*u,12,28,sd*u,15,28,'red_terracotta' if u==11 else 'gold_block')
        B(sd*4,1,26,sd*4,11,29,'cut_sandstone')
    B(-4,9,26,4,11,29,'cut_sandstone'); B(-4,10,30,4,10,30,'lapis_block'); B(-1,9,30,1,11,30,'gold_block'); b(0,10,30,'red_terracotta')
    B(-5,12,25,5,12,30,SQ)
    for k in range(5): B(-4+k,13+k//2,26,4-k,13+k//2,29,SQ); [b(sd*(5-k),13+k//2,v,slab(CU,'bottom' if k%2==0 else 'top')) for sd in(-1,1) for v in range(25,31)]
    B(0,15,25,0,15,30,slab(CU))
    for sd in(-1,1):                                                        # two obelisks of pink granite: "Cleopatra's needles" stood in this city
        B(sd*8-1,1,33,sd*8+1,1,35,'cut_sandstone'); B(sd*8,2,34,sd*8,15,34,lambda x,y,z:'chiseled_red_sandstone' if y%4==1 else 'polished_granite'); b(sd*8,16,34,'gold_block'); b(sd*8,17,34,'end_rod[facing=up]')
        brazier(s,cx+sd*4,G+1,cz+32,'chiseled_sandstone')
    return s

# =====================================================================================================
def celtic():
    s=Site(); r=R(9); cx,cz=SITES['celtic']
    st=mix(r,('stone',4),('andesite',3),('mossy_cobblestone',2),('cobblestone',1),('tuff',1))
    def menhir(x,z,h,w=1,lean=0,dx=0,dz=0):
        for y in range(h):
            k=w if y<h-1 else max(0,w-1)
            for a in range(-k,k+1):
                for b in range(-(w//2),w//2+1): 
                    q=a if abs(dz)>abs(dx) else b; p=b if abs(dz)>abs(dx) else a; s.b(x+q,G+1+y,z+p,st())
    s.disc(cx,G,cz,24,mix(r,('grass_block',7),('moss_block',4),('coarse_dirt',1)))
    s.disc(cx,G,cz,29,'coarse_dirt',26.5); s.disc(cx,G-1,cz,29,'dirt',26.5)     # the ditch round the ring
    ring=18
    for k in range(18):                                                     # outer ring, joined by lintels except where it has fallen
        a=2*math.pi*k/18; x,z=cx+math.cos(a)*ring,cz+math.sin(a)*ring
        if k==0: continue                                                   # the way in, facing the tree
        gone=k in(6,13); h=3 if gone else 6
        for y in range(h):
            for t in(-1,0,1): s.b(x-math.sin(a)*t,G+1+y,z+math.cos(a)*t,st())
        if not gone and k not in(5,12,17):
            b=2*math.pi*(k+1)/18; s.line((x,G+7,z),(cx+math.cos(b)*ring,G+7,cz+math.sin(b)*ring),lambda c:st())
    s.box(cx-14,G+1,cz+13,cx-9,G+1,cz+14,st)                                # fallen stone
    for k in range(5):                                                      # five great trilithons in a horseshoe
        a=math.pi+(k-2)*.78; x,z=cx+math.cos(a)*10.5,cz+math.sin(a)*10.5; h=8+(2-abs(k-2))
        for sd in(-1,1):
            for y in range(h):
                for t in(1,2): 
                    for u in(0,1): s.b(x-math.sin(a)*t*sd+math.cos(a)*u,G+1+y,z+math.cos(a)*t*sd+math.sin(a)*u,st())
        for t in np.arange(-2.5,2.6,.5):
            for u in(0,1): s.b(x-math.sin(a)*t+math.cos(a)*u,G+1+h,z+math.cos(a)*t+math.sin(a)*u,st())
    s.box(cx-2,G+1,cz-1,cx+1,G+1,cz+1,'polished_andesite'); s.b(cx,G+2,cz,'candle[candles=3,lit=true]'); s.b(cx-1,G+2,cz-1,'candle[candles=2,lit=true]')
    s.disc(cx,G,cz,5.4,'calcite',4.4)                                      # a white sun ring, with a line to where the sun rises
    s.box(cx+6,G,cz,cx+16,G,cz,'calcite')
    menhir(cx+27,cz-5,5); menhir(cx+27,cz+5,5); s.b(cx+27,G+6,cz-5,'soul_lantern'); s.b(cx+27,G+6,cz+5,'soul_lantern')
    # --- the passage tomb: a green mound with a white face, open to the rising sun
    mx,mz=cx-6,cz-41; Rm=15
    for x in range(-Rm,Rm+1):
        for z in range(-Rm,Rm+1):
            d=math.hypot(x,z)
            if d>Rm: continue
            h=int(9*math.sqrt(max(0,1-(d/(Rm+1))**2)))+1
            for y in range(1,h+1):
                face=d>Rm-1.2 and z>-4
                s.b(mx+x,G+y,mz+z,('calcite' if r.rand()<.8 else 'cobbled_deepslate') if face and y<=4 else 'grass_block' if y==h else 'dirt')
    for k in range(40):
        a=k*2*math.pi/40; x,z=mx+math.cos(a)*(Rm+1),mz+math.sin(a)*(Rm+1); s.b(x,G+1,z,st())
    s.box(mx-1,G+1,mz-2,mx+1,G+3,mz+Rm+2,'air')
    for z in range(mz-2,mz+Rm): 
        for y in range(G+1,G+5): s.b(mx-2,y,z,st()); s.b(mx+2,y,z,st())
        s.box(mx-1,G+4,z,mx+1,G+4,z,st)
    s.ball(mx,G+3,mz-4,5,4.5,5,st); s.ball(mx,G+3,mz-4,4,3.6,4,'air'); s.disc(mx,G,mz-4,5,'polished_andesite'); s.box(mx-1,G+1,mz-1,mx+1,G+3,mz+2,'air')
    s.box(mx-1,G+1,mz-7,mx+1,G+1,mz-7,'smooth_stone'); s.b(mx,G+2,mz-7,'soul_lantern'); s.box(mx-3,G+1,mz+Rm+2,mx+3,G+2,mz+Rm+2,st); s.box(mx-1,G+1,mz+Rm+2,mx+1,G+2,mz+Rm+2,'air'); s.box(mx-1,G+5,mz+Rm-1,mx+1,G+5,mz+Rm,'chiseled_stone_bricks')
    # Cernunnos, the horned one, seated by the water
    x,z=cx-36,cz+17; y=min(ground(x+a,z+b) for a in(-6,0,6) for b in(-6,0,6))
    for a in range(-8,9):
        for b in range(-8,9):
            d=math.hypot(a,b)
            if d<8: s.box(x+a,min(y,ground(x+a,z+b)),z+b,x+a,y+(4 if d<6.6 else 2 if d<7.4 else 1),z+b,mix(r,('mossy_cobblestone',3),('stone',2),('andesite',1))) if d<7.4 or r.rand()<.6 else None
    carve(s,statues.cernunnos(),26,(x,y+5,z),90)
    # --- the wishing tree, an old oak hung with ribbons, and the feast fire
    tx,tz=cx-2,cz+38; 
    s.line((tx,G+1,tz),(tx+1,G+9,tz),'oak_log',1.9,1.4)
    for k in range(6):
        a=k*math.pi/3; e=(tx+math.cos(a)*7,G+12+2*(k%2),tz+math.sin(a)*7); s.line((tx+1,G+8,tz),e,'oak_log',.9,.5); s.ball(*e,4.3,2.7,4.3,'oak_leaves[persistent=true]',keep=True,rough=.2,rnd=r)
    s.ball(tx,G+15,tz,5,3,5,'oak_leaves[persistent=true]',keep=True,rough=.2,rnd=r)
    for k in range(22):
        a=r.uniform(0,6.28); d=r.uniform(3,9); x,z=round(tx+math.cos(a)*d),round(tz+math.sin(a)*d)
        ys=[y for (X,y,Z) in s if X==x and Z==z and y>G+6]
        if ys: y=min(ys)-1; s.keep(x,y,z,['red','white','yellow','light_blue','green'][k%5]+'_wool')
    for k in range(8): a=k*math.pi/4; s.b(cx+24+math.cos(a)*3,G+1,cz+27+math.sin(a)*3,'cobblestone_slab')
    s.b(cx+24,G+1,cz+27,'campfire[lit=true,signal_fire=true]'); s.b(cx+24,G,cz+27,'hay_block')
    return s

# =====================================================================================================
def oak(s,x,z,r,h=None,y=None):
    y=ground(x,z)+1 if y is None else y; h=h or r.randint(10,16)
    s.line((x,y,z),(x,y+h,z),LOG,.9 if h>13 else 0)
    for dx,dz in((1,0),(-1,0),(0,1),(0,-1)): r.rand()<.7 and s.b(x+dx,y,z+dz,LOG)
    n=r.randint(3,5)
    for k in range(n):
        a=k*2*math.pi/n+r.rand(); L=r.uniform(3,5.5); e=(x+math.cos(a)*L,y+h-3+r.uniform(-2,2),z+math.sin(a)*L); s.line((x,y+h-6,z),e,log((math.cos(a),.3,math.sin(a)))); s.ball(*e,3.6,2.2,3.6,LEAF,keep=True,rough=.25,rnd=r)
    s.ball(x,y+h,z,4.2,2.8,4.2,LEAF,keep=True,rough=.25,rnd=r)
def perun_forest():
    """Peryn, Perun's shrine near Novgorod: an idol in a round ditch with eight petals, a fire burning in each."""
    s=Site(); r=R(11); cx,cz=SITES['perun']
    s.disc(cx,G,cz,21,mix(r,('grass_block',5),('moss_block',2),('podzol',2)))
    for k in range(8):
        a=k*math.pi/4+math.pi/8; x,z=cx+round(math.cos(a)*13),cz+round(math.sin(a)*13)
        s.disc(x,G,z,4.6,'air'); s.disc(x,G-1,z,4.6,'coarse_dirt')
    s.disc(cx,G,cz,13,'air',9.5); s.disc(cx,G-1,cz,13,'coarse_dirt',9.5)
    for k in range(8):
        a=k*math.pi/4+math.pi/8; x,z=cx+round(math.cos(a)*14),cz+round(math.sin(a)*14); s.b(x,G-1,z,'chiseled_stone_bricks'); s.b(x,G,z,'campfire[lit=true]')
        for q in range(6): b=q*math.pi/3; s.b(x+math.cos(b)*2,G,z+math.sin(b)*2,'cobblestone_slab')
    s.disc(cx,G,cz,9.4,mix(r,('gravel',2),('coarse_dirt',2),('grass_block',3))); s.disc(cx,G+1,cz,4.4,'polished_andesite'); s.disc(cx,G+2,cz,3.4,'polished_andesite')
    for q in range(-2,3): s.box(cx+8+0,G,cz+q,cx+22,G,cz+q,mix(r,('gravel',2),('coarse_dirt',2)))  # causeway east
    # the idol, facing the way in (east): oak, with the silver head and golden moustache of the one in Kyiv
    s.disc(cx,G+3,cz,2.6,'chiseled_stone_bricks'); carve(s,statues.perun(),26,(cx,G+4,cz),90)
    # the wood itself, with a gap for the road
    pts=[]
    for _ in range(9000):
        a=r.uniform(0,2*math.pi); d=r.uniform(27,57); x,z=cx+math.cos(a)*d,cz+math.sin(a)*d
        if not dry(x,z,5) or (abs(z-cz)<7 and x>cx) or math.hypot(x,z)<62: continue
        if all(math.hypot(x-p,z-q)>8.2 for p,q in pts): pts.append((x,z))
    for x,z in pts: oak(s,round(x),round(z),r)
    # one tree split by lightning
    x,z=cx+20,cz-17; y=ground(x,z)+1; s.line((x,y,z),(x,y+7,z),'peruna:sacred_oak_log',1); s.b(x,y+8,z,'magma_block'); s.line((x+2,y,z+1),(x+10,y,z+5),log((1,0,.5)),.8); s.b(x+1,y+7,z,'coal_block')
    return s

# =====================================================================================================
def baba_yaga():
    s=Site(); r=R(13); cx,cz=SITES['yaga']
    s.disc(cx,G,cz,17,mix(r,('podzol',5),('coarse_dirt',2),('moss_block',2),('mud',1)))
    # legs: yellow, scaly, three toes and a claw, standing with one foot forward
    leg=mix(r,('yellow_terracotta',4),('orange_terracotta',2)); F=G+13
    for sd,off in((-1,-2),(1,2)):
        x=cx+sd*3; z=cz+off
        s.line((x,F-1,cz),(x,G+6,z+3),lambda c:leg(),1.9,1.3); s.line((x,G+6,z+3),(x,G+1,z),lambda c:leg(),1.2,1)
        for dx,dz in((0,-1),(-1,-1),(1,-1),(0,1)):
            n=4 if dz<0 else 2
            for q in range(1,n): s.b(x+dx*q*(.8 if dx else 1),G+1,z+dz*q,leg())
            s.b(x+dx*n*.8,G+1,z+dz*n,'polished_blackstone')
    # hut: logs, crooked, windows lit, facing north to the road
    hw=5; P='dark_oak_planks'; Lx='spruce_log[axis=x]'; Lz='spruce_log[axis=z]'
    s.box(cx-hw,F,cz-hw,cx+hw,F,cz+hw,P); s.box(cx-hw-1,F-1,cz-3,cx+hw+1,F-1,cz-3,'dark_oak_log[axis=x]'); s.box(cx-hw-1,F-1,cz+3,cx+hw+1,F-1,cz+3,'dark_oak_log[axis=x]')
    for y in range(F+1,F+6):
        s.box(cx-hw,y,cz-hw,cx+hw,y,cz-hw,Lx if y%2 else 'stripped_spruce_log[axis=x]'); s.box(cx-hw,y,cz+hw,cx+hw,y,cz+hw,Lx if y%2 else 'stripped_spruce_log[axis=x]'); s.box(cx-hw,y,cz-hw+1,cx-hw,y,cz+hw-1,Lz if y%2 else 'stripped_spruce_log[axis=z]'); s.box(cx+hw,y,cz-hw+1,cx+hw,y,cz+hw-1,Lz if y%2 else 'stripped_spruce_log[axis=z]')
        s.box(cx-hw+1,y,cz-hw+1,cx+hw-1,y,cz+hw-1,'air')
    for x in(-hw,hw):
        for z in(-hw,hw): s.box(cx+x,F-1,cz+z,cx+x,F+5,cz+z,'dark_oak_log')
    for k in range(hw+3):                                                   # steep roof, sagging in the middle
        y=F+5+k+(k>2)*(k-2)//1*1; w=hw+2-k
        if w<0: break
        for z in range(cz-hw-2,cz+hw+3):
            sag=1 if abs(z-cz)<3 and k>3 else 0
            for sd in(-1,1):
                s.b(cx+sd*w,y-sag,z,stair('dark_oak','east' if sd<0 else 'west') if w else 'dark_oak_planks')
                if k>2: s.b(cx+sd*w,y-1-sag,z,mix(r,('dark_oak_planks',4),('moss_block',1))())
        for z in(cz-hw,cz+hw): 
            for x in range(cx-w+1,cx+w): s.b(x,y,z,P); (k>2) and s.b(x,y-1,z,P)
    s.box(cx-hw+1,F+6,cz-hw+1,cx+hw-1,F+6,cz+hw-1,lambda x,y,z:s.get((x,y,z),'air'))
    for z in(-hw,hw): s.box(cx-1,F+8,cz+z,cx+1,F+8,cz+z,'lime_stained_glass'); s.b(cx,F+9,cz+z,'lime_stained_glass')
    for z in(-2,2): 
        for x in(-hw,hw): s.b(cx+x,F+3,cz+z,'lime_stained_glass'); s.b(cx+x,F+2,cz+z,'lime_stained_glass'); s.b(cx+x*1.2,F+3,cz+z+1,f'dark_oak_trapdoor[open=true,facing={"west" if x<0 else "east"}]'); s.b(cx+x*1.2,F+3,cz+z-1,f'spruce_trapdoor[open=true,facing={"west" if x<0 else "east"}]')
    for sd,h in((-1,'left'),): s.b(cx,F+1,cz-hw,'dark_oak_door[facing=south,half=lower,open=false]'); s.b(cx,F+2,cz-hw,'dark_oak_door[facing=south,half=upper,open=false]')
    s.box(cx-2,F,cz-hw-2,cx+2,F,cz-hw-1,P); 
    for x in(-2,2): s.box(cx+x,F+1,cz-hw-2,cx+x,F+3,cz-hw-2,'dark_oak_fence')
    s.b(cx-1,F+1,cz-hw-2,'dark_oak_fence'); s.b(cx+2,F+4,cz-hw-2,'skeleton_skull[rotation=0]'); s.b(cx-2,F+4,cz-hw-2,'lantern')
    for y in range(G+1,F+1): s.b(cx+1,y,cz-hw-3,'ladder[facing=north]'); s.b(cx+1,y,cz-hw-2,'spruce_log') 
    ridge=max(q for (x,q,z) in s if x==cx and abs(z-cz)<=hw+2 and 'dark_oak' in s[(x,q,z)])
    for sd,n in((-1,8),(1,5)):                                              # the ridge beam runs on past both ends and rises
        for k in range(n): s.b(cx,ridge+k//2,cz+sd*(hw+2+k),'dark_oak_planks' if k<2 else slab('dark_oak','top' if k%2 else 'bottom'))
    for sd in(-1,1):                                                        # two dormers in each slope
        for z in(cz-3,cz+3):
            for d in range(3,7): 
                for q in(-1,0,1): s.b(cx+sd*d,F+8,z+q,'dark_oak_planks'); s.b(cx+sd*d,F+9,z+q,stair('dark_oak','south' if q<0 else 'north') if q else 'dark_oak_planks')
                s.b(cx+sd*d,F+10,z,slab('dark_oak'))
            s.b(cx+sd*6,F+8,z,'lime_stained_glass'); s.b(cx+sd*7,F+7,z,slab('dark_oak','top'))
    for k in range(150):                                                    # roots and needles hanging from the floor
        a=r.uniform(0,6.28); x,z=cx+math.cos(a)*r.uniform(4,6.6),cz+math.sin(a)*r.uniform(4,6.6)
        if z<cz-hw-1.5 and abs(x-cx)<3.5: continue
        for q in range(r.randint(1,4)): s.keep(x,F-1-q,z,'spruce_leaves[persistent=true]')
    # chimney
    s.box(cx+3,F+1,cz+3,cx+3,F+14,cz+3,mix(r,('cobblestone',3),('mossy_cobblestone',2))); s.b(cx+3,F+15,cz+3,'campfire[lit=true]')
    # inside: the great stove with a bed on top, cauldron, mortar and pestle, herbs
    s.box(cx+1,F+1,cz+2,cx+4,F+2,cz+4,'white_terracotta'); s.b(cx+1,F+1,cz+3,'blast_furnace[facing=west,lit=true]'); s.b(cx+2,F+3,cz+4,'red_bed[facing=west,part=foot]'); s.b(cx+1,F+3,cz+4,'red_bed[facing=west,part=head]'); s.box(cx+3,F+3,cz+3,cx+3,F+5,cz+3,'mossy_cobblestone')
    s.b(cx-1,F+1,cz,'campfire[lit=true]'); s.b(cx-1,F+2,cz,'cauldron'); s.b(cx-1,F+5,cz,'chain[axis=y]')
    s.box(cx-4,F+1,cz+3,cx-4,F+1,cz+4,'barrel[facing=up]'); s.b(cx-4,F+2,cz+4,'skeleton_skull[rotation=6]'); s.b(cx-4,F+2,cz+3,'candle[candles=3,lit=true]'); s.box(cx-4,F+1,cz-1,cx-4,F+3,cz-1,'bookshelf'); s.b(cx-4,F+1,cz+1,'brewing_stand'); s.b(cx-4,F+1,cz-3,'crafting_table')
    for x,z in((-3,-3),(0,3)): s.b(cx+x,F+1,cz+z,'lantern')
    s.b(cx+3,F+1,cz-3,'cauldron'); s.b(cx+3,F+2,cz-3,'end_rod[facing=up]')                       # her mortar, which she flies in
    s.box(cx+4,F+1,cz-1,cx+4,F+1,cz,'hay_block')
    # the fence of bones, skulls on top, with light in some of them
    Rf=14
    for k in range(44):
        a=2*math.pi*k/44; x,z=round(cx+math.cos(a)*Rf),round(cz+math.sin(a)*Rf)
        if abs(a-1.5*math.pi)<.24: continue
        if k%2==0: s.box(x,G+1,z,x,G+3,z,'bone_block'); s.b(x,G+4,z,f'skeleton_skull[rotation={int(((a/(2*math.pi))*16+4)%16)}]'); 
        else: s.box(x,G+1,z,x,G+2,z,'dark_oak_fence')
        if k%8==0: s.b(x,G+4,z,'jack_o_lantern[facing=%s]'%O[int(((math.degrees(a)+90+45)%360)//90)])
    for x in(-3,3): s.box(cx+x,G+1,cz-Rf,cx+x,G+5,cz-Rf,'bone_block'); s.b(cx+x,G+6,cz-Rf,'skeleton_skull[rotation=0]'); s.b(cx+x*.67,G+5,cz-Rf,'soul_lantern[hanging=true]')
    s.box(cx-3,G+6,cz-Rf,cx+3,G+6,cz-Rf,'bone_block[axis=x]'); s.b(cx,G+7,cz-Rf,'skeleton_skull[rotation=0]'); s.b(cx-3,G+7,cz-Rf,'skeleton_skull[rotation=0]'); s.b(cx+3,G+7,cz-Rf,'skeleton_skull[rotation=0]')
    for x,z,b in((-8,3,'pumpkin'),(-9,5,'pumpkin'),(-7,6,'brown_mushroom_block'),(9,-4,'red_mushroom_block'),(8,6,'hay_block'),(9,-5,'mushroom_stem')): s.b(cx+x,G+1,cz+z,b)
    # the dark wood
    pts=[]
    for _ in range(6000):
        a=r.uniform(0,2*math.pi); d=r.uniform(20,42); x,z=cx+math.cos(a)*d,cz+math.sin(a)*d
        if not dry(x,z,4) or math.hypot(x,z)<70 or (z<cz and abs(x-cx)<5): continue
        if all(math.hypot(x-p,z-q)>5 for p,q in pts): pts.append((x,z))
    for i,(x,z) in enumerate(pts):
        x,z=round(x),round(z); y=ground(x,z)+1; h=r.randint(13,23)
        if i%9==0:                                                          # dead tree
            s.line((x,y,z),(x,y+h//2,z),'dark_oak_log'); 
            for k in range(3): a=r.uniform(0,6.28); s.line((x,y+h//2-k*2,z),(x+math.cos(a)*3,y+h//2+1-k*2,z+math.sin(a)*3),'dark_oak_log')
            s.b(x+1,y+h//2-3,z,'cobweb'); continue
        spruce(s,x,z,h)
    return s

# =====================================================================================================
def level(s,x0,z0,x1,z1,y,fill,top):
    """a terrace: ground filled up or dug away to a flat top at y"""
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            g=ground(x,z); edge=x in(x0,x1) or z in(z0,z1)
            for q in range(min(g,y),y): s[(x,q,z)]=(fill() if edge or q>=y-2 else 'dirt')
            if edge:
                for q in range(max(y-3,1),y): s[(x,q,z)]=fill()
            for q in range(y+1,g+1): s[(x,q,z)]='air'
            s[(x,y,z)]=top(x,y,z) if callable(top) else top
def hip(s,x0,z0,x1,z1,y,m,rise,flare=0,full=None):
    """a roof that falls to all four sides; rise(d) is its height d blocks in from the eave, flare lifts the corners"""
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            a,b=min(x-x0,x1-x),min(z-z0,z1-z); d=min(a,b); h=int(2*(rise(d)+flare*max(0,1-(a+b)/5))+.5); 
            if h%2: s[(x,y+h//2,z)]=slab(m); s[(x,y+h//2-1,z)]=slab(m,'top') if d<1 else (full or m+'s') 
            else: s[(x,y+h//2-1,z)]=slab(m,'top')
            if d>1: s[(x,y+h//2-2,z)]=full or m+'s'
def palace():
    """A Roman emperor's palace: gate, garden court, and a round domed hall like the Pantheon behind it. u is east, v is south."""
    s=Site(); r=R(29); cx,cz=SITES['palace']; P=G+5; SQ='smooth_quartz'; T='brick'
    B=lambda u0,y0,v0,u1,y1,v1,st: s.box(cx+u0,P+y0,cz+v0,cx+u1,P+y1,cz+v1,st)
    b=lambda u,y,v,st: s.b(cx+u,P+y,cz+v,st)
    stone=mix(r,('stone_bricks',5),('polished_andesite',2),('cracked_stone_bricks',1)); plaster=mix(r,('calcite',5),('white_terracotta',1),('smooth_quartz',2))
    def wall(u0,v0,u1,v1,h):                                                # painted as in Pompeii: dark foot, red field, white above
        B(u0,1,v0,u1,1,v1,'polished_blackstone'); B(u0,2,v0,u1,4,v1,'red_terracotta'); B(u0,5,v0,u1,5,v1,'yellow_terracotta'); B(u0,6,v0,u1,h,v1,plaster)
    def col(u,v,h,y0=1): b(u,y0,v,'chiseled_quartz_block'); B(u,y0+1,v,u,h-1,v,'quartz_pillar[axis=y]'); b(u,h,v,'chiseled_quartz_block')
    level(s,cx-33,cz-32,cx+33,cz+34,P,stone,lambda x,y,z:SQ if (x-cx)%6 and (z-cz)%6 else 'polished_granite')
    for k in range(5):                                                      # the great stair down to the road
        for u in range(-9,10): 
            for q in range(ground(cx+u,cz+35+k)+1,P-k): s[(cx+u,q,cz+35+k)]=stone()
            b(u,-k,35+k,stair(SQ,'north') if abs(u)<9 else 'chiseled_stone_bricks')
        for u in(-9,9): b(u,1-k,35+k,'stone_brick_slab')
    for u in(-9,9): brazier(s,cx+u,P+1,cz+34)
    for sd in(-1,1):                                                        # two guards of stone at the foot of it
        x,z=cx+sd*14,cz+38; y=max(ground(x+a,z+c) for a in(-3,3) for c in(-2,2))+2
        for a in range(-3,4):
            for c in range(-2,3): s.box(x+a,ground(x+a,z+c)+1,z+c,x+a,y,z+c,'chiseled_stone_bricks' if max(abs(a)-1,abs(c))==2 else 'stone_bricks')
        carve(s,statues.legionary(),17,(x,y+1,z),head=1.3)
    # --- side wings, two storeys, round a garden court
    for sd in(-1,1):
        a,c=(19,30) if sd>0 else (-30,-19)
        for v in(-8,28): wall(a,v,c,v,12)
        for u in(a,c): wall(u,-8,u,28,12)
        B(a+1,1,-7,c-1,12,27,'air'); B(a+1,7,-7,c-1,7,27,'spruce_planks'); B(a+1,0,-7,c-1,0,27,lambda x,y,z:'polished_blackstone' if ((x//2)+(z//2))%2 else 'calcite')
        for v in range(-4,26,5):
            for u in(a,c):
                B(u,9,v,u,10,v+1,'yellow_stained_glass')
                if u==(c if sd>0 else a): B(u,3,v,u,4,v+1,'yellow_stained_glass')
        e=19*sd
        for v in(2,18): B(e,1,v,e,4,v+2,'air')                              # doors to the court
        hip(s,cx+a-1,cz-9,cx+c+1,cz+29,P+14,T,lambda d:.5*d+.5,full='bricks'); B(a,13,-8,c,13,28,SQ)
        o=31*sd; fc='west' if sd>0 else 'east'                              # piers and mouldings, so the wall is three layers deep
        for v in range(-8,29):
            if (v+8)%6==0: B(o,1,v,o,12,v,'quartz_pillar[axis=y]'); b(o,1,v,SQ); b(o,12,v,SQ)
            else: b(o,1,v,slab(SQ)); b(o,7,v,slab(SQ)); b(o,12,v,stair(SQ,fc,'top')) if v%2 else None
            b(o,13,v,SQ); b(o+sd,13,v,slab(SQ,'top'))
        for u in range(a,c+1):
            for v,f2 in((29,'north'),(-9,'south')): b(u,13,v,SQ); b(u,7,v,slab(SQ)); b(u,12,v,stair(SQ,f2,'top')) if u%2 else None; B(u,1,v,u,12,v,'quartz_pillar[axis=y]') if (u-a)%5==0 or u==c else None
        for v in range(-5,27,6): b(24*sd,6,v,'lantern[hanging=true]'); b(24*sd,12,v,'lantern[hanging=true]')
        for k in range(6): b(29*sd,1+k,24-k,stair('spruce','north')); b(28*sd,1+k,24-k,stair('spruce','north')); B(28*sd,1,24-k,29*sd,k,24-k,'spruce_planks') if k else None
        B(28*sd,7,18,29*sd,7,24,'air'); b(28*sd,7,18,'spruce_planks'); b(29*sd,7,18,'spruce_planks')
    # east wing: a dining room with three couches. west wing: the baths, fed by the aqueduct
    for v0 in(6,): 
        B(21,1,v0,22,1,v0+6,'red_wool'); B(23,1,v0+7,27,1,v0+8,'red_wool'); B(23,1,v0-2,27,1,v0-1,'red_wool'); B(24,1,v0+1,26,1,v0+5,slab('polished_granite','top')); b(25,2,v0+3,'candle[candles=4,lit=true]')
    B(-28,0,-5,-22,0,14,SQ); B(-27,-2,-4,-23,-2,13,'prismarine'); B(-27,-1,-4,-23,0,13,'water')
    for v in(-4,13): B(-27,0,v,-23,0,v,slab(SQ))
    # the covered walk round the garden
    for v in range(-2,24,4):
        for sd in(-1,1): col(14*sd,v,6)
    for u in(-10,-6,6,10): col(u,22,6)
    for sd in(-1,1):
        B(14*sd,7,-2,14*sd,7,22,SQ)
        for k in range(5): B(sd*(13+k),8+k//2,-2,sd*(13+k),8+k//2,24,slab(T,'bottom' if k%2==0 else 'top'))
        B(18*sd,9,-2,18*sd,10,24,plaster)
        for v,cl in((0,1),(8,0),(16,1)): B(sd*9,0,v,sd*11,0,v+4,'grass_block'); B(sd*9,1,v,sd*11,1,v+4,lambda x,y,z:'air' if x==cx+sd*10 and (z-cz-v) in(1,2,3) else 'azalea_leaves[persistent=true]'); cypress(s,cx+sd*10,cz+v+2,P,8)
    B(-13,7,22,13,7,22,SQ)
    B(-5,0,1,5,0,19,'polished_granite'); B(-4,-1,2,4,-1,18,'light_blue_terracotta'); B(-4,0,2,4,0,18,'water')
    s.cyl(cx,P-1,P,cz+10,2.4,SQ); B(0,1,10,0,2,10,'chiseled_quartz_block'); s.disc(cx,P+3,cz+10,1.5,slab(SQ,'top')); b(0,4,10,'quartz_pillar[axis=y]'); b(0,5,10,'gold_block')
    # --- the gate: a triumphal arch with the eagle
    B(-18,1,25,18,16,30,plaster); B(-18,1,31,18,1,31,'polished_blackstone')
    B(-3,1,25,3,8,30,'air'); B(-2,9,25,2,9,30,'air'); B(-1,10,25,1,10,30,'air')
    for sd in(-1,1): B(sd*8,1,25,sd*11,5,30,'air'); B(sd*9,6,25,sd*10,6,30,'air')
    for u in(-15,-7,6,14): pillar(s,cx+u,cz+31,P+1,P+11)
    B(-18,12,31,18,12,33,SQ); B(-18,13,31,18,13,32,'polished_granite'); dentils(s,cx-19,cz+24,cx+19,cz+33,P+13); B(-19,14,24,19,14,33,SQ); B(-18,15,31,18,16,32,plaster); B(-19,17,24,19,17,33,SQ); B(-17,18,25,17,20,30,plaster); B(-18,21,24,18,21,31,SQ)
    B(-11,18,30,11,20,30,'polished_granite'); 
    for u in range(-9,10,2): b(u,19,30,'gold_block')
    B(-1,22,27,1,22,28,'chiseled_quartz_block'); B(0,23,27,0,25,27,'gold_block'); b(0,26,28,'gold_block')
    for sd in(-1,1): b(sd,24,27,'gold_block'); B(sd*2,25,27,sd*3,25,27,'gold_block'); B(sd*3,26,27,sd*5,26,27,'gold_block'); b(sd*5,27,27,'gold_block'); B(sd*13,22,27,sd*13,24,27,'quartz_pillar[axis=y]'); b(sd*13,25,27,'lightning_rod[facing=up]')
    for sd in(-1,1): b(sd*9,6,28,'lantern[hanging=true]')
    for u in(-12,-4,4,12): B(u,7,31,u,10,31,'red_wool')
    # --- the round hall: drum, dome with an open eye, twelve niches
    v0=-18; Ro=13; zc=cz+v0
    s.cyl(cx,P+1,P+14,zc,Ro+.4,plaster,Ro-1.6); s.cyl(cx,P+1,P+1,zc,Ro+.4,'polished_blackstone',Ro-1.6); s.cyl(cx,P+2,P+4,zc,Ro+.4,'red_terracotta',Ro-1.6); s.cyl(cx,P+1,P+14,zc,Ro-1.6,'air')
    s.disc(cx,P,zc,Ro-1.6,lambda x,y,z:'gold_block' if abs(math.hypot(x-cx,z-zc)-5)<.6 else ('polished_granite','calcite','polished_diorite','yellow_terracotta')[(int(math.hypot(x-cx,z-zc))//2+int((math.atan2(z-zc,x-cx)+math.pi)*8/math.pi))%4])
    for y in(5,14): s.cyl(cx,P+y,P+y,zc,Ro+1,SQ,Ro-1.6)
    for y in range(0,13):                                                   # the dome, inside and out
        o=(Ro+.4)*math.sqrt(max(0,1-(y/13.2)**2)); i=(Ro-1.6)*math.sqrt(max(0,1-(y/11.8)**2))
        if y==12: o=6
        for x in range(-15,16):
            for z in range(-15,16):
                d=math.hypot(x,z)
                if 2.6<d<=o and d>i-.2: a=int((math.atan2(z,x)+math.pi)*12/math.pi); s[(cx+x,P+15+y,zc+z)]=('deepslate_tiles' if abs((math.degrees(math.atan2(z,x))%45)-22.5)<40/max(d,3) else 'waxed_cut_copper') if d>o-1.3 else ('chiseled_quartz_block' if (a+y//2)%2 else SQ)
                elif d<=max(i,2.6): s[(cx+x,P+15+y,zc+z)]='air'
    for k in range(24):                                                     # round piers outside the drum
        a=k*math.pi/12; x,z=I(cx+math.cos(a)*(Ro+1.2)),I(zc+math.sin(a)*(Ro+1.2)); s.box(x,P+1,z,x,P+13,z,'quartz_pillar[axis=y]')
    s.cyl(cx,P+1,P+1,zc,Ro+2.4,SQ,Ro+.4); s.cyl(cx,P+14,P+14,zc,Ro+2.4,SQ,Ro+.4); s.cyl(cx,P+15,P+15,zc,Ro+1.6,slab(SQ),Ro+.4)
    s.cyl(cx,P+27,P+27,zc,4.4,'deepslate_tiles',2.5); s.cyl(cx,P+28,P+28,zc,4.4,slab('deepslate_tile'),2.5)                             # a lantern over the eye: light still falls through
    for k in range(8): a=k*math.pi/4+math.pi/8; s.b(cx+math.cos(a)*3.6,P+28,zc+math.sin(a)*3.6,SQ); s.line((cx+math.cos(a)*3.6,P+29,zc+math.sin(a)*3.6),(cx+math.cos(a)*3.6,P+31,zc+math.sin(a)*3.6),'quartz_pillar[axis=y]')
    s.disc(cx,P+32,zc,4.8,'deepslate_tiles',2.4); 
    for y,w in((33,4.2),(34,3.6),(35,2.6),(36,1.4)): s.disc(cx,P+y,zc,w,'waxed_cut_copper',w-1.7)
    s.box(cx,P+36,zc,cx,P+38,zc,'gold_block')
    for k in range(12):
        a=k*math.pi/6+math.pi/12; ux,uz=math.cos(a),math.sin(a); x,z=cx+ux*10.6,zc+uz*10.6
        if uz>.9: continue
        s.line((x,P+1,z),(x,P+11,z),'quartz_pillar[axis=y]'); s.b(x,P+12,z,'gold_block')
        a+=math.pi/12
        if k%3==0: s.b(cx+math.cos(a)*9.5,P+1,zc+math.sin(a)*9.5,'chiseled_quartz_block'); s.b(cx+math.cos(a)*9.5,P+2,zc+math.sin(a)*9.5,'lantern')
    B(-3,1,-8,3,7,-3,'air'); B(-3,0,-8,3,0,-3,'polished_granite')            # the way in from the garden, under a porch
    B(-9,1,-5,9,1,-5,'air')
    for u in(-9,-5,5,9): col(u,-3,9)
    B(-10,10,-6,10,10,-2,SQ)
    for k in range(11):
        for v in range(-7,-1): 
            for sd in(-1,1): b(sd*(11-k),11+k//2,v,slab(T,'bottom' if k%2==0 else 'top'))
        B(-10+k,11+k//2,-3,10-k,11+k//2,-3,plaster) if k<11 else None
    b(0,13,-2,'gold_block')
    B(-3,1,-28,3,1,-25,'polished_granite'); B(-2,2,-28,2,2,-26,SQ); b(0,3,-27,stair('quartz','north')); B(-1,3,-28,1,7,-28,'purple_wool'); B(-1,8,-28,1,8,-28,'gold_block'); b(-1,3,-27,'gold_block'); b(1,3,-27,'gold_block'); B(0,0,-24,0,0,-6,'purple_concrete')
    for u in(-5,5): brazier(s,cx+u,P+1,cz-25)
    # where the aqueduct ends: a fountain at the back
    B(-6,1,-32,6,1,-31,SQ); 
    for sd in(-1,1): cypress(s,cx+sd*18,cz-28,P,11); cypress(s,cx+sd*22,cz-24,P,10); cypress(s,cx+sd*26,cz-20,P,11); b(sd*18,0,-28,'grass_block'); b(sd*22,0,-24,'grass_block'); b(sd*26,0,-20,'grass_block')
    return s
def cypress(s,x,z,g,h):
    for q in range(1,h+1): s.b(x,g+q,z,'spruce_log')
    for q in range(2,h+4):
        w=1.5 if 3<q<h*.6 else 1.0 if q<h+1 else 0
        for a in(-1,0,1):
            for c in(-1,0,1):
                if math.hypot(a,c)<=w: s.keep(x+a,g+q,z+c,'spruce_leaves[persistent=true]')
def pine(s,x,z,g,r,h=8):
    """a garden pine: a bent trunk with flat clouds of needles"""
    a=r.uniform(0,6.28); X,Z=x,z; top=[]
    for q in range(1,h+1):
        if q in(3,5): X+=round(math.cos(a)); Z+=round(math.sin(a))
        s.b(X,g+q,Z,'spruce_log')
        if q>=4 and (h-q)%2==0: top.append((X+math.cos(a+q*2.2)*(h-q)*.55,g+q,Z+math.sin(a+q*2.2)*(h-q)*.55,2.9-(q/h)*.9)); s.line((X,g+q,Z),top[-1][:3],'spruce_log[axis=x]')
    for i,j,k,w in top: s.ball(i,j+.6,k,w,1.1,w,'spruce_leaves[persistent=true]',keep=True,rough=.15,rnd=r)
def cherry(s,x,z,g,r):
    h=r.randint(5,8); s.line((x,g+1,z),(x,g+h,z),'cherry_log')
    for k in range(3): a=k*2.1+r.rand(); e=(x+math.cos(a)*2.6,g+h+1,z+math.sin(a)*2.6); s.line((x,g+h-2,z),e,'cherry_log'); s.ball(*e,3,1.8,3,'cherry_leaves[persistent=true]',keep=True,rough=.25,rnd=r)
    s.ball(x,g+h+2,z,3,1.8,3,'cherry_leaves[persistent=true]',keep=True,rough=.2,rnd=r)
def bamboo(s,x,z,g,r):
    h=r.randint(8,15)
    if any('leaves' not in s.get((x,g+q,z),'leaves') for q in range(1,h+1)): return   # grows up through leaves, not wood
    for q in range(1,h+1): s.b(x,g+q,z,'bamboo[age=1,leaves=%s]'%('large' if q>h-2 else 'small' if q>h-4 else 'none'))
def zen():
    """A Zen Buddhist temple on two terraces: gate and pond below; the great hall, a dry garden of raked stone and a pagoda above."""
    s=Site(); r=R(31); cx,cz=SITES['zen']; P=G+5; TL='deepslate_tile'; W='calcite'; D='dark_oak_log'
    B=lambda x0,y0,z0,x1,y1,z1,st: s.box(cx+x0,G+y0,cz+z0,cx+x1,G+y1,cz+z1,st)
    b=lambda x,y,z,st: s.b(cx+x,G+y,cz+z,st)
    rock=mix(r,('stone',3),('mossy_cobblestone',2),('andesite',2),('cobblestone',1)); floor=mix(r,('moss_block',3),('grass_block',3),('stone',1))
    level(s,cx-32,cz-24,cx-11,cz+24,G,rock,floor); level(s,cx-10,cz-26,cx+26,cz+26,P,rock,mix(r,('gravel',3),('moss_block',2),('andesite',2)))
    def fence(x0,z0,x1,z1,y):                                               # a white wall under a tiled cap
        B(x0,y+1,z0,x1,y+1,z1,'stone_bricks'); B(x0,y+2,z0,x1,y+3,z1,W); B(x0,y+4,z0,x1,y+4,z1,slab(TL))
    fence(-32,-24,-32,24,0); fence(-32,-24,-11,-24,0); fence(-32,24,-11,24,0); fence(-10,-26,26,-26,5); fence(-10,26,26,26,5); fence(26,-26,26,26,5)
    for z in(-26,26): fence(-10,z//abs(z)*24,-10,z,5)
    # --- the mountain gate, with a room above
    B(-34,1,-6,-28,4,6,'air'); B(-34,0,-3,-10,0,3,mix(r,('andesite',3),('stone',2),('moss_block',1)))
    for x in(-34,-31,-28):
        for z in(-6,-2,2,6): B(x,1,z,x,6,z,D)
    B(-31,1,-6,-31,6,-3,W); B(-31,1,3,-31,6,6,W); B(-35,7,-7,-27,7,7,'dark_oak_planks'); hip(s,cx-37,cz-9,cx-25,cz+9,G+8,TL,lambda d:.5+.4*d if d<3 else 1.5,1)
    B(-33,9,-5,-29,12,5,W); B(-32,9,-4,-30,12,4,'air')
    for z in(-5,-2,2,5):
        for x in(-33,-29): B(x,9,z,x,12,z,D)
    for z in(-4,0,3): B(-33,10,z,-33,11,z+1,'spruce_trapdoor[open=true,facing=west]')
    hip(s,cx-37,cz-9,cx-25,cz+9,G+13,TL,lambda d:.5+.35*d+.07*d*d,1.5); B(-31,18,-3,-31,18,3,TL+'s'); b(-31,19,-3,'gold_block'); b(-31,19,3,'gold_block')
    for z in(-4,4): b(-34,6,z,'lantern[hanging=true]'); b(-28,6,z,'lantern[hanging=true]')
    # --- pond, arched red bridge, bell tower
    for x in range(-29,-12):
        for z in range(-22,-7):
            q=math.hypot((x+21)/8,(z+15)/6.6)+.12*math.sin(x*1.3+z)
            if q<1: b(x,0,z,'water'); b(x,-1,z,'water' if q<.7 else 'clay'); b(x,-2,z,'clay')
            elif q<1.18: b(x,0,z,rock()); r.rand()<.3 and b(x,1,z,rock())
    s.ball(cx-24,G,cz-17,2.2,1.4,2,lambda *_:'moss_block'); pine(s,cx-24,cz-17,G+1,r,6)
    for x,z in((-19,-18),(-17,-13),(-26,-12)): b(x,1,z,'lily_pad')
    for k in range(-8,9):
        h=2.6*math.cos(k*math.pi/18); y=int(2*h+.5); x=-19
        for w in(-1,0,1): b(x+w,1+y//2-(0 if y%2 else 1),-15+k,slab('mangrove') if y%2 else slab('mangrove','top'))
        for w in(-2,2): b(x+w,1+y//2-(0 if y%2 else 1),-15+k,'mangrove_planks'); b(x+w,2+y//2-(0 if y%2 else 1),-15+k,'mangrove_fence')
    B(-25,1,11,-17,1,19,'stone_bricks')
    for x in(-24,-18):
        for z in(12,18): B(x,2,z,x,7,z,D)
    B(-24,7,12,-18,7,18,lambda x,y,z:D+'[axis=x]' if z in(cz+12,cz+18) else D+'[axis=z]' if x in(cx-24,cx-18,cx-21) else 'air'); hip(s,cx-27,cz+9,cx-15,cz+21,G+8,TL,lambda d:.5+.4*d+.1*d*d if d<6 else 5.9,1.5); b(-21,6,15,'chain[axis=y]'); B(-21,4,15,-21,5,15,'peruna:bronze_block'); b(-21,3,15,'bell[attachment=floor,facing=west]'); b(-21,2,15,'polished_andesite')
    for x,z in((-28,20),(-14,20),(-28,8),(-14,-21)): cherry(s,cx+x,cz+z,G,r)
    for z in(-5,5):
        for x in(-26,-15): b(x,1,z,'stone_brick_wall'); b(x,2,z,'chiseled_stone_bricks'); b(x,3,z,'lantern')
    for k in range(5): 
        for z in range(-3,4): b(-11-(4-k),1+k,z,stair('stone_brick','east')); B(-11-(4-k),1,z,-11-(4-k),k,z,'stone_bricks') if k else None
        for z in(-4,4): B(-11-(4-k),1,z,-11-(4-k),1+k,z,'stone_bricks')
    B(-10,5,-3,-3,5,3,mix(r,('andesite',3),('polished_andesite',2)))
    # --- the great hall
    x0,x1,z0,z1=-2,18,-13,9; f=7
    B(x0-2,6,z0-2,x1+2,6,z1+2,'stone_bricks'); B(x0-2,f,z0-2,x1+2,f,z1+2,'spruce_planks'); B(x0+1,f,z0+1,x1-1,f,z1-1,lambda x,y,z:'bamboo_mosaic' if (x//2+z//3)%2 else 'bamboo_planks')
    for z in range(-4,1): b(x0-3,6,z,stair('stone_brick','east')); b(x0-3,5,z,'stone_bricks')
    for y in range(f+1,f+7):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                if x in(x0,x1) or z in(z0,z1): post=(x-x0)%5==0 and z in(z0,z1) or (z-z0)%11==0 and x in(x0,x1) or (x in(x0,x1) and (z-z0)%4==0); b(x,y,z,D if post else 'dark_oak_planks' if y==f+5 else 'white_stained_glass' if y<f+4 and x==x0 else W)
                else: b(x,y,z,'air')
    B(x0,f+1,-4,x0,f+4,0,'air')
    for x in range(x0,x1+1,5):                                              # brackets step out from each post to carry the eaves
        for z,o,fc in((z0,-1,'south'),(z1,1,'north')): b(x,f+4,z+o,stair('dark_oak',fc,'top')); b(x,f+5,z+o,'dark_oak_planks'); b(x,f+5,z+2*o,stair('dark_oak',fc,'top'))
    for z in range(z0,z1+1,4):
        for x,o,fc in((x0,-1,'east'),(x1,1,'west')): b(x+o,f+4,z,stair('dark_oak',fc,'top')); b(x+o,f+5,z,'dark_oak_planks'); b(x+2*o,f+5,z,stair('dark_oak',fc,'top'))
    for x in range(x0-2,x1+3,4):
        for z in(z0-2,z1+2): B(x,f+1,z,x,f+5,z,'dark_oak_fence')
    for z in range(z0-2,z1+3,4): B(x0-2,f+1,z,x0-2,f+5,z,'dark_oak_fence') if not -4<=z<=0 else None
    B(x0-2,f+6,z0-2,x1+2,f+6,z1+2,'dark_oak_planks'); B(x0+1,f+6,z0+1,x1-1,f+6,z1-1,'air')                                      # open to the roof, for the Buddha
    hip(s,cx+x0-5,cz+z0-5,cx+x1+5,cz+z1+5,G+f+7,TL,lambda d:.5+.35*d+.06*d*d,2)
    B(x0+1,f+6,z0+1,x1-1,f+9,z1-1,'air')
    for z in range(z0+3,z1,4): B(x0+1,f+6,z,x0+5,f+6,z,'dark_oak_log[axis=x]')
    for x in(x0-5,x1+5):
        for z in(z0-5,z1+5): b(x,f+7,z,'dark_oak_fence'); b(x,f+6,z,'chain[axis=y]'); b(x,f+5,z,'lantern[hanging=true]')
    top=max(y for (x,y,z) in s if x==cx+8 and z==cz-2); s.box(cx+8,top,cz-7,cx+8,top+1,cz+3,TL+'s'); s.b(cx+8,top+2,cz-7,'gold_block'); s.b(cx+8,top+2,cz+3,'gold_block')
    # the Buddha, seated on a lotus, with mats before him
    B(5,f+1,-8,16,f+1,4,'polished_blackstone'); B(5,f+1,-8,5,f+1,4,stair('polished_blackstone','east')); s.disc(cx+11,G+f+2,cz-2,6.2,lambda x,y,z:'cherry_planks' if int(math.atan2(z-cz+2,x-cx-11)*5+20)%2 else 'stripped_cherry_log'); s.disc(cx+11,G+f+3,cz-2,5.2,'cherry_planks')
    carve(s,statues.buddha(),17,(cx+11,G+f+4,cz-2),-90,neck=.455,head=1.2)
    for z in(-7,3): b(6,f+2,z,'candle[candles=3,lit=true]'); b(15,f+2,z,'lantern')
    for x in(1,3):
        for z in(-10,-7,3,6): b(x,f+1,z,'red_carpet')
    for z in range(z0+3,z1,4): b(x0+3,f+5,z,'lantern[hanging=true]')
    # --- the dry garden: raked white stone round fifteen rocks, as at Ryoan-ji
    B(-6,5,13,24,5,24,'stone_bricks'); rocks=[(-2,16,1.6),(5,20,2.1),(11,16,1.3),(17,21,1.7),(21,16,1.2)]
    def rake(x,y,z):
        d=min(math.hypot(x-cx-a,z-cz-c)-w for a,c,w in rocks); return 'moss_block' if d<.8 else ('calcite','white_concrete')[int(d)%2] if d<4 else ('calcite','white_concrete')[z%2]
    B(-5,5,14,23,5,23,rake)
    for a,c,w in rocks:
        s.ball(cx+a,G+5.4,cz+c,w*.8,w*1.5,w*.7,rock); b(a+1,6,c+1,'andesite'); b(a-1,6,c+1,slab('stone'))
    # --- the pagoda, five storeys in red and green, on its own terrace up the hill
    px,pz=cx+16,cz-41; T=ground(px,pz); RED='mangrove'
    level(s,px-10,pz-9,px+10,pz+9,T,rock,mix(r,('gravel',3),('moss_block',2),('andesite',2)))
    B(15,6,-26,17,9,-26,'air'); n=abs(T-P)+1; hi=T>P
    for i in range(27,33):                                                  # steps from the hall's terrace
        y=P+max(0,min(T-P,(i-27)*(1 if hi else -1)+(1 if hi else 0))) if hi else P+max(T-P,-(i-27))
        for x in(15,16,17):
            g=ground(cx+x,cz-i); s.box(cx+x,min(g,y)-1,cz-i,cx+x,y,cz-i,'stone_bricks'); [s.b(cx+x,q,cz-i,'air') for q in range(y+1,max(g,y+4)+1)]
    s.box(px-7,T+1,pz-7,px+7,T+1,pz+7,'stone_bricks'); 
    for x in range(px-7,px+8): s.b(x,T+1,pz+8,stair('stone_brick','north'))
    y=T+2
    for k,w in enumerate((5,5,4,4,3)):
        def face(x,Y,z,w=w,y=y):
            a,b_=abs(x-px),abs(z-pz)
            if max(a,b_)<w: return 'air'
            u=b_ if a==w else a
            if (a==w and b_==w) or u==2: return 'mangrove_planks'
            return 'mangrove_planks' if Y in(y,y+4) else 'dark_prismarine' if u<=1 else 'calcite' if Y==y+3 else 'dark_prismarine'
        s.box(px-w,y,pz-w,px+w,y+4,pz+w,face)
        s.box(px-w,y+5,pz-w,px+w,y+5,pz+w,'mangrove_planks')
        for q in range(-w,w+1,2 if w!=4 else 2):                            # brackets, row over row
            for a,b_,fc in((q,-w-1,'south'),(q,w+1,'north'),(-w-1,q,'east'),(w+1,q,'west')):
                o=1 if (a>w or b_>w) else -1; s.b(px+a,y+4,pz+b_,stair(RED,fc,'top')); s.b(px+a,y+5,pz+b_,'mangrove_planks')
                s.b(px+a+(o if abs(a)>w else 0),y+5,pz+b_+(o if abs(b_)>w else 0),stair(RED,fc,'top'))
        e=w+4; hip(s,px-e,pz-e,px+e,pz+e,y+6,TL,(lambda d:.5+.3*d if d<=4 else 1.7) if k<4 else (lambda d:.5+.3*d+.09*d*d),1.5)
        for a in range(-e,e+1):                                             # a green edge along each eave
            for p in((px+a,pz-e),(px+a,pz+e),(px-e,pz+a),(px+e,pz+a)):
                for Y in range(y+5,y+9):
                    if 'deepslate_tile_slab' in s.get((p[0],Y,p[1]),''): s[(p[0],Y,p[1])]=s[(p[0],Y,p[1])].replace('deepslate_tile','dark_prismarine')
        for a in(-e,e):
            for b_ in(-e,e): Y=min(q for q in range(y+3,y+10) if (px+a,q,pz+b_) in s); s.b(px+a,Y-1,pz+b_,'dark_oak_fence'); s.b(px+a,Y-2,pz+b_,'chain[axis=y]'); s.b(px+a,Y-3,pz+b_,'lantern[hanging=true]')
        if k<4: s.box(px-w+1,y+6,pz-w+1,px+w-1,y+6,pz+w-1,'mangrove_planks')
        y+=7
    s.box(px-1,T+2,pz+5,px+1,T+4,pz+5,'air'); s.b(px,T+2,pz,'lantern')
    top=max(q for (x,q,z) in s if x==px and z==pz); s.box(px,top+1,pz,px,top+7,pz,lambda x,y,z:'gold_block' if (y-top)%2 else 'waxed_cut_copper'); s.b(px,top+8,pz,'lightning_rod[facing=up]')
    for x,z in((-7,-18),(4,-21),(9,-19)): cherry(s,cx+x,cz+z,P,r)
    pine(s,cx-7,cz+9,P,r,8); pine(s,cx+23,cz+11,P,r,9)
    for x,z in((-6,-6),(-6,6)): b(x,6,z,'stone_brick_wall'); b(x,7,z,'chiseled_stone_bricks'); b(x,8,z,'lantern')
    return s
def colosseum():
    """An amphitheatre: an arena, a wall round it, seats that climb outward, and an outer front of three storeys. k is the distance outward from the arena's edge."""
    s=Site(); r=R(51); cx,cz=SITES['colosseum']; A,B=17,12; BAYS=36; SS='smooth_sandstone'
    stone=mix(r,(SS,6),('white_terracotta',2),('cut_sandstone',2),('sandstone',1)); brick=mix(r,('bricks',4),('terracotta',2),('granite',1))
    def out(x,z):
        a,b=-9.,24.
        for _ in range(18):
            k=(a+b)/2; a,b=(k,b) if (x/(A+k))**2+(z/(B+k))**2>1 else (a,k)
        return a
    for x in range(-40,41):
        for z in range(-35,36):
            k=out(x,z)
            if k>=18.4: continue
            X,Z=cx+x,cz+z; th=math.atan2(z/(B+k),x/(A+k)); u=(th/(2*math.pi)*BAYS)%1; bay=int((th/(2*math.pi)*BAYS)%BAYS); side=abs(u-.5)
            way=('east' if x>0 else 'west') if abs(x)/(A+k)>abs(z)/(B+k) else ('south' if z>0 else 'north'); gate=min(abs(x),abs(z)); aisle=abs(abs(math.degrees(th))%90-45)<4.2
            if k<0:                                                          # the arena, with rings raked into the sand
                s[(X,G,Z)]='sand' if int(k)%4 else 'smooth_sandstone'
                if aisle and k>=-3: 
                    for y in range(1,int(k+3)+1): s[(X,G+y,Z)]=SS
                    s[(X,G+int(k+3)+1,Z)]=stair(SS,way)
                continue
            top=3 if k<2 else 3+int(k-1) if k<12 else 14 if k<15.3 else 22
            for y in range(0,top+1):
                hall=12.4<k<=15.3 and (1<=y<=5 or 7<=y<=11)                  # two vaulted halls run round under the seats
                if hall: s[(X,G+y,Z)]='air'; continue
                s[(X,G+y,Z)]=stone() if k>15.3 or k<1 or y>=top-1 or y in(0,6,12) else brick()
            if k>=15.3:
                for lv in(0,6,12):                                           # arches: each bay is open but for its piers, round at the top
                    for y in range(1,6):
                        if side<(.3 if y<4 else .2 if y==4 else 0): s[(X,G+lv+y,Z)]='air'
                    if k>16.7 and lv<12: s[(X,G+lv+6,Z)]=SS
                if side>.36 and k>16.9:
                    for y in(1,7,13): s[(X,G+y,Z)]='chiseled_sandstone'
                if bay%2==0 and side<.16: s[(X,G+19,Z)]='air'                 # little windows in the attic
                if k>17.4:                                                   # only the mouldings and half-columns stand out this far
                    for y in range(1,23):
                        if y in(6,12): s[(X,G+y,Z)]=slab(SS,'top')
                        elif y==22: s[(X,G+y,Z)]=stair(SS,OPP[way],'top')
                        elif side>.4 and y<18: s[(X,G+y,Z)]=f'quartz_pillar[axis=y]' if y%6 not in(1,5) else 'chiseled_quartz_block'
                        else: s.pop((X,G+y,Z),None)
                if 15.3<=k<16.3 and side>.44 and bay%2:                      # masts for the sail
                    for y in(23,24,25): s[(X,G+y,Z)]='spruce_fence'
            elif 2<=k<12: s[(X,G+top,Z)]=stair('stone_brick' if aisle else SS,way)
            if 8.5<=k<15.3 and bay%4<2 and not (z<0 and abs(x)<9): s[(X,G+19+(k>11)+(k>13.2),Z)]='red_wool' if bay%4 else 'white_wool'   # the sail that shaded the crowd
            if gate<=2 and k<18.4:                                           # four gates, straight through to the sand
                for y in range(1,6 if gate<2 else 5): s[(X,G+y,Z)]='air'
                s[(X,G,Z)]='cut_sandstone' if (x+z)%2 else SS
                if k>17.4 and 5<=22: pass
            elif gate==3 and k<15.3:
                for y in range(1,6): s[(X,G+y,Z)]='cut_sandstone' if y<5 else 'chiseled_sandstone'
    s.b(cx,G+1,cz,'peruna:arena_gong')                                      # strike it and the fights begin
    # the emperor's box, over the north gate
    zb=cz-B-4
    s.box(cx-5,G+6,zb-5,cx+5,G+7,zb+1,lambda x,y,z:'smooth_quartz' if y==G+7 or abs(x-cx)==5 or z==zb+1 else 'bricks'); s.box(cx-4,G+8,zb-4,cx+4,G+13,zb+1,'air')
    for x in range(-5,6): s.b(cx+x,G+8,zb+1,'quartz_slab[type=bottom]' if x%5 else 'chiseled_quartz_block')
    s.box(cx-1,G+8,zb-4,cx+1,G+8,zb,'red_carpet'); s.b(cx,G+8,zb-4,'gold_block'); s.b(cx,G+9,zb-5,'gold_block'); s.b(cx,G+8,zb-3,'smooth_quartz_stairs[facing=north]')
    for x in(-5,5):
        for z in(zb-4,zb+1): s.box(cx+x,G+8,z,cx+x,G+12,z,'quartz_pillar[axis=y]')
    s.box(cx-5,G+13,zb-4,cx+5,G+13,zb+1,lambda x,y,z:'gold_block' if abs(x-cx)==5 or z in(zb-4,zb+1) else 'purple_wool'); s.b(cx-3,G+12,zb,'lantern[hanging=true]'); s.b(cx+3,G+12,zb,'lantern[hanging=true]')
    for x,z in((-10,0),(10,0),(0,6),(0,-6)): brazier(s,cx+x,G+1,cz+z,'chiseled_sandstone')
    for x,z in((-6,33),(6,33)):
        s.box(cx+x-2,G+1,cz+z,cx+x+2,G+2,cz+z+4,'smooth_quartz'); carve(s,statues.legionary(),13,(cx+x,G+3,cz+z+2),head=1.35)
    return s
def labyrinth():
    """King Minos's labyrinth: a painted porch, a long stair, and a maze under the hill with the Minotaur in the middle of it."""
    s=Site(); r=R(77); cx,cz=SITES['labyrinth']; F=86; N=11; X0=cx-17-4*N; Z0=cz-2*N-1            # the maze: N by N cells, 3 wide with 1 of wall, floor at F
    # ---- the maze: a tree of passages, then a few walls knocked through
    mid=range(4,7); inside=lambda c:c[0] in mid and c[1] in mid; free=[(i,j) for i in range(N) for j in range(N) if not inside((i,j))]; start=(N-1,N//2); door=(3,5)
    seen={start}; path=[start]; links=set(); came={start:None}
    while path:
        c=path[-1]; nb=[(c[0]+a,c[1]+b) for a,b in DV.values() if (c[0]+a,c[1]+b) in free and (c[0]+a,c[1]+b) not in seen]
        if not nb: path.pop(); continue
        n=nb[r.randint(len(nb))]; seen.add(n); links.add(frozenset((c,n))); came[n]=c; path.append(n)
    assert len(seen)==len(free)
    for _ in range(9):
        c=free[r.randint(len(free))]; a,b=list(DV.values())[r.randint(4)]; n=(c[0]+a,c[1]+b)
        if n in seen: links.add(frozenset((c,n)))
    plaster=lambda x,y,z:['polished_blackstone','red_terracotta','red_terracotta','white_terracotta','cyan_terracotta' if (x+z)%4<2 else 'light_blue_terracotta','dark_oak_planks'][min(5,y-F-1+(0))]
    floor_=mix(r,('smooth_sandstone',4),('polished_andesite',2),('cut_sandstone',1),('cracked_stone_bricks',1))
    s.box(X0,F+1,Z0,X0+4*N,F+5,Z0+4*N,plaster); s.box(X0,F,Z0,X0+4*N,F,Z0+4*N,lambda *_:floor_())
    s.box(X0,F+6,Z0,X0+4*N,F+6,Z0+4*N,'dark_oak_planks')
    room=lambda i,j:(X0+4*i+1,Z0+4*j+1)
    for i,j in free: x,z=room(i,j); s.box(x,F+1,z,x+2,F+5,z+2,'air')
    for l in links:
        (a,b),(c,d)=sorted(l); x,z=room(a,b); x2,z2=room(c,d); s.box(x,F+1,z,x2+2,F+5,z2+2,'air') if False else s.box(*( (x+3,F+1,z,x+3,F+4,z+2) if c>a else (x,F+1,z+3,x+2,F+4,z+3) ),'air')
    for i,j in free:                                                        # beams, a lamp here and there, and what is left of earlier visitors
        x,z=room(i,j); q=r.rand()
        if q<.3: s.b(x+1,F+5,z+1,'soul_lantern[hanging=true]')
        elif q<.42: s.b(x+2*r.randint(2),F+1,z+2*r.randint(2),'bone_block[axis=y]')
        elif q<.6: s.b(x+2*r.randint(2),F+5,z+2*r.randint(2),'cobweb')
    c=door; way=[]
    while c: way.append(c); c=came[c]
    for a,b in list(zip(way[::-1],way[-2::-1]))[:max(3,len(way)//3)]:        # Ariadne's thread, until it runs out
        (x,z),(x2,z2)=room(*a),room(*b); s.box(x+1,F+1,z+1,x2+1,F+1,z2+1,'red_carpet')
    # ---- the Minotaur's hall
    x,z=room(4,4); s.box(x-1,F+1,z-1,x+11,F+9,z+11,plaster); s.box(x-1,F+6,z-1,x+11,F+9,z+11,'smooth_red_sandstone'); s.box(x-1,F+10,z-1,x+11,F+10,z+11,'dark_oak_planks'); s.box(x,F+1,z,x+10,F+9,z+10,'air')
    s.box(x,F,z,x+10,F,z+10,lambda a,y,b:'red_terracotta' if max(abs(a-x-5),abs(b-z-5)) in(2,5) else 'polished_blackstone' if (a+b)%2 else 'smooth_sandstone')
    dx,dz=room(*door); s.box(dx+3,F+1,dz,dx+3,F+4,dz+2,'air')
    for a in(1,9):
        for b in(1,9): s.b(x+a,F+1,z+b,'polished_blackstone'); s.box(x+a,F+2,z+b,x+a,F+8,z+b,'red_terracotta'); s.b(x+a,F+9,z+b,'black_concrete'); s.b(x+a,F+7,z+b,'shroomlight')
    s.box(x+9,F+1,z+4,x+9,F+1,z+6,'smooth_quartz'); horns(s,x+9,F+2,z+5,1); chest=(x+8,F+1,z+5); s[chest]='chest[facing=west]'
    DATA[chest]={"id":"minecraft:chest","LootTable":"peruna:chests/labyrinth"}; MOBS.append(((x+5,F+1,z+5),{"id":"peruna:minotaur"}))
    # ---- the stair down, and the porch over it
    for k in range(G-F):
        a=cx-3-k; y=G-k
        s.box(a,y-1,cz-2,a,min(y+5,G),cz+2,lambda _,q,c:plaster(a,F+1+min(4,max(0,q-y)),c) if abs(c-cz)==2 else 'air' if q>=y else 'smooth_sandstone'); 
        if y+5<=G-1: s.box(a,y+5,cz-2,a,y+5,cz+2,'dark_oak_planks')
        for c in(-1,0,1): s.b(a,y,cz+c,stair('smooth_sandstone','east'))
        if k%5==4: s.b(a,y+4,cz,'soul_lantern[hanging=true]')
    for a in range(cx-17-1,cx-3-(G-F)+1): s.box(a,F+1,cz-1,a,F+4,cz+1,'air'); s.box(a,F,cz-1,a,F,cz+1,'smooth_sandstone')
    s.box(cx-9,G,cz-7,cx+7,G,cz+7,lambda a,y,b:'air' if abs(b-cz)<2 and a<=cx-3 and False else floor_())
    for k in range(6): s.box(cx-3-k,G,cz-1,cx-3-k,G,cz+1,'air') if k else None
    s.b(cx-3,G,cz-1,stair('smooth_sandstone','east')); s.b(cx-3,G,cz,stair('smooth_sandstone','east')); s.b(cx-3,G,cz+1,stair('smooth_sandstone','east'))
    for a in range(cx-9,cx+8):
        for b in(-7,7): s.box(a,G+1,cz+b,a,G+6,cz+b,lambda p,q,w:['polished_blackstone','red_terracotta','red_terracotta','white_terracotta','white_terracotta','cyan_terracotta' if p%4<2 else 'light_blue_terracotta'][q-G-1])
    for b in range(-7,8): s.box(cx-9,G+1,cz+b,cx-9,G+6,cz+b,lambda p,q,w:['polished_blackstone','red_terracotta','red_terracotta','white_terracotta','white_terracotta','cyan_terracotta' if w%4<2 else 'light_blue_terracotta'][q-G-1])
    for b in(-6,-3,3,6):                                                    # Minoan columns: red, black at the top, thinner at the foot
        for a in((cx+6,) if abs(b)==3 else (cx+6,cx+1,cx-4)): s.b(a,G+1,cz+b,'smooth_sandstone_slab[type=bottom]' if False else 'polished_blackstone'); s.box(a,G+2,cz+b,a,G+4,cz+b,'red_terracotta'); s.b(a,G+5,cz+b,'black_concrete'); s.b(a,G+6,cz+b,'red_terracotta')
    s.box(cx-10,G+7,cz-8,cx+8,G+7,cz+8,lambda a,y,b:'smooth_sandstone' if a in(cx-10,cx+8) or abs(b-cz)==8 else 'dark_oak_planks'); s.box(cx-8,G+8,cz-6,cx+6,G+8,cz+6,lambda a,y,b:'red_terracotta' if a in(cx-8,cx+6) or abs(b-cz)==6 else 'smooth_sandstone_slab[type=bottom]')
    for b in(-6,0,6): horns(s,cx+8,G+8,cz+b,1 if b else 2)
    for b in(-4,4): s.b(cx+5,G+6,cz+b,'lantern[hanging=true]'); s.b(cx-2,G+6,cz+b,'lantern[hanging=true]')
    return s
def horns(s,x,y,z,n):
    """the horns of consecration the Minoans set on their roofs"""
    s.box(x,y,z-n-1,x,y,z+n+1,'smooth_quartz')
    for d in(-1,1): s.box(x,y+1,z+d*(n+1),x,y+n,z+d*(n+1),'smooth_quartz'); s.b(x,y+n+1,z+d*(n+1),'quartz_slab[type=bottom]')
def arrival():
    s=Site(); r=R(19); cx,cz=SITES['arrival']
    s.disc(cx,G,cz,11,lambda x,y,z:'polished_diorite' if (x*x+z*z)%3 else 'smooth_quartz'); s.disc(cx,G,cz,11.6,'peruna:bronze_block',10.5); s.disc(cx,G,cz,4.6,'peruna:bronze_block',3.4)
    for x,z in((0,1),(0,-1),(1,0),(-1,0)):
        for q in range(5,11): s.b(cx+x*q,G,cz+z*q,'peruna:sacred_oak_planks')
    # the idol you arrive at stands on the far side, looking at the World Tree
    s.b(cx,G+1,cz+4,'peruna:sacred_oak_idol[facing=north,half=lower]'); s.b(cx,G+2,cz+4,'peruna:sacred_oak_idol[facing=north,half=upper]')
    # a gate of two living oaks bent together over the road north
    for sd in(-1,1):
        P=[(cx+sd*9,G+1,cz-9),(cx+sd*9.5,G+8,cz-9),(cx+sd*7,G+14,cz-9),(cx,G+17,cz-9)]
        for a,b in zip(P,P[1:]): s.line(a,b,log(np.array(b)-np.array(a)),1.5,1.2)
        s.ball(cx+sd*8,G+15,cz-9,5,3,4,LEAF,keep=True,rough=.2,rnd=r); s.ball(cx+sd*2.5,G+19,cz-9,5,2.6,4,LEAF,keep=True,rough=.2,rnd=r)
    for x in(-3,0,3): s.b(cx+x,G+15 if x==0 else G+14,cz-9,'lantern[hanging=true]')
    for k in range(7):                                                      # standing stones behind
        a=math.pi*(.0+k/6); x,z=round(cx+math.cos(a)*10),round(cz+math.sin(a)*10); s.box(x,G+1,z,x,G+3+k%2,z,'chiseled_stone_bricks' if k%2 else 'stone_bricks'); s.b(x,G+4+k%2,z,'lantern')
    return s
ALL=dict(world_tree=world_tree,olympus=olympus,pyramid=pyramid,celtic=celtic,library=library,perun_forest=perun_forest,baba_yaga=baba_yaga,arrival=arrival,palace=palace,zen=zen,colosseum=colosseum,labyrinth=labyrinth)
