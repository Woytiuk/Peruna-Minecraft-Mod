"""The Divine Realm's shape. One description, used both to write the game's JSON and to simulate it here."""
import numpy as np, json
G=100   # y of the grass on the flat parts
SITES=dict(tree=(0,0),olympus=(0,-140),pyramid=(150,0),celtic=(-150,0),perun=(-110,125),yaga=(115,125),arrival=(0,205),library=(98,-98))
MOUNT=[(0,46),(34,46),(80,0)]
ROADS=[(-37,37,-88,125),(38,37,115,104),(0,50,0,200),(54,0,102,0),(-54,0,-121,0)]
LIBRARY_ROADS=[(78,0,98,-62),(90,-64,4,-57)]
def _seg(x,z,a,b,c,d):
    t=min(1,max(0,((x-a)*(c-a)+(z-b)*(d-b))/((c-a)**2+(d-b)**2))); return np.hypot(x-a-t*(c-a),z-b-t*(d-b))
def _lumps():
    """Hills and crags. A fixed seed: the island must come out the same in every world."""
    r=np.random.RandomState(12); out=[]
    ox,oz=SITES['olympus']
    for k in range(15):                       # crags round the mountain, tallest behind the temple, none on the stairs
        a=np.pi*(-0.36+1.72*k/14); dx,dz=np.cos(a),-np.sin(a); back=max(0,-dz)
        d=r.uniform(44,58); out.append((round(ox+dx*d),round(oz+dz*d),int(r.uniform(9,16)+30*back**2),int(r.uniform(15,20))))
    keep=[(*SITES['tree'],58),(*SITES['pyramid'],66),(*SITES['celtic'],50),(*SITES['perun'],62),(*SITES['yaga'],50),(*SITES['arrival'],26),(ox,oz,84)]
    while len(out)<15+22:
        x,z=r.uniform(-215,215,2); rad=r.uniform(16,34)
        if np.hypot(x,z)>212-rad*.3 or any(np.hypot(x-a,z-b)<c+rad*.55 for a,b,c in keep): continue
        if abs(x)<rad+5 and z>0: continue     # the road from the arrival point
        if abs(z)<rad+5 and abs(x)<160: continue
        if any(_seg(x,z,*q)<rad+6 for q in ROADS): continue
        out.append((round(x),round(z),min(10,int(r.uniform(4,11)*rad/24)+2),int(rad)))
    # the library came later: it only takes hills away, so the others stay where they were
    lx,lz=SITES['library']; clear=lambda x,z,rad: np.hypot(x-lx,z-lz)>40+rad*.8 and all(_seg(x,z,*q)>rad+5 for q in LIBRARY_ROADS)
    return out[:15]+[h for h in out[15:] if clear(h[0],h[1],h[3])]
HILLS=_lumps()
RIM=[(round(236*np.cos(a)),round(236*np.sin(a)),h,w) for a,h,w in   # bays and headlands. Not the game's noise, which would change them with the seed
     ((.15,13,70),(.55,-9,48),(.95,11,60),(1.3,-6,40),(1.85,9,55),(2.3,-12,62),(2.75,8,45),(3.2,-9,58),(3.65,14,66),(4.1,-10,50),(4.55,7,60),(5.0,-12,64),(5.45,10,48),(5.9,-11,56))]
BOTTOM=[(0,30),(120,48),(200,76),(236,100.5),(250,135)]
def spline(pts,x):
    x=np.asarray(x,float); xs=[p[0] for p in pts]; out=np.where(x<=xs[0],pts[0][1],pts[-1][1]).astype(float)
    for (a,u),(b,v) in zip(pts,pts[1:]):
        t=(x-a)/(b-a); s=u+(v-u)*t+t*(1-t)*((-(v-u))*(1-t)+(v-u)*t); out=np.where((x>a)&(x<=b),s,out)
    return out
dist=lambda x,z,cx=0,cz=0: np.hypot(x-cx,z-cz)
def on_grid(f,x,z):
    """the game works out the shape every 4 blocks and draws straight lines between, so this does too"""
    a,b=np.floor(x/4)*4,np.floor(z/4)*4; u,v=(x-a)/4,(z-b)/4
    return f(a,b)*(1-u)*(1-v)+f(a+4,b)*u*(1-v)+f(a,b+4)*(1-u)*v+f(a+4,b+4)*u*v
top=lambda x,z: on_grid(_top,x,z)
bottom=lambda x,z: on_grid(_bottom,x,z)
def _top(x,z):
    t=np.full(np.broadcast(x,z).shape,G+.5)+spline(MOUNT,dist(x,z,*SITES['olympus']))
    for cx,cz,h,r in HILLS: t=t+spline([(0,h),(r,0)],dist(x,z,cx,cz))
    return t
def _bottom(x,z): return spline(BOTTOM,dist(x,z)+sum(spline([(0,h),(w,0)],dist(x,z,cx,cz)) for cx,cz,h,w in RIM))
def ground(x,z): return int(np.floor(top(np.array(float(x)),np.array(float(z)))))
# ---------- JSON
D=lambda x=0,z=0:{"type":"peruna:distance","x":x,"z":z}
def S(coord,pts): return {"type":"minecraft:spline","spline":{"coordinate":coord,"points":[{"location":float(a),"value":float(v),"derivative":0.0} for a,v in pts]}}
def add(*a):
    r=a[0]
    for b in a[1:]: r={"type":"minecraft:add","argument1":r,"argument2":b}
    return r
mul=lambda a,b:{"type":"minecraft:mul","argument1":a,"argument2":b}
mn=lambda a,b:{"type":"minecraft:min","argument1":a,"argument2":b}
mx=lambda a,b:{"type":"minecraft:max","argument1":a,"argument2":b}
flat=lambda a:{"type":"minecraft:flat_cache","argument":a}
noise=lambda s:{"type":"minecraft:noise","noise":"minecraft:surface","xz_scale":s,"y_scale":0.0}
Y={"type":"minecraft:y_clamped_gradient","from_y":0,"to_y":256,"from_value":0.0,"to_value":256.0}
NEGY={"type":"minecraft:y_clamped_gradient","from_y":0,"to_y":256,"from_value":0.0,"to_value":-256.0}
def density_json():
    T=flat(add(G+.5,S(D(*SITES['olympus']),MOUNT),*[S(D(cx,cz),[(0,h),(r,0)]) for cx,cz,h,r in HILLS]))
    B=flat(S(add(D(),*[S(D(cx,cz),[(0,h),(w,0)]) for cx,cz,h,w in RIM]),BOTTOM))
    island=mn(add(T,NEGY),add(Y,mul(-1.0,B)))
    OT=flat(add(98.0,mul(14.0,noise(0.35))))
    TH=flat(add(mul(60.0,noise(0.6)),-16.0,S(D(),[(560,-100),(680,0)])))
    outer=mn(add(OT,NEGY),add(Y,mul(-1.0,OT),TH))
    return {"type":"minecraft:interpolated","argument":mx(island,outer)}
def temperature_json():
    return flat(add(S(D(*SITES['pyramid']),[(54,1),(62,0)]),S(D(),[(440,0),(560,-1)])))
