#include <math.h>
#include <stdint.h>
#include <string.h>
// orthographic voxel ray caster with per-block boxes, textures and one sun shadow
typedef struct { int nx,ny,nz; const uint16_t*v; const int*first; const int*count; const float*box; const int*tex; const uint8_t*tx; } W;
static int trace(const W*w,const float*o,const float*d,float tmax,float*thit,int*face,int*texi,float*uv,int shadow){
  float t0=0,t1=tmax; int N[3]={w->nx,w->ny,w->nz};
  for(int a=0;a<3;a++){ if(fabsf(d[a])<1e-7f){ if(o[a]<0||o[a]>=N[a]) return 0; continue;} float p=(0-o[a])/d[a],q=(N[a]-o[a])/d[a]; if(p>q){float s=p;p=q;q=s;} if(p>t0)t0=p; if(q<t1)t1=q; }
  if(t0>=t1) return 0; float p[3]; int c[3],st[3]; float tm[3],td[3];
  for(int a=0;a<3;a++){ p[a]=o[a]+d[a]*(t0+1e-4f); c[a]=(int)floorf(p[a]); if(c[a]<0)c[a]=0; if(c[a]>=N[a])c[a]=N[a]-1; st[a]=d[a]>0?1:-1; td[a]=fabsf(d[a])<1e-7f?1e30f:fabsf(1/d[a]); tm[a]=fabsf(d[a])<1e-7f?1e30f:((c[a]+(d[a]>0))-o[a])/d[a]; }
  for(;;){
    int id=w->v[((size_t)c[1]*w->nz+c[2])*w->nx+c[0]];
    if(id){ float best=1e30f;int bf=0,bt=0;float bu=0,bv=0;
      for(int b=w->first[id];b<w->first[id]+w->count[id];b++){ const float*B=w->box+6*b; float a0=-1e30f,a1=1e30f;int f=0;int ok=1;
        for(int a=0;a<3;a++){ float lo=c[a]+B[a],hi=c[a]+B[a+3]; if(fabsf(d[a])<1e-7f){ if(o[a]<lo||o[a]>hi){ok=0;break;} continue;} float x=(lo-o[a])/d[a],y=(hi-o[a])/d[a]; if(x>y){float s=x;x=y;y=s;} if(x>a0){a0=x;f=a;} if(y<a1)a1=y; }
        if(!ok||a0>a1||a0<1e-3f||a0>=best) continue;
        float h[3]; for(int a=0;a<3;a++) h[a]=o[a]+d[a]*a0-c[a]; float u,v;int tt;
        if(f==1){u=h[0];v=h[2];tt=w->tex[3*b+(d[1]<0?0:2)];} else if(f==0){u=h[2];v=1-h[1];tt=w->tex[3*b+1];} else {u=h[0];v=1-h[1];tt=w->tex[3*b+1];}
        int iu=(int)(u*16),iv=(int)(v*16); iu=iu<0?0:iu>15?15:iu; iv=iv<0?0:iv>15?15:iv;
        if(w->tx[(tt*256+iv*16+iu)*4+3]<100) continue; best=a0;bf=f;bt=tt;bu=iu;bv=iv; }
      if(best<1e29f){ if(shadow) return 1; *thit=best;*face=bf;*texi=bt;uv[0]=bu;uv[1]=bv; return 1; } }
    int a=tm[0]<tm[1]?(tm[0]<tm[2]?0:2):(tm[1]<tm[2]?1:2); if(tm[a]>t1) return 0; c[a]+=st[a]; if(c[a]<0||c[a]>=N[a]) return 0; tm[a]+=td[a]; }
}
void render(int nx,int ny,int nz,const uint16_t*v,const int*first,const int*count,const float*box,const int*tex,const uint8_t*tx,
  const float*eye,const float*right,const float*up,const float*dir,float scale,int Wd,int H,int ss,uint8_t*out,int y0,int y1){
  W w={nx,ny,nz,v,first,count,box,tex,tx}; float sun[3]={-0.48f,0.74f,0.47f};
  for(int j=y0;j<y1;j++)for(int i=0;i<Wd;i++){ float acc[3]={0,0,0};
    for(int s=0;s<ss*ss;s++){ float px=(i+(s%ss+.5f)/ss-Wd/2.f)/scale,py=(H/2.f-j-(s/ss+.5f)/ss)/scale; float o[3]; for(int a=0;a<3;a++)o[a]=eye[a]+right[a]*px+up[a]*py;
      float t,uv[2];int f,tt; float c[3]; 
      if(trace(&w,o,dir,1e5f,&t,&f,&tt,uv,0)){ const uint8_t*q=tx+(tt*256+(int)uv[1]*16+(int)uv[0])*4; float n[3]={0,0,0}; n[f]=dir[f]>0?-1:1; float l=n[0]*sun[0]+n[1]*sun[1]+n[2]*sun[2]; float amb=.52f+.10f*n[1]+(f==0?-.04f:0);
        if(l>0){ float h[3]; for(int a=0;a<3;a++)h[a]=o[a]+dir[a]*t+n[a]*.01f; float tt2,u2[2];int f2,t2; if(!trace(&w,h,sun,400,&tt2,&f2,&t2,u2,1)) amb+=l*.62f; }
        for(int a=0;a<3;a++){ float x=q[a]*amb; c[a]=x>255?255:x; } }
      else { float g=(float)j/H; c[0]=150+70*g;c[1]=190+45*g;c[2]=238+10*g; }
      for(int a=0;a<3;a++)acc[a]+=c[a]; }
    uint8_t*O=out+(j*Wd+i)*3; for(int a=0;a<3;a++)O[a]=(uint8_t)(acc[a]/(ss*ss)); }
}
