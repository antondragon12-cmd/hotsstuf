#include<bits/stdc++.h>
using namespace std;
const int W=720,H=540;
struct V{double x,y,z;V operator+(V a)const{return{x+a.x,y+a.y,z+a.z};}V operator*(double k)const{return{x*k,y*k,z*k};}};
unsigned char img[H][W][3];float depth[H][W];double t,S,dx,dy,roll;
bool on=false;
V P(V a){auto [x,y,z]=a;if(on){
 double pitch=.012*sin(2*M_PI*t*2+.6), tilt=.023*sin(2*M_PI*t*3);
 double xx=x*cos(pitch)+z*sin(pitch), zz=-x*sin(pitch)+z*cos(pitch);x=xx;z=zz;
 double yy=y*cos(tilt)-z*sin(tilt);z=y*sin(tilt)+z*cos(tilt)+.19*sin(2*M_PI*t*3+.4);y=yy;
 }
return{W*.59+S*(-.78*x+.626*y+dx),H*.68-S*(.416*x+.519*y+.747*z+dy),-.468*x-.583*y+.665*z};}
int rgb(int r,int g,int b){return min(255,r)*65536+min(255,g)*256+min(255,b);}
int tone(int c,double s){return rgb((c>>16)*s,(c>>8&255)*s,(c&255)*s);}
void tri(V a,V b,V c,int col){
double x=b.x-a.x,y=b.y-a.y,u=c.x-a.x,v=c.y-a.y,D=x*v-y*u;if(abs(D)<.001)return;
int l=max(0,(int)min({a.x,b.x,c.x})),r=min(W-1,(int)max({a.x,b.x,c.x})),h=min(H-1,(int)max({a.y,b.y,c.y}));
for(int j=max(0,(int)min({a.y,b.y,c.y}));j<=h;j++)for(int i=l;i<=r;i++){
double f=((i-a.x)*v-(j-a.y)*u)/D,g=((j-a.y)*x-(i-a.x)*y)/D;
if(f<-.00001||g<-.00001||f+g>1.00001)continue;double z=a.z+f*(b.z-a.z)+g*(c.z-a.z);
if(z<depth[j][i]-.00001)continue;depth[j][i]=z;auto p=img[j][i];p[0]=col>>16;p[1]=col>>8;p[2]=col;}
}
void q(V a,V b,V c,V d,int k){a=P(a);b=P(b);c=P(c);d=P(d);tri(a,b,c,k);tri(a,c,d,k);}
void rod(V a,V b,double w,int k){a=P(a);b=P(b);double u=b.x-a.x,v=b.y-a.y,s=w*S*.5/(hypot(u,v)+.0001);V n={v*s,-u*s,0};tri(a+n,a+n*(-1),b+n,k);tri(b+n,a+n*(-1),b+n*(-1),k);}
int snow=0xf6fafb,deck=0x9caab2,black=0x283942,red=0xf44824;
void box(double x,double y,double z,double w,double d,double h,int k){
V a{x-w/2,y-d/2,z},b{x+w/2,y-d/2,z},c{x+w/2,y+d/2,z},e{x-w/2,y+d/2,z},u{0,0,h};
q(a,b,b+u,a+u,tone(k,.84));q(e,a,a+u,e+u,tone(k,.94));q(a+u,b+u,c+u,e+u,k);}
void cyl(double x,double y,double z,double w,double d,double h,int k,int N=20,double scale=1){
for(int i=0;i<N;i++){double a=i*6.283185307/N,b=(i+1)*6.283185307/N;V p{x,y,z},o{x,y,z+h},u{w*cos(a),d*sin(a),0},v{w*cos(b),d*sin(b),0};q(p+u,p+v,o+v*scale,o+u*scale,tone(k,.83-.12*cos(a)+.045*sin(a)));q(o,o+u*scale,o+v*scale,o,k);}}
double R(int n){return (sin(n*345.678+12)*4321-floor(sin(n*345.678+12)*4321));}
double beam(double x){return 3.08*sqrt(max(0.,1-pow(max(0.,(-x-4)/9),2.15)))*(1-.13*max(0.,(x-8)/4));}
void vessel(){
on=true;
for(int s:{-1,1})for(int i=0;i<80;i++){
 double x=-13+25.*i/80,X=x+25./80;
 auto B=[&](double x,double z,double m){return V{x*m,s*beam(x)*m,z+.25*pow(max(0.,-x/13),4)};};
 q(B(x,-.3,.91),B(X,-.3,.91),B(X,2.1,1),B(x,2.1,1),tone(red,.9+.07*cos(x*.23)));
 q(B(x,2.1,1),B(X,2.1,1),B(X,2.1,0.001),B(x,2.1,.001),deck);
 q(B(x,2.1,1),B(X,2.1,1),{X,0,2.1+.25*pow(max(0.,-X/13),4)},{x,0,2.1+.25*pow(max(0.,-x/13),4)},deck);
 q(B(x,2.1,1),B(X,2.1,1),B(X,2.38,1),B(x,2.38,1),x<-6?black:0xbac7cc);
 rod(B(x,2.39,1),B(X,2.39,1),.072,black);
}
box(1.05,0,2.09,12,4.7,2.35,0xe0e7eb);box(-2.2,0,4.43,5.6,4.74,1.13,snow);
box(-2.23,0,5.54,5.94,5.04,.17,deck);
box(-2.25,0,5.7,5.45,4.68,.74,snow);box(-2.25,0,6.44,5.8,4.98,.14,deck);
for(int i=-3;i<=3;i++){box(-5.001,i*.61,5.91,.04,.45,.37,black);for(int j=0;j<3;j++)box(-5.02,i*.62,2.83+j*.96,.09,.16,.24,black);}
for(int s:{1,-1}){
 for(int i=0;i<8;i++)box(-4.58+i*.66,2.35*s,5.89,.43,.04,.39,black);
 for(int i=0;i<18;i++)for(int j=0;j<(i<8?3:2);j++)box(-4.6+i*.655,2.38*s,2.82+j*.95,.19,.05,.22,black);
 for(int i=0;i<20;i++)rod({-5+i*.62,s*2.7,2.16},{-5+i*.62,s*2.7,2.65},.036,snow);
 rod({-5,s*2.7,2.65},{7,s*2.7,2.65},.055,snow);
 for(int i=0;i<2;i++){cyl(-4.55+i*3.94,s*1.83,6.57,.34,.34,.44,snow,12);cyl(-4.55+i*3.94,s*1.83,7,.34,.34,.21,snow,12,.45);}
 for(int i=0;i<3;i++)cyl(-10+i*1.5,s*.9,2.24,.19,.19,.32,deck);
}
box(3.84,0,4.41,6.36,3.98,.42,deck);
cyl(2.4,0,4.78,1.54,.93,3.08,red,16,.84);cyl(2.4,0,7.85,1.3,.79,.69,black,16,.97);cyl(2.4,0,8.55,1.09,.61,.03,0x101b20);
for(int i=0;i<4;i++)box(4.5+i*.55,-1,4.85,.29,1,.28,snow);
cyl(9.43,0,2.13,2.32,2.32,.37,snow,48);cyl(9.43,0,2.51,2.15,2.15,.02,0xc72d22,48);
for(int s:{-1,1})box(9.43,s*.61,2.54,2.37,.35,.035,snow);box(9.43,0,2.54,.35,1.3,.04,snow);
cyl(-2.48,0,6.58,.27,.25,2.4,snow,8,.6);
rod({-2.48,0,8},{-2.48,0,12.7},.075,black);
for(double z:{8.6,9.34,11.56}){double a=z>10?1:2.1;rod({-2.48,-a,z},{-2.48,a,z},.095,black);}
box(-2.5,0,9.4,.4,1.2,.23,snow);rod({-9,0,2.15},{-9,0,5.95},.095,snow);
rod({-9,-.64,5.24},{-9,.64,5.24},.055,black);
on=false;}
double wrap(double a,double n){return a-n*floor(a/n);}
double smooth(double a,double b,double x){double f=clamp((x-a)/(b-a),0.,1.);return f*f*(3-2*f);}
void ice(double x,double y,double rad,double rot,double h,int id){
 int n=5+int(R(id+12)*3);
 vector<V> p;
 for(int k=0;k<n;k++){
   double a=rot+2*M_PI*k/n,r=rad*(.74+.26*R(id*17+k));
   p.push_back({x+cos(a)*r,y+sin(a)*r*.77,h+.04*R(k+id)});
 }
 V center{x,y,h+.027};
 for(int k=0;k<n;k++){
  V a=p[k],b=p[(k+1)%n],down{0,0,-.32-.09*rad};
  q(a,b,b+down,a+down,tone(0x84b9c9,.86+.13*R(k+id)));
  q(center,a,b,center,tone(0xe4f6fb,.91+.09*R(id*11+k)));
 }
}
void scene(int frame){
 t=frame/240.; S=21.5; dx=.25;dy=0;
 double phase=2*M_PI*t, travel=48*t;
 // Texture is evaluated on the water plane; the ship travels through an endless,
 // repeating patch of sea. The two phase terms loop exactly at 10 seconds.
 for(int j=0;j<H;j++)for(int i=0;i<W;i++){
   double a=(i-W*.59)/S-dx,b=(H*.68-j)/S;
   double x=(-.519*a+.626*b)/(.78*.519+.626*.416);
   double y=(.416*a+.78*b)/(.78*.519+.626*.416);
   double u=x-travel;
   double v=y;
   double w=sin(u*2*M_PI/8+sin(v*1.35)*.8)+.39*sin(u*2*M_PI/3+v*1.7)+.15*sin(u*2*M_PI/1.5-v*3.1);
   double w2=sin(u*2*M_PI/6+v*1.4+sin(v*.38)+phase*2);
   double crest=pow(max(0.,(w+.5*w2)/2.0),5.0);
   double wake=exp(-pow((abs(y)-max(3.0,3.0+.14*(x-7.)))/1.6,2.))*smooth(1,10,x)*exp(-max(0.,x-24.)/15.);
   double bow=exp(-pow((x+12.6)/1.1,2.)-pow(y/2.1,2.));
   double wash=clamp((wake+bow*.65)*(.34+.66*pow(max(0.,sin(u*2*M_PI/2.4+sin(v*2))),2.)),0.,1.);
   auto p=img[j][i];
   p[0]=clamp(7+5*w+30*crest+80*wash,0.,255.);
   p[1]=clamp(45+8*w+52*crest+102*wash,0.,255.);
   p[2]=clamp(66+10*w+59*crest+106*wash,0.,255.);
   depth[j][i]=-10000;
 }
 // Whitecaps, continuously flowing through the same fixed camera.
 for(int i=0;i<470;i++){
   double y=R(i*41+711)*47-23.5,x0=R(i*37+624)*48;
   for(int tile=-1;tile<=1;tile++){
    double x=wrap(x0+travel,48)-23+48*tile;
    double f=.5+.5*sin(phase*3+R(i*7+118)*2*M_PI);
    if(f<.25)continue;
    double w=(.14+.52*R(i+450))*f;
    rod({x,y,.015},{x+w,y-.18*w,.015},.025+.02*f,tone(0x6ab8bd,.55+.45*f));
   }
 }
 // Floes approach the bow then rotate and separate to either side as it passes.
 for(int i=0;i<155;i++){
   double y0=(R(i*32+15)*2-1)*21, x0=R(i*17+714)*48;
   double rad=.23+pow(R(i*93+3),2.3)*2.1;
   double sign=y0<0?-1:1;
   for(int tile=-1;tile<=1;tile++){
    double x=wrap(x0+travel,48)-24+48*tile;
    double impact=smooth(-15.,-7.5,x);
    double clearance=max(0.,3.55+rad-abs(y0));
    double y=y0+sign*clearance*impact+sign*max(0.,x-11.)*.055*impact;
    double rot=R(i+423)*6.283+sign*impact*(.5+R(i+86)*.9)+.09*sin(phase*2+i);
    double h=.18+.06*sin(phase*3+i);
    if(abs(y0)<2.9 && rad>.7){
     double sep=impact*rad*.8;
     ice(x-rad*.33,y-sign*sep,rad*.58,rot-sign*.42*impact,h,i*2+100);
     ice(x+rad*.42,y+sign*sep,rad*.62,rot+sign*.65*impact,h,i*2+101);
    }else ice(x,y,rad,rot,h,i+1000);
   }
 }
 // Foamy bow wave and wake particles, independent of the hull and each other.
 for(int side:{-1,1})for(int i=0;i<100;i++){
   double x=wrap(R(i*71+side*35)*48+travel,48)-15;
   double d=clamp(x,-12.99,12.);
   double y=side*(beam(d)+.21+.53*R(i+side*83)+max(0.,x-12.)*.14);
   double f=.56+.44*sin(phase*4+i);
   double r=(.04+.19*R(i+61))*f;
   double z=.08+.15*pow(max(0.,sin(phase*5+i)),2.)*exp(-pow((x+11)/3.,2));
   rod({x,y,z},{x+r*2,y+side*r*.35,z+.02},r*.55,tone(0xcdedf1,.68+.32*f));
 }
 vessel();
}
int main(int argc,char**argv){for(int i=atoi(argv[1]);i<=atoi(argv[2]);i++){scene(i);fwrite(img,1,sizeof(img),stdout);}}
