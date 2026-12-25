"""Draws the realm to cache/p_*.png without starting the game. Give names (olympus, hut_in, ...) to draw only those."""
import sys,time,world,land
from terrain import SITES
VIEW=dict(world_tree=((0,150,0),30,14,6.0),olympus=((0,150,-135),28,28,7.6),pyramid=((152,112,0),-55,26,9),celtic=((-150,106,-2),50,34,9.5),perun_forest=((-110,108,125),65,38,9),baba_yaga=((115,110,125),160,24,11),colosseum=((188,108,-132),28,34,8.5),labyrinth=((-86,104,46),-60,28,14),arrival=((0,107,203),20,28,18),library=((98,108,-94),32,30,11),palace=((-108,112,-112),28,30,9.5),zen=((206,110,100),-50,28,11),rome_and_wall=((-125,108,-95),10,24,5.2),nile=((118,104,20),-20,30,6.5),moor=((-190,104,10),30,30,5),wood=((120,104,150),-150,30,5.5),east=((190,104,90),-70,26,4.6),north=((0,120,-150),0,24,3.4),south=((0,104,170),200,30,4))
KEY=dict(world_tree='tree',perun_forest='perun',baba_yaga='yaga')
t=time.time(); S=land.everything()
for k,v in S.items():
    xs,ys,zs=zip(*v); print(k,len(v),'air',sum(q=='air' for q in v.values()),'x',min(xs),max(xs),'y',min(ys),max(ys),'z',min(zs),max(zs))
    for q in set(v.values()): world.parse(q)
import numpy as np
P=world.H+'p_'; t=time.time(); want=sys.argv[1:]
V=world.Volume(-328,12,-328,328,250,328); V.terrain(); V.put(S['land'])
for k,v in S.items():
    if k!='land': V.put(v)
print('built',time.time()-t); full=V.v.copy(); seen=set(); go=lambda n:seen.add(n) or not want or n in want
def cut(n,f,tg,y,p,sc):
    """a picture with the blocks where f(x,y,z) is true taken away"""
    if not go(n): return
    B,C,A=np.indices((1,V.n[2],V.n[0]))[0:3]; X=A[0]+V.o[0]; Z=C[0]+V.o[2]
    for b in range(V.n[1]): V.v[b][f(X,b+V.o[1],Z)]=0
    V.render(P+n+'.png',tg,y,p,sc,1200,900); V.v[:]=full
if go('all'): V.render(P+'all.png',(0,100,8),25,34,2.05)
for k,(tg,y,p,sc) in VIEW.items():
    if go(k): V.render(P+k+'.png',tg,y,p,sc,1200,900)
no=lambda X,y,Z:np.zeros(X.shape,bool)
cut('hut',lambda X,y,Z:np.hypot(X-115,Z-125)>16.5 if y>100 else np.hypot(X-115,Z-125)>90,(115,112,125),212,7,20)
cut('perun_idol',lambda X,y,Z:(np.hypot(X+110,Z-125)>24)&(X>-112) if y>100 else X>999,(-107,116,125),62,16,15)
cut('tree_cut',lambda X,y,Z:(Z>0)&((np.abs(X)<60)|(y<100)),(0,147,0),0,8,5.4)
cut('nav',lambda X,y,Z:(Z>-1)|((y>90)&(np.hypot(X,Z)<30)),(0,82,-8),0,28,20)
cut('maze',lambda X,y,Z:(y>90)&(X<-60)|(X>-60)&(y>101),(-125,86,46),0,62,13)
cut('arena',lambda X,y,Z:(Z>-132)&(y>100),(188,110,-140),0,26,11)
cut('prav',lambda X,y,Z:(y>206)&(y<216)&(np.hypot(X,Z)<46)|((Z>2)&(y>199)),(0,206,-2),15,24,17)
cut('temple_in',lambda X,y,Z:(y>157)&(np.hypot(X,Z+140)<34)|((X>1)&(y>150)&(np.hypot(X,Z+140)<34)),(-2,155,-146),70,20,18)
cut('pyramid_in',lambda X,y,Z:(Z>4)&(X>95)&(y>100),(156,110,-4),14,12,18)
cut('library_in',lambda X,y,Z:(X>100)&(X<130)&(y>101)&(Z<-60),(96,108,-108),62,24,15)
cut('library_nave',lambda X,y,Z:((y>115)&(np.hypot(X-98,Z+98)<45))|((Z>-97)&(y>102)&(np.hypot(X-98,Z+98)<60)),(98,107,-112),12,38,17)
cut('library_shelves',lambda X,y,Z:(X>90)&(X<130)&(y>101)&(Z<-60)&(Z>-136),(84,109,-108),78,14,24)
cut('library_serapis',lambda X,y,Z:(X>40)&(y>101)&(Z>-125),(98,111,-128),0,3,34)
cut('palace_in',lambda X,y,Z:(X<-109)&(y>105)&(np.hypot(X+108,Z+118)<56)|((Z>-75)&(y>105)&(X<-40)),(-104,114,-116),-62,22,14)
cut('palace_court',lambda X,y,Z:(y>112)&(np.hypot(X+108,Z+118)<56)|((X>-100)&(X<-20)&(y>150)),(-108,106,-116),20,42,14)
cut('zen_in',lambda X,y,Z:(np.hypot(X-208,Z-100)<30)&(Z>76)&((y>111)&(X<212)|(y>126))|((np.hypot(X-208,Z-100)>34)&(y>104)&(X<215)),(214,112,99),-66,24,18)
cut('zen_gate',lambda X,y,Z:(X<172)&(y>101)|(X>204),(188,108,100),-65,22,17)
cut('gate_of_rome',lambda X,y,Z:(np.hypot(X,Z)<60)&(y>101),(-102,106,-66),25,28,17)
cut('poseidon',lambda X,y,Z:(Z>-55)&(y>101),(62,118,-86),22,12,13)
cut('ceres',lambda X,y,Z:(Z>66)&(y>101),(118,114,45),20,14,17)
cut('cernunnos',lambda X,y,Z:X<-999,(-186,112,17),60,14,15)
cut('pagoda',lambda X,y,Z:(np.hypot(X-224,Z-59)>13)&(Z>50)&(y>112)&(Z<80),(222,122,66),-28,14,12)
cut('zeus',lambda X,y,Z:(Z>-152)&(y>148)|((y>163)&(Z<-150)),(0,157,-158),12,12,26)
cut('guards',lambda X,y,Z:(Z>-73)&(y>101),(-108,113,-84),14,14,19)
cut('tomb_in',lambda X,y,Z:((X>-156)&(y>100)&(Z<-20))|(X>-110),(-160,104,-40),75,18,22)
cut('hut_in',lambda X,y,Z:(np.hypot(X-115,Z-125)>18)|(y>117)|((Z<121)&(y>113)),(115,114,126),195,38,34)
assert set(want)<=seen,('no such picture',set(want)-seen,'choose from',sorted(seen)); print(time.time()-t)
