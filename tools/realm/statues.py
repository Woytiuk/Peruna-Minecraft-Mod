"""Statues, carved the way Samuel builds them: a well-proportioned body in one stone, shaped with stairs and slabs, a plain face,
a rougher block for cloth, and colour only on what the figure holds. Shapes are worked out smoothly, then each block space
gets the stair, slab or full block that fits it best. x is the viewer's right, y up, z towards the viewer; 1 is the figure's standing height."""
import numpy as np, math
O=['north','east','south','west']; DV=dict(north=(0,-1),east=(1,0),south=(0,1),west=(-1,0))
# ---------- which block fits which eight corners
def _corners(half,face,shape):
    """the filled corners of a stair, as {(x,y,z)} with 0 or 1 each"""
    f=DV[face]; l=DV[O[(O.index(face)-1)%4]]; r=(-l[0],-l[1]); on=lambda c,d:(c[0]*2-1)*d[0]+(c[1]*2-1)*d[1]>0; low=0 if half=='bottom' else 1; out=set()
    for x in(0,1):
        for z in(0,1):
            c=(x,z); out.add((x,low,z)); s=l if shape.endswith('left') else r
            high=on(c,f) if shape=='straight' else on(c,f) and on(c,s) if shape.startswith('outer') else on(c,f) or on(c,s)
            if high: out.add((x,1-low,z))
    return out
SHAPES=[('full',None,{(x,y,z) for x in(0,1) for y in(0,1) for z in(0,1)})]+[('slab',t,{(x,y,z) for x in(0,1) for z in(0,1)}) for t,y in(('bottom',0),('top',1))]
SHAPES+=[('stairs',f'facing={f},half={h},shape={k}',_corners(h,f,k)) for k in('straight','outer_left','inner_left') for h in('bottom','top') for f in O]
bit=lambda s:sum(1<<(x+2*y+4*z) for x,y,z in s)
MASKS=[bit(s) for *_,s in SHAPES]
FIT=[None if bin(m).count('1')<3 else min(range(len(MASKS)),key=lambda i:(bin(MASKS[i]^m).count('1'),i)) for m in range(256)]
STONE=dict(stone=('stone','stone'),cobble=('cobblestone','cobblestone'),andesite=('andesite','andesite'),mossy=('mossy_cobblestone','mossy_cobblestone'),marble=('smooth_quartz','smooth_quartz'),copper=('oxidized_copper','oxidized_cut_copper'),bronze=('waxed_cut_copper','waxed_cut_copper'),
    black=('polished_blackstone','polished_blackstone'),sea=('dark_prismarine','dark_prismarine'),sand=('smooth_sandstone','smooth_sandstone'),oak=('stripped_oak_wood','oak'),spruce=('spruce_planks','spruce'),darkoak=('dark_oak_planks','dark_oak'),granite=('polished_granite','polished_granite'),brick=('mossy_stone_bricks','mossy_stone_brick'))
def block(m,mask):
    if m not in STONE: return m if bin(mask).count('1')>=4 else None      # gold, iron and wool have no stairs
    i=FIT[mask]
    if i is None: return None
    kind,how,_=SHAPES[i]; full,base=STONE[m]
    return full if kind=='full' else f'{base}_slab[type={how}]' if kind=='slab' else f'{base}_stairs[{how}]'
# ---------- shapes: each gives how far inside (positive) a point is
V=lambda *a:np.array(a,float)
def limb(a,b,r0,r1=None):
    a,b=V(*a),V(*b); r1=r0 if r1 is None else r1
    def f(P): d=b-a; t=np.clip(((P-a)@d)/max(d@d,1e-9),0,1); return r0+(r1-r0)*t-np.linalg.norm(P-a-t[...,None]*d,axis=-1)
    return f
def blob(c,r): c,r=V(*c),V(*r); return lambda P:(1-np.linalg.norm((P-c)/r,axis=-1))*r.min()
def slab_(c,h,tilt=0,turn=0):
    """a box, leaned over by tilt (round z) and turned (round y), in degrees"""
    c,h=V(*c),V(*h); a,b=math.radians(tilt),math.radians(turn)
    M=np.array([[math.cos(b),0,math.sin(b)],[0,1,0],[-math.sin(b),0,math.cos(b)]])@np.array([[math.cos(a),-math.sin(a),0],[math.sin(a),math.cos(a),0],[0,0,1]])
    return lambda P:(h-np.abs((P-c)@M)).min(-1)
def skirt(y0,y1,r0,r1,folds=9,deep=.13,c=(0,0),squash=.8):
    """cloth hanging from y1 down to y0, in folds"""
    def f(P):
        x,z=P[...,0]-c[0],(P[...,2]-c[1])/squash; t=np.clip((P[...,1]-y0)/(y1-y0),0,1); R=(r0+(r1-r0)*t)*(1+deep*np.cos(folds*np.arctan2(z,x))*(1-t*.7))
        return np.minimum(R-np.hypot(x,z),np.minimum(P[...,1]-y0,y1-P[...,1]))
    return f
both=lambda *f:(lambda P:np.max([g(P) for g in f],0))
only=lambda f,where:(lambda P:np.where(where(P[...,0],P[...,1],P[...,2]),f(P),-1))
def over(parts,by,where):
    """cloth lying on the body: the body, a little fatter, in one region"""
    g=both(*[p for _,p in parts if not isinstance(p,list)]); return lambda P:np.where(where(P[...,0],P[...,1],P[...,2]),g(P)+by,-1)
def rod(m,*pts): return (m,[V(*p) for p in pts])                          # one block thick whatever the size: staffs, antlers, lightning
def ring_(m,c,R,flat=False,a0=0,a1=360): return rod(m,*[(c[0]+R*math.cos(math.radians(a)),c[1]+(0 if flat else R*math.sin(math.radians(a))),c[2]+(R*math.sin(math.radians(a)) if flat else 0)) for a in np.linspace(a0,a1,25)])
def carve(s,parts,H,at,yaw=0,neck=.86,head=1):
    """write a figure H blocks tall with its feet at `at`, turned yaw degrees (0 looks south, 90 east).
    Small figures need a head bigger than life, or it is one block wide: everything above `neck` grows by `head`"""
    up=lambda P:np.where(((P[...,1]>neck)&(np.abs(P[...,0])<.16))[...,None],(P-[0,neck,0])/head+[0,neck,0],P)
    rods=[p for p in parts if isinstance(p[1],list)]; parts=[p for p in parts if not isinstance(p[1],list)]
    a=math.radians(yaw); R=int(H*.62)+2; top=int(H*1.35)+2; g=lambda n0,n1:np.arange(n0*2,n1*2)/2+.25
    X,Y,Z=np.meshgrid(g(-R,R+1)-.5,g(0,top),g(-R,R+1)-.5,indexing='ij'); P=np.stack([(X*math.cos(a)-Z*math.sin(a)),Y,(X*math.sin(a)+Z*math.cos(a))],-1)/H
    mats=[m for m,_ in parts]; who=np.full(X.shape,-1)
    P=up(P)
    for i,(m,f) in enumerate(parts): who[f(P)>0]=i
    n=[k//2 for k in who.shape]; W=who.reshape(n[0],2,n[1],2,n[2],2).transpose(0,2,4,1,3,5).reshape(*n,8)
    for i,j,k in np.argwhere((W>=0).any(-1)):
        w=W[i,j,k].reshape(2,2,2); mask=sum(1<<(x+2*y+4*z) for x in(0,1) for y in(0,1) for z in(0,1) if w[x,y,z]>=0); v=[mats[q] for q in w[w>=0]]; m=max(sorted(set(v)),key=lambda q:(v.count(q),max(p for p in w.ravel() if p>=0 and mats[p]==q)))
        st=block(m,mask)
        if st: s[(at[0]+int(i)-R,at[1]+int(j),at[2]+int(k)-R)]=st
    for m,pts in rods:
        if head!=1 and all(p[1]>neck and abs(p[0])<.11 for p in pts): pts=[(p-[0,neck,0])*head+[0,neck,0] for p in pts]
        full=STONE[m][0] if m in STONE else m; q=[np.array([p[0]*math.cos(a)+p[2]*math.sin(a),p[1],-p[0]*math.sin(a)+p[2]*math.cos(a)])*H for p in pts]
        for u,v in zip(q,q[1:]):
            n=max(1,int(np.abs(v-u).max()*3))
            for t in range(n+1): c=u+(v-u)*t/n; s[(at[0]+math.floor(c[0]+.5),at[1]+max(0,math.floor(c[1])),at[2]+math.floor(c[2]+.5))]=full
# ---------- bodies
def body(m,hands,feet=((-.075,0,.0),(.075,0,.03)),elbows=None,lift=0,seat=None,hip=.5,lean=0,muscles=True,head=True,big=1.0):
    """a figure from its joints. hands: left and right (as the viewer sees them). seat: height of the seat, for sitting"""
    dy=lift+((seat+.045)-hip if seat is not None else 0); T=lambda x,y,z:(x+lean*(y-hip),y+dy,z); p=[]; add=lambda f:p.append((m,f))
    for sd,(fx,fy,fz) in zip((-1,1),feet):
        h=T(sd*.052,hip,0)
        kn=(fx,seat+.02,fz-.02) if seat is not None else ((h[0]+fx)/2+sd*.012,(h[1]+fy)*.52,(h[2]+fz)/2+.028)
        add(limb(h,kn,.066*big,.045*big)); add(limb(kn,(fx,fy+.05,fz-.01),.044*big,.027*big)); add(blob((fx,(kn[1]+fy)*.62,fz-.03),(.036,.075,.034))); add(slab_((fx,fy+.018,fz+.03),(.033,.02,.068)))
    add(blob(T(0,hip+.02,0),(.1*big,.07,.07*big))); add(limb(T(0,hip+.03,0),T(0,.7,0),.075*big,.085*big)); add(blob(T(0,.735,-.005),(.135*big,.1,.078*big))); add(limb(T(-.1,.8,-.01),T(.1,.8,-.01),.04*big)); add(blob(T(-.085,.68,-.02),(.05,.09,.05))); add(blob(T(.085,.68,-.02),(.05,.09,.05)))
    if muscles:
        for sd in(-1,1):
            add(blob(T(sd*.055,.758,.055),(.055,.036,.034)))
            for y in(.575,.62,.665): add(slab_(T(sd*.026,y,.066),(.019,.014,.024)))
    for sd,hd,el in zip((-1,1),hands,elbows or (None,None)):
        sh=T(sd*.148*big,.79,-.005); add(blob(sh,(.05*big,.052*big,.052*big)))
        if el is None:                                                       # bend the elbow outwards and back
            sv,hv=V(*sh),V(*hd); d=hv-sv; L=np.linalg.norm(d); w=V(sd*.8,-.45,-.5); w=w-(w@d)/max(L*L,1e-9)*d; w=w/max(np.linalg.norm(w),1e-9); el=tuple((sv+hv)/2+w*math.sqrt(max(0,.165**2-(L/2)**2)))
        add(limb(sh,el,.041*big,.033*big)); add(limb(el,hd,.034*big,.024*big)); add(blob(hd,(.03,.03,.03)))
    add(limb(T(0,.8,-.005),T(0,.87,.005),.037*big))
    if head: add(blob(T(0,.945,.0),(.06,.08,.066))); add(slab_(T(0,.93,.03),(.045,.055,.04)))   # a plain face
    return p,T
def hair(T,m): return [(m,only(blob(T(0,.965,-.012),(.074,.085,.08)),lambda x,y,z:(z<.028)|(y>T(0,.99,0)[1])))]
def beard(T,m,long=.05): return hair(T,m)+[(m,blob(T(0,.875-long*.5,.055),(.05,.03+long*.75,.042)))]
def lap(p,m): return [(m,over(p,.022,lambda x,y,z:(y>.05)&(y<.39)&(np.abs(x)<.17))),(m,slab_((0,.17,.15),(.08,.13,.1))),(m,skirt(.045,.2,.17,.15,9,.12,(0,.2),.62))]
def crown(m,T): return [ring_(m,T(0,1.0,0),.066,True)]+[rod(m,T(x,1.0,z),T(x,1.045,z)) for x,z in((-.066,0),(0,.066),(.066,0),(0,-.066))]
def poseidon():
    p,T=body('copper',((-.3,.93,.06),(.3,.66,.14)),feet=((-.2,0,.02),(.2,0,.0)),big=1.08); w='waxed_copper_block'; x0=-.3
    q=p+beard(T,'copper',.07)+[('copper',only(skirt(.4,.55,.13,.1,7),lambda x,y,z:y<.55))]+crown('copper',T)
    return q+[rod('copper',(x0,.52,.06),(x0,1.16,.06)),rod(w,(x0-.08,1.18,.06),(x0+.08,1.18,.06)),rod(w,(x0,1.18,.06),(x0,1.34,.06))]+[rod(w,(x0+x,1.18,.06),(x0+x,1.3,.06)) for x in(-.08,.08)]
def zeus():
    p,T=body('marble',((-.27,.72,.12),(.2,.42,.23)),feet=((-.085,0,.27),(.085,0,.3)),seat=.27,big=1.1)
    q=p+lap(p,'gold_block')+[('gold_block',over(p,.014,lambda x,y,z:(y>.36)&(y<.585)&(x+(y-.44)*1.1>.06)&(x>0)&(x<.17)))]+beard(T,'marble',.06)+[ring_('gold_block',T(0,.985,0),.07,True)]
    q+=[rod('bronze',(-.27,0,.12),(-.27,.88,.12)),rod('gold_block',(-.36,.97,.12),(-.27,.9,.12),(-.18,.97,.12)),rod('gold_block',(-.27,.88,.12),(-.27,.96,.12))]
    return q+[rod('gold_block',(.2,.36,.24),(.27,.48,.25),(.2,.5,.25),(.27,.64,.25))]
def serapis():
    p,T=body('black',((-.26,.7,.1),(.17,.33,.25)),feet=((-.085,0,.27),(.085,0,.29)),seat=.27,muscles=False,big=1.08)
    q=p+[('sea',over(p,.016,lambda x,y,z:(y>.36)&(y<.6)&(np.abs(x)<.17)))]+lap(p,'sea')+beard(T,'black',.075)+[('gold_block',limb(T(0,1.02,0),T(0,1.09,0),.04,.055)),rod('gold_block',(-.26,0,.1),(-.26,1.02,.1))]
    return q+[('black',blob((.24,.09,.27),(.05,.06,.1)))]+[('black',blob((.24+x,.17,.34),(.03,.035,.045))) for x in(-.05,0,.05)]   # Cerberus at his side
def cross_legged(m,hands,**k):
    p,T=body(m,hands,feet=((0,0,0),(0,0,0)),lift=-.405,**k); p=p[8:]            # its own legs, folded
    for sd in(-1,1): p=[(m,limb((sd*.06,.075,.0),(sd*.23,.055,.13),.07,.052)),(m,limb((sd*.23,.055,.13),(-sd*.05,.05,.2),.05,.034))]+p
    return p,T
def buddha():
    p,T=cross_legged('bronze',((-.035,.13,.17),(.035,.13,.17)),muscles=False,big=.95)
    q=p+[('bronze',over(p,.02,lambda x,y,z:(y<.43)&(y>.1)&(x*.9+(y-.27)<.09)&(z<.2)))]+[('bronze',blob(T(0,.985,-.005),(.068,.055,.072))),('bronze',blob(T(0,1.045,-.01),(.034,.034,.034)))]
    return [ring_('gold_block',(0,.53,-.12),.25,False,-35,215)]+q+[('bronze',blob(T(x,.915,-.005),(.014,.05,.022))) for x in(-.066,.066)]
def cernunnos():
    p,T=cross_legged('mossy',((-.29,.42,.12),(.27,.33,.16)),big=1.05); q=p+beard(T,'cobble',.06)
    q+=[ring_('gold_block',(-.29,.5,.12),.055),('gold_block',over(p,.012,lambda x,y,z:(y>.42)&(y<.455)&(np.abs(x)<.08)&(z>-.03)))]
    for sd in(-1,1): q+=[rod('spruce',T(sd*.04,1.0,0),T(sd*.12,1.09,-.02),T(sd*.19,1.2,0),T(sd*.17,1.33,.03)),rod('spruce',T(sd*.12,1.09,-.02),T(sd*.1,1.2,.05)),rod('spruce',T(sd*.19,1.2,0),T(sd*.27,1.27,.02))]
    return q+[rod('lime_terracotta',(.27,.18,.19),(.31,.28,.17),(.26,.36,.19),(.32,.44,.18),(.28,.52,.2),(.28,.52,.25))]              # antlers, and a snake in his hand
def perun():
    p,T=body('oak',((-.27,1.02,.08),(.25,.55,.13)),feet=((-.1,0,-.02),(.1,0,.07)),big=1.08)
    q=p+[('spruce',only(skirt(.3,.56,.15,.11,8),lambda x,y,z:y<.56)),ring_('gold_block',(0,.56,0),.1,True)]
    q+=[('spruce',only(skirt(.04,.83,.21,.14,9,.13,(0,-.02)),lambda x,y,z:z<-.05)),('spruce',over(p,.018,lambda x,y,z:(y>.775)&(y<.86)&(np.abs(x)<.2)&((z<.03)|(y>.81))))]
    q+=[('iron_block',f) for _,f in hair(T,'')]+[rod('gold_block',T(-.06,.885,.085),T(-.02,.91,.085),T(.02,.91,.085),T(.06,.885,.085))]     # silver head, golden moustache
    q+=[rod('darkoak',(-.27,.8,.08),(-.27,1.27,.08))]+[rod('iron_block',(-.31,y,.08),(-.38,y+(y-1.2)*.5,.08)) for y in(1.16,1.2,1.24)]+[rod('iron_block',(-.4,1.12,.08),(-.4,1.28,.08)),rod('iron_block',(-.23,1.2,.08),(-.2,1.2,.08))]
    q+=[('red_concrete',lambda P:np.minimum(.125-np.hypot(P[...,0]-.27,P[...,1]-.55),.02-np.abs(P[...,2]-.185))),ring_('iron_block',(.27,.55,.185),.14)]
    return q+[rod('gold_block',(.29,.65,.215),(.24,.56,.215),(.3,.55,.215),(.25,.45,.215))]
def ceres():
    p,T=body('stone',((-.24,.6,.16),(.17,.66,.15)),muscles=False,big=.92)
    q=p+[('cobble',skirt(0,.62,.18,.095,10,.16)),('stone',only(skirt(.5,.7,.115,.095,8,.1),lambda x,y,z:y<.7)),('cobble',over(p,.02,lambda x,y,z:(y>.72)&(y<.87)&(z<.035)))]
    q+=hair(T,'cobble')+[('cobble',only(skirt(.25,.95,.17,.1,8,.12,(0,-.04)),lambda x,y,z:z<-.03)),ring_('gold_block',T(0,1.0,0),.075,True,10,170)]
    q+=[('hay_block',limb((.12,.5,.17),(.25,.84,.15),.035,.07)),('gold_block',blob((.27,.88,.15),(.085,.05,.065))),('red_wool',limb((.165,.62,.165),(.18,.66,.163),.056))]
    return q+[rod('darkoak',(-.24,0,.16),(-.24,.92,.16)),ring_('iron_block',(-.15,.94,.16),.09,False,-40,180)]                       # wheat in one arm, a sickle on a pole
def legionary():
    p,T=body('stone',((-.23,.7,.12),(.2,.48,.13)),big=1.05); q=p+[('cobble',only(skirt(.36,.56,.135,.1,10,.15),lambda x,y,z:y<.56)),('cobble',only(skirt(.08,.82,.2,.13,8,.12,(0,-.03)),lambda x,y,z:z<-.055))]
    q+=[('andesite',f) for _,f in hair(T,'')]+[rod('red_wool',T(0,1.06,.05),T(0,1.09,0),T(0,1.06,-.08),T(0,.98,-.11))]
    return q+[rod('darkoak',(-.23,0,.12),(-.23,1.18,.12)),rod('iron_block',(-.23,1.18,.12),(-.23,1.27,.12)),('red_concrete',slab_((.21,.38,.18),(.1,.2,.022))),('gold_block',slab_((.21,.38,.2),(.03,.035,.03)))]
def anubis():
    p,T=body('black',((-.2,.6,.14),(.17,.44,.07)),feet=((-.065,0,-.05),(.065,0,.09)),head=False,big=1.2)
    q=p+[('sand',only(skirt(.33,.56,.13,.095,9,.1),lambda x,y,z:y<.56)),rod('gold_block',(0,.53,.12),(0,.38,.12)),('gold_block',over(p,.016,lambda x,y,z:(y>.76)&(y<.845)&(np.abs(x)<.13)))]
    q+=[('black',blob(T(0,.93,-.005),(.05,.06,.062))),('black',limb(T(0,.925,.03),T(0,.905,.15),.036,.022)),('sea',only(limb(T(0,.96,-.03),T(0,.78,-.045),.066,.075),lambda x,y,z:z<-.005)),('sea',limb(T(-.062,.92,.0),T(-.07,.77,.04),.024)),('sea',limb(T(.062,.92,.0),T(.07,.77,.04),.024))]
    q+=[rod('black',T(sd*.05,.98,-.01),T(sd*.05,1.1,-.01)) for sd in(-1,1)]
    return q+[rod('gold_block',(-.2,0,.14),(-.2,.92,.14),(-.12,.96,.14))]
def sphinx():
    """lying with its paws out; 1 is its length"""
    m='sand'; p=[(m,limb((0,.27,-.3),(0,.3,.08),.17,.17)),(m,blob((0,.36,.1),(.17,.2,.14))),(m,limb((0,.4,.12),(0,.62,.14),.12,.1))]
    for sd in(-1,1): p+=[(m,slab_((sd*.13,.06,.3),(.06,.06,.24))),(m,blob((sd*.15,.17,-.28),(.09,.19,.17))),(m,slab_((sd*.17,.05,-.18),(.05,.05,.16)))]
    p+=[('gold_block',blob((0,.7,.13),(.12,.17,.13))),('gold_block',slab_((0,.62,.1),(.2,.2,.055))),(m,slab_((0,.68,.2),(.09,.115,.075))),(m,slab_((0,.53,.26),(.03,.06,.03)))]
    return p+[rod('lapis_block',(-.2,.72,.13),(-.2,.45,.16)),rod('lapis_block',(.2,.72,.13),(.2,.45,.16)),rod(m,(.0,.1,-.45),(.22,.1,-.45),(.27,.1,-.25))]
