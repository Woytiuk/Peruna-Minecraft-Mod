"""Can a player walk from the arrival point into every place? Jumping up 1, dropping up to 3, no climbing or flying."""
import land,numpy as np
from collections import deque
from terrain import HALF,GROUND
FREE=('air','water','carpet','candle','door','wheat','sugar_cane','torch','lily_pad','end_rod','ladder','cobweb','sapling','rail')
def build(S):
    v=np.zeros((2*HALF,260,2*HALF),np.uint8)                                # 0 free, 1 solid, 2 too tall to jump on, 3 burns
    for y in range(260): v[:,y,:]=GROUND>=y
    for k in ['land']+[q for q in S if q!='land']:
        for (x,y,z),q in S[k].items():
            n=q.split('[')[0]
            if -HALF<=x<HALF and -HALF<=z<HALF: v[x+HALF,y,z+HALF]=0 if n.endswith(FREE) and 'trapdoor' not in n else 2 if n.endswith(('_fence','_wall')) else 3 if 'campfire' in n else 1
    return v
def reach(v,start):
    h=HALF; seen=np.zeros(v.shape,bool); x,y,z=start; q=deque([(x+h,y,z+h)]); seen[x+h,y,z+h]=True
    while q:
        x,y,z=q.popleft()
        for a,b in((1,0),(-1,0),(0,1),(0,-1)):
            X,Z=x+a,z+b
            if not(0<=X<2*h and 0<=Z<2*h): continue
            for Y in(y+1,y,y-1,y-2,y-3):
                if v[X,Y,Z]==0 and v[X,Y+1,Z]==0 and v[X,Y-1,Z]==1:
                    if (Y<=y or v[x,y+2,z]==0) and all(v[X,k,Z]==0 for k in range(Y,y+2)) and not seen[X,Y,Z]: seen[X,Y,Z]=True; q.append((X,Y,Z))
                    break
    return seen
GOALS=dict(olympus=(0,150,-140),pyramid=(155,101,0),celtic=(-150,101,3),tomb=(-156,101,-43),library=(98,103,-101),library_gallery=(108,109,-110),perun=(-98,101,125),yaga=(115,101,115),palace=(-108,106,-132),palace_upstairs=(-84,112,-116),baths=(-131,106,-112),zen=(217,108,101),pagoda=(224,111,59),bell=(190,102,116),colosseum=(188,101,-129),seats=(200,111,-111),maze=(-104,87,46),minotaur=(-124,87,46),world_tree=(0,0,0))
if __name__=='__main__':
    S=land.everything(); seen=reach(build(S),(0,101,207)); bad=[]
    for k,(x,y,z) in GOALS.items():
        if k=='world_tree': ok=any(seen[HALF-20:HALF+20,y0,HALF-20:HALF+20].any() for y0 in range(200,215)); ok2=seen[HALF-20:HALF+20,72:80,HALF-20:HALF+20].any(); print('tree deck',ok,'cave',ok2); (ok and ok2) or bad.append(k); continue
        ok=seen[x+HALF-2:x+HALF+3,y-1:y+2,z+HALF-2:z+HALF+3].any(); print(k,ok); ok or bad.append(k)
    np.save('cache/seen.npy',seen.any(1)); assert not bad,('no way in',bad)
