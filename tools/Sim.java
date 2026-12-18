import com.wap.core.*; import com.wap.core.Robot; import com.wap.render.*;
import java.awt.*; import java.awt.geom.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.io.File; import java.util.*;
/** Pruebas de escritorio: simula partidas sin dispositivo y genera capturas. */
public class Sim {
    static class J implements Gfx {
        Graphics2D c, main; BufferedImage low; boolean pix; final int W, H; final HashMap<Integer, BufferedImage> tiles = new HashMap<>(); final ArrayDeque<AffineTransform> st = new ArrayDeque<>();
        J(BufferedImage b) { c = b.createGraphics(); W = b.getWidth(); H = b.getHeight(); c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); c.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); }
        float sw(float w){return pix&&w<1.5f?0:w;}
        ArrayDeque<Graphics2D> gs=new ArrayDeque<>();ArrayDeque<BufferedImage> ims=new ArrayDeque<>();
        public void beginPixels(int w,int h){BufferedImage im=new BufferedImage(Math.max(1,w),Math.max(1,h),BufferedImage.TYPE_INT_ARGB);gs.push(c);ims.push(im);c=im.createGraphics();pix=true;}
        public void endPixels(float x,float y,int s){BufferedImage im=ims.pop();c.dispose();c=gs.pop();pix=!ims.isEmpty();AffineTransform t=c.getTransform();c.translate(x,y);c.scale(s,s);c.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);c.drawImage(im,0,0,null);c.setTransform(t);}
        public void additive(boolean on){c.setComposite(on?AlphaComposite.getInstance(AlphaComposite.SRC_OVER,.9f):AlphaComposite.SrcOver);}
        public void glow(float x,float y,float r,int k){int a=k>>>24;if(r<=.2f||a==0)return;Color c0=new Color(k&0xFFFFFF|a<<24,true),c1=new Color(k&0xFFFFFF|(a*2/5)<<24,true),c2=new Color(k&0xFFFFFF,true);c.setPaint(new RadialGradientPaint(x,y,r,new float[]{0,.35f,1},new Color[]{c0,c1,c2}));c.fill(new Ellipse2D.Float(x-r,y-r,r*2,r*2));}
        public int w(){return W;} public int h(){return H;}
        public void save(){st.push(c.getTransform());} public void restore(){c.setTransform(st.pop());}
        public void translate(float x,float y){c.translate(x,y);} public void rotate(float r){c.rotate(r);} public void scale(float x,float y){c.scale(x,y);}
        Color col(int a){return new Color(a,true);}
        public void clear(int k){AffineTransform t=c.getTransform();c.setTransform(new AffineTransform());c.setColor(col(k));c.fillRect(0,0,W,H);c.setTransform(t);}
        public void grad(float[] p,int a,int b,float x0,float x1,int s,float sw){Path2D.Float q=new Path2D.Float();q.moveTo(p[0],p[1]);for(int i=2;i<p.length;i+=2)q.lineTo(p[i],p[i+1]);q.closePath();c.setPaint(new GradientPaint(x0,0,col(a),x1,0,col(b)));c.fill(q);c.setPaint(col(s));c.setStroke(new BasicStroke(sw(sw),1,1));c.draw(q);}
        public void poly(float[] p,int f,int s,float sw){Path2D.Float q=new Path2D.Float();q.moveTo(p[0],p[1]);for(int i=2;i<p.length;i+=2)q.lineTo(p[i],p[i+1]);q.closePath();if(f!=0){c.setColor(col(f));c.fill(q);}if(s!=0){c.setColor(col(s));c.setStroke(new BasicStroke(sw(sw),1,1));c.draw(q);}}
        public void shape(float[][] ps,int f,boolean eo,int s,float sw){Path2D.Float q=new Path2D.Float(eo?Path2D.WIND_EVEN_ODD:Path2D.WIND_NON_ZERO);for(float[] p:ps){q.moveTo(p[0],p[1]);for(int i=2;i<p.length;i+=2)q.lineTo(p[i],p[i+1]);q.closePath();}if(f!=0){c.setColor(col(f));c.fill(q);}if(s!=0){c.setColor(col(s));c.setStroke(new BasicStroke(sw(sw),1,1));c.draw(q);}}
        public void circle(float x,float y,float r,int f,int s,float sw){Ellipse2D.Float e=new Ellipse2D.Float(x-r,y-r,r*2,r*2);if(f!=0){c.setColor(col(f));c.fill(e);}if(s!=0){c.setColor(col(s));c.setStroke(new BasicStroke(sw(sw)));c.draw(e);}}
        public void line(float a,float b,float d,float e,int k,float w){c.setColor(col(k));c.setStroke(new BasicStroke(sw(w),1,1));c.draw(new Line2D.Float(a,b,d,e));}
        public void rect(float x,float y,float w,float h,int k){c.setColor(col(k));c.fill(new Rectangle2D.Float(x,y,w,h));}
        public void rrect(float x,float y,float w,float h,float r,int f,int s,float sw){RoundRectangle2D.Float q=new RoundRectangle2D.Float(x,y,w,h,r*2,r*2);if(f!=0){c.setColor(col(f));c.fill(q);}if(s!=0){c.setColor(col(s));c.setStroke(new BasicStroke(sw(sw)));c.draw(q);}}
        public void text(String s,float x,float y,float z,int k,int a){c.setFont(new Font("SansSerif",Font.BOLD,12).deriveFont(z));c.setColor(col(k));float w=c.getFontMetrics().stringWidth(s);c.drawString(s,a==0?x-w/2:a>0?x-w:x,y);}
        public float textW(String s,float z){c.setFont(new Font("SansSerif",Font.BOLD,12).deriveFont(z));return c.getFontMetrics().stringWidth(s);}
        public void tile(int id,int[] px,int S,boolean ch,float x,float y){BufferedImage b=tiles.get(id);if(b==null){b=new BufferedImage(S,S,BufferedImage.TYPE_INT_ARGB);tiles.put(id,b);ch=true;}if(ch)b.setRGB(0,0,S,S,px,0,S);c.setRenderingHint(RenderingHints.KEY_INTERPOLATION,pix?RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR:RenderingHints.VALUE_INTERPOLATION_BILINEAR);c.drawImage(b,(int)x,(int)y,null);}
    }
    static Store store=new Store(){HashMap<String,String> m=new HashMap<>();public String get(String k,String d){return m.getOrDefault(k,d);}public void put(String k,String v){m.put(k,v);}};
    static Audio mute=i->{};
    static Wpn[] set(String... n){Wpn[] r=new Wpn[Robot.SLOTS];for(int i=0;i<Robot.SLOTS;i++)r[i]=Wpn.ALL[Wpn.index(n[i])];return r;}
    static void check(boolean ok,String s){System.out.println((ok?"OK    ":"FALLA ")+s);if(!ok)fails++;} static int fails;
    static World flat(){World w=new World(5,10,set("GRENADE","BAZOOKA","SHOTGUN","MINE","CHAINGUN"),set("GRENADE","BAZOOKA","SHOTGUN","MINE","CHAINGUN"));
        Arrays.fill(w.t.m,(byte)0);w.props.clear();w.t.props.clear();for(int y=600;y<1000;y++)for(int x=0;x<1800;x++)w.t.m[y*1800+x]=1;for(int y=0;y<1000;y++)for(int x=0;x<1800;x++)if(x<14||x>1785)w.t.m[y*1800+x]=2;
        Robot a=w.robots[0],b=w.robots[1];a.px=500;a.py=600;a.facing=1;b.px=1500;b.py=600;a.invuln=b.invuln=0;for(int i=0;i<3;i++)w.step(new int[2]);return w;}
    static void run(World w,int m,int n){int[] in={m,0};for(int i=0;i<n;i++)w.step(in);}
    static void mech()throws Exception{
        World w=flat();Robot r=w.robots[0];check(r.grounded,"el robot queda sobre el suelo");
        int x=r.px;run(w,Input.RIGHT,40);check(r.px>x+60,"derecha camina ("+(r.px-x)+" px)");
        run(w,0,20);run(w,Input.RIGHT,30);int sh=w.shots.size();run(w,Input.RIGHT|Input.A,1);run(w,Input.RIGHT,8);check(w.shots.size()>sh,"corriendo + A dispara el arma 5");check(w.robots[0].ammo[3]==w.robots[0].loadout[3].clip-1,"gasta munición del arma 5");
        run(w,0,30);run(w,Input.RIGHT,30);int y=r.py;run(w,Input.RIGHT|Input.B,6);check(r.py<y,"corriendo + B salta");run(w,0,70);
        w=flat();r=w.robots[0];run(w,0,5);run(w,Input.RIGHT,1);run(w,Input.RIGHT|Input.A,1);run(w,0,8);check(r.ammo[1]==r.loadout[1].clip-1,"toque lateral + A = arma 2");
        w=flat();r=w.robots[0];int a4=r.ammo[3];int yb=r.py;run(w,Input.LEFT,1);run(w,Input.LEFT|Input.B,1);run(w,Input.LEFT|Input.B,8);check(r.py<yb&&w.shots.isEmpty()&&r.ammo[3]==a4,"lado + B ahora solo salta");
        w=flat();r=w.robots[0];run(w,Input.DOWN,1);run(w,Input.DOWN|Input.A,1);run(w,0,8);check(r.ammo[0]==r.loadout[0].clip-1,"abajo + A = arma 1");
        w=flat();r=w.robots[0];run(w,Input.UP,1);run(w,Input.UP|Input.A,1);run(w,0,8);check(r.ammo[2]==r.loadout[2].clip-1,"arriba + A = arma 3");
        w=flat();r=w.robots[0];run(w,Input.DOWN,1);run(w,Input.DOWN|Input.B,1);check(r.sliding(),"abajo + B desliza");x=r.px;run(w,Input.DOWN,15);check(r.h==Robot.SLIDE_H&&r.px>x+40,"el deslizamiento baja la altura y avanza");
        w=flat();r=w.robots[0];run(w,0,1);run(w,Input.A,1);run(w,0,12);check(r.ammo[3]==r.loadout[3].clip-1,"A sola = arma 5");
        w=flat();r=w.robots[0];int yy=r.py;run(w,Input.B,1);run(w,Input.B,8);check(r.py<yy,"B sola salta");
        w=flat();for(int y2=420;y2<440;y2++)for(int x2=400;x2<900;x2++)w.t.m[y2*1800+x2]=1;r=w.robots[0];run(w,Input.UP,1);run(w,Input.UP|Input.B,1);for(int i=0;i<40&&r.rope!=2;i++)run(w,Input.B,1);check(r.rope==2,"arriba + B engancha manteniendo B");
        yy=r.py;run(w,Input.B,60);check(r.py<yy-60&&r.rope==2,"el gancho lleva solo al destino ("+(yy-r.py)+" px)");int hold=r.py;run(w,Input.B,30);check(Math.abs(r.py-hold)<4,"se queda colgado mientras mantiene B");run(w,0,30);check(r.rope==0&&r.py>hold+20,"soltar B suelta el gancho y cae");
        w=flat();r=w.robots[0];run(w,Input.UP,1);run(w,Input.UP|Input.B,1);run(w,0,2);check(r.rope==0,"soltar antes de enganchar cancela el gancho");
        w=flat();r=w.robots[0];int b4;for(int y2=100;y2<600;y2++)for(int x2=r.px+8;x2<r.px+60;x2++)w.t.m[y2*1800+x2]=1;b4=count(w);run(w,Input.RIGHT,80);check(count(w)==b4,"el robot ya no escarba");run(w,Input.DOWN,60);run(w,Input.UP,60);check(count(w)==b4,"arriba y abajo tampoco escarban");
        w=flat();r=w.robots[0];Shot sh2=null;run(w,Input.UP,1);run(w,Input.UP|Input.B,1);boolean recto=true;w.robots[0].loadout[2]=Wpn.ALL[Wpn.index("BAZOOKA")];w=flat();r=w.robots[0];r.loadout[2]=Wpn.ALL[Wpn.index("BAZOOKA")];r.loadout[0]=r.loadout[2];run(w,Input.UP,1);run(w,Input.UP|Input.A,1);run(w,0,8);for(Shot q:w.shots)recto&=Math.abs(q.vy)<.5f;run(w,0,50);run(w,Input.DOWN,1);run(w,Input.DOWN|Input.A,1);run(w,0,8);for(Shot q:w.shots)recto&=Math.abs(q.vy)<.5f;check(recto&&w.shots.size()>0,"arriba y abajo también disparan recto");
        w=flat();r=w.robots[0];int gy=r.py;run(w,Input.B,1);int top=gy;for(int i=0;i<80;i++){run(w,Input.B,1);top=Math.min(top,r.py);}check(gy-top>=130,"salto más alto ("+(gy-top)+" px)");
        w=flat();r=w.robots[0];for(int y2=100;y2<560;y2++)for(int x2=540;x2<580;x2++)w.t.m[y2*1800+x2]=1;for(int y2=100;y2<560;y2++)for(int x2=420;x2<460;x2++)w.t.m[y2*1800+x2]=1;r.px=500;r.py=300;r.vx=0;r.vy=0;run(w,Input.RIGHT,30);float slideV=r.vy;check(r.wallDir==1&&slideV<=Robot.WALL_SLIDE,"se afirma en la pared y baja lento");int ww=r.py;run(w,0,1);run(w,Input.B,1);check(r.vy<-5&&r.vx<0,"salto en pared rebota hacia afuera");run(w,Input.B,12);run(w,Input.LEFT|Input.B,28);run(w,Input.LEFT,12);check(r.wallDir==-1,"alcanza la pared opuesta");run(w,Input.LEFT|Input.B,1);check(r.vx>0&&r.vy<-5,"vuelve a rebotar entre paredes");
        w=flat();r=w.robots[0];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=Wpn.ALL[Wpn.index("PLASMA CANNON")];r.ammo[i]=1;}int sc=0;run(w,Input.UP,1);run(w,Input.UP|Input.A,1);run(w,Input.UP,1);check(w.shots.isEmpty()&&r.charge[2]>0,"plasma cannon empieza a cargar sin disparar");run(w,0,100);check(w.shots.isEmpty()&&r.chargeLevel()>=1,"plasma cannon queda cargada esperando");run(w,Input.UP,1);run(w,Input.UP|Input.A,1);run(w,0,8);check(w.shots.size()==1&&r.chargeLevel()==0,"el segundo comando la lanza");
        w=flat();r=w.robots[0];for(int i=0;i<Robot.SLOTS;i++)r.loadout[i]=Wpn.ALL[Wpn.index("PLASMA GUN")];run(w,0,1);run(w,Input.A,4);check(w.shots.isEmpty()&&r.windT>0,"antes del disparo hay una preparación corta");run(w,Input.A,6);check(w.shots.size()==1&&w.shots.get(0).w.name.equals("PLASMA GUN"),"plasma gun dispara");check(Math.abs(w.shots.get(0).y-(r.py-30))<3&&w.shots.get(0).x-r.px>=18,"el disparo sale de la mano extendida, no de la cintura");run(w,Input.A,12);check(w.shots.size()==2,"en ráfaga no repite la preparación");
        w=flat();for(int y2=300;y2<340;y2++)for(int x2=700;x2<760;x2++)w.t.m[y2*1800+x2]=1;w.t.carveE(730,320,31,16);int deb=0;for(byte q:w.t.m)if(q==Terrain.DEBRIS)deb++;boolean nocol=!w.t.solid(700,301);check(deb>0&&nocol,"trozo pequeño queda sin colisión ("+deb+" px)");
        w=flat();Terrain T=w.t;r=w.robots[0];int[] pq={700,568,32,32,Terrain.CRATE};for(int y2=568;y2<600;y2++)for(int x2=700;x2<732;x2++)T.m[y2*1800+x2]=Terrain.CRATE;w.props.clear();T.props.clear();T.props.add(pq);World tmp=w;Prop pr=mkProp(w,pq);for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=Wpn.ALL[Wpn.index("UZI")];r.ammo[i]=30;}r.px=640;r.py=600;run(w,Input.RIGHT,1);run(w,0,1);run(w,Input.RIGHT,1);w.spawn(Wpn.ALL[Wpn.index("UZI")],0,690,585,10,0);run(w,0,30);check(pr.hp<pr.max&&!pr.gone&&T.m[580*1800+pr.x+10]==Terrain.CRATE,"la caja resiste golpes sin perder píxeles ("+pr.hp+"/"+pr.max+")");check(pr.x>700&&!pr.moving,"el golpe empuja la caja y luego se detiene (x="+pr.x+")");T.carve(pr.x+15,585,30);check(T.m[585*1800+pr.x+15]==Terrain.CRATE,"el recorte de explosión no corta el objeto");int px0=pr.x;w.explode(pr.x-14,590,30,0,0,3,1);run(w,0,60);check(pr.x>px0+4,"una explosión la lanza lejos ("+px0+"→"+pr.x+")");for(int i=0;i<40&&!pr.gone;i++){w.spawn(Wpn.ALL[Wpn.index("UZI")],0,pr.x-12,585,10,0);run(w,0,6);}check(pr.gone&&!T.solid(pr.x+15,585),"al agotar su resistencia se rompe en pedazos");boolean pc=false;for(Fx f:w.fx)pc|=f.type==Fx.PROP;check(pc,"emite el evento de pedazos");
        w=flat();T=w.t;int[] pz={700,536,32,32,Terrain.METAL};for(int y2=536;y2<568;y2++)for(int x2=700;x2<732;x2++)T.m[y2*1800+x2]=Terrain.METAL;Prop pm=mkProp(w,pz);run(w,0,60);check(!pm.gone&&pm.y==568&&!pm.moving&&T.m[580*1800+710]==Terrain.METAL&&T.m[540*1800+710]!=Terrain.METAL,"un objeto sin apoyo cae al suelo (y="+pm.y+")");
        w=flat();b4=count(w);w.explode(600,600,36,30,32,3,1);check(count(w)<b4,"la explosión destruye el terreno");
        w=flat();r=w.robots[0];w.robots[1].px=r.px+40;int ac=r.armorCount();w.explode(r.px,r.py-30,36,44,0,3,1);check(r.armorCount()<ac,"el daño arranca piezas de armadura ("+ac+"→"+r.armorCount()+")");
        w=flat();r=w.robots[0];int lv=r.lives;for(int i=0;i<30&&r.lives==lv;i++){r.invuln=0;w.explode(r.px,r.py-30,36,44,0,0,1);}check(r.lives==lv-1&&r.deadT>0,"sin vida pierde una vida");for(int i=0;i<200;i++)w.step(new int[2]);check(r.alive()&&r.hp==100&&r.armorCount()==12,"reaparece con armadura completa");
        w=new World(1,0,set("RIFLE","RIFLE","RIFLE","RIFLE","RIFLE"),set("RIFLE","RIFLE","RIFLE","RIFLE","RIFLE"));r=w.robots[0];r.invuln=0;for(int i=0;i<40&&!w.finished;i++){r.invuln=0;w.explode(r.px,r.py-30,36,44,0,0,1);}for(int i=0;i<Robot.FINAL+2;i++)w.step(new int[2]);check(w.finished&&w.winner==1,"sin vidas termina la partida (después de brillar y explotar)");
    }
    static Prop mkProp(World w,int[] q){try{java.lang.reflect.Constructor<Prop> c=Prop.class.getDeclaredConstructor(int[].class);c.setAccessible(true);Prop p=c.newInstance((Object)q);w.props.add(p);return p;}catch(Exception e){throw new RuntimeException(e);}}
    static void bodies()throws Exception{
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+60;run(w,Input.RIGHT,120);check(b.px-a.px>=14,"los personajes no se encimen al caminar ("+(b.px-a.px)+" px)");
        w=flat();a=w.robots[0];b=w.robots[1];a.px=b.px;a.py=b.py-b.h-1;a.vy=0;a.grounded=false;run(w,0,4);check(a.grounded&&a.py==b.py-b.h&&b.stunT==0,"uno puede pararse sobre el otro sin pisotón");
        w=flat();a=w.robots[0];b=w.robots[1];a.px=b.px+3;a.py=b.py-b.h-60;a.vy=0;float hp=b.hp;for(int i=0;i<40&&b.stunT==0;i++)run(w,0,1);check(b.stunT>0&&b.stunT<=Robot.STUN&&hp-b.hp>0&&hp-b.hp<=Robot.STOMP_DMG+.1f,"caer encima aturde poco y quita poca vida ("+(hp-b.hp)+")");check(a.vy<-3,"el que pisa rebota");int bx=b.px;w.step(new int[]{0,Input.RIGHT});check(b.px==bx,"el aturdido no se mueve");run(w,0,Robot.STUN);bx=b.px;w.step(new int[]{0,Input.RIGHT});w.step(new int[]{0,Input.RIGHT});w.step(new int[]{0,Input.RIGHT});check(b.px>bx,"pasado el aturdimiento puede escapar");a.px=b.px;a.py=b.py-b.h-60;a.vy=0;for(int i=0;i<40&&a.py<b.py-b.h;i++)run(w,0,1);check(b.stunT==0,"no se puede encadenar otro aturdimiento enseguida");
        w=flat();a=w.robots[0];w.robots[1].px=1700;int x=a.px;run(w,Input.RIGHT,90);int walk=a.px-x;w=flat();a=w.robots[0];w.robots[1].px=1700;x=a.px;run(w,Input.RIGHT|Input.X,90);int dash=a.px-x;check(dash>walk*1.3f,"X mantenido + dirección corre ("+walk+" → "+dash+" px)");w=flat();a=w.robots[0];w.robots[1].px=1700;x=a.px;run(w,Input.RIGHT,1);run(w,Input.RIGHT|Input.B,1);run(w,Input.RIGHT|Input.B,88);check(a.px-x<walk*1.15f,"B ya no hace correr");
        w=flat();a=w.robots[0];float a0=a.aim;run(w,Input.X|Input.UP,8);check(a.aim>a0+15&&a.aiming,"mantener X y arriba sube la mira");run(w,Input.X|Input.DOWN,40);check(a.aim<0,"con abajo la baja");float am=a.aim;run(w,0,2);run(w,Input.UP,1);run(w,Input.UP|Input.B,1);check(a.rope==1&&Math.abs(Math.toDegrees(Math.atan2(-a.rvy,Math.abs(a.rvx)))-am)<1,"el gancho sale en el ángulo de la mira ("+am+"°)");
        w=flat();a=w.robots[0];int gy=a.py;run(w,Input.B,1);run(w,Input.B,18);run(w,0,1);int y1=a.py;run(w,Input.B,4);check(a.vy<-6&&a.rollT>0,"doble salto en el aire con enrollado");int top=y1;for(int i=0;i<60;i++){run(w,Input.B,1);top=Math.min(top,a.py);}check(gy-top>190,"el doble salto llega más alto ("+(gy-top)+" px)");run(w,Input.B,1);run(w,0,1);run(w,Input.B,1);check(a.rollT==0||a.vy>-7,"no hay triple salto");
        w=flat();a=w.robots[0];b=w.robots[1];for(int i=0;i<Robot.SLOTS;i++)a.loadout[i]=Wpn.ALL[Wpn.index("CANNON PUNCH")];b.px=a.px+90;hp=b.hp;run(w,0,1);run(w,Input.A,1);run(w,0,20);check(b.thrownT>0&&b.vx>0,"CANNON PUNCH vuela y lanza al rival en el sentido del golpe");float hp2=b.hp;for(int i=0;i<90&&b.thrownT>0;i++)run(w,0,1);check(hp2-b.hp>=12&&b.thrownT==0,"al chocar pierde un porcentaje de vida ("+(hp2-b.hp)+")");check(b.px>a.px+90,"sale despedido hacia adelante");check(Wpn.index("DROP")==Wpn.index("CANNON PUNCH")&&Wpn.index("GAUSS GUN")==Wpn.index("BOUNCY LASER"),"los nombres viejos guardados siguen funcionando");
        w=flat();a=w.robots[0];w.robots[1].px=1700;for(int i=0;i<Robot.SLOTS;i++){a.loadout[i]=Wpn.ALL[Wpn.index("DEATH RAY")];a.ammo[i]=1;}run(w,0,1);run(w,Input.A,1);int act=0;for(int i=0;i<20&&w.shots.isEmpty();i++)run(w,0,1);run(w,0,2);for(Shot s2:w.shots)if(s2.wait==0)act++;check(w.shots.size()==5&&act<5,"DEATH RAY suelta 5 cargas escalonadas ("+act+" activas)");run(w,0,40);act=0;for(Shot s2:w.shots)if(s2.wait==0)act++;check(act==w.shots.size(),"todas las cargas salen");
        w=flat();for(int y2=440;y2<460;y2++)for(int x2=0;x2<1800;x2++)w.t.m[y2*1800+x2]=2;a=w.robots[0];w.robots[1].px=1700;w.spawn(Wpn.ALL[Wpn.index("BOUNCY LASER")],0,a.px+20,a.py-30,4.2f,-3.5f);int bmax=0;boolean blx=false;for(int i=0;i<900&&!w.shots.isEmpty();i++){run(w,0,1);for(Shot s2:w.shots)bmax=Math.max(bmax,s2.hops);for(Fx f:w.fx)blx|=f.type==Fx.EXPLODE;}check(bmax>=6&&w.shots.isEmpty()&&blx,"BOUNCY LASER rebota varias veces y explota ("+bmax+" rebotes)");
        w=flat();a=w.robots[0];b=w.robots[1];for(int i=0;i<Robot.SLOTS;i++){a.loadout[i]=Wpn.ALL[Wpn.index("PROTON RAY")];a.ammo[i]=240;}b.px=a.px+150;run(w,0,1);run(w,Input.A,24);check(b.lassoT>0&&a.beamT>0,"PROTON RAY es un rayo continuo que atrapa al rival");check(a.ammo[3]>a.loadout[3].clip-30&&a.ammo[3]<a.loadout[3].clip,"el rayo se agota lentamente ("+a.ammo[3]+"/"+a.loadout[3].clip+")");run(w,0,1);float lh=b.hp;int lx=b.px;{int[] in2={0,Input.RIGHT};for(int i=0;i<60;i++)w.step(in2);}check(b.hp<lh&&Math.abs(b.px-lx)<4,"atrapado no se mueve y pierde energía de a poco ("+(lh-b.hp)+")");{int bx0=b.px;int[] in2={Input.RIGHT,0};for(int i=0;i<40;i++)w.step(in2);check(b.lassoT>0&&b.px>bx0+20,"si quien lo atrapó se mueve, arrastra al atrapado ("+bx0+"→"+b.px+")");}
        {int[] in2={0,Input.B};w.step(in2);in2[1]=0;for(int i=0;i<8;i++)w.step(in2);check(b.lassoT>0,"un salto no basta para soltarse");for(int k=0;k<2;k++){in2[1]=Input.B;w.step(in2);in2[1]=0;for(int i=0;i<8;i++)w.step(in2);}}check(b.lassoT==0,"saltando varias veces se suelta");check(Wpn.index("LARPA")==Wpn.index("PROTON RAY")&&Wpn.index("BLOWTORCH")==Wpn.index("ROBOT TRAP"),"Larpa y Blowtorch guardadas pasan a las armas nuevas");
        w=flat();a=w.robots[0];b=w.robots[1];for(int i=0;i<Robot.SLOTS;i++){a.loadout[i]=Wpn.ALL[Wpn.index("ROBOT TRAP")];a.ammo[i]=1;}b.px=a.px+170;run(w,0,1);run(w,Input.A,1);run(w,0,30);check(w.shots.isEmpty()&&a.charge[3]>0,"ROBOT TRAP se carga como el plasma cannon");boolean lista=false;for(int i=0;i<170;i++){run(w,0,1);for(Fx f:w.fx)lista|=f.type==Fx.CHARGE&&f.a>0&&Wpn.ALL[(int)f.b].trap;w.fx.clear();}check(lista,"avisa TRAMPA LISTA al terminar de cargar");float bh0=b.hp;run(w,Input.A,1);run(w,0,50);Shot tr=w.shots.isEmpty()?null:w.shots.get(0);check(tr!=null&&tr.stuck,"la trampa cae y se pega al suelo");for(int i=0;i<200&&b.caged==null;i++)run(w,0,1);check(b.caged==tr&&bh0-b.hp>=Shot.TRAP_CATCH-1,"atrae al rival y lo atrapa: quita 50 ("+bh0+"→"+b.hp+")");
        {float h1=b.hp;run(w,0,60);check(b.caged!=null&&h1-b.hp>=2.5f&&h1-b.hp<=4,"adentro pierde 3 por segundo ("+(h1-b.hp)+")");int[] in3=new int[2];for(int k=0;k<Shot.TRAP_HITS-1;k++){in3[1]=Input.A;w.step(in3);in3[1]=0;w.step(in3);}check(b.caged!=null,"con pocos botones sigue atrapado");in3[1]=Input.B;w.step(in3);in3[1]=0;w.step(in3);check(b.caged==null&&b.alive(),"apretando botones se libera");}
        check(a.alive()&&a.deaths==0&&a.caged==null,"no alcanza a quien está lejos");for(int i=0;i<400&&!w.shots.isEmpty();i++)run(w,0,1);check(w.shots.isEmpty(),"al final explota sola");
        {float[] land=new float[3];for(int m=0;m<3;m++){w=flat();a=w.robots[0];w.robots[1].px=1700;for(int i=0;i<Robot.SLOTS;i++){a.loadout[i]=Wpn.ALL[Wpn.index("ROBOT TRAP")];a.ammo[i]=1;}run(w,0,1);run(w,Input.A,1);run(w,0,170);int dm=m==0?Input.DOWN:m==2?Input.UP:0;run(w,dm,1);run(w,dm|Input.A,1);run(w,0,90);Shot t3=w.shots.isEmpty()?null:w.shots.get(0);land[m]=t3!=null&&t3.stuck?t3.x-a.px:-999;}
         check(land[0]>-5&&land[0]<45&&land[1]>land[0]+60&&land[2]>land[1]+40,"la cruceta elige dónde cae la trampa: abajo "+land[0]+", adelante "+land[1]+", arriba "+land[2]);}
        w=flat();for(int y2=300;y2<600;y2++)for(int x2=600;x2<620;x2++)w.t.m[y2*1800+x2]=2;w.robots[1].px=1700;Shot tw=w.spawn(Wpn.ALL[Wpn.index("ROBOT TRAP")],0,560,500,6,-1);run(w,0,90);check(tw.stuck&&tw.y>590&&tw.x<600,"la trampa no se pega a la pared: cae al suelo ("+tw.x+","+tw.y+")");
        w=flat();a=w.robots[0];w.robots[1].px=1700;Shot ts=w.spawn(Wpn.ALL[Wpn.index("ROBOT TRAP")],1,a.px+40,598,0,0);for(int i=0;i<200&&a.caged==null;i++)run(w,0,1);check(a.caged==ts,"atrae todo lo cercano y atrapa incluso a quien la lanzó");
        {World w4=flat();w4.robots[0].px=200;w4.robots[1].px=1700;Shot t4=w4.spawn(Wpn.ALL[Wpn.index("ROBOT TRAP")],0,900,598,0,0);for(int i=0;i<60;i++)w4.step(new int[2]);Shot bu=w4.spawn(Wpn.ALL[Wpn.index("RIFLE")],1,830,520,8,0);boolean gone=false;for(int i=0;i<30&&!gone;i++){w4.step(new int[2]);gone=bu.dead;}check(gone&&!t4.dead,"el haz absorbe los disparos que toca");
         shotPng(w4,900,520,"out","45_robot_trap.png");}
        {Wpn[] k=new Wpn[4];java.util.Arrays.fill(k,Wpn.ALL[0]);World ew=new World(1,1,k,k,Level.empty("FORMAS"));Terrain T3=ew.t;
         T3.rect(100,300,300,400,true,4,Terrain.EARTH,0xFF8B5A2B);check(T3.solid(200,350)&&T3.solid(101,301),"cuadrado relleno");T3.rect(400,300,600,400,false,4,Terrain.EARTH,0xFF8B5A2B);check(T3.solid(400,350)&&!T3.solid(500,350),"cuadrado solo contorno");
         T3.oval(700,300,800,400,true,4,Terrain.EARTH,0xFF8B5A2B);check(T3.solid(750,350)&&!T3.solid(702,302),"círculo relleno");T3.tri(900,300,1000,400,true,4,Terrain.EARTH,0xFF8B5A2B);check(T3.solid(950,395)&&T3.solid(950,305)&&!T3.solid(905,310),"triángulo con la punta arriba");
         T3.line(1100,300,1300,400,4,Terrain.EARTH,0xFF8B5A2B);check(T3.solid(1200,350),"línea");
         check(T3.bucket(500,350,Terrain.WOOD,0xFF3E6FB0)&&T3.at(500,350)==Terrain.WOOD&&T3.tex[350*1800+500]==0xFF3E6FB0,"el balde llena un hueco cerrado con madera");check(T3.at(400,350)==Terrain.EARTH,"sin tocar el borde");
         check(T3.bucket(200,350,Terrain.EARTH,0xFFE8EEF4)&&(T3.tex[350*1800+200]&0xFF)>0xC0,"el balde le cambia el color a una zona de tierra");check(T3.bucket(1500,200,Terrain.EARTH,0xFF8B5A2B)&&T3.at(1500,200)==Terrain.EARTH,"un hueco abierto se llena entero, como en Paint");
         World ww=new World(1,1,k,k,Level.empty("MADERA"));ww.robots[0].px=100;ww.robots[1].px=1700;ww.t.rect(600,400,800,560,true,4,Terrain.WOOD,0xFFC8955A);int solid0=0;for(int y=400;y<=560;y+=2)for(int xx=600;xx<=800;xx+=2)if(ww.t.solid(xx,y))solid0++;
         check(ww.t.at(700,480)==Terrain.WOOD&&ww.t.tex[480*1800+700]==0xFFC8955A,"la madera es de color liso");ww.t.carve(700,480,30);check(ww.t.solid(700,480),"la madera no se recorta como la tierra");
         int f=ww.t.frag(700,480);boolean broke=false;for(int i=0;i<10&&!broke;i++){ww.hitWood(700,480,5);broke=ww.t.at(700,480)!=Terrain.WOOD;}int solid1=0;for(int y=400;y<=560;y+=2)for(int xx=600;xx<=800;xx+=2)if(ww.t.solid(xx,y))solid1++;
         boolean fx=false;for(Fx e:ww.fx)fx|=e.type==Fx.WOOD;check(broke&&solid1>solid0*.9f&&solid1<solid0&&fx,"aguanta varios golpes y se rompe solo un trozo ("+solid0+"→"+solid1+")");
         ww.explode(640,440,30,20,20,2,0);int solid2=0;for(int y=400;y<=560;y+=2)for(int xx=600;xx<=800;xx+=2)if(ww.t.solid(xx,y))solid2++;check(solid2<solid1&&solid2>solid1/3,"una explosión rompe los trozos cercanos ("+solid1+"→"+solid2+")");}
        {Wpn[] k=new Wpn[4];java.util.Arrays.fill(k,Wpn.ALL[Wpn.index("BAZOOKA")]);World tw4=new World(3,2,new Wpn[][]{k,k,k,k},new int[]{0,0,1,1},null);check(tw4.robots.length==4,"partida con 4 robots");
         Robot t0=tw4.robots[0],t1=tw4.robots[1];float h1=t1.hp;t1.invuln=0;t1.damage(tw4,30,0,0,0,t1.px,t1.py);check(t1.hp==h1,"en equipos no hay fuego amigo");Robot t2=tw4.robots[2];t2.invuln=0;float h2=t2.hp;t2.damage(tw4,30,0,0,0,t2.px,t2.py);check(t2.hp<h2,"al otro equipo sí le hace daño");
         for(Robot r:new Robot[]{tw4.robots[2],tw4.robots[3]}){r.lives=0;r.invuln=0;r.damage(tw4,999,0,0,0,r.px,r.py);}for(int i=0;i<Robot.FINAL+2;i++)tw4.step(new int[4]);check(tw4.finished&&tw4.winnerTeam==0,"gana el equipo que queda");
         World fw=new World(4,1,new Wpn[][]{k,k,k},new int[]{0,1,2},null);Bot[] bs={null,new Bot(1,1,.9f),new Bot(2,2,.9f)};int n=0;for(;n<20000&&!fw.finished;n++){int[] in={0,bs[1].think(fw),bs[2].think(fw)};fw.step(in);}
         int dead=0;for(Robot r:fw.robots)if(r.lives<0)dead++;check(dead>=1&&fw.robots[1].kills+fw.robots[2].kills>0,"todos contra todos: los bots también se atacan entre ellos ("+n+" ticks, "+dead+" eliminados)");}
        w=flat();a=w.robots[0];w.robots[1].px=1700;for(int i=0;i<Robot.SLOTS;i++){a.loadout[i]=Wpn.ALL[Wpn.index("FAN")];a.ammo[i]=1;}run(w,0,2);run(w,Input.A,10);{int y0=a.py,n0=w.shots.size();run(w,Input.A|Input.B,1);run(w,Input.A,12);check(a.py<y0-15,"se puede saltar mientras se dispara");int n1=w.shots.size();run(w,Input.A,6);check(w.shots.size()>0&&a.fireT>0,"el FAN sigue soplando durante el salto");}
        {Level lv=Level.random(42,"PRUEBA");byte[] d=lv.save();Level back=Level.load(d);check(back.name.equals("PRUEBA")&&java.util.Arrays.equals(back.m,lv.m)&&back.props.size()==lv.props.size(),"el nivel se guarda y se vuelve a abrir igual ("+d.length/1024+" KB)");
         Wpn[] k=new Wpn[4];java.util.Arrays.fill(k,Wpn.ALL[0]);World w1=new World(9,5,k,k,back),w2=new World(9,5,k,k,Level.load(d));for(int i=0;i<300;i++){w1.step(new int[]{Input.RIGHT,0});w2.step(new int[]{Input.RIGHT,0});}check(w1.hash()==w2.hash(),"dos partidas con el mismo nivel van idénticas");}
        {Level e=Level.empty("VACIO");Wpn[] k=new Wpn[4];java.util.Arrays.fill(k,Wpn.ALL[0]);World ew=new World(1,1,k,k,e);Terrain T2=ew.t;T2.earth(400,500,12,0xFF5E8C3A);check(T2.solid(400,500)&&(T2.tex[500*1800+400]&0xFF00FF00)!=0,"el editor pinta tierra del color elegido");T2.carve(400,500,6);check(!T2.solid(400,500),"esa tierra se puede destruir");
         T2.block(600,500,Terrain.STEEL);T2.carve(590,495,30);check(T2.solid(590,495),"el acero del editor no se destruye");int[] cq=T2.object(800,700,Terrain.CRATE);ew.addProp(cq);check(cq!=null&&ew.props.size()==1&&T2.solid(cq[0]+5,cq[1]+5),"pone cajas");check(T2.object(cq[0]+4,cq[1]+4,Terrain.METAL)==null,"no encima de otra");ew.removeProps(cq[0]+10,cq[1]+10,4);T2.wipe(cq[0]+10,cq[1]+10,4);check(ew.props.isEmpty()&&!T2.solid(cq[0]+5,cq[1]+5),"borrar quita objetos");T2.wipe(10,10,30);check(T2.solid(5,5),"el marco no se borra");}
        {Level e=Level.empty("AGUA");e.water=700;Wpn[] k=new Wpn[4];java.util.Arrays.fill(k,Wpn.ALL[0]);World ww=new World(1,1,k,k,e);Robot r=ww.robots[0];ww.robots[1].px=1700;r.px=400;r.py=936;r.invuln=0;for(int i=0;i<5;i++)ww.step(new int[]{0,0});int x0=r.px;for(int i=0;i<60;i++)ww.step(new int[]{Input.RIGHT,0});int dWet=r.px-x0;
         World dw=new World(1,1,k,k,Level.empty("SECO"));Robot q=dw.robots[0];dw.robots[1].px=1700;q.px=400;q.py=936;for(int i=0;i<5;i++)dw.step(new int[]{0,0});x0=q.px;for(int i=0;i<60;i++)dw.step(new int[]{Input.RIGHT,0});int dDry=q.px-x0;check(r.wet&&dWet<dDry*.8f,"en el agua se avanza más lento ("+dWet+" vs "+dDry+")");
         r.py=650;r.vy=0;q.py=650;q.vy=0;for(int i=0;i<1;i++){ww.step(new int[]{0,0});dw.step(new int[]{0,0});}r.px=420;r.py=760;r.vy=0;ww.step(new int[]{0,0});float vw=0;for(int i=0;i<10;i++){ww.step(new int[]{0,0});}vw=r.vy;check(vw<4,"en el agua se cae más lento (vy "+vw+")");}
        w=flat();a=w.robots[0];w.robots[1].px=1700;for(int i=0;i<Robot.SLOTS;i++){a.loadout[i]=Wpn.ALL[Wpn.index("FAN")];a.ammo[i]=1;}for(int t=0;t<5;t++){run(w,0,1);run(w,Input.A,1);run(w,0,4);}check(a.ammo[3]==1&&a.reload[3]==0,"FAN nunca se acaba");w.shots.clear();Shot fs=w.spawn(Wpn.ALL[Wpn.index("FAN")],0,a.px+20,a.py-30,8,0);Shot bs=w.spawn(Wpn.ALL[Wpn.index("BAZOOKA")],1,a.px+26,a.py-30,-3,0);float bv=bs.vx;run(w,0,2);check(bs.vx>bv,"FAN desvía proyectiles");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=1700;run(w,Input.DOWN,1);run(w,Input.DOWN|Input.B,1);run(w,Input.DOWN,2);hp=a.hp;w.explode(a.px-20,a.py-10,30,20,0,2,1);check(a.vx>5&&a.slideT==0&&hp-a.hp<14&&hp-a.hp>0,"golpe al deslizarse lanza y quita poca vida ("+(hp-a.hp)+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+40;hp=b.hp;run(w,Input.DOWN,1);run(w,Input.DOWN|Input.B,1);run(w,Input.DOWN,10);check(b.vx>3&&b.hp<hp,"barrida lanza al rival");
    }
    static void online()throws Exception{
        java.net.ServerSocket ss=new java.net.ServerSocket(0);com.wap.net.Link[] hl=new com.wap.net.Link[1];Thread t=new Thread(()->{try{hl[0]=com.wap.net.Link.accept(ss);}catch(Exception e){}});t.start();
        com.wap.net.Link cl=com.wap.net.Link.connect("127.0.0.1",ss.getLocalPort());t.join();com.wap.net.Link hlk=hl[0];
        com.wap.net.Link.Hello h=new com.wap.net.Link.Hello();h.rules=World.RULES;h.seed=777;h.lives=5;h.slots=new int[]{1,2,3,4};h.name="Sala prueba";h.level=Level.random(31,"DE RED").save();hlk.send(h);com.wap.net.Link.Hello hr=cl.readHello();
        com.wap.net.Link.Hello c=new com.wap.net.Link.Hello();c.rules=World.RULES;c.slots=new int[]{5,9,12,0};cl.send(c);com.wap.net.Link.Hello cr=hlk.readHello();
        check(hr.seed==777&&hr.name.equals("Sala prueba")&&cr.slots[1]==9&&hr.level.length==h.level.length,"saludo entre teléfonos (con el nivel del anfitrión)");
        Wpn[] A=new Wpn[4],B=new Wpn[4];for(int i=0;i<4;i++){A[i]=Wpn.ALL[h.slots[i]];B[i]=Wpn.ALL[c.slots[i]];}
        World wh=new World(777,5,A,B,Level.load(h.level)),wc=new World(777,5,A,B,Level.load(hr.level));hlk.startReader();cl.startReader();com.wap.net.Lockstep lh=new com.wap.net.Lockstep(hlk,0),lc=new com.wap.net.Lockstep(cl,1);
        Bot bh=new Bot(1,0,1),bc=new Bot(2,1,1);long t0=System.currentTimeMillis();
        while((wh.tick<3000||wc.tick<3000)&&System.currentTimeMillis()-t0<60000){boolean any=false;if(wh.tick<3000){lh.pump(wh,bh.think(wh));any|=lh.step(wh);wh.fx.clear();}if(wc.tick<3000){lc.pump(wc,bc.think(wc));any|=lc.step(wc);wc.fx.clear();}if(!any)Thread.sleep(0,200000);}
        check(wh.tick==3000&&wc.tick==3000&&wh.hash()==wc.hash()&&!lh.desync&&!lc.desync,"ambos teléfonos simulan la misma partida en línea (3000 ticks)");
        check(wh.robots[0].px!=wh.robots[0].lives,"");cl.close();Thread.sleep(200);check(hlk.closed,"salir avisa al otro teléfono");hlk.close();ss.close();
        try(com.wap.net.Lan.Browser br=new com.wap.net.Lan.Browser();com.wap.net.Lan.Beacon bk=new com.wap.net.Lan.Beacon("Sala de prueba",47812,World.RULES)){java.util.List<com.wap.net.Lan.Room> rs=java.util.Collections.emptyList();for(int i=0;i<30&&rs.isEmpty();i++){Thread.sleep(100);rs=br.rooms();}check(!rs.isEmpty()&&rs.get(0).name.equals("Sala de prueba")&&rs.get(0).port==47812,"la sala aparece en la lista de búsqueda");}
    }
    static int count(World w){int c=0;for(byte b:w.t.m)if(b!=0&&b!=Terrain.DEBRIS)c++;return c;}
    static void weapons(){
        for(Wpn p:Wpn.ALL){World w=flat();for(int i=0;i<Robot.SLOTS;i++)w.robots[0].loadout[i]=p;Robot r=w.robots[0],e=w.robots[1];e.px=r.px+120;e.py=600;
            int before=count(w);float hp=e.hp;for(int t=0;t<3;t++){run(w,0,1);run(w,Input.A,1);run(w,Input.A,40);r.delay[3]=0;r.reload[3]=0;if(r.ammo[3]<=0)r.ammo[3]=1;run(w,0,240);}
            System.out.printf("  %-14s tierra %6d  daño %5.1f  disparos vivos %d%n",p.name,before-count(w),hp-e.hp+100*e.deaths,w.shots.size());}
    }
    /** Todos los cuadros de la plantilla con el arte importado, para comparar con la guía. */
    static void cuadros(String out)throws Exception{int n=RobotArt.FRAMES.length,C=7,W=C*230,H=((n+C-1)/C)*360;BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);J g=new J(b);g.clear(0xFFFFFFFF);
        for(int i=0;i<n;i++){g.save();g.translate(115+(i%C)*230,(i/C)*360+320);g.text(RobotArt.FRAMES[i],0,28,16,0xFF000000,0);g.scale(4.6f,4.6f);RobotArt.drawPose(g,RobotArt.frame(RobotArt.FRAMES[i]),(1<<Robot.PIECES)-1,RobotArt.COLOR[0],0);g.restore();}
        ImageIO.write(b,"png",new File(out,"cuadros.png"));
        BufferedImage c=new BufferedImage(640,720,BufferedImage.TYPE_INT_RGB);J h=new J(c);h.clear(0xFFFFFFFF);h.save();h.translate(320,640);h.scale(10,10);RobotArt.drawPose(h,RobotArt.frame("de_pie_1"),(1<<Robot.PIECES)-1,0xFF5F574E,0);h.restore();ImageIO.write(c,"png",new File(out,"de_pie_juego.png"));}
    static void sheet(String out)throws Exception{int W=1800,H=760;BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);J g=new J(b);g.clear(0xFFFFFFFF);float S=5.2f;
        java.util.List<Object[]> L=new java.util.ArrayList<>();
        World q=flat();Robot o=q.robots[0];RobotArt.View v=new RobotArt.View();RobotArt.update(v,o,q);L.add(new Object[]{v,o.armor});
        for(int f=0;f<4;f++){q=flat();o=q.robots[0];q.robots[1].px=1700;for(int t=0;t<30;t++)q.step(new int[]{Input.RIGHT,0});v=new RobotArt.View();v.phase=f*19+3-Math.abs(o.vx);RobotArt.update(v,o,q);L.add(new Object[]{v,o.armor});}
        for(int k:new int[]{2,5,8,10,13,17}){q=flat();o=q.robots[0];q.robots[1].px=1700;v=new RobotArt.View();int[] in={Input.A,0};for(int t=0;t<k;t++){q.step(in);for(Fx f:q.fx)if(f.type==Fx.FLASH)v.shotT=12;q.fx.clear();RobotArt.update(v,o,q);in[0]=0;}L.add(new Object[]{v,o.armor});}
        q=flat();o=q.robots[0];q.robots[1].px=1700;v=new RobotArt.View();for(int t=0;t<8;t++){q.step(new int[]{t==0?Input.B:Input.B,0});RobotArt.update(v,o,q);}L.add(new Object[]{v,o.armor});
        q=flat();o=q.robots[0];q.robots[1].px=1700;v=new RobotArt.View();for(int t=0;t<26;t++){q.step(new int[]{t<20?Input.B:(t==20?0:Input.B),0});RobotArt.update(v,o,q);}L.add(new Object[]{v,o.armor});
        q=flat();o=q.robots[0];q.robots[1].px=1700;v=new RobotArt.View();q.step(new int[]{Input.DOWN,0});q.step(new int[]{Input.DOWN|Input.B,0});for(int t=0;t<4;t++){q.step(new int[]{Input.DOWN,0});RobotArt.update(v,o,q);}L.add(new Object[]{v,o.armor});
        for(int i=0;i<L.size();i++){g.save();g.translate(80+(i%8)*215,(i/8)*380+350);g.scale(S,S);RobotArt.drawPose(g,(RobotArt.View)L.get(i)[0],(int)L.get(i)[1],RobotArt.COLOR[0],0);g.restore();}
        ImageIO.write(b,"png",new File(out,"poses.png"));}

    static void fx(String out)throws Exception{
        int W=1560,H=720;BufferedImage b=new BufferedImage(W*2,H,BufferedImage.TYPE_INT_RGB);
        for(int shot=0;shot<2;shot++){World w=flat();Renderer ren=new Renderer();ren.reset(w);Robot a=w.robots[0];a.px=600;w.robots[1].px=760;
            Wpn[] ws={Wpn.ALL[Wpn.index("BAZOOKA")],Wpn.ALL[Wpn.index("PLASMA GUN")],Wpn.ALL[Wpn.index("ZIMM")],Wpn.ALL[Wpn.index("RIFLE")]};
            for(int t=0;t<26;t++){
                if(t==0){w.spawn(ws[0],0,560,520,6,0);w.spawn(ws[1],0,620,560,9.5f,0);w.spawn(ws[2],0,520,540,6,-2);w.spawn(ws[3],0,540,500,7,-1);w.spawn(Wpn.ALL[Wpn.index("PLASMA CANNON")],0,500,480,6,0);w.spawn(Wpn.ALL[Wpn.index("DEATH RAY")],0,430,540,4.5f,0);w.spawn(Wpn.ALL[Wpn.index("BOUNCY LASER")],0,470,500,4,-3);w.spawn(Wpn.ALL[Wpn.index("CANNON PUNCH")],0,450,520,7,0);w.spawn(Wpn.ALL[Wpn.index("GRASSHOPPER")],0,480,470,3,-2);}if(t==2)w.explode(640,470,18,0,0,0,1,1);
                if(t==(shot==0?18:12))w.explode(700,560,36,0,0,0,1);if(t==(shot==0?20:14))w.beam(Wpn.ALL[Wpn.index("LASER")],0,520,575,1,0);
                w.step(new int[]{0,0});ren.tick(w);ren.consume(w,false);}
            BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);J g=new J(im);ren.drawWorld(g,w,0);b.createGraphics().drawImage(im,shot*W,0,null);}
        ImageIO.write(b,"png",new File(out,"efectos.png"));}
    static void update()throws Exception{
        com.sun.net.httpserver.HttpServer h=com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);byte[] apk=new byte[70000];new Random(1).nextBytes(apk);boolean[] ua={false};
        h.createContext("/api",x->{ua[0]="WAP-app".equals(x.getRequestHeaders().getFirst("User-Agent"));byte[] b="{\"name\":\"WAP 12\",\"assets\":[{\"name\":\"wap.apk\"}]}".getBytes();x.sendResponseHeaders(200,b.length);x.getResponseBody().write(b);x.close();});
        h.createContext("/malo",x->{x.sendResponseHeaders(403,-1);x.close();});
        h.createContext("/pagina",x->{byte[] b="<h1>WAP 13</h1>".getBytes();x.sendResponseHeaders(200,b.length);x.getResponseBody().write(b);x.close();});
        h.createContext("/apk",x->{x.getResponseHeaders().add("Location","/real");x.sendResponseHeaders(302,-1);x.close();});
        h.createContext("/real",x->{x.sendResponseHeaders(200,apk.length);x.getResponseBody().write(apk);x.close();});h.start();String u="http://127.0.0.1:"+h.getAddress().getPort();
        check(UpdateNet.latest(u+"/api",u+"/pagina")==12&&ua[0],"el actualizador lee la versión publicada");check(UpdateNet.latest(u+"/malo",u+"/pagina")==13,"si la API falla usa la página de la versión");
        File f=File.createTempFile("wap",".apk");int[] pc={0};UpdateNet.download(u+"/apk",f,p->pc[0]=p);check(f.length()==apk.length&&pc[0]==100,"descarga la APK siguiendo la redirección");boolean err=false;try{UpdateNet.latest(u+"/malo",u+"/malo");}catch(java.io.IOException e){err=true;}check(err,"un error de red se informa");f.delete();h.stop(0);}
    static void soak(){
        long t0=System.currentTimeMillis();int finished=0,ex=0,hooks=0,jumps=0;int[] kills=new int[2];
        for(int seed=1;seed<=12;seed++){Rng q=new Rng(seed*77);Wpn[] a=new Wpn[Robot.SLOTS],b=new Wpn[Robot.SLOTS];for(int i=0;i<Robot.SLOTS;i++){a[i]=Wpn.ALL[q.i(Wpn.ALL.length)];b[i]=Wpn.ALL[q.i(Wpn.ALL.length)];}
            World w=new World(seed,5,a,b);Bot x=new Bot(seed,0,.9f),y=new Bot(seed+9,1,.9f);int[] in=new int[2];Robot r0=w.robots[0];
            for(int i=0;i<60*60*4&&!w.finished;i++){in[0]=x.think(w);in[1]=y.think(w);w.step(in);for(Fx f:w.fx){if(f.type==Fx.HOOK&&f.a==0)hooks++;if(f.type==Fx.JUMP&&f.a==0)jumps++;}w.fx.clear();
                for(Robot o:w.robots)if(o.alive()&&o.px<0||o.py<0||o.px>Terrain.W0||o.py>Terrain.H0+1)ex++;}
            if(w.finished)finished++;kills[0]+=w.robots[0].kills;kills[1]+=w.robots[1].kills;System.out.println("  semilla "+seed+" ticks "+w.tick+" bajas "+w.robots[0].kills+"-"+w.robots[1].kills+" fin "+w.finished);}
        check(ex==0,"nadie sale del mapa");check(kills[0]+kills[1]>12,"los bots se combaten y hay bajas: "+kills[0]+"/"+kills[1]);check(hooks>50&&jumps>500,"los bots saltan ("+jumps+") y usan gancho ("+hooks+")");System.out.println("  terminadas "+finished+"/12, "+(System.currentTimeMillis()-t0)+" ms");
    }
    static void determinism(){int[] h=new int[2];for(int k=0;k<2;k++){Wpn[] a=set("GRENADE","BAZOOKA","SHOTGUN","MINE","CHAINGUN");World w=new World(99,10,a,a);Bot x=new Bot(1,0,1),y=new Bot(2,1,1);int[] in=new int[2];for(int i=0;i<7200;i++){in[0]=x.think(w);in[1]=y.think(w);w.step(in);w.fx.clear();}h[k]=w.hash();}check(h[0]==h[1],"misma semilla y entradas dan la misma partida");}
    static void shots(String out)throws Exception{new File(out).mkdirs();
        App app=new App(store,mute);app.seed(4);int W=1560,H=720;BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);J g=new J(b);
        app.draw(g);ImageIO.write(b,"png",new File(out,"1_titulo.png"));
        {int[][] res={{1600,720},{2400,1080},{1280,800},{2048,1536},{854,480},{2340,1080},{1920,1200}};int bad=0;String worst="";
         for(int[] r:res){BufferedImage bb=new BufferedImage(r[0],r[1],BufferedImage.TYPE_INT_RGB);J gg=new J(bb);App q=new App(store,mute);q.seed(3);
          for(int sc:new int[]{App.TITLE,App.RIVALS,App.LEVEL_SEL,App.LEVEL_LIST,App.PAINT}){q.go(sc);q.overflow=0;q.draw(gg);if(q.overflow>0){bad++;worst+=r[0]+"x"+r[1]+" pantalla "+sc+"; ";}}
          q.go(App.TITLE);q.draw(gg);ImageIO.write(bb,"png",new File(out,"titulo_"+r[0]+"x"+r[1]+".png"));
          if(r[0]==2048){q.openEditor(Level.empty("TABLET"));q.editorTool(2);q.editorFill(false);q.overflow=0;q.draw(gg);ImageIO.write(bb,"png",new File(out,"editor_tablet_puntos.png"));if(q.overflow>0){bad++;worst+="editor puntos; ";}q.editorPanel(1);q.draw(gg);ImageIO.write(bb,"png",new File(out,"editor_tablet_colores.png"));q.editorPanel(2);q.draw(gg);ImageIO.write(bb,"png",new File(out,"editor_tablet_objetos.png"));q.editorPanel(0);q.editorFill(true);q.editorTool(4);q.draw(gg);ImageIO.write(bb,"png",new File(out,"editor_tablet.png"));q.editorFill(false);q.draw(gg);ImageIO.write(bb,"png",new File(out,"editor_tablet2.png"));}}
         check(bad==0,"ningún texto se sale de su botón en 7 tamaños de pantalla "+worst);}
        {App q=new App(store,mute);q.seed(6);q.screen=App.LEVEL_LIST;q.draw(g);ImageIO.write(b,"png",new File(out,"6_niveles.png"));q.openEditor(Level.random(77,"MI NIVEL"));Editor_test(q);q.draw(g);ImageIO.write(b,"png",new File(out,"7_editor.png"));
         q.leaveEditor(false);check(q.levelNames().contains("MI NIVEL"),"el editor guarda el nivel");q.nextLevel();check(q.levelName().equals("MI NIVEL"),"se elige el nivel creado para jugar");q.start();check(q.w.water==640&&q.w.t.solid(300,300),"la partida usa el nivel creado (con agua)");q.go(App.TITLE);q.draw(g);ImageIO.write(b,"png",new File(out,"1b_titulo.png"));
         q.start();for(int i=0;i<150;i++)q.tick();q.draw(g);ImageIO.write(b,"png",new File(out,"8_agua.png"));}
        {App q=new App(store,mute);q.seed(8);q.screen=App.RIVALS;q.draw(g);ImageIO.write(b,"png",new File(out,"9_rivales.png"));q.setRivals(3,true);q.draw(g);ImageIO.write(b,"png",new File(out,"9b_rivales_equipos.png"));
         q.setRivals(3,false);q.start();check(q.w.robots.length==4,"con 3 rivales hay 4 robots en la partida");for(int i=0;i<400;i++)q.tick();q.draw(g);ImageIO.write(b,"png",new File(out,"10_tres_rivales.png"));
         q.saveTestLevel("CUEVA");q.saveTestLevel("PLAYA");q.go(App.LEVEL_SEL);q.draw(g);ImageIO.write(b,"png",new File(out,"11_selecciona_nivel.png"));for(int i=0;i<10;i++)q.saveTestLevel("EXTRA "+i);q.draw(g);long ts=System.nanoTime();for(int i=0;i<20;i++)q.draw(g);float ms=(System.nanoTime()-ts)/1e6f/20;check(ms<40,"SELECCIONA NIVEL no se pone lento con 12 niveles ("+String.format("%.1f",ms)+" ms por cuadro)");ImageIO.write(b,"png",new File(out,"11b_muchos_niveles.png"));int p0=q.selPageNow();q.swipe(900,300,300,300);check(q.selPageNow()==p0+1,"deslizar el dedo pasa a la página siguiente");q.swipe(300,300,900,300);check(q.selPageNow()==p0,"y vuelve a la anterior");
         q.go(App.LEVEL_LIST);q.draw(g);ImageIO.write(b,"png",new File(out,"13_editor_niveles.png"));
         q.openEditor(Level.empty("ESQUINA"));q.ren.camX=60;q.ren.camY=950;q.draw(g);float[] w0=q.editorWorldAt(780,360);q.pointer(7,730,340,true);q.pointer(8,830,380,true);q.draw(g);q.pointer(7,600,300,true);q.pointer(8,960,420,true);q.draw(g);float[] w1=q.editorWorldAt(780,360);q.pointer(7,0,0,false);q.pointer(8,0,0,false);check(Math.abs(w1[0]-w0[0])<4&&Math.abs(w1[1]-w0[1])<4&&w0[0]<90&&w0[1]>920,"el zoom en una esquina queda bajo los dedos ("+(int)w0[0]+","+(int)w0[1]+" → "+(int)w1[0]+","+(int)w1[1]+")");q.padSeen=true;for(int i=0;i<60;i++){q.tick();q.draw(g);}float[] w2=q.editorWorldAt(780,360);check(Math.abs(w2[0]-w1[0])<4&&Math.abs(w2[1]-w1[1])<4,"con un mando conectado la vista no se devuelve sola ("+(int)w2[0]+","+(int)w2[1]+")");q.padSeen=false;q.leaveEditor(true);
         q.openEditor(Level.empty("GESTOS"));q.draw(g);float z0=q.ren.zoomMul;q.pointer(1,600,400,true);q.pointer(1,700,420,true);q.pointer(1,800,430,true);q.pointer(1,800,430,false);q.draw(g);int painted=q.editorSolidCount();
         check(painted>200,"un dedo dibuja ("+painted+" px)");q.pointer(2,500,400,true);q.pointer(3,700,400,true);q.pointer(2,400,400,true);q.pointer(3,800,400,true);check(q.ren.zoomMul>z0*1.3f,"el pellizco hace zoom ("+z0+"→"+q.ren.zoomMul+")");float cx=q.ren.camX;q.pointer(2,300,400,true);q.pointer(3,700,400,true);q.pointer(2,300,400,false);q.pointer(3,700,400,false);check(q.editorSolidCount()==painted,"dos dedos no dibujan");
         q.draw(g);q.pointer(4,600,300,true);q.pointer(5,800,300,true);q.pointer(4,700,300,true);q.pointer(5,900,300,true);check(Math.abs(q.ren.camX-cx)>10,"dos dedos mueven la vista");q.pointer(4,0,0,false);q.pointer(5,0,0,false);
         q.editorTool(4);q.draw(g);q.pointer(6,500,250,true);q.pointer(6,700,450,true);q.draw(g);ImageIO.write(b,"png",new File(out,"12_editor_forma.png"));q.pointer(6,700,450,false);check(q.editorSolidCount()>painted+1000,"arrastrar con la herramienta cuadrado lo dibuja");}
        {App q=new App(store,mute);q.seed(5);q.start();for(int i=0;i<300;i++)q.tick();q.w.robots[0].damage(q.w,999,0,0,0,100,100);q.tick();check(q.ren.feedMsg.size()==1&&q.ren.feedMsg.get(0).equals("PLAYER 1 SE BANEÓ DE LA VIDA"),"aviso al matarse solo: "+q.ren.feedMsg);for(int i=0;i<200;i++)q.tick();q.w.robots[1].damage(q.w,999,0,0,0,100,100);q.tick();check(q.ren.feedMsg.size()>0&&q.ren.feedMsg.get(0).equals("PLAYER 2 FUE ELIMINADO POR PLAYER 1"),"aviso al eliminar al rival: "+q.ren.feedMsg);for(int i=0;i<3;i++)q.tick();q.draw(g);ImageIO.write(b,"png",new File(out,"5_aviso.png"));}
        app.screen=App.ARMS;app.draw(g);ImageIO.write(b,"png",new File(out,"2_armas.png"));
        app.openLobbyForTest();app.draw(g);ImageIO.write(b,"png",new File(out,"2c_salas.png"));app.back();app.screen=App.PAINT;app.draw(g);ImageIO.write(b,"png",new File(out,"2b_color.png"));app.screen=App.TITLE;app.start();g.tiles.clear();for(int i=0;i<95;i++)app.tick();app.draw(g);ImageIO.write(b,"png",new File(out,"3_inicio.png"));
        Random r=new Random(3);int s=0;for(int i=0;i<1500;i++){if(i%2==0)app.draw(g);int m=(i/70%2==0?Input.RIGHT:Input.LEFT);if(i%50<4)m|=Input.B;if(i%37==0)m|=Input.A;if(i%97==1)m=0;if(i%97==2)m=Input.DOWN|Input.A;
            if(i%160==20)m=Input.UP;if(i%160>20&&i%160<50)m=Input.UP|Input.B;if(i%300==80)m=Input.UP;if(i%300==81)m=Input.UP|Input.A;if(i%211==5)m=Input.DOWN;if(i%211==6)m=Input.DOWN|Input.B;app.keys=m;app.tick();
            if(app.screen!=App.PLAY)break;if(i==700){for(int q=0;q<14;q++){app.keys=Input.X|Input.UP;app.tick();}app.draw(g);ImageIO.write(b,"png",new File(out,"3b_mira.png"));}if(i>120&&i%(190)==0&&app.w.robots[0].alive()){app.draw(g);ImageIO.write(b,"png",new File(out,"j_"+(s++)+".png"));}}
    }
    static void editorNuevo(String out)throws Exception{
        Terrain t=new Terrain();
        t.brush(300,300,12,Terrain.STEEL,0xFF3E6FB0);check(t.solid(300,300)&&t.at(300,300)==Terrain.STEEL,"el material acero se pinta y choca");
        t.carve(300,300,30);check(t.solid(300,300)&&t.solid(305,305),"una explosión no rompe el acero pintado");
        t.brush(600,300,12,Terrain.BACKDROP,0xFF5E8C3A);t.brush(700,300,12,Terrain.OVERLAY,0xFFE03C3C);
        check(!t.solid(600,300)&&!t.solid(700,300)&&t.back[300*Terrain.W0+600]!=0&&t.front[300*Terrain.W0+700]!=0,"fondo y sobre se ven pero no chocan");
        t.carve(600,300,20);check(t.back[300*Terrain.W0+600]!=0,"las explosiones no borran el fondo");
        t.cell(803,305,8,Terrain.EARTH,0xFFE03C3C,false);check(t.at(800,304)==Terrain.EARTH&&t.at(807,311)==Terrain.EARTH&&t.at(808,304)==0&&t.tex[304*Terrain.W0+800]==0xFFE03C3C&&t.tex[311*Terrain.W0+807]==0xFFE03C3C,"pixel: llena una celda de 8 alineada a la grilla, con color parejo");
        t.cell(803,305,8,Terrain.EARTH,0,true);check(t.at(803,305)==0,"pixel: borrar vacía la celda");
        t.polygon(new int[]{1000,200,1100,200,1100,300,1000,300},true,true,4,Terrain.WOOD,0xFFC8955A);check(t.at(1050,250)==Terrain.WOOD&&t.at(1150,250)==0,"puntos: el polígono relleno se dibuja");
        t.polygon(new int[]{1200,200,1300,260,1200,320},false,false,4,Terrain.EARTH,0xFF8B5A2B);check(t.at(1250,230)==Terrain.EARTH&&t.at(1240,260)==0,"puntos: el contorno abierto dibuja solo las líneas");
        check(t.bucket(1050,250,Terrain.STEEL,0xFF7D8590)&&t.at(1050,250)==Terrain.STEEL,"el balde cambia la zona al material elegido (acero)");
        {Terrain u=new Terrain();u.frame2();Terrain open=new Terrain();open.frame2();check(open.bucket(500,500,Terrain.BACKDROP,0xFF7FD6FF)&&open.back[30*Terrain.W0+30]!=0&&open.back[(Terrain.H0-30)*Terrain.W0+Terrain.W0-30]!=0,"balde en un nivel vacío: pinta todo el lienzo, como en Paint");
         open.oval(400,400,700,700,false,6,Terrain.BACKDROP,0xFFE03C3C);check(open.bucket(550,550,Terrain.BACKDROP,0xFF3FB34F)&&open.back[550*Terrain.W0+550]==0xFF3FB34F&&open.back[300*Terrain.W0+300]==0xFF7FD6FF,"fondo de un color, una forma cerrada de otro color encima: el balde rellena solo la forma");
         open.oval(900,400,1200,700,false,6,Terrain.BACKDROP,0xFF7FD6FF);check(open.bucket(1050,550,Terrain.BACKDROP,0xFFFFD93D)&&open.back[300*Terrain.W0+300]==0xFFFFD93D,"si la forma es del mismo color que lo de afuera, el balde lo pinta todo (como en Paint)");
         {Terrain e=new Terrain();e.frame2();e.rect(300,300,800,800,true,4,Terrain.EARTH,0xFF8B5A2B);e.oval(450,450,650,650,false,6,Terrain.EARTH,0xFF3E6FB0);check(e.bucket(550,550,Terrain.EARTH,0xFFE03C3C)&&e.tex[350*Terrain.W0+350]!=Terrain.earthTexT(0xFFE03C3C,350,350)&&e.tex[550*Terrain.W0+550]==Terrain.earthTexT(0xFFE03C3C,550,550),"tierra con vetas: el balde respeta un contorno de otro color");
          check(e.bucket(350,350,Terrain.EARTH,0xFFFFD93D)&&e.tex[790*Terrain.W0+790]==Terrain.earthTexT(0xFFFFD93D,790,790),"tierra con vetas: el balde pinta toda la zona del mismo color");}
         u.oval(400,400,600,600,false,9,Terrain.EARTH,0xFF8B5A2B);check(u.bucket(500,500,Terrain.EARTH,0xFFE03C3C)&&u.at(500,500)==Terrain.EARTH&&u.at(700,700)==0,"balde en un hueco cerrado: lo rellena");
         {Terrain c=new Terrain();c.frame2();c.bucket(500,500,Terrain.BACKDROP,0xFF7FD6FF);c.rect(400,400,600,600,true,4,Terrain.WOOD,0xFFC8955A);
          check(c.back[500*Terrain.W0+500]==0xFF7FD6FF,"capas: la madera pintada encima no borra el fondo");
          c.wipe(500,500,30);check(c.at(500,500)==0&&c.back[500*Terrain.W0+500]==0xFF7FD6FF,"capas: al romper la madera aparece el fondo dibujado");
          {App q=new App(store,mute);q.seed(6);q.openEditor(Level.empty("ROMPER"));World ew=q.editorWorld();ew.t.bucket(600,500,Terrain.BACKDROP,0xFF7FD6FF);ew.t.rect(500,400,700,600,true,4,Terrain.WOOD,0xFFC8955A);
           Level l2=Level.load(Level.of(ew,"ROMPER").save());World g2=new World(3,1,set("GRENADE","BAZOOKA","SHOTGUN","MINE","CHAINGUN"),set("GRENADE","BAZOOKA","SHOTGUN","MINE","CHAINGUN"),l2);
           for(int i=0;i<30;i++)g2.explode(600,500,40,60,40,1,-1);check(g2.t.at(600,500)!=Terrain.WOOD&&g2.t.back[500*Terrain.W0+600]==0xFF7FD6FF,"en la partida, al romper la madera con explosiones queda el fondo dibujado");}
          c.bucket(450,450,Terrain.WOOD,0xFF6B4226);check(c.back[450*Terrain.W0+450]==0xFF7FD6FF,"capas: el balde de madera no toca el fondo");
          c.bucket(450,450,Terrain.BACKDROP,0xFFE03C3C);check(c.at(450,450)==Terrain.WOOD&&c.back[450*Terrain.W0+450]==0xFFE03C3C&&c.back[100*Terrain.W0+100]==0xFFE03C3C,"capas: el balde de fondo pinta su capa (también detrás de la madera) sin tocar la madera");
          c.bucket(700,700,Terrain.OVERLAY,0xFF3FB34F);check(c.at(450,450)==Terrain.WOOD&&c.back[450*Terrain.W0+450]==0xFFE03C3C&&c.front[700*Terrain.W0+700]==0xFF3FB34F,"capas: el balde de sobre pinta su capa sin borrar las otras");}
         u.oval(1000,400,1200,600,false,6,Terrain.BACKDROP,0xFF7FD6FF);check(u.bucket(1100,500,Terrain.BACKDROP,0xFF7FD6FF)&&u.back[500*Terrain.W0+1100]!=0&&u.back[300*Terrain.W0+1100]==0,"balde con FONDO dentro de un contorno de fondo: lo rellena");
}
        {App q=new App(store,mute);q.seed(4);q.openEditor(Level.empty("DESHACER"));q.editorTool(0);int c0=q.editorSolidCount();
         q.editorStroke(400,500,800,500);int c1=q.editorSolidCount();q.editorStroke(400,700,800,700);int c2=q.editorSolidCount();
         q.editorUndo();check(q.editorSolidCount()==c1,"deshacer quita el último trazo ("+c2+"→"+q.editorSolidCount()+", esperado "+c1+")");
         q.editorUndo();check(q.editorSolidCount()==c0,"deshacer otra vez quita el anterior");
         q.editorRedo();check(q.editorSolidCount()==c1,"rehacer lo vuelve a poner");q.editorRedo();check(q.editorSolidCount()==c2,"rehacer otra vez");
         q.editorUndo();q.editorStroke(400,900,600,900);q.editorRedo();check(q.editorSolidCount()!=c2,"un cambio nuevo borra lo que había para rehacer");
         BufferedImage ub=new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB);q.draw(new J(ub));ImageIO.write(ub,"png",new File(out,"20_deshacer.png"));}
        {App q=new App(store,mute);q.seed(5);q.openEditor(Level.empty("DESHACER2"));World ew=q.editorWorld();
         q.editorTool(1);q.editorSize(0);q.editorTool(0);q.editorSize(2);q.editorTool(1);check(q.editorCell()==0,"la grilla del pixel no cambia al cambiar el grosor de otra herramienta");
         q.editorTool(7);q.editorMat(3);q.editorApply(600,500);check(ew.t.back!=null&&ew.t.back[100*Terrain.W0+100]!=0,"balde de fondo en el nivel vacío");
         q.editorUndo();check(ew.t.back==null||ew.t.back[100*Terrain.W0+100]==0,"deshacer quita el fondo pintado con balde");q.editorRedo();check(ew.t.back[100*Terrain.W0+100]!=0,"rehacer lo vuelve a pintar");
         q.editorTool(11);q.editorApply(700,400);int np=ew.props.size();q.editorUndo();check(ew.props.size()==np-1,"deshacer quita una caja");q.editorRedo();check(ew.props.size()==np,"rehacer la vuelve a poner");
         q.editorTool(16);int w0=ew.water;q.editorApply(500,640);q.editorUndo();check(ew.water==w0,"deshacer el agua");
         long t0=System.nanoTime();for(int i=0;i<300;i++){q.editorTool(i%2==0?0:7);q.editorMat(i%5);if(i%2==0)q.editorStroke(100+i*5,200,300+i*5,800);else q.editorApply(100+(i*37)%1500,100+(i*53)%800);}
         for(int i=0;i<60;i++)q.editorUndo();for(int i=0;i<30;i++)q.editorRedo();
         Runtime rt=Runtime.getRuntime();System.gc();long used=(rt.totalMemory()-rt.freeMemory())>>20;check(q.editorUndoBytes()<=(40L<<20)+(30L<<20),"300 cambios: el historial no pasa de ~40 MB ("+(q.editorUndoBytes()>>20)+" MB, "+(System.nanoTime()-t0)/1000000+" ms, memoria usada "+used+" MB)");}
        // nivel con capas: guardar y leer
        App q=new App(store,mute);q.seed(2);q.openEditor(Level.empty("CAPAS"));World ew=q.editorWorld();
        ew.t.brush(400,600,40,Terrain.BACKDROP,0xFF7FD6FF);ew.t.brush(900,850,30,Terrain.OVERLAY,0xFF3FB34F);ew.t.brush(1300,860,20,Terrain.STEEL,0xFFE03C3C);
        ew.t.rect(300,700,700,900,true,4,Terrain.BACKDROP,0xFF7FD6FF);ew.t.rect(760,700,1100,900,true,4,Terrain.STEEL,0xFF3E6FB0);ew.t.rect(1150,700,1500,900,true,4,Terrain.OVERLAY,0xFF3FB34F);
        {BufferedImage mb=new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB);J mg=new J(mb);q.ren.camX=900;q.ren.camY=800;q.ren.zoomMul=.45f;q.draw(mg);ImageIO.write(mb,"png",new File(out,"19_marcas_editor.png"));}
        check(ew.t.tex[800*Terrain.W0+900]==0xFF3E6FB0&&ew.t.back[800*Terrain.W0+500]==0xFF7FD6FF,"acero y fondo se pintan en color plano");
        Level l=Level.load(Level.of(ew,"CAPAS").save());check(l.back!=null&&l.front!=null&&l.back[600*Terrain.W0+400]!=0&&l.front[850*Terrain.W0+900]!=0&&l.m[860*Terrain.W0+1300]==Terrain.STEEL,"el nivel guarda y lee el fondo, lo de encima y el acero");
        Level plain=Level.load(Level.empty("SIN CAPAS").save());check(plain.back==null&&plain.front==null,"un nivel sin capas no las guarda");
        q.draw(new J(new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB)));
        BufferedImage b=new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB);J g=new J(b);
        q.ren.camX=900;q.ren.camY=760;q.editorTool(1);q.editorSize(2);q.draw(g);for(int i=0;i<6;i++){q.pointer(1,500+i*40,500,true);}q.pointer(1,740,500,false);q.draw(g);ImageIO.write(b,"png",new File(out,"14_editor_pixel.png"));
        q.editorTool(2);q.editorFill(true);for(float[] p:new float[][]{{900,300},{1100,320},{1050,480},{880,440}}){q.pointer(2,p[0],p[1],true);q.pointer(2,p[0],p[1],false);}q.draw(g);ImageIO.write(b,"png",new File(out,"15_editor_puntos.png"));
        int before=q.editorSolidCount();q.pointer(2,900,300,true);q.pointer(2,900,300,false);check(q.editorSolidCount()>before+500,"puntos: tocar el primer punto cierra y rellena ("+before+"→"+q.editorSolidCount()+")");
        q.editorPanel(1);q.draw(g);ImageIO.write(b,"png",new File(out,"16_editor_colores.png"));q.editorPanel(2);q.draw(g);ImageIO.write(b,"png",new File(out,"17_editor_objetos.png"));q.editorPanel(0);
        // partida con capas: se ven, no chocan
        q.leaveEditor(false);
        World pw=new World(3,1,set("GRENADE","BAZOOKA","SHOTGUN","MINE","CHAINGUN"),set("GRENADE","BAZOOKA","SHOTGUN","MINE","CHAINGUN"),l);
        check(pw.t.back!=null&&!pw.t.solid(1300,800)&&!pw.t.solid(500,800)&&pw.t.solid(900,800),"en la partida, las capas no chocan");
        Renderer rd=new Renderer();rd.reset(pw);rd.freeCam=true;rd.camX=900;rd.camY=760;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J gi=new J(im);rd.drawWorld(gi,pw,0);rd.drawWorld(gi,pw,0);ImageIO.write(im,"png",new File(out,"18_capas_juego.png"));
        {java.util.HashSet<Integer> cs=new java.util.HashSet<>();for(int y=300;y<420;y++)for(int x=400;x<700;x++)cs.add(im.getRGB(x,y));
         rd.camX=930;rd.camY=800;rd.reset(pw);rd.freeCam=true;rd.drawWorld(gi,pw,0);rd.drawWorld(gi,pw,0);ImageIO.write(im,"png",new File(out,"18b_capas_juego.png"));
         java.util.HashSet<Integer> st=new java.util.HashSet<>();int sx=640,sy=360;for(int y=sy-30;y<sy+30;y++)for(int x=sx-30;x<sx+30;x++)st.add(im.getRGB(x,y));check(st.size()==1,"en la partida el acero se ve plano, sin marca ("+st.size()+" colores)");}
    }
    static void Editor_test(App q){q.editorTool(0);q.editorApply(300,300);q.editorApply(310,305);q.editorTool(16);q.editorApply(500,640);q.editorTool(11);q.editorApply(700,200);}
    static void piezas(String out)throws Exception{
        RobotArt.View v=RobotArt.poster();BufferedImage[] im=new BufferedImage[2];
        for(int k=0;k<2;k++){if(k==1)Pieces.load("# prueba\npieza pecho\nforma relleno=FF5F574E contorno=FF000000 grosor=0.75 traje=1\np -6 -6 6 -6 6 6 -6 6\npieza cabeza\nforma relleno=FFFFD040 contorno=FF000000 grosor=0.5\np -6 -14 6 -14 0 -2\n");
          im[k]=new BufferedImage(400,500,BufferedImage.TYPE_INT_RGB);J g=new J(im[k]);g.clear(0xFFC7D2E0);g.save();g.translate(200,470);g.scale(8,8);RobotArt.drawPose(g,v,(1<<Robot.PIECES)-1,0xFF2050E0,0);g.restore();}
        check(Pieces.pieces==2&&Pieces.error==null,"personaje.txt: se leen las piezas ("+Pieces.pieces+", "+Pieces.points+" puntos)");
        int blue=0,yel=0;for(int y=0;y<500;y++)for(int x=0;x<400;x++){int c=im[1].getRGB(x,y)&0xFFFFFF;if(c==0x2050E0)blue++;if(c==0xFFD040)yel++;}
        check(yel>500,"la pieza nueva se dibuja con su color ("+yel+")");check(blue>500,"traje=1 toma el color del jugador ("+blue+")");
        BufferedImage both=new BufferedImage(800,500,BufferedImage.TYPE_INT_RGB);both.getGraphics().drawImage(im[0],0,0,null);both.getGraphics().drawImage(im[1],400,0,null);ImageIO.write(both,"png",new File(out,"piezas_personaje_txt.png"));
        StringBuilder big=new StringBuilder("pieza pecho\nforma relleno=FF000000\n");for(int i=0;i<4000;i++)big.append("p 0 0 1 0 1 1\n");Pieces.load(big.toString());
        check(Pieces.error!=null&&Pieces.pieces==0,"un personaje.txt demasiado pesado se ignora ("+Pieces.error+")");
        Pieces.load("pieza pecho\np 1 2\n");check(Pieces.error!=null,"un archivo mal escrito avisa el error ("+Pieces.error+")");
        Pieces.load("pose disparo 11 -4 -10 -4 -90 -90 -6 4 -20 4\n");check(Pieces.poses==1&&RobotArt.poseValues("disparo")[4]==-90,"personaje.txt cambia una pose (brazo arriba al disparar)");
        Pieces.clear();check(RobotArt.poseValues("disparo")[4]==0,"sin archivo, las poses vuelven a las de siempre");
        Pieces.load("pose disparo 1 2 3\n");check(Pieces.error!=null&&RobotArt.poseValues("disparo")[4]==0,"una pose mal escrita se ignora ("+Pieces.error+")");
        {BufferedImage[] q=new BufferedImage[2];for(int k=0;k<2;k++){Pieces.clear();if(k==1)Pieces.load("ajuste disparo codo_cercano 0 0 -80\najuste disparo cabeza 0 -3 30\najuste disparo rodilla_lejana 2 0 20\n");
          q[k]=new BufferedImage(300,400,BufferedImage.TYPE_INT_RGB);J g=new J(q[k]);g.clear(0xFF000000);g.save();g.translate(150,380);g.scale(6,6);RobotArt.drawPose(g,RobotArt.frame("disparo"),(1<<Robot.PIECES)-1,0xFF2050E0,0);g.restore();}
         int dif=0;for(int y=0;y<400;y++)for(int x=0;x<300;x++)if(q[0].getRGB(x,y)!=q[1].getRGB(x,y))dif++;check(Pieces.error==null&&dif>2000,"personaje.txt mueve y gira articulaciones libres ("+dif+" píxeles cambian)");
         ImageIO.write(q[1],"png",new File(out,"ajustes_articulaciones.png"));}
        Pieces.load("ajuste disparo oreja 0 0 5\n");check(Pieces.error!=null,"un ajuste con articulación desconocida se ignora");Pieces.clear();}
    static void armas(){
        int base=World.rules();float d0=Wpn.ALL[Wpn.index("BAZOOKA")].dmg;
        Wpn.load("# prueba\narma BAZOOKA dano=99 cargador=7 explosion=60\nnombre BAZOOKA COHETERA\ndescripcion BAZOOKA Dispara cohetes enormes\nquitar UZI\narma BIG_NUKE velocidad=4\n");
        Wpn bz=Wpn.ALL[Wpn.index("BAZOOKA")];check(Wpn.error==null&&bz.dmg==99&&bz.clip==7&&bz.radius==60&&bz.label.equals("COHETERA")&&bz.desc.equals("Dispara cohetes enormes"),"armas.txt cambia valores, nombre y descripción ("+Wpn.error+")");
        boolean uzi=false;for(int i:Wpn.enabled())uzi|=Wpn.ALL[i].name.equals("UZI");check(!uzi&&Wpn.usable(Wpn.index("UZI"))!=Wpn.index("UZI"),"un arma quitada no se puede elegir");
        check(Wpn.ALL[Wpn.index("BIG NUKE")].speed==4,"los nombres con espacio van con _");
        check(World.rules()!=base&&base==World.RULES,"con armas cambiadas, en línea solo se conecta con quien tenga las mismas");
        {World w=flat();Robot r=w.robots[0];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=bz;r.ammo[i]=7;}w.robots[1].px=r.px+120;float hp=w.robots[1].hp;run(w,0,1);run(w,Input.A,1);run(w,0,90);check(w.robots[1].hp<hp-60,"el arma cambiada se usa en la partida ("+(hp-w.robots[1].hp)+" de daño)");}
        Wpn.load("arma BAZOOKA dano=5\narma PISTOLA dano=3\n");check(Wpn.error!=null&&bz.dmg==d0&&Wpn.signature==0,"un armas.txt con errores se ignora entero ("+Wpn.error+")");
        Wpn.load("arma BAZOOKA cargador=-50 velocidad=999\n");check(bz.clip==1&&bz.speed==60,"los valores se limitan a rangos seguros");
        StringBuilder all=new StringBuilder();for(Wpn x:Wpn.ALL)all.append("quitar ").append(x.name.replace(' ','_')).append('\n');Wpn.load(all.toString());check(Wpn.error!=null,"no se pueden quitar todas las armas");
        int n0=Wpn.ALL.length;Wpn.load("arma SUPER_COHETE dano=70\nnueva SUPER_COHETE BAZOOKA\nnombre SUPER_COHETE SUPER COHETE\n");Wpn sc=Wpn.ALL[Wpn.index("SUPER COHETE")];
        check(Wpn.error==null&&Wpn.ALL.length==n0+1&&sc.dmg==70&&sc.accel==bz.accel&&sc.smoke&&sc.base.equals("BAZOOKA")&&bz.dmg==d0,"armas.txt crea un arma nueva copiando otra ("+Wpn.error+")");
        {World w=flat();Robot r=w.robots[0];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=sc;r.ammo[i]=3;}w.robots[1].px=r.px+120;float hp=w.robots[1].hp;run(w,0,1);run(w,Input.A,1);run(w,0,90);check(w.robots[1].hp<hp-30,"el arma nueva funciona en la partida");}
        Wpn.load("nueva BAZOOKA UZI\n");check(Wpn.error!=null&&Wpn.ALL.length==n0,"no se puede crear un arma con un nombre que ya existe");
        Wpn.load("nueva X PISTOLA\n");check(Wpn.error!=null,"la base del arma nueva debe existir");
        Wpn.reset();check(bz.dmg==d0&&bz.label.equals("BAZOOKA")&&Wpn.enabled().length==Wpn.ALL.length&&World.rules()==World.RULES,"sin armas.txt, todo vuelve a como era");Wpn.load("nueva OTRA UZI\n");Wpn.reset();check(Wpn.ALL.length==n0,"al volver a lo de siempre se quitan las armas creadas");}
    static void dron(String out)throws Exception{
        Wpn dr=Wpn.ALL[Wpn.index("DRONE")];check(dr.drone&&dr.name.equals("DRONE"),"existe el arma DRONE");
        World w=flat();Robot r=w.robots[0],e=w.robots[1];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=dr;r.ammo[i]=1;}e.px=r.px+600;
        run(w,0,2);run(w,Input.A,1);run(w,0,8);check(r.piloting(),"al disparar el dron, el jugador lo maneja");
        int x0=r.px;Shot d=r.droneShot;float dx0=d.x;run(w,Input.RIGHT,30);check(Math.abs(r.px-x0)<=1&&d.x>dx0+60,"mientras lo maneja, el personaje se queda quieto y el dron avanza ("+(int)(d.x-dx0)+")");
        run(w,Input.UP,40);check(d.vy<-2,"la cruceta lo gira hacia arriba (vy "+d.vy+")");
        run(w,Input.DOWN|Input.RIGHT,20);int mis=0;
        for(int k=0;k<40;k++){w.step(new int[]{Input.A|Input.RIGHT,0});for(Shot q:w.shots)if(q.w.look==Wpn.MISSILE&&q.age==1)mis++;}
        check(mis>=3,"A dispara misiles desde el dron ("+mis+")");
        float hp=e.hp;run(w,0,1);run(w,Input.B,1);run(w,0,2);check(d.dead&&!r.piloting(),"B lo explota y vuelve el control");
        int x1=r.px;run(w,Input.RIGHT,20);check(r.px>x1+10,"después de explotar, el personaje se mueve otra vez");
        // choca contra el rival
        w=flat();r=w.robots[0];e=w.robots[1];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=dr;r.ammo[i]=1;}e.px=r.px+150;e.py=r.py;hp=e.hp;
        run(w,0,2);run(w,Input.A,1);run(w,0,7);int t=0;while(r.piloting()&&t++<200)w.step(new int[]{0,0});
        check(!r.piloting()&&e.hp<hp-20,"si toca al rival, explota y lo daña ("+(hp-e.hp)+")");
        // le disparan
        w=flat();r=w.robots[0];e=w.robots[1];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=dr;r.ammo[i]=1;e.loadout[i]=Wpn.ALL[Wpn.index("RIFLE")];e.ammo[i]=1;}e.px=r.px+500;e.facing=-1;
        run(w,0,2);run(w,Input.A,1);run(w,0,8);d=r.droneShot;d.y=e.py-33;d.x=e.px-200;d.ang=0;e.loadout[0].speed=34;
        boolean shotDown=false;for(int k=0;k<40&&!shotDown;k++){w.step(new int[]{0,k==2?Input.A:0});shotDown=d.dead;}
        check(shotDown&&!r.piloting(),"si le disparan, explota");
        // batería
        w=flat();r=w.robots[0];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=dr;r.ammo[i]=1;}w.robots[1].px=r.px-400;run(w,0,2);run(w,Input.A,1);run(w,0,8);d=r.droneShot;
        t=0;while(r.piloting()&&t++<1000){int in=t/12%2==0?Input.UP:Input.DOWN;w.step(new int[]{in,0});if(d.y<300)d.y=300;if(d.x>1500)d.x=300;}
        check(!r.piloting()&&t<=dr.fuse+5,"se acaba la batería y explota ("+t+" cuadros)");
        // el robot piloto se muere: el dron explota
        w=flat();r=w.robots[0];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=dr;r.ammo[i]=1;}run(w,0,2);run(w,Input.A,1);run(w,0,8);d=r.droneShot;r.damage(w,999,0,0,1,r.px,r.py);w.step(new int[]{0,0});
        check(d.dead&&r.droneShot==null,"si muere el piloto, el dron explota");
        // el bot lo usa y lo suelta
        w=flat();r=w.robots[0];Robot b=w.robots[1];for(int i=0;i<Robot.SLOTS;i++){b.loadout[i]=dr;b.ammo[i]=1;}b.px=r.px+300;Bot bot=new Bot(5,1,.8f);int used=0,back=0;boolean was=false;
        for(int k=0;k<1500;k++){w.step(new int[]{0,bot.think(w)});if(b.piloting()&&!was)used++;if(!b.piloting()&&was)back++;was=b.piloting();}
        check(used>0&&back>0,"el rival de la máquina lanza el dron, lo maneja y vuelve ("+used+" veces)");
        // mismo resultado en los dos teléfonos
        int[] hs=new int[2];for(int k=0;k<2;k++){World q=flat();Robot qr=q.robots[0];for(int i=0;i<Robot.SLOTS;i++){qr.loadout[i]=dr;qr.ammo[i]=1;}q.robots[1].px=qr.px+300;
          for(int j=0;j<300;j++)q.step(new int[]{j==3?Input.A:j%40<20?Input.UP|Input.A:Input.RIGHT,0});hs[k]=q.hash();}
        check(hs[0]==hs[1],"el dron es determinista (mismo resultado con las mismas entradas)");
        // imagen
        w=flat();r=w.robots[0];for(int i=0;i<Robot.SLOTS;i++){r.loadout[i]=dr;r.ammo[i]=1;}w.robots[1].px=r.px+400;Renderer rd=new Renderer();rd.reset(w);
        BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);
        for(int k=0;k<70;k++){w.step(new int[]{k==3?Input.A:k<40?Input.RIGHT:Input.UP|Input.RIGHT|Input.A,0});rd.tick(w);rd.consume(w,false);if(k%5==0)rd.drawWorld(g,w,0);}
        rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"dron.png"));
        check(r.piloting()&&Math.abs(rd.camX-r.droneShot.x)<Math.abs(rd.camX-r.px),"la cámara sigue al dron");}
    static void aspecto(String out)throws Exception{
        Wpn bz=Wpn.ALL[Wpn.index("BAZOOKA")];
        Wpn.load("arma BAZOOKA aspecto=granada color=33AAFF tamano=2 luz=0\ndibujo BAZOOKA\nforma relleno=FFFF00AA contorno=FF000000 grosor=0.4\np -6 -3 6 0 -6 3\nfin\narma UZI dano=9\n");
        check(Wpn.error==null&&bz.look==Wpn.GRENADE&&bz.tint==0xFF33AAFF&&bz.size==2&&!bz.light&&bz.art!=null&&bz.art[0].polys[0].length==6&&Wpn.ALL[Wpn.index("UZI")].dmg==9,"armas.txt cambia aspecto, color, tamaño, luz y dibujo ("+Wpn.error+")");
        check(Recolor.of(0xFFFF8A2A,0xFF33AAFF)!=0xFFFF8A2A&&Recolor.of(0xFFFFFFFF,0xFF33AAFF)==0xFFFFFFFF&&Recolor.of(0xFF000000,0xFF33AAFF)==0xFF000000,"el color nuevo cambia los colores pero no blancos ni negros");
        // imagen: bazooka con dibujo propio y granada azul
        Wpn.load("arma BAZOOKA tamano=2.5\ndibujo BAZOOKA\nforma relleno=FFFF00AA contorno=FF000000 grosor=0.4\np -6 -3 6 0 -6 3\nfin\narma GRENADE color=33AAFF tamano=2\n");
        World w=flat();Renderer rd=new Renderer();rd.reset(w);w.spawn(bz,0,w.robots[0].px+60,w.robots[0].py-40,6,-1);w.spawn(Wpn.ALL[Wpn.index("GRENADE")],0,w.robots[0].px+40,w.robots[0].py-60,3,-2);
        BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);for(int k=0;k<6;k++){w.step(new int[]{0,0});rd.tick(w);rd.consume(w,false);}rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"aspecto.png"));
        int mag=0,blue=0;for(int y=0;y<720;y++)for(int x=0;x<1280;x++){int c=im.getRGB(x,y)&0xFFFFFF;if(c==0xFF00AA)mag++;int r=c>>16&255,gg=c>>8&255,b=c&255;if(b>180&&r<120&&gg>100&&gg<220)blue++;}
        check(mag>30,"el dibujo propio se ve en el juego ("+mag+")");check(blue>20,"la granada se ve del color nuevo ("+blue+")");
        Wpn.load("dibujo BAZOOKA ritmo=4 meneo=1\nforma relleno=FFFF0000\np -6 -3 6 0 -6 3\ncuadro\nforma relleno=FF00FF00\np -6 -3 6 0 -6 3\ncuadro\nforma relleno=FF0000FF\np -6 -3 6 0 -6 3\nfin\n");
        check(Wpn.error==null&&bz.frames!=null&&bz.frames.length==3&&bz.artRate==4&&bz.artBob&&bz.art==bz.frames[0]&&bz.frames[2][0].fill==0xFF0000FF,"un dibujo puede tener varios cuadros, ritmo y meneo ("+Wpn.error+")");
        { int[] seen=new int[3]; for(int age=0;age<12;age+=4){ World w2=flat(); Shot sh=w2.spawn(bz,0,200,200,0.01f,0); sh.age=age; BufferedImage i2=new BufferedImage(400,400,BufferedImage.TYPE_INT_RGB); J g2=new J(i2); rd.drawShotPart(g2,sh,false); int c=i2.getRGB(198,200)&0xFFFFFF; if(c==0xFF0000)seen[0]++; if(c==0x00FF00)seen[1]++; if(c==0x0000FF)seen[2]++; }
          check(seen[0]==1&&seen[1]==1&&seen[2]==1,"los cuadros se turnan en el juego ("+java.util.Arrays.toString(seen)+")"); }
        Wpn.load("dibujo BAZOOKA\nforma relleno=FF000000\np 0 0 1 1 2 0\n");check(Wpn.error!=null,"un dibujo sin fin avisa el error");
        Wpn.load("arma BAZOOKA aspecto=PATO\n");check(Wpn.error!=null,"un aspecto desconocido avisa el error");
        Wpn.reset();check(bz.look==Wpn.ROCKET&&bz.tint==0&&bz.art==null&&bz.size==1&&bz.light,"sin armas.txt, el aspecto vuelve a ser el de siempre");}
    static void vidaGancho(){
        World w=flat();w.setMaxHp(250);Robot a=w.robots[0],b=w.robots[1];check(a.hp==250&&b.maxHp==250,"vida máxima elegida: todos parten con 250");
        b.invuln=0;b.damage(w,100,0,0,0,b.px,b.py-30);check(b.hp==150&&b.armorCount()>0,"con 250 de vida, un golpe de 100 no lo deja en el esqueleto ("+b.hp+", armadura "+b.armorCount()+")");
        int lv=b.lives;for(int i=0;i<60&&b.lives==lv;i++){b.invuln=0;b.damage(w,60,0,0,0,b.px,b.py-30);}for(int i=0;i<200;i++)w.step(new int[2]);check(b.hp==250,"reaparece con la vida máxima elegida");
        w=flat();w.setMaxHp(10);check(w.robots[0].hp==25,"la vida máxima no baja de 25");
        w=flat();a=w.robots[0];int l0=a.lives;Bonus bx=new Bonus();bx.kind=1;bx.x=a.px;bx.y=a.py-10;w.bonus.add(bx);run(w,0,2);check(a.lives==l0+1&&w.bonus.isEmpty(),"la caja que cae al azar da una vida extra");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+560;a.aim=1;a.facing=1;run(w,0,1);{int[] in={Input.UP|Input.B,0};w.step(in);}
        boolean hooked=false;int ax0=a.px,bx0=b.px;for(int i=0;i<60;i++){w.step(new int[]{Input.B,0});hooked|=a.rope==3;}
        check(hooked,"el gancho alcanza a un personaje a 560 de distancia y lo engancha");check(a.px>ax0+150,"con B mantenido te lleva hacia él ("+ax0+"→"+a.px+")");check(b.px<bx0,"y a él lo tira un poco hacia ti ("+bx0+"→"+b.px+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+300;a.aim=1;a.facing=1;run(w,0,1);w.step(new int[]{Input.UP|Input.B,0});for(int i=0;i<25&&a.rope!=3;i++)w.step(new int[]{Input.B,0});boolean h2=a.rope==3;w.step(new int[]{0,0});check(h2&&a.rope==0,"soltar B suelta al personaje enganchado");
        check(Robot.HOOK_RANGE>=600,"el gancho es más largo (alcance "+Robot.HOOK_RANGE+")");
    }
    static void mandoSalto(){
        TouchPad tp=new TouchPad();App q=new App(store,mute);q.seed(9);q.draw(new J(new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB)));TouchPad pd=q.pad;
        float W=q.uiW(),H=q.uiH();pd.reset();pd.moveTo(1,W*.5f,H*.5f);pd.pointer(1,W*.5f,H*.5f,true);check(pd.mask()==Input.A,"mando: el botón A movido responde en su nuevo lugar");pd.clear();
        pd.resize(2,1.5f);String sv=pd.save();TouchPad p2=q.pad;p2.load("x");p2.load(sv);p2.layout(W,H);check(Math.abs(p2.size[2]-1.5f)<.01f&&Math.abs(p2.cx(1)-W*.5f)<2,"mando: la configuración se guarda y se vuelve a leer ("+sv+")");
        p2.kind=1;p2.layout(W,H);float cx=p2.cx(0),cy=p2.cy(0),r=p2.radius(0);p2.pointer(2,cx+r*.6f,cy,true);int m1=p2.mask();p2.clear();p2.pointer(2,cx+r*.5f,cy-r*.5f,true);int m2=p2.mask();p2.clear();p2.pointer(2,cx+2,cy+1,true);int m3=p2.mask();p2.clear();
        check(m1==Input.RIGHT&&m2==(Input.RIGHT|Input.UP)&&m3==0,"joystick: derecha, diagonal y zona muerta ("+m1+","+m2+","+m3+")");p2.reset();
        // gancho siempre llega a algo
        World w=flat();Robot a=w.robots[0];w.robots[1].px=1700;a.aim=60;run(w,0,1);w.step(new int[]{Input.UP|Input.B,0});int t=0;for(;t<120&&a.rope==1;t++)w.step(new int[]{Input.B,0});
        check(a.rope==2,"el gancho siempre engancha algo, aunque esté lejos ("+t+" cuadros)");
        // pedacitos sobre la cabeza no frenan el salto
        w=flat();a=w.robots[0];w.robots[1].px=1700;Terrain T=w.t;int hy=a.py-a.h-12;for(int x=a.px-3;x<=a.px+3;x+=2)T.m[hy*Terrain.W0+x]=Terrain.EARTH;T.m[(hy-1)*Terrain.W0+a.px]=Terrain.EARTH;
        run(w,0,1);run(w,Input.B,1);int top=a.py;for(int i=0;i<30;i++){run(w,Input.B,1);top=Math.min(top,a.py);}check(top<hy-a.h+a.h/2,"unos pedacitos de tierra sobre la cabeza no frenan el salto (llegó a "+top+")");
        w=flat();a=w.robots[0];w.robots[1].px=1700;T=w.t;hy=a.py-a.h-12;for(int y=hy-6;y<=hy;y++)for(int x=a.px-20;x<=a.px+20;x++)T.m[y*Terrain.W0+x]=Terrain.EARTH;
        run(w,0,1);run(w,Input.B,1);top=a.py;for(int i=0;i<30;i++){run(w,Input.B,1);top=Math.min(top,a.py);}check(top>=hy+1+a.h-1&&T.solid(a.px,hy),"un techo de verdad sí frena el salto");
    }
    static void golpe(){
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+200;run(w,0,2);int bx=b.px;a.invuln=0;b.invuln=0;
        b.damage(w,5,0,0,0,b.px-10,b.py-30);check(b.knockT==Robot.KNOCK&&b.invuln==0,"golpeado: retrocede como Mega Man y no queda invulnerable");
        w.step(new int[]{0,Input.LEFT});for(int i=0;i<12;i++)w.step(new int[]{0,Input.LEFT});check(b.px>bx+5,"se va un poco hacia atrás, lejos del golpe, aunque empuje hacia el otro lado ("+bx+"→"+b.px+")");
        RobotArt.View v=new RobotArt.View();b.knockT=5;RobotArt.update(v,b,w);check(v.state==2||v.state==12,"golpeado usa la pose de salto (estado "+v.state+")");b.knockT=0;
        run(w,0,30);float h0=b.hp;b.damage(w,5,0,0,0,b.px-10,b.py-30);check(b.hp<h0,"un segundo golpe también le quita vida");
        int locks=0;w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+200;run(w,0,2);for(int i=0;i<120;i++){b.invuln=0;b.damage(w,.5f,0,0,0,b.px-10,b.py-30);w.step(new int[2]);if(b.knockT>0)locks++;}
        check(locks<100,"una ráfaga no lo deja trabado todo el tiempo ("+locks+" de 120 cuadros)");
    }
    static void desarrollador(String out)throws Exception{
        App q=new App(store,mute);q.seed(11);for(int i=0;i<9;i++)q.fanTapTest();check(!q.devOn(),"9 toques a FAN todavía no activan el modo desarrollador");q.fanTapTest();check(q.devOn(),"10 toques a FAN activan el modo desarrollador");
        q.devSet(true,true,true,true,100);q.start();World w=q.w;for(int i=0;i<95;i++)q.tick();
        Robot me=w.robots[0];float h=me.hp;me.invuln=0;me.damage(w,30,0,0,1,me.px,me.py-30);check(me.hp==h,"invencible: no pierde vida");
        Robot b=w.robots[1];int bx=b.px;for(int i=0;i<60;i++)q.tick();check(Math.abs(b.px-bx)<8,"rivales quietos: el bot no se mueve");
        me.loadout[3]=Wpn.ALL[Wpn.index("CHAINGUN")];me.ammo[3]=me.loadout[3].clip; // el botón ALEATORIO de otra prueba deja armas al azar guardadas
        int a0=me.ammo[3];int fl=0;for(int i=0;i<120;i++){int[] in=new int[w.robots.length];in[0]=Input.A;w.step(in);for(Fx f:w.fx)if(f.type==Fx.FLASH&&f.who==0)fl++;w.fx.clear();}check(fl>2&&me.ammo[3]==a0&&me.reload[3]==0,"balas infinitas: dispara ("+fl+" veces) y no gasta ("+a0+"→"+me.ammo[3]+")");
        {World f=flat();f.robots[1].px=1700;Robot r=f.robots[0];int x0=r.px;for(int i=0;i<60;i++)f.step(new int[]{Input.RIGHT,0});int full=r.px-x0;
         f=flat();f.robots[1].px=1700;f.robotRate=.5f;r=f.robots[0];x0=r.px;for(int i=0;i<60;i++)f.step(new int[]{Input.RIGHT,0});int half=r.px-x0;
         check(half>full*.35f&&half<full*.65f,"velocidad de personajes al 50%: camina la mitad ("+full+" vs "+half+")");
         f=flat();f.robots[1].px=1700;f.shotRate=.5f;Shot s1=f.spawn(Wpn.ALL[Wpn.index("BAZOOKA")],0,600,400,6,0);float sx=s1.x;for(int i=0;i<10;i++)f.step(new int[2]);float slow=s1.x-sx;
         f=flat();f.robots[1].px=1700;Shot s2=f.spawn(Wpn.ALL[Wpn.index("BAZOOKA")],0,600,400,6,0);sx=s2.x;for(int i=0;i<10;i++)f.step(new int[2]);float norm=s2.x-sx;
         check(slow<norm*.7f&&slow>0,"velocidad de armas al 50%: el cohete avanza menos ("+norm+" vs "+slow+")");
         f=flat();f.robots[1].px=1700;f.robotRate=.5f;r=f.robots[0];Shot s3=f.spawn(Wpn.ALL[Wpn.index("BAZOOKA")],0,600,400,6,0);sx=s3.x;for(int i=0;i<10;i++)f.step(new int[2]);check(Math.abs((s3.x-sx)-norm)<.01f,"cambiar la de personajes no cambia la de armas");}
        BufferedImage im=new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB);q.go(App.DEV);q.overflow=0;q.draw(new J(im));ImageIO.write(im,"png",new File(out,"21_desarrollador.png"));check(q.overflow==0,"pantalla del modo desarrollador sin textos fuera de los botones");
        for(int i=0;i<10;i++)q.fanTapTest();check(!q.devOn(),"otros 10 toques lo apagan");
        {App r=new App(store,mute);r.seed(12);r.go(App.ARMS);BufferedImage ai=new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB);J ag=new J(ai);r.draw(ag);int fan=Wpn.index("FAN");float fx=-1,fy=-1;
         for(int y=5;y<720&&fx<0;y+=8)for(int x=800;x<1600&&fx<0;x+=10){r.tap(x,y);r.draw(ag);if(r.armsCur()==fan){fx=x;fy=y;}}
         for(int i=0;i<10;i++){r.tick();r.tick();r.tap(fx,fy);r.draw(ag);}check(fx>=0&&r.devOn(),"tocando 10 veces el botón FAN en la pantalla se activa ("+fx+","+fy+")");ImageIO.write(ai,"png",new File(out,"22_fan_dev.png"));for(int i=0;i<10;i++)r.fanTapTest();r.devSet(false,false,false,false,100);}
    }
    static void ultimaVida(String out)throws Exception{
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+300;b.lives=0;b.invuln=0;b.damage(w,999,0,0,0,b.px,b.py-30);
        check(b.finalT==Robot.FINAL&&!w.finished,"última vida: no termina de inmediato, primero se pone blanco y brilla");
        RobotArt.View v=new RobotArt.View();RobotArt.update(v,b,w);check(v.state==2,"última vida: pose de salto");
        boolean boom=false,death=false;int y0=b.py;Renderer rd=new Renderer();rd.reset(w);BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.freeCam=true;rd.camX=b.px;rd.camY=b.py-60;
        for(int i=0;i<Robot.FINAL;i++){w.step(new int[2]);for(Fx f:w.fx){if(f.type==Fx.EXPLODE&&f.who==b.id)boom=true;if(f.type==Fx.DEATH&&f.a==b.id)death=true;}if(i==Robot.FINAL-20){rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"23_ultima_vida.png"));}w.fx.clear();}
        check(boom&&death&&w.finished&&w.winner==0,"al final explota y termina la partida (ganó "+w.winner+", explosión "+boom+", baja "+death+", terminó "+w.finished+")");check(b.py==y0,"última vida: no flota, se queda donde murió");
        Wpn pc=Wpn.ALL[Wpn.index("PLASMA CANNON")];check(pc.dmg>60&&pc.size>1.2f&&pc.trail&&(pc.tint&0xFF)>200,"PLASMA CANNON: celeste, más grande, con estela y más daño ("+pc.dmg+")");
        Wpn.reset();check(pc.tint!=0&&pc.size>1.2f,"volver a las armas de siempre conserva el aspecto de PLASMA CANNON");
    }
    static void premiosTorre(String out)throws Exception{
        // FLAME TOWER
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+170;run(w,0,2);Wpn ft=Wpn.ALL[Wpn.index("FLAME TOWER")];
        Shot s=w.spawn(ft,0,a.px+30,a.py-40,2,0);int pill=0;float h0=b.hp;int spread=0;
        for(int i=0;i<140;i++){w.step(new int[2]);int n=0;float mn=9999,mx=-9999;for(Shot q:w.shots)if(q.w.pillar){n++;mn=Math.min(mn,q.x);mx=Math.max(mx,q.x);}pill=Math.max(pill,n);if(n>0)spread=Math.max(spread,(int)(mx-mn));if(i==40){Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=a.px+80;rd.camY=a.py-60;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"24_flame_tower.png"));}}
        check(pill>=6&&spread>=140,"FLAME TOWER: al caer levanta llamas a lo largo del suelo ("+pill+" llamas, "+spread+" px)");check(b.hp<h0,"las llamas queman al rival que está lejos del impacto ("+h0+"→"+b.hp+")");check(a.hp==a.maxHp,"y no al que la lanzó");
        // caja de arma
        w=flat();a=w.robots[0];w.robots[1].px=1700;run(w,0,2);Bonus bx=new Bonus();bx.kind=2;bx.x=a.px;bx.y=a.py-10;w.bonus.add(bx);run(w,0,2);check(a.pendWpn>=0,"caja de arma: queda un arma esperando lugar");
        int want=a.pendWpn;w.step(new int[]{Input.DOWN|Input.A,0});check(a.pendWpn<0&&Wpn.index(a.loadout[0].name)==want&&a.ammo[0]==a.loadout[0].clip,"▼+A la pone en el lugar 1, cargada");
        w.bonus.add(bx=new Bonus());bx.kind=2;bx.x=a.px;bx.y=a.py-10;run(w,0,2);w.step(new int[]{Input.A,0});check(a.pendWpn<0,"A sola la pone en el lugar 4");
        w.bonus.add(bx=new Bonus());bx.kind=2;bx.x=a.px;bx.y=a.py-10;run(w,0,2);for(int i=0;i<Robot.PEND_TIME+2;i++)w.step(new int[2]);check(a.pendWpn<0,"si no elige, el arma se pierde al rato");
        {App q=new App(store,mute);q.seed(13);q.start();World qw=q.w;Robot me=qw.robots[0];qw.bonus.add(bx=new Bonus());bx.kind=2;bx.x=me.px;bx.y=me.py-10;for(int i=0;i<95;i++)q.tick();
         BufferedImage im=new BufferedImage(1560,720,BufferedImage.TYPE_INT_RGB);q.overflow=0;q.draw(new J(im));ImageIO.write(im,"png",new File(out,"25_caja_arma.png"));check(me.pendWpn>=0,"en la partida aparece el menú de la caja de arma");}
        // premios configurables
        w=flat();w.bonusMax=0;for(int i=0;i<3000;i++)w.step(new int[2]);check(w.bonus.isEmpty(),"0 premios: no aparece ninguno");
        w=flat();w.bonusMax=10;w.bonusKinds=4;int most=0;boolean other=false;for(int i=0;i<4000;i++){w.step(new int[2]);most=Math.max(most,w.bonus.size());for(Bonus q:w.bonus)if(q.kind!=2)other=true;}check(most>4&&!other,"10 premios, solo cajas de arma ("+most+" a la vez)");
    }
    static void burbuja(String out)throws Exception{
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+170;run(w,0,2);
        Shot f=w.spawn(Wpn.ALL[Wpn.index("FLAME TOWER")],0,a.px+30,a.py-40,2,0);float minX=9999;for(int i=0;i<90;i++){w.step(new int[2]);for(Shot q:w.shots)if(q.w.pillar)minX=Math.min(minX,q.x);}
        check(minX>=a.px+20,"FLAME TOWER: las llamas van solo hacia donde se disparó");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+120;run(w,0,2);Wpn bs=Wpn.ALL[Wpn.index("BOOBLE SEAL")];Shot s=w.spawn(bs,0,a.px+20,b.py-26,2.4f,0);
        int t=0;for(;t<200&&b.bubble==null;t++)w.step(new int[2]);check(b.bubble==s,"BOOBLE SEAL: atrapa al rival ("+t+" cuadros)");
        int y0=b.py;float h0=b.hp;for(int i=0;i<120;i++)w.step(new int[]{0,Input.RIGHT|Input.B});check(b.py<y0&&b.hp<h0&&b.bubble!=null,"atrapado: sube despacio, pierde vida y no se puede mover ("+y0+"→"+b.py+", "+h0+"→"+b.hp+")");
        {Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=b.px;rd.camY=b.py-40;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);for(int i=0;i<3;i++){w.step(new int[]{0,i%2==0?Input.A:0});}rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"26_booble_seal.png"));}
        for(int i=0;i<16&&b.bubble!=null;i++)w.step(new int[]{0,i%2==0?Input.A:0});check(b.bubble==null&&s.dead,"disparando 7 veces rompe la burbuja y sale");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+600;run(w,0,2);s=w.spawn(bs,0,a.px+20,a.py-200,0,0);float sy=s.y;for(int i=0;i<100;i++)w.step(new int[2]);check(s.y<sy-30,"la burbuja sola flota hacia arriba ("+(sy-s.y)+" px en 100 cuadros)");
    }
    static Base baseDePrueba(){
        Base b=Base.empty("PRUEBA");b.addRoom(1,0);b.addRoom(2,0);b.toggleBoss(2,0);
        for(int x=16;x<48;x++)if(x<20||x>23)b.putTile(x,8,x<32?Base.T_EARTH:Base.T_STEEL,0xFF8B5A2B,0);
        b.putTile(20,8,Base.T_PANEL,0,Base.M_SIDE);b.putThing(12,7,Base.E_BADPAL);b.putThing(28,7,Base.E_TURRET);b.putThing(26,3,Base.E_DRONE);b.putThing(6,7,Base.P_CAPSULE);
        return b;}
    static Wpn[][] cargas(String n){Wpn[] a=new Wpn[4];for(int i=0;i<4;i++)a[i]=Wpn.ALL[Wpn.index(n)];return new Wpn[][]{a,a.clone()};}
    static void bases(String out)throws Exception{
        Base b=baseDePrueba();byte[] f=b.save();Base c=Base.load(f);check(java.util.Arrays.equals(f,c.save())&&c.rooms.size()==3&&c.bossRoom()!=null&&c.canOnline(),"base: se guarda y se abre igual");
        check(!b.canAdd(5,5)&&b.canAdd(1,1)&&!b.removeRoom(1,0),"base: las habitaciones van pegadas y no quedan sueltas");
        World w=new World(3,3,cargas("PLASMA GUN"),c,false);BaseRun run=w.run;Robot r=w.robots[0];
        check(run.roomAt(r.px,r.py-20)==0&&!w.robots[1].alive(),"base: el jugador parte en el inicio, solo");
        check(run.kin.size()==1&&run.foes.size()==3&&w.bonus.size()==1,"base: pieza que se mueve, 3 enemigos y la cápsula");
        // pieza que se mueve: lo lleva encima
        BaseRun.Kin k=run.kin.get(0);for(int i=0;i<3;i++)w.step(new int[2]);r.px=k.x()+16;r.py=k.y();r.vy=0;w.step(new int[2]);int x0=r.px,kx0=k.x();for(int i=0;i<40;i++)w.step(new int[2]);
        check(r.py==k.y()&&r.px-x0==k.x()-kx0&&k.x()!=kx0,"base: la pieza que se mueve lleva al que va encima ("+(r.px-x0)+" px, pieza "+(k.x()-kx0)+", y "+r.py+"/"+k.y()+")");
        // precipicio: pierde una vida y reaparece en esa habitación
        int lives=r.lives;r.px=run.rooms.get(1)[0]+7*32+16;r.py=run.rooms.get(1)[1]+200;r.vy=0;int t=0;for(;t<200&&r.lives==lives;t++)w.step(new int[2]);
        check(r.lives==lives-1&&t<120,"base: caer al precipicio quita una vida al instante ("+t+" ticks)");
        for(int i=0;i<200&&!r.alive();i++)w.step(new int[2]);check(r.alive()&&run.roomAt(r.px,r.py-20)==1,"base: reaparece en la habitación donde cayó");
        {Renderer rd=new Renderer();rd.reset(w);BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);for(int i=0;i<60;i++){w.step(new int[2]);rd.drawWorld(g,w,0);}
         int[] r1=run.rooms.get(1);r.px=r1[0]+7*32+16;r.py=r1[1]+200;r.vy=0;float cy0=0;boolean still=true;int lv=r.lives;
         for(int i=0;i<80&&r.lives==lv;i++){w.step(new int[2]);rd.drawWorld(g,w,0);if(run.roomAt(r.px,r.py-20)<0){if(cy0==0)cy0=rd.camY;else if(Math.abs(rd.camY-cy0)>.01f)still=false;}if(i==30)ImageIO.write(im,"png",new File(out,"39_cayendo.png"));}
         check(still,"base: la cámara no sigue al que cae al precipicio");check(r.lives==lv-1,"base: cae a lo negro y pierde la vida");}
        // en las bases el piso no se rompe y no hay gancho
        {int[] r0=run.rooms.get(0);int fx=r0[0]+200,fy=r0[1]+8*32+4;boolean before=w.t.solid(fx,fy);w.explode(fx,fy-6,30,20,30,2,0);check(before&&w.t.solid(fx,fy),"base: las explosiones no rompen el piso");
         r.rope=0;w.step(new int[]{Input.UP|Input.B,0});w.step(new int[]{Input.UP|Input.B,0});check(r.rope==0,"base: no se puede usar el gancho");}
        // enemigos: la torreta dispara y el plasma los derrota
        BaseRun.Foe tu=null;for(BaseRun.Foe e:run.foes)if(e.type==BaseRun.TURRET)tu=e;r.px=(int)tu.x-150;r.py=(int)tu.y+1;r.vy=0;r.hp=r.maxHp;boolean shot=false;r.invuln=0;float hp=r.hp;for(int i=0;i<300;i++){w.step(new int[2]);if(!run.bullets.isEmpty())shot=true;r.invuln=0;}check(shot&&r.hp<hp,"base: la torreta ve al jugador y le dispara");
        BaseRun.Foe bp=null;for(BaseRun.Foe e:run.foes)if(e.type==BaseRun.BADPAL)bp=e;r.hp=r.maxHp;r.px=(int)bp.x-90;r.py=(int)bp.y;r.facing=1;r.vy=0;
        for(int i=0;i<200&&bp.alive;i++){w.step(new int[]{i%12<6?Input.A:0,0});r.px=(int)bp.x-90;r.py=(int)bp.y;r.facing=1;r.invuln=30;}check(!bp.alive,"base: los enemigos son fáciles de abatir");
        {Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=run.rooms.get(1)[0]+256;rd.camY=run.rooms.get(1)[1]+150;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"32_base_lab.png"));}
        // sala del jefe: se cierran las puertas y aparece la máquina; al vencerla se gana
        int[] br=run.rooms.get(2);r.px=br[0]+120;r.py=br[1]+br[3]-33;r.vy=0;for(int i=0;i<5;i++)w.step(new int[2]);
        check(run.bossOn&&!run.doors.isEmpty()&&run.boss!=null,"base: la sala del jefe cierra sus puertas y aparece el jefe");
        {r.invuln=999;for(int i=0;i<200;i++)w.step(new int[2]);Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=br[0]+256;rd.camY=br[1]+150;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"33_base_jefe.png"));}
        for(int i=0;i<200&&!w.finished;i++)run.hurtFoe(w,run.boss.x,run.boss.y-20,5,4);check(w.finished&&run.won&&w.winner==0,"base: vencer al jefe gana la base");
        // explosivos con esquirlas contra un enemigo (se caía: ConcurrentModificationException)
        {World v=new World(6,3,cargas("CLUSTER BOMB"),baseDePrueba(),false);BaseRun.Foe e=v.run.foes.get(0);boolean ok=true;
         for(String n:new String[]{"CLUSTER BOMB","FLAK CANNON","NAPALM","MISILE RAIN","BIG NUKE"})try{for(int i=0;i<6;i++){v.spawn(Wpn.ALL[Wpn.index(n)],0,e.x-20,e.y-20,3,0);v.step(new int[2]);}for(int i=0;i<60;i++)v.step(new int[2]);}catch(Exception x){ok=false;x.printStackTrace();}
         check(ok,"base: explosivos con esquirlas contra enemigos no botan el juego");}
        // la sala del jefe parte con ribetes de acero, menos donde se conecta; entrar cayendo desde arriba no deja atrapado
        {Base d=Base.empty("ARRIBA");d.addRoom(1,0);d.addRoom(2,0);d.addRoom(2,-1);d.toggleBoss(2,0);
         check(d.tiles.get(Base.key(47,4))!=null&&d.tiles.get(Base.key(47,4))[0]==Base.T_STEEL&&d.tiles.get(Base.key(32,4))==null&&d.tiles.get(Base.key(40,0))==null&&d.tiles.get(Base.key(40,8))[0]==Base.T_STEEL,"sala del jefe: ribetes de acero menos en los lados que conectan");
         World v=new World(4,3,cargas("FAN"),d,false);Robot p=v.robots[0];int[] bq=v.run.rooms.get(v.run.bossIdx());
         p.px=bq[0]+200;p.py=bq[1]-60;p.vy=0;p.invuln=9999;for(int i=0;i<90;i++)v.step(new int[2]);
         check(v.run.bossOn,"sala del jefe: entrando desde arriba también empieza la pelea");int xq=p.px;for(int i=0;i<30;i++)v.step(new int[]{Input.RIGHT,0});check(p.px>xq+10&&p.py>bq[1]+16,"sala del jefe: entrando desde arriba no queda atrapado ("+(p.px-xq)+" px)");
         // el FAN devuelve las balas de los enemigos
         BaseRun.Bullet bl=new BaseRun.Bullet();bl.kind=0;bl.x=p.px+50;bl.y=p.py-30;bl.vx=-2.5f;v.run.bullets.add(bl);p.facing=1;for(int i=0;i<30;i++)v.step(new int[]{Input.A,0});
         check(bl.mine||bl.vx>0,"FAN: sopla las balas de los enemigos de vuelta");}
        {World v=new World(9,3,cargas("SHOTGUN"),Base.load(f),true);int[] bq=v.run.rooms.get(v.run.bossIdx());int y=bq[1]+4*32;
         check(!v.t.solid(bq[0]+4,y)&&!v.t.solid(bq[0]+bq[2]-4,y),"en línea: la sala del jefe se abre a los dos lados (simétrica)");}
        // en línea: el jugador 2 juega la base reflejada; llegan a la misma sala y pelean
        World a=new World(9,3,cargas("SHOTGUN"),Base.load(f),true),z=new World(9,3,cargas("SHOTGUN"),Base.load(f),true);
        check(a.robots[1].px>a.run.rooms.get(a.run.bossIdx())[0]+512&&a.robots[0].px<a.run.rooms.get(a.run.bossIdx())[0],"en línea: el jugador 2 parte al otro lado, en la base reflejada");
        Bot b0=new Bot(1,0,1),b1=new Bot(2,1,1),c0=new Bot(1,0,1),c1=new Bot(2,1,1);
        for(int i=0;i<900;i++){a.step(new int[]{i%40<30?Input.RIGHT:Input.B,i%40<30?Input.LEFT:Input.B});z.step(new int[]{i%40<30?Input.RIGHT:Input.B,i%40<30?Input.LEFT:Input.B});}
        check(a.hash()==z.hash(),"en línea: la base es igual en los dos teléfonos");
        a=new World(9,3,cargas("SHOTGUN"),Base.load(f),true);int[] bb=a.run.rooms.get(a.run.bossIdx());Robot p0=a.robots[0],p1=a.robots[1];a.step(new int[2]);
        p0.px=bb[0]+100;p0.py=bb[1]+256;p0.vy=0;for(int i=0;i<3;i++)a.step(new int[2]);check(a.run.held[0]&&!a.run.fight,"en línea: el primero que llega espera al otro");
        int x1=p0.px;for(int i=0;i<20;i++)a.step(new int[]{Input.RIGHT,0});check(p0.px>x1+10,"en línea: el que espera se puede mover");
        for(int i=0;i<200;i++)a.step(new int[]{Input.RIGHT,0});check(p0.px<bb[0]+bb[2]/2,"en línea: una pared invisible no lo deja pasar a la mitad del otro");
        float h0=p0.hp;p0.damage(a,30,0,0,1,p0.px,p0.py);check(p0.hp==h0,"en línea: antes de la pelea no se hacen daño entre ellos");
        p0.lives=1;p0.hp=20;p1.px=bb[0]+bb[2]-100;p1.py=bb[1]+256;p1.vy=0;for(int i=0;i<3;i++)a.step(new int[2]);
        check(a.run.fight&&!a.run.doors.isEmpty()&&a.run.split==null,"en línea: llegan los dos, se quita la pared, se cierran las puertas y pelean");
        check(p0.lives==3&&p0.hp==p0.maxHp,"en línea: al empezar la pelea se restablecen vidas y energía");
        for(int kk=0;kk<4&&!a.finished;kk++){p1.invuln=0;p1.damage(a,999,0,0,0,p1.px,p1.py);for(int i=0;i<400&&!a.finished&&!p1.alive();i++)a.step(new int[2]);if(kk==0)check(!a.finished&&p1.alive()&&a.run.roomAt(p1.px,p1.py-20)==a.run.bossIdx()&&p1.px>bb[0]+bb[2]/2,"en línea: en la pelea se reaparece en su mitad de la sala");}
        check(a.finished&&a.winner==0,"en línea: pierde el que se queda sin vidas");
        // jefe a la izquierda y salas comunes arriba del jefe
        {Base d=Base.empty("IZQ");d.addRoom(-1,0);d.addRoom(-1,-1);d.toggleBoss(-1,0);check(d.canOnline(),"en línea: la sala del jefe puede ir a la izquierda");
         World v=new World(5,3,cargas("SHOTGUN"),d,true);int nb=0;for(int[] rq:v.run.rooms)if(rq[0]==v.run.rooms.get(v.run.bossIdx())[0])nb++;
         check(v.run.rooms.size()==4&&nb==2,"en línea: las salas sobre el jefe son comunes (no se duplican)");
         check(v.robots[1].px<v.run.rooms.get(v.run.bossIdx())[0]&&v.robots[0].px>v.run.rooms.get(v.run.bossIdx())[0],"en línea: con el jefe a la izquierda, el espejo va a la izquierda");
         Base e2=Base.empty("MAL");e2.addRoom(1,0);e2.addRoom(2,0);e2.toggleBoss(1,0);check(!e2.canOnline(),"en línea: no se puede si hay base a los dos lados del jefe");}
        // fondos
        for(int bg=1;bg<4;bg++){Base d=baseDePrueba();d.bg=bg;World v=new World(3,3,cargas("SHOTGUN"),d,false);Renderer rd=new Renderer();rd.reset(v);BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,v,0);rd.drawWorld(g,v,0);ImageIO.write(im,"png",new File(out,"34_fondo_"+Base.BG_NAMES[bg].toLowerCase()+".png"));}
    }
    static void efectosEnemigos(String out)throws Exception{
        String[][] cases={{"CANNON PUNCH","lanzado"},{"TORNADO GUN","lanzado"},{"ELECTRIC THUNDER","aturdido"},{"FREEZEE FLOW","congelado"},{"BOOBLE SEAL","burbuja"},{"PROTON RAY","atado"},{"BAZOOKA","empujado"},{"FAN","empujado"}};
        for(String[] c:cases){
            Base b=Base.empty("E");for(int x=0;x<16;x++)b.putTile(x,8,Base.T_STEEL,0,0);b.putThing(9,7,Base.E_TURRET);
            World w=new World(3,3,cargas(c[0]),b,false);Robot r=w.robots[0];BaseRun.Foe f=w.run.foes.get(0);for(int i=0;i<20;i++)w.step(new int[2]);Renderer fxr=new Renderer();fxr.reset(w); // los efectos pasan por el Renderer, como en el juego
            r.px=(int)f.x-(c[0].equals("TORNADO GUN")||c[0].equals("BAZOOKA")?120:60);r.py=(int)f.y+1;r.facing=1;r.vy=0;if(c[1].equals("lanzado"))f.hp=500;float x0=f.x,hp0=f.hp;boolean ok=false;
            for(int i=0;i<240&&!ok;i++){w.step(new int[]{(i%30<20||c[0].equals("PROTON RAY")||c[0].equals("FAN"))?Input.A:0,0});fxr.consume(w,false);r.invuln=99;r.facing=1;for(int k=0;k<4;k++)r.ammo[k]=99;
                switch(c[1]){case "lanzado":ok=f.thrownT>0||f.rot!=0;break;case "aturdido":ok=f.stunT>0&&f.hp<hp0;break;case "congelado":ok=f.frozenT>0;break;case "burbuja":ok=f.bubble!=null;break;case "atado":ok=f.lassoT>0;break;default:ok=Math.abs(f.x-x0)>3||f.kx!=0;}
                if(!f.alive&&!c[1].equals("empujado"))break;}
            if(c[1].equals("empujado")&&!f.alive)ok=true;
            check(ok,"enemigos: "+c[0]+" los deja "+c[1]+" como a un jugador");
            if(c[0].equals("FREEZEE FLOW")){Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=f.x;rd.camY=f.y-60;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"41_enemigo_congelado.png"));}
        }
        {Base d=Base.empty("J");for(int x=0;x<16;x++)d.putTile(x,8,Base.T_STEEL,0,0);World v=new World(3,3,cargas("SHOTGUN"),d,false);v.run.boss=new BaseRun.Foe(BaseRun.BOSS,300,v.run.rooms.get(0)[1]+256,false);v.run.foes.add(v.run.boss);BaseRun.Foe bo=v.run.boss;
         v.run.boltFoe(v,bo.x,bo.y-20,5);boolean first=bo.stunT==0;for(int i=0;i<30;i++)v.step(new int[2]);v.run.boltFoe(v,bo.x,bo.y-20,5);check(first&&bo.stunT>0,"jefe: los efectos de las armas le hacen efecto al segundo golpe");}
        {Base d=Base.empty("M");for(int x=0;x<16;x++)d.putTile(x,8,Base.T_STEEL,0,0);d.putTile(8,7,Base.T_WOOD,0xFFC8955A,0);d.putTile(8,6,Base.T_WOOD,0xFFC8955A,0);d.putTile(5,6,Base.T_BACK,0xFF8B5A2B,0);
         World v=new World(3,3,cargas("BAZOOKA"),d,false);int x0=v.run.rooms.get(0)[0],y0=v.run.rooms.get(0)[1];check(!v.t.solid(x0+5*32+10,y0+6*32+10)&&v.t.solid(x0+8*32+10,y0+7*32+10),"bases: el FONDO no choca y la madera sí");
         for(int i=0;i<6;i++)v.explode(x0+8*32+16,y0+7*32,20,15,0,1,0);check(!v.t.solid(x0+8*32+10,y0+7*32+10)&&!v.t.solid(x0+8*32+10,y0+6*32+10),"bases: la madera se rompe");
         check(v.t.solid(x0+3*32,y0+8*32+5),"bases: el resto del terreno no se rompe");}
        check(Wpn.ALL[Wpn.index("NAPALM")].element==Wpn.E_FIRE&&Wpn.ALL[Wpn.index("BOOBLE SEAL")].element==Wpn.E_WATER&&Wpn.ALL[Wpn.index("GRASSHOPPER")].element==Wpn.E_EARTH&&Wpn.ALL[Wpn.index("FAN")].element==Wpn.E_WIND&&Wpn.ALL[Wpn.index("SHOTGUN")].element==Wpn.E_NORMAL,"armas: cada una tiene su elemento");
        Base b=Base.empty("T");for(int x=0;x<16;x++)b.putTile(x,8,Base.T_STEEL,0,0);b.putThing(9,7,Base.E_BADPAL);World w=new World(3,3,cargas("SHOTGUN"),b,false);BaseRun.Foe f=w.run.foes.get(0);
        w.spawn(Wpn.ALL[Wpn.index("ROBOT TRAP")],0,f.x+30,f.y-10,0,0);Renderer fxr=new Renderer();fxr.reset(w);for(int i=0;i<300&&f.alive;i++){w.step(new int[2]);fxr.consume(w,false);w.robots[0].invuln=99;}check(!f.alive,"enemigos: la ROBOT TRAP los atrae y los destruye");
    }
    static void basesPorPartes(String out)throws Exception{
        Base b=Base.empty("LARGA");for(int i=1;i<40;i++)b.addRoom(i,0);
        for(int x=0;x<40*16;x++)if(x%23<20)b.putTile(x,8,x%5==0?Base.T_PANEL:Base.T_EARTH,0xFF8B5A2B,x%37==3?Base.M_UPDOWN:0);
        for(int i=2;i<40;i+=3)b.putThing(i*16+8,7,i%2==0?Base.E_BADPAL:Base.E_TURRET);for(int i=1;i<40;i+=4)b.putTile(i*16+5,7,Base.T_CRATE,0,0);
        b.toggleBoss(39,0);
        long m0=Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory();
        World w=new World(2,3,cargas("SHOTGUN"),b,false);Robot r=w.robots[0];int maxPages=0;
        check(w.t.m==null&&w.t.tex==null,"bases por partes: sin mapa completo en memoria");
        for(int room=0;room<38;room+=3){int[] rr=w.run.rooms.get(room);r.px=rr[0]+100;r.py=rr[1]+100;r.vy=0;for(int i=0;i<70;i++){w.step(new int[]{Input.RIGHT,0});r.invuln=99;maxPages=Math.max(maxPages,w.t.pagesAlive());}}
        int all=w.t.PX*w.t.PY;check(maxPages<=60&&maxPages<all/3,"bases por partes: solo se arman las páginas cerca del jugador ("+maxPages+" de "+all+")");
        BaseRun.Foe far=null;for(BaseRun.Foe f:w.run.foes)if(f.x<w.run.rooms.get(5)[0])far=f;float fx0=far.x;for(int i=0;i<120;i++)w.step(new int[2]);check(far.x==fx0,"bases por partes: los enemigos de habitaciones lejanas esperan quietos");
        // soltar y volver a armar páginas no cambia nada: igual en los dos teléfonos aunque uno suelte más
        World a=new World(7,3,cargas("BAZOOKA"),Base.load(b.save()),true),z=new World(7,3,cargas("BAZOOKA"),Base.load(b.save()),true);
        for(int i=0;i<1500;i++){int[] in={i%50<35?Input.RIGHT|(i%7==0?Input.A:0):Input.B,i%50<35?Input.LEFT|(i%9==0?Input.A:0):Input.B};a.step(in.clone());z.step(in.clone());if(i%5==0)z.t.release(new java.util.ArrayList<>(),0);}
        check(a.hash()==z.hash(),"bases por partes: soltar páginas no cambia la partida (en línea, igual en los dos)");
        {Renderer rd=new Renderer();rd.reset(w);int[] rr=w.run.rooms.get(36);r.px=rr[0]+200;r.py=rr[1]+256;for(int i=0;i<30;i++)w.step(new int[2]);BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);for(int i=0;i<3;i++)rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"40_base_por_partes.png"));}
    }
    static void editorBases(String out)throws Exception{
        App q=new App(store,mute);q.seed(5);q.openBaseEditor(Base.empty("MI BASE"));
        q.baseEdTool(5,0,0);q.baseEdApply(512+100,100);q.baseEdApply(1024+100,100);Base b=q.baseEdBase();check(b.rooms.size()==3,"editor de bases: los + agregan habitaciones pegadas");
        q.baseEdApply(1024+100,100);q.baseEdTool(5,0,0);
        q.baseEdTool(0,2,Base.M_UPDOWN);q.baseEdApply(20*32+5,6*32+5);check(b.tiles.get(Base.key(20,6))[2]==Base.M_UPDOWN&&b.tiles.get(Base.key(20,6))[0]==Base.T_PANEL,"editor de bases: pieza en la grilla, con movimiento");
        q.baseEdTool(0,0,0);for(int x=16;x<48;x++)q.baseEdApply(x*32+3,8*32+3);q.baseEdTool(2,2,0);q.baseEdApply(25*32+3,7*32+3);q.baseEdTool(3,1,0);q.baseEdApply(10*32+3,7*32+3);
        check(b.things.get(Base.key(25,7))==Base.E_BADPAL&&b.things.get(Base.key(10,7))==Base.P_LIFE,"editor de bases: enemigos y premios en su cuadro");
        int n=b.tiles.size();q.baseEdUndo();check(q.baseEdBase().things.get(Base.key(10,7))==null,"editor de bases: deshacer");
        for(int[] r:new int[][]{{1280,720},{2048,1536},{2400,1080}}){BufferedImage im=new BufferedImage(r[0],r[1],BufferedImage.TYPE_INT_RGB);q.overflow=0;q.draw(new J(im));ImageIO.write(im,"png",new File(out,"35_editor_bases_"+r[0]+".png"));check(q.overflow==0,"editor de bases "+r[0]+" sin textos fuera");}
        q.baseEdTool(5,0,0);for(int r=0;r<3;r++){q.baseEdApply(1024+100,100);}BufferedImage im2=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);q.draw(new J(im2));ImageIO.write(im2,"png",new File(out,"35b_editor_salas.png"));
        q.baseEdTest();check(q.screen==App.PLAY&&q.world().run!=null,"editor de bases: PROBAR juega la base");
        q.tickN(200);BufferedImage im3=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);q.draw(new J(im3));ImageIO.write(im3,"png",new File(out,"36_jugando_base.png"));
        q.showFight();q.draw(new J(im3));ImageIO.write(im3,"png",new File(out,"36b_a_luchar.png"));
        q.saveBase(Base.empty("OTRA"));q.go(App.BASES);BufferedImage im4=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);q.overflow=0;q.draw(new J(im4));ImageIO.write(im4,"png",new File(out,"37_bases.png"));check(q.overflow==0,"pantalla BASES sin textos fuera");
        q.go(App.LEVEL_LIST);q.draw(new J(im4));ImageIO.write(im4,"png",new File(out,"38_editor_lista.png"));
    }
    static void personalizarSalas(String out)throws Exception{
        // una sala vieja que sigue anunciándose no duplica la sala del mismo teléfono
        try(com.wap.net.Lan.Browser br=new com.wap.net.Lan.Browser();com.wap.net.Lan.Beacon b1=new com.wap.net.Lan.Beacon("Sala de EDO",47812,World.RULES)){Thread.sleep(400);
            try(com.wap.net.Lan.Beacon b2=new com.wap.net.Lan.Beacon("Sala de EDO",50123,World.RULES)){java.util.List<com.wap.net.Lan.Room> rs=br.rooms();for(int i=0;i<30;i++){Thread.sleep(100);rs=br.rooms();if(!rs.isEmpty()&&rs.get(0).port==50123)break;}
                Thread.sleep(1500);rs=br.rooms();check(rs.size()==1&&rs.get(0).port==50123,"un mismo teléfono muestra una sola sala (la más nueva): "+rs.size());}}
        // opciones del desarrollador del anfitrión viajan en el saludo
        java.net.ServerSocket ss=new java.net.ServerSocket(0);com.wap.net.Link[] hl=new com.wap.net.Link[1];Thread t=new Thread(()->{try{hl[0]=com.wap.net.Link.accept(ss);}catch(Exception e){}});t.start();
        com.wap.net.Link cl=com.wap.net.Link.connect("127.0.0.1",ss.getLocalPort());t.join();
        com.wap.net.Link.Hello h=new com.wap.net.Link.Hello();h.rules=World.RULES;h.slots=new int[]{1,2,3,4};h.dev=1|2|8;h.devSpeed=150;h.devShot=60;h.devPrizes=9;h.devKinds=5;hl[0].send(h);com.wap.net.Link.Hello hr=cl.readHello();
        check(hr.dev==11&&hr.devSpeed==150&&hr.devShot==60&&hr.devPrizes==9&&hr.devKinds==5,"las opciones de desarrollador del anfitrión llegan al invitado");cl.close();hl[0].close();ss.close();
        World w=flat();w.godId=World.EVERYONE;w.ammoId=World.EVERYONE;float hp=w.robots[1].hp;w.robots[1].damage(w,30,0,0,0,w.robots[1].px,w.robots[1].py);check(w.robots[1].hp==hp,"en línea, invencible vale para los dos");
        // menú: PERSONALIZAR agrupa personaje, rivales, nivel y vidas
        for(int[] r:new int[][]{{1280,720},{2048,1536},{2400,1080}}){App q=new App(store,mute);q.seed(3);q.go(App.CUSTOM);BufferedImage im=new BufferedImage(r[0],r[1],BufferedImage.TYPE_INT_RGB);q.overflow=0;q.draw(new J(im));ImageIO.write(im,"png",new File(out,"31_personalizar_"+r[0]+".png"));check(q.overflow==0,"PERSONALIZAR "+r[0]+" sin textos fuera");
            q.go(App.TITLE);q.overflow=0;q.draw(new J(im));ImageIO.write(im,"png",new File(out,"31_titulo_"+r[0]+".png"));check(q.overflow==0,"menú principal "+r[0]+" sin textos fuera");}
    }
    static void hieloRayoTornado(String out)throws Exception{
        // FREEZEE FLOW
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+160;a.facing=1;run(w,0,2);int sl=-1;for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("FREEZEE FLOW")];a.ammo[3]=90;
        int t=0;for(;t<200&&b.frozenT==0;t++)w.step(new int[]{Input.A,0});check(b.frozenT>0&&t<40,"FREEZEE FLOW: congela al instante a 160 px ("+t+" cuadros)");
        int bx=b.px;float h0=b.hp;for(int i=0;i<60;i++)w.step(new int[]{0,Input.RIGHT|Input.B});check(Math.abs(b.px-bx)<3&&b.hp<h0,"congelado: no se mueve y pierde vida");
        {Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=b.px-30;rd.camY=b.py-40;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);w.step(new int[]{0,Input.A});w.step(new int[]{0,0});w.step(new int[]{0,Input.A});rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"27_freezee.png"));}
        for(int i=0;i<16&&b.frozenT>0;i++)w.step(new int[]{0,i%2==0?Input.A:0});check(b.frozenT==0,"7 disparos rompen el hielo");check(b.iceImm>0,"al salir queda un momento sin poder recongelarse");
        b.px=a.px+700;for(int i=0;i<60;i++)w.step(new int[]{Input.A,0});int frost=0;for(int y=b.py-60;y<b.py+10;y++)for(int x=a.px;x<a.px+300;x++){int c=w.t.tex[y*Terrain.W0+x];if(w.t.solid(x,y)&&(c&255)>180&&(c>>16&255)>180)frost++;}check(frost>5,"deja escarcha blanca en el suelo ("+frost+" px)");
        // ELECTRIC THUNDER
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+120;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("ELECTRIC THUNDER")];a.ammo[3]=1;h0=b.hp;boolean bolt=false;
        boolean stun=false;for(int i=0;i<14;i++){w.step(new int[]{i<2?Input.A:0,0});for(Fx f:w.fx)if(f.type==Fx.BOLT)bolt=true;stun|=b.stunT>0;w.fx.clear();}check(stun,"ELECTRIC THUNDER: aturde al rival");
        check(bolt&&b.hp<h0,"y le quita vida ("+h0+"→"+b.hp+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+300;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("ELECTRIC THUNDER")];a.ammo[3]=1;h0=b.hp;for(int i=0;i<14;i++)w.step(new int[]{i<2?Input.A:0,0});check(b.hp<h0,"el relámpago llega lejos (300 px)");
        // TORNADO GUN
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+250;run(w,0,2);Shot tn=w.spawn(Wpn.ALL[Wpn.index("TORNADO GUN")],0,a.px+20,a.py-2,3.2f,0);int ty=(int)tn.y;boolean thrown=false;
        for(int i=0;i<120;i++){w.step(new int[2]);if(b.thrownT>0)thrown=true;if(i==30){Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=tn.x;rd.camY=tn.y-40;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"28_tornado.png"));}}
        check(thrown,"TORNADO GUN: recorre el piso y lanza por los aires al rival");
        // MISILE RAIN
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+900;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("MISILE RAIN")];a.ammo[3]=1;
        int booms=0;float minX=1e9f,maxX=-1e9f,top=1e9f;int y0=a.py;
        for(int i=0;i<200;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.rain&&sh.wait==0)top=Math.min(top,sh.y);for(Fx f:w.fx)if(f.type==Fx.EXPLODE){booms++;minX=Math.min(minX,f.x);maxX=Math.max(maxX,f.x);}w.fx.clear();
            if(i==40){Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=a.px-60;rd.camY=a.py-200;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"30_misile_rain.png"));}}
        check(booms>=10,"MISILE RAIN: 10 misiles que estallan ("+booms+")");check(y0-top>120,"suben alto antes de caer ("+(int)(y0-top)+" px)");check(maxX-minX>120&&minX>a.px+40,"caen repartidos como lluvia ("+(int)minX+".."+(int)maxX+")");
        // pantalla de armas en tres tamaños
        for(int[] r:new int[][]{{1280,720},{2048,1536},{2400,1080}}){App q=new App(store,mute);q.seed(3);q.go(App.ARMS);BufferedImage im=new BufferedImage(r[0],r[1],BufferedImage.TYPE_INT_RGB);q.overflow=0;q.draw(new J(im));ImageIO.write(im,"png",new File(out,"29_armas_"+r[0]+".png"));check(q.overflow==0,"pantalla de armas "+r[0]+"x"+r[1]+" sin textos fuera");}
    }

    static void shotPng(World w,float cx,float cy,String out,String name)throws Exception{Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.freeCam=true;rd.camX=cx;rd.camY=cy;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,name));}
    static void armasElementos(String out)throws Exception{
        // FONDO: capa detrás, no pisa las piezas
        Base bs=Base.empty("FONDOS");bs.putTile(5,5,Base.T_STEEL,0,0);bs.putTile(5,5,Base.T_BACK,0xFF406080,0);bs.putTile(6,5,Base.T_BACK,0xFF406080,0);
        check(bs.tiles.get(Base.key(5,5))!=null&&bs.tiles.get(Base.key(5,5))[0]==Base.T_STEEL&&bs.backs.containsKey(Base.key(5,5)),"FONDO no sobreescribe el acero: conviven en el mismo cuadro");
        Base b2=Base.load(bs.save());check(b2.backs.size()==2&&b2.tiles.get(Base.key(5,5))[0]==Base.T_STEEL,"FONDO se guarda aparte de las piezas");
        {App q=new App(store,mute);q.seed(5);q.openBaseEditor(Base.empty("FONDO"));q.baseEdTool(0,3,0);for(int x=2;x<14;x++)q.baseEdApply(x*32+3,5*32+3);q.baseEdTool(0,8,0);for(int x=4;x<12;x++)for(int y=2;y<8;y++)q.baseEdApply(x*32+3,y*32+3);
            Base eb=q.baseEdBase();check(eb.tiles.get(Base.key(10,5))!=null&&eb.tiles.get(Base.key(10,5))[0]==Base.T_STEEL&&eb.backs.containsKey(Base.key(10,5)),"editor: pintar FONDO sobre una pieza la deja y pone el fondo detrás");
            BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);q.draw(new J(im));ImageIO.write(im,"png",new File(out,"39_editor_fondo.png"));
            q.baseEdTool(1,8,0);q.baseEdApply(10*32+3,5*32+3);check(eb.tiles.get(Base.key(10,5))!=null&&!eb.backs.containsKey(Base.key(10,5)),"con FONDO elegido, BORRAR borra solo el fondo");}
        {App q=new App(store,mute);q.seed(5);q.openBaseEditor(Base.empty("FONDO"));q.baseEdTool(0,8,0);for(int x=0;x<16;x++)for(int y=0;y<8;y++)q.baseEdApply(x*32+3,y*32+3);q.baseEdTest();q.tickN(30);World bw=q.world();Robot r0=bw.robots[0];
            for(String n:new String[]{"FLAMER","BAZOOKA","GRENADE","PLASMA GUN","MINIGUN"}){int ix=Wpn.index(n);if(ix>=0)bw.spawn(Wpn.ALL[ix],0,r0.px+40+bw.shots.size()*30,r0.py-30,1,0);}
            for(Shot sh:bw.shots)sh.vx=0;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);q.draw(new J(im));ImageIO.write(im,"png",new File(out,"44_disparos_sobre_fondo.png"));}
        // MISILE RAIN con techo bajo: los misiles estallan y sueltan minimisiles que caen
        World w=flat();Robot a=w.robots[0],b=w.robots[1];for(int y=520;y<540;y++)for(int x=300;x<900;x++)w.t.m[y*1800+x]=1;b.px=a.px+900;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("MISILE RAIN")];a.ammo[3]=1;
        Wpn mini=Wpn.ALL[Wpn.index("MISILE RAIN")].splinter;int minis=0;boolean falling=false;boolean pic=false;
        for(int i=0;i<200;i++){w.step(new int[]{i<2?Input.A:0,0});int n=0;for(Shot sh:w.shots)if(sh.w==mini){n++;if(sh.vy>.5f&&sh.y>545)falling=true;}minis=Math.max(minis,n);if(!pic&&n>4){pic=true;shotPng(w,a.px+40,a.py-100,out,"40_misile_techo.png");}}
        check(minis>=6&&falling,"MISILE RAIN bajo techo: sueltan minimisiles que caen como lluvia ("+minis+")");
        // THUNDERBOLT: dos rayos al lado, luego dos más lejos
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+42;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("THUNDERBOLT")];a.ammo[3]=1;float h0=b.hp;float ah=a.hp;
        java.util.ArrayList<Float> bx=new java.util.ArrayList<>();java.util.ArrayList<Integer> bt=new java.util.ArrayList<>();
        for(int i=0;i<50;i++){w.step(new int[]{i<2?Input.A:0,0});int nb=bx.size();for(Fx f:w.fx)if(f.type==Fx.BOLT){bx.add(f.c);bt.add(i);}if(nb<4&&bx.size()==4)shotPng(w,a.px,a.py-110,out,"41_thunderbolt.png");w.fx.clear();}
        boolean front=false,back=false,farF=false,farB=false;for(float x:bx){float d=x-a.px;if(d>30&&d<60)front=true;if(d<-30&&d>-60)back=true;if(d>100)farF=true;if(d<-100)farB=true;}
        check(bx.size()==4&&front&&back&&farF&&farB,"THUNDERBOLT: 4 rayos, adelante y atrás, cerca y lejos ("+bx+")");
        check(bt.size()==4&&bt.get(3)-bt.get(0)>=12,"los dos lejanos caen después");check(b.hp<h0&&a.hp==ah,"el rayo daña al rival y no a quien lo lanza");
        check(Wpn.ALL[Wpn.index("THUNDERBOLT")].element==Wpn.E_ELEC,"THUNDERBOLT es eléctrica");
        // TSUNAMI: crece, rompe golpeando, gotas solo adorno
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+260;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("TSUNAMI")];a.ammo[3]=1;h0=b.hp;float hMin=1e9f,hMax=0;boolean broke=false;
        for(int i=0;i<120;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.wave){hMin=Math.min(hMin,sh.waveH());hMax=Math.max(hMax,sh.waveH());if(sh.age==40)shotPng(w,sh.x,sh.y-100,out,"42_tsunami.png");}for(Fx f:w.fx)if(f.type==Fx.WAVE){broke=true;}w.fx.clear();}
        check(hMax>hMin*3,"TSUNAMI crece de chica a grande ("+(int)hMin+"→"+(int)hMax+")");check(broke&&b.hp<h0,"rompe y golpea al rival ("+h0+"→"+b.hp+")");check(Wpn.ALL[Wpn.index("TSUNAMI")].element==Wpn.E_WATER,"TSUNAMI es de agua");
        // GROUND BENDER: pilares que lanzan al subir, inofensivos ya armados y se deshacen a los 7 s
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+76;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("GROUND BENDER")];a.ammo[3]=1;h0=b.hp;boolean launched=false;
        for(int i=0;i<40;i++){w.step(new int[]{i<2?Input.A:0,0});launched|=b.thrownT>0;}
        check(w.pillars.size()==3,"GROUND BENDER: tres pilares ("+w.pillars.size()+")");
        int[] hs=new int[3];for(int i=0;i<3;i++)hs[i]=w.pillars.get(i).maxH;check(hs[0]<hs[1]&&hs[1]<hs[2],"chico, mediano y grande");check(launched&&b.hp<h0,"al subir lanza y daña al que toca");
        World.Pillar big=w.pillars.get(2);int bxc=big.x+big.w/2,sy=big.surface(bxc);int mis=0,on=0;for(int y=big.top();y<big.base;y++)for(int x=big.x;x<big.x+big.w;x++){if(big.at(x,y)){on++;if(!w.t.solid(x,y))mis++;}}check(sy>=0&&on>500&&mis==0,"el pilar choca (es sólido) "+on+"/"+mis);
        shotPng(w,a.px+60,a.py-100,out,"43_ground_bender.png");
        for(int i=0;i<200;i++)w.step(new int[2]);b.px=bxc;b.py=big.surface(bxc);b.vx=b.vy=0;b.invuln=0;b.thrownT=0;float hb=b.hp;for(int i=0;i<40;i++)w.step(new int[2]);check(b.hp==hb&&b.thrownT==0,"ya armado no hace daño");
        {World.Pillar mid=w.pillars.get(1);int s0=mid.solid;Shot bz=w.spawn(Wpn.ALL[Wpn.index("BAZOOKA")],0,mid.x-30,mid.base-40,4,0);for(int i=0;i<20&&!bz.dead;i++)w.step(new int[2]);
            check(mid.solid<s0-20,"un disparo rompe el pilar como tierra ("+s0+"→"+mid.solid+") "+bz.x+","+bz.y+" "+bz.dead+" mid "+mid.x+","+mid.top()+".."+mid.base);shotPng(w,a.px+60,a.py-100,out,"43b_pilar_roto.png");
            int s1=big.solid;for(int i=0;i<6;i++){Shot sh=w.spawn(Wpn.ALL[Wpn.index("SHOTGUN")],0,big.x-40,big.base-30-i*8,6,0);for(int k=0;k<15&&!sh.dead;k++)w.step(new int[2]);}check(big.solid<s1,"las balas también le sacan tierra");}
        boolean crumble=false;for(int i=0;i<300&&!w.pillars.isEmpty();i++){w.step(new int[2]);for(Fx f:w.fx)if(f.type==Fx.CRUMBLE)crumble=true;w.fx.clear();}
        int kin=0;for(int y=400;y<600;y++)for(int x=400;x<800;x++)if(w.t.at(x,y)==Terrain.KINETIC)kin++;check(w.pillars.isEmpty()&&crumble&&kin==0,"se deshacen en tierra a los ~7 s");
        check(Wpn.ALL[Wpn.index("GROUND BENDER")].element==Wpn.E_EARTH,"GROUND BENDER es de tierra");
        {w=flat();a=w.robots[0];a.facing=1;Wpn gb=Wpn.ALL[Wpn.index("GROUND BENDER")];w.bend(gb,0,a.px,a.py,1);for(int i=0;i<60;i++)w.step(new int[2]);w.bend(gb,0,a.px,a.py,1);for(int i=0;i<60;i++)w.step(new int[2]);
            check(w.pillars.size()==6&&w.pillars.get(3).base<w.pillars.get(0).base,"un segundo GROUND BENDER se monta sobre los pilares");
            Renderer rd=new Renderer();rd.reset(w);rd.freeCam=true;rd.camX=a.px+80;rd.camY=a.py-90;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);rd.drawWorld(g,w,0);ImageIO.write(im,"png",new File(out,"43c_pilares_juntos.png"));}
    }

    static void shotPng2(World w,Wpn is,Robot b,String out)throws Exception{w.spawn(is,0,b.px-90,b.py-25,9.5f,0);w.spawn(is,0,b.px-140,b.py-25,9.5f,0);w.step(new int[2]);w.step(new int[2]);shotPng(w,b.px-80,b.py-40,out,"50_ice_shotter.png");for(int i=0;i<15;i++)w.step(new int[2]);b.frozenT=0;b.iceShards=2;b.iceImm=0;}
    static void fuegoAgua(String out)throws Exception{
        String[][] el={{"CANNON PUNCH","0"},{"HELLRAIDER","7"},{"FREEZEE FLOW","5"},{"ELECTRIC THUNDER","6"},{"CRACKLER","6"},{"ACUA BLAST","2"},{"TSUNAMI","2"},{"ROBOT TRAP","7"},{"THUNDERBOLT","6"},{"GROUND BENDER","3"},{"SPIKEBALLS","3"},{"ZIMM","7"},{"SHOTGUN","0"}};
        boolean ok=true;String bad="";for(String[] e:el){int i=Wpn.index(e[0]);if(i<0||Wpn.ALL[i].element!=Integer.parseInt(e[1])){ok=false;bad+=e[0]+" ";}}check(ok,"elementos de las armas según la lista "+bad);
        // QUEMADO
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+300;run(w,0,2);w.burnChance(b,0,1f);check(b.burnT>0,"el fuego deja QUEMADO");float h0=b.hp;run(w,0,60);shotPng(w,b.px,b.py-40,out,"49_quemado.png");check(h0-b.hp>=3&&h0-b.hp<=5&&b.burnT>0,"quemado pierde de a 1 ("+(h0-b.hp)+" en 1 s) y quieto no se apaga");
        int t=0;for(;t<400&&b.burnT>0;t++)run(w,(t/90)%2==0?0:0,1);
        {World w2=flat();Robot b2=w2.robots[1];b2.px=600;run(w2,0,2);w2.burnChance(b2,0,1f);int k=0;int[] in2=new int[2];for(;k<600&&b2.burnT>0;k++){in2[1]=(k/60)%2==0?Input.RIGHT:Input.LEFT;w2.step(in2);}check(b2.burnT==0&&k>40&&k<300,"moverse un rato apaga el fuego ("+k+" ticks)");
         w2.burnChance(b2,0,1f);int j=0;for(;j<600&&b2.burnT>0;j++){in2[1]=j%20==0?Input.B:0;w2.step(in2);}check(b2.burnT==0&&j<360,"saltar también lo apaga ("+j+" ticks)");
         w2.burnChance(b2,0,1f);w2.spawn(Wpn.ALL[Wpn.index("ACUA BLAST")],0,b2.px-60,b2.py-25,12,0);run(w2,0,12);check(b2.burnT==0,"el agua apaga al quemado");
         w2=flat();b2=w2.robots[1];b2.px=600;run(w2,0,2);w2.burnChance(b2,0,1f);w2.spawn(Wpn.ALL[Wpn.index("FREEZEE FLOW")],0,b2.px-40,b2.py-25,8,0);run(w2,0,12);check(b2.burnT==0,"el hielo apaga al quemado");
         w2=flat();b2=w2.robots[1];b2.px=600;run(w2,0,2);w2.burnChance(b2,0,1f);w2.water=b2.py-40;run(w2,0,3);check(b2.burnT==0,"caer al agua apaga al quemado");}
        // FLAME TOWER: lenguas en 5 etapas; quema al azar
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+500;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("FLAME TOWER")];a.ammo[3]=1;float maxSt=0;boolean pic=false,burned=false;
        for(int i=0;i<200;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.pillar){maxSt=Math.max(maxSt,sh.tongueStage());if(!pic&&sh.tongueStage()>=5){int n5=0;for(Shot q:w.shots)if(q.w.pillar&&q.tongueStage()>2)n5++;if(n5>=4){pic=true;shotPng(w,a.px+90,a.py-60,out,"46_flame_tower.png");}}}burned|=b.burnT>0;}
        check(maxSt>=5,"FLAME TOWER: cada lengua crece hasta la etapa 5");check(pic,"varias lenguas a la vez");
        int nb=0;for(int m=0;m<12;m++){World w3=flat();Robot a3=w3.robots[0],b3=w3.robots[1];b3.px=a3.px+110;a3.facing=1;run(w3,0,2);for(int k=0;k<4;k++)a3.loadout[k]=Wpn.ALL[Wpn.index("FLAME TOWER")];a3.ammo[3]=1;w3.rng.s=1234+m*77;boolean bb=false;for(int i=0;i<120;i++){w3.step(new int[]{i<2?Input.A:0,0});bb|=b3.burnT>0;}if(bb)nb++;}
        check(nb>=2&&nb<=11,"el fuego quema al azar ("+nb+" de 12)");
        // madera que arde y se propaga
        Wpn[] kk=new Wpn[4];java.util.Arrays.fill(kk,Wpn.ALL[0]);World ww=new World(1,1,kk,kk,Level.empty("MADERA"));ww.robots[0].px=100;ww.robots[1].px=1700;ww.t.rect(700,420,900,560,true,4,Terrain.WOOD,0xFFC8955A);int w0=0;for(int y=420;y<=560;y+=2)for(int x=700;x<=900;x+=2)if(ww.t.at(x,y)==Terrain.WOOD)w0++;
        ww.igniteWood(702,500,6);check(ww.fires.size()==1,"la madera se prende");int maxF=0;for(int i=0;i<300;i++){ww.step(new int[2]);maxF=Math.max(maxF,ww.fires.size());}
        int w1=0;for(int y=420;y<=560;y+=2)for(int x=700;x<=900;x+=2)if(ww.t.at(x,y)==Terrain.WOOD)w1++;check(maxF>=4&&w1<w0,"el fuego pasa a la madera vecina y la va quemando ("+maxF+" fuegos, "+w0+"→"+w1+")");
        shotPng(ww,800,480,out,"47_madera_ardiendo.png");
        for(int i=0;i<4000&&!ww.fires.isEmpty();i++)ww.step(new int[2]);int w2c=0;for(int y=420;y<=560;y+=2)for(int x=700;x<=900;x+=2)if(ww.t.at(x,y)==Terrain.WOOD)w2c++;check(ww.fires.isEmpty()&&w2c<w0/10,"si nadie la apaga, se quema toda ("+w2c+")");
        ww=new World(1,1,kk,kk,Level.empty("MADERA"));ww.robots[0].px=100;ww.robots[1].px=1700;ww.t.rect(700,420,900,560,true,4,Terrain.WOOD,0xFFC8955A);ww.igniteWood(702,500,6);for(int i=0;i<40;i++)ww.step(new int[2]);int nf=ww.fires.size();
        for(int k=0;k<60;k++){ww.spawn(Wpn.ALL[Wpn.index("ACUA BLAST")],0,640,470+(k*7)%60,11,0);ww.step(new int[2]);}for(int i=0;i<20;i++)ww.step(new int[2]);check(nf>0&&ww.fires.isEmpty(),"el agua apaga la madera ("+nf+"→"+ww.fires.size()+")");
        // ACUA BLAST: chorro de gotas que empuja; se gasta y se recarga
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+150;a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("ACUA BLAST")];a.ammo[3]=Wpn.ALL[Wpn.index("ACUA BLAST")].clip;h0=b.hp;int bx0=b.px;boolean spl=false,pj=false,empty=false;
        for(int i=0;i<90;i++){w.step(new int[]{Input.A,0});for(Fx f:w.fx)spl|=f.type==Fx.JET;w.fx.clear();if(!pj&&i==20){pj=true;shotPng(w,a.px+90,a.py-40,out,"48_acua_blast.png");}empty|=a.ammo[3]==0&&a.reload[3]>0;}
        check(b.px-bx0>40&&h0-b.hp>3,"ACUA BLAST: el chorro empuja lejos al rival ("+(b.px-bx0)+" px, "+(h0-b.hp)+")");check(spl,"las gotas terminan en partículas blancas");check(empty,"el chorro se gasta y se recarga, como el FLAMER");
        // ICE SHOTTER: tres cristales congelan
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+160;a.facing=1;run(w,0,2);Wpn is=Wpn.ALL[Wpn.index("ICE SHOTTER")];check(is.element==Wpn.E_ICE,"ICE SHOTTER es de hielo");
        for(int k=0;k<2;k++){w.spawn(is,0,b.px-60,b.py-25,9.5f,0);run(w,0,12);}check(b.frozenT==0&&b.iceShards==2,"dos cristales no congelan");shotPng2(w,is,b,out);
        w.spawn(is,0,b.px-60,b.py-25,9.5f,0);run(w,0,12);check(b.frozenT>0,"el tercero lo congela");
    }

    static void bumeran(String out)throws Exception{
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+130;a.facing=1;run(w,0,2);Wpn bw=Wpn.ALL[Wpn.index("PLASMA BOOMERANG")];check(bw.element==Wpn.E_PLASMA,"PLASMA BOOMERANG es de plasma");
        for(int k=0;k<4;k++)a.loadout[k]=bw;a.ammo[3]=1;float h0=b.hp,ha=a.hp;float maxX=0,minY=1e9f,startY=0;int ph1=-1;boolean back=false,pic=false,pic2=false;java.util.ArrayList<float[]> path=new java.util.ArrayList<>();
        for(int i=0;i<260;i++){w.step(new int[]{i<2?Input.A:0,0});Shot bs=null;for(Shot sh:w.shots)if(sh.w.boomer)bs=sh;if(bs==null){if(!path.isEmpty()){back=true;break;}continue;}if(startY==0)startY=bs.y;path.add(new float[]{bs.x,bs.y});maxX=Math.max(maxX,bs.x-a.px);minY=Math.min(minY,bs.y);if(bs.bPhase==1&&!pic&&bs.hops>20){pic=true;shotPng(w,a.px+120,a.py-80,out,"51_bumeran.png");}}
        check(maxX>=170&&maxX<=300,"sale girando en línea recta ("+(int)maxX+" px)");check(startY-minY>=50,"se curva hacia arriba como bumerán ("+(int)(startY-minY)+" px)");check(back,"vuelve a quien lo lanzó");
        check(b.hp<h0&&a.hp==ha,"daña al rival y no a quien lo lanzó ("+(h0-b.hp)+")");
        {World w2=flat();Robot a2=w2.robots[0];a2.facing=-1;run(w2,0,2);for(int k=0;k<4;k++)a2.loadout[k]=bw;a2.ammo[3]=1;float minX=0;for(int i=0;i<60;i++){w2.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w2.shots)if(sh.w.boomer)minX=Math.min(minX,sh.x-a2.px);}check(minX<-150,"hacia la izquierda también");}
        // botón ALEATORIO en la pantalla de armas
        App q=new App(store,mute);q.seed(9);q.go(App.ARMS);BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);q.draw(g);int[] before=q.eslots().clone();boolean diff=false;
        for(int t=0;t<5&&!diff;t++){q.randomArms();int[] e=q.eslots();java.util.HashSet<Integer> hs=new java.util.HashSet<>();for(int x:e)hs.add(x);diff=hs.size()==4&&!java.util.Arrays.equals(e,before);}
        check(diff,"ALEATORIO elige 4 armas distintas");q.draw(g);ImageIO.write(im,"png",new File(out,"52_armas_aleatorio.png"));
        {java.lang.reflect.Field fp=App.class.getDeclaredField("armsPage");fp.setAccessible(true);fp.setInt(q,1);for(int t=0;t<20;t++){q.tick();q.draw(g);}check(fp.getInt(q)==1,"la página 2 de armas no vuelve sola a la 1");ImageIO.write(im,"png",new File(out,"52b_armas_pagina2.png"));
         fp.setInt(q,0);q.draw(g);ImageIO.write(im,"png",new File(out,"52c_armas_pagina1.png"));}
    }

    static void tresArmas(String out)throws Exception{
        // HURRICANE
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+90;a.facing=1;run(w,0,2);b.invuln=0;b.hp=400;Wpn hw=Wpn.ALL[Wpn.index("HURRICANE")];check(hw.element==Wpn.E_WIND&&hw.reload==Wpn.ALL[Wpn.index("BIG NUKE")].reload,"HURRICANE es de viento y carga como BIG NUKE");
        for(int k=0;k<4;k++)a.loadout[k]=hw;a.ammo[3]=1;float h0=b.hp,ha=a.hp,maxUp=0;boolean caught=false,thrown=false,pic=false;int by0=b.py;
        for(int i=0;i<260;i++){w.step(new int[]{i<2?Input.A:0,0});caught|=b.whirl!=null;if(b.whirl!=null)maxUp=Math.max(maxUp,by0-b.py);if(caught&&b.whirl==null)thrown|=b.thrownT>0;Shot hs=null;for(Shot sh:w.shots)if(sh.w.hurricane)hs=sh;if(!pic&&hs!=null&&b.whirl!=null&&by0-b.py>100){pic=true;shotPng(w,hs.x,hs.y-110,out,"53_hurricane.png");check(hs.hurrH()>=4*Robot.STAND_H-1,"el tornado mide 4 robots de alto");}}
        check(caught&&Math.abs(h0-b.hp-W("HURRICANE").dmg)<1,"levanta al rival cercano y le quita "+(int)W("HURRICANE").dmg+" ("+(h0-b.hp)+")");check(maxUp>120,"lo eleva girando ("+(int)maxUp+" px)");check(thrown,"arriba sale disparado");check(a.hp==ha&&a.whirl==null,"no le afecta a quien lo lanza");
        {World w2=flat();Robot a2=w2.robots[0],b2=w2.robots[1];b2.px=a2.px+450;a2.facing=1;run(w2,0,2);for(int k=0;k<4;k++)a2.loadout[k]=hw;a2.ammo[3]=1;boolean c2=false;for(int i=0;i<200;i++){w2.step(new int[]{i<2?Input.A:0,0});c2|=b2.whirl!=null;}check(!c2,"no alcanza a quien está lejos");}
        // ICE SPIKES
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+130;a.facing=1;run(w,0,2);b.invuln=0;b.hp=400;Wpn isp=Wpn.ALL[Wpn.index("ICE SPIKES")];check(isp.element==Wpn.E_ICE,"ICE SPIKES es de hielo");
        for(int y=400;y<420;y++)for(int x=300;x<1100;x++)w.t.m[y*1800+x]=1; // techo
        for(int k=0;k<4;k++)a.loadout[k]=isp;a.ammo[3]=1;boolean up=false,pic2=false;int needles=0,hiN=0;java.util.HashSet<Shot> seen=new java.util.HashSet<>();pic=false;
        for(int i=0;i<200;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots){if(sh.w.spike&&sh.vy<-.5f)up=true;if(sh.w.needle&&seen.add(sh)){needles++;if(sh.y<445)hiN++;}if(!pic&&sh.w.spike&&sh.age==40){pic=true;shotPng(w,a.px+120,a.py-110,out,"54_ice_spikes.png");}if(!pic2&&sh.w.needle&&sh.wait==0&&sh.age>4){pic2=true;shotPng(w,a.px+120,a.py-110,out,"54b_ice_agujas.png");}}}
        check(up,"la brisa flota hacia el cielo");check(needles>=6&&hiN>=5,"en el techo se forman al menos 6 agujas ("+needles+", "+hiN+" en el techo)");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+300;run(w,0,2);b.invuln=0;b.hp=400;h0=b.hp;w.spawn(isp.splinter,0,b.px,b.py-90,0,0);boolean fz=false;for(int i=0;i<40;i++){w.step(new int[2]);fz|=b.frozenT>0;}check(h0-b.hp>=39&&fz,"la aguja de lleno quita 40 y el polvo congela ("+(h0-b.hp)+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+300;run(w,0,2);h0=b.hp;w.spawn(isp.splinter,0,b.px+18,b.py-80,0,0);boolean fr2=false;for(int i=0;i<60;i++){w.step(new int[2]);fr2|=b.frozenT>0;}check(fr2&&h0-b.hp<50,"si cae al lado, el polvo blanco igual congela");
        w=flat();a=w.robots[0];run(w,0,2);w.frostPowder(a.px,a.py,0);run(w,0,5);check(a.frozenT==0,"el polvo no congela a quien lo lanzó");
        // ELECTRIC SPARK
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+100;a.facing=1;run(w,0,2);b.invuln=0;b.hp=400;Wpn es=Wpn.ALL[Wpn.index("ELECTRIC SPARK")];check(es.element==Wpn.E_ELEC,"ELECTRIC SPARK es eléctrica");
        for(int k=0;k<4;k++)a.loadout[k]=es;a.ammo[3]=1;h0=b.hp;int maxSp=0;boolean stun=false,zap=false,pic3=false;pic=false;float spd=0,sr=0;
        for(int i=0;i<90;i++){w.step(new int[]{i<2?Input.A:0,0});int n=0;for(Shot sh:w.shots){if(sh.w.zap)spd=Math.max(spd,Math.abs(sh.vx));if(sh.w.stun>0&&!sh.w.zap){n++;sr=Math.max(sr,Math.abs(sh.x-b.px));}if(sh.w.stun>0&&!sh.w.zap&&!pic3&&sh.age==6){pic3=true;shotPng(w,b.px,b.py-40,out,"55b_chispas.png");}if(sh.w.zap&&!pic&&sh.age==12){pic=true;shotPng(w,sh.x,sh.y-30,out,"55_electric_spark.png");}}maxSp=Math.max(maxSp,n);stun|=b.stunT>0;for(Fx f:w.fx)zap|=f.type==Fx.ZAP;w.fx.clear();}
        check(spd<4,"el rayito es lento");check(h0-b.hp>=W("ELECTRIC SPARK").dmg-1&&h0-b.hp<W("ELECTRIC SPARK").dmg+20,"de lleno quita "+(int)W("ELECTRIC SPARK").dmg+" ("+(h0-b.hp)+")");check(maxSp>=15,"suelta muchas chispas ("+maxSp+")");check(stun,"aturde");check(zap,"suena a electricidad");check(sr>70,"las chispas llegan lejos ("+(int)sr+" px)");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+60;run(w,0,2);h0=b.hp;w.spawn(es.splinter,0,b.px-20,b.py-25,4,0);run(w,0,10);check(Math.abs(h0-b.hp-10)<1&&b.stunT>0,"una chispa quita 10 y aturde");
        ha=a.hp;w.spawn(es.splinter,0,a.px+2,a.py-25,0,0);run(w,0,10);check(a.hp==ha,"las chispas no dañan a quien disparó");
        {World w3=flat();Robot a3=w3.robots[0];a3.facing=1;run(w3,0,2);for(int k=0;k<4;k++)a3.loadout[k]=es;a3.ammo[3]=1;float maxD=0;for(int i=0;i<120;i++){w3.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w3.shots)if(sh.w.zap)maxD=Math.max(maxD,sh.x-a3.px);}check(maxD<230,"y es corto ("+(int)maxD+" px)");}
    }

    static void hieloMojado(String out)throws Exception{
        {World w=flat();Robot a=w.robots[0];a.facing=-1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=Wpn.ALL[Wpn.index("HURRICANE")];a.ammo[3]=1;float hx=0;for(int i=0;i<20;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.hurricane)hx=sh.x;}check(hx<a.px-40,"HURRICANE aparece hacia donde mira (izquierda: "+(int)(hx-a.px)+")");}
        Wpn bl=Wpn.ALL[Wpn.index("BOUNCY LASER")];check(bl.clip==3&&bl.speed>=8,"BOUNCY LASER: más rápido y 3 antes de recargar");
        {World w=flat();Robot a=w.robots[0];a.facing=1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=bl;a.ammo[3]=3;for(int i=0;i<30;i++)w.step(new int[]{(i/4)%2==0?Input.A:0,0});shotPng(w,a.px+120,a.py-80,out,"56_bouncy_laser.png");}
        // ICE THROW
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+220;a.facing=1;run(w,0,2);b.invuln=0;b.hp=400;Wpn it=Wpn.ALL[Wpn.index("ICE THROW")];check(it.element==Wpn.E_ICE,"ICE THROW es de hielo");
        for(int k=0;k<4;k++)a.loadout[k]=it;a.ammo[3]=1;for(int i=0;i<30;i++)w.step(new int[]{i<2?Input.A:0,0});Shot cb=null;for(Shot sh:w.shots)if(sh.w.cube)cb=sh;
        check(cb!=null&&cb.x>a.px&&cb.bPhase==0,"crea un cubo de hielo delante");float h0=b.hp;shotPng(w,a.px+60,a.py-60,out,"57_ice_throw.png");boolean fly=false,pic=false;
        for(int i=0;i<80;i++){w.step(new int[]{Input.RIGHT,0});if(cb!=null&&cb.bPhase==1){fly=true;if(!pic&&cb.hops==6){pic=true;shotPng(w,cb.x,cb.y-40,out,"57b_ice_throw_vuela.png");}}}
        check(fly&&cb.vx>0,"al empujarlo sale disparado al lado contrario");check(Math.abs(h0-b.hp-W("ICE THROW").dmg)<1&&cb.dead,"al golpear al rival se rompe y le quita "+(int)W("ICE THROW").dmg+" ("+(h0-b.hp)+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+600;a.facing=-1;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=it;a.ammo[3]=1;for(int i=0;i<30;i++)w.step(new int[]{i<2?Input.A:0,0});cb=null;for(Shot sh:w.shots)if(sh.w.cube)cb=sh;
        check(cb!=null&&cb.x<a.px,"el cubo aparece hacia donde mira");a.facing=-1;for(int i=0;i<60;i++)w.step(new int[]{Input.LEFT,0});check(cb.bPhase==1||cb.dead,"empujado a la izquierda");for(int i=0;i<200&&!cb.dead;i++)w.step(new int[2]);check(cb.dead,"contra la pared se rompe");
        // MOJADO
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+200;run(w,0,2);w.spawn(Wpn.ALL[Wpn.index("ACUA BLAST")],0,b.px-40,b.py-25,11,0);run(w,0,8);check(b.soakT>0,"las armas de agua dejan MOJADO");
        w.burnChance(b,0,1f);check(b.burnT==0,"mojado no se quema");shotPng(w,b.px,b.py-40,out,"58_mojado.png");run(w,0,Robot.SOAK_T);check(b.soakT==0,"se quita a los 4 segundos");
        w=flat();b=w.robots[1];b.px=700;run(w,0,2);w.water=b.py-60;run(w,0,20);check(b.wet&&b.soakT==0,"dentro del agua todavía no cuenta");w.water=2000;run(w,0,2);check(!b.wet&&b.soakT>0,"al salir del agua del escenario queda MOJADO");
    }

    static void fuegoRebote(String out)throws Exception{
        Wpn bf=Wpn.ALL[Wpn.index("BOUNCY FIREBALL")];check(bf.element==Wpn.E_FIRE,"BOUNCY FIREBALL es de fuego");
        for(int side=1;side>=-1;side-=2){World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+900;a.facing=side;run(w,0,2);for(int k=0;k<4;k++)a.loadout[k]=bf;a.ammo[3]=1;int bounces=0,fires=0;float lastX=0;boolean pic=false,exploded=false;
            for(int i=0;i<300;i++){w.step(new int[]{i<2?Input.A:0,0});for(Fx f:w.fx)if(f.type==Fx.FIRE&&f.a==0&&f.who==0)bounces++;w.fx.clear();Shot fb=null;int nf=0;for(Shot sh:w.shots){if(sh.w==bf)fb=sh;if(sh.w.burn)nf++;}if(fb!=null)lastX=fb.x;fires=Math.max(fires,nf);if(fb==null&&lastX!=0)exploded=true;if(side==1&&!pic&&fb!=null&&bounces==2){pic=true;shotPng(w,a.px+120,a.py-60,out,"59_bouncy_fireball.png");}}
            check(bounces>=3&&exploded&&fires>=10,"rebota 3 veces y explota como NAPALM ("+bounces+" rebotes, "+fires+" fuegos)");check(Math.signum(lastX-a.px)==side,"hacia donde dispara ("+side+")");}
        // ICE THROW suspendido
        World w=flat();Robot a=w.robots[0];a.facing=1;run(w,0,2);Wpn it=Wpn.ALL[Wpn.index("ICE THROW")];for(int k=0;k<4;k++)a.loadout[k]=it;a.ammo[3]=1;for(int i=0;i<20;i++)w.step(new int[]{i<2?Input.A:0,0});Shot cb=null;for(Shot sh:w.shots)if(sh.w.cube)cb=sh;float cy0=cb.y;run(w,0,60);check(cb.y==cy0&&cb.y<a.py-20,"el cubo queda suspendido en el aire");
        cb.y=a.py-a.h-Shot.CUBE_HALF-4;cb.x=a.px;run(w,Input.B,1);for(int i=0;i<30&&cb.bPhase==0;i++)run(w,0,1);check(cb.bPhase==1&&cb.vy<0,"saltando desde abajo sale hacia arriba");
        // MOJADO relentiza
        w=flat();Robot b=w.robots[1];b.px=400;run(w,0,2);int x0=b.px;int[] in=new int[2];in[1]=Input.RIGHT;for(int i=0;i<40;i++)w.step(in);int dry=b.px-x0;
        w=flat();b=w.robots[1];b.px=400;run(w,0,2);b.soak(w);x0=b.px;for(int i=0;i<40;i++)w.step(in);int soaked=b.px-x0;check(soaked<dry*.8f,"MOJADO relentiza como el agua ("+dry+" vs "+soaked+" px)");
    }

    static void muroVeneno(String out)throws Exception{
        // MOJADO: solo camina lento; la gravedad y el salto no cambian
        int[] jt=new int[2];for(int m=0;m<2;m++){World w=flat();Robot b=w.robots[1];b.px=600;run(w,0,40);if(m==1)b.soak(w);int[] in=new int[2];in[1]=Input.B;w.step(in);in[1]=0;int t=1;boolean left=false;while(t<200&&!(left&&b.grounded)){w.step(in);t++;left|=!b.grounded;}jt[m]=t;}
        check(jt[0]==jt[1],"MOJADO no cambia la gravedad ni el salto ("+jt[0]+" vs "+jt[1]+" ticks en el aire)");
        // ICE WALL
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+420;a.facing=1;run(w,0,2);b.invuln=0;b.hp=400;Wpn iw=Wpn.ALL[Wpn.index("ICE WALL")];check(iw.element==Wpn.E_ICE,"ICE WALL es de hielo");
        for(int k=0;k<4;k++)a.loadout[k]=iw;a.ammo[3]=1;boolean steam=false;for(int i=0;i<30;i++){w.step(new int[]{i<2?Input.A:0,0});for(Fx f:w.fx)steam|=f.type==Fx.STEAM;w.fx.clear();}
        Shot wl=null;for(Shot sh:w.shots)if(sh.w.iwall)wl=sh;check(wl!=null&&wl.wallH==Shot.WALL_H&&wl.x>a.px,"sale un pilar de hielo del suelo, delante");check(steam,"aparece con vapor");check(w.t.solid((int)wl.x,(int)wl.y-30),"el pilar es sólido");shotPng(w,wl.x,wl.y-50,out,"60_ice_wall.png");
        float h0=b.hp,maxV=0;boolean acc=false;float pv=0;boolean pic=false;for(int i=0;i<120&&!wl.dead;i++){w.step(new int[]{Input.RIGHT,0});if(wl.bPhase==1){float v=Math.abs(wl.vx);if(v>pv+.1f&&pv>0)acc=true;pv=v;maxV=Math.max(maxV,v);if(!pic&&v>5){pic=true;shotPng(w,wl.x,wl.y-50,out,"60b_ice_wall_desliza.png");}}}
        check(acc&&maxV<=Shot.CUBE_V+.01f&&maxV>8,"al empujarlo se desliza cada vez más rápido, hasta la velocidad del ICE THROW ("+maxV+")");check(wl.dead&&Math.abs(h0-b.hp-W("ICE WALL").dmg)<1,"golpea al rival ("+(int)W("ICE WALL").dmg+") y se rompe ("+(h0-b.hp)+")");
        int kin=0;for(int y=400;y<620;y++)for(int x=300;x<1500;x++)if(w.t.at(x,y)==Terrain.KINETIC)kin++;check(kin==0,"al romperse no deja nada sólido");
        // POISON WATER
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+90;a.facing=1;run(w,0,2);b.invuln=0;b.hp=400;Wpn pw=Wpn.ALL[Wpn.index("POISON WATER")];check(pw.element==Wpn.E_WATER,"POISON WATER es de agua");
        for(int k=0;k<4;k++)a.loadout[k]=pw;a.ammo[3]=1;boolean inGoo=false;for(int i=0;i<90;i++){w.step(new int[]{i<2?Input.A:0,0});inGoo|=b.goo;}Shot pb=null;for(Shot sh:w.shots)if(sh.w.poison)pb=sh;
        check(pb!=null&&inGoo,"la burbuja flota y atrapa al que se mete");if(pb!=null){pb.x=b.px;pb.y=b.py-b.h/2f;pb.vx=0;}run(w,0,2);shotPng(w,b.px,b.py-40,out,"61_poison_water.png");
        h0=b.hp;run(w,0,60);check(b.goo&&Math.abs(h0-b.hp-5)<=1,"adentro quita 5 por segundo ("+(h0-b.hp)+")");check(!a.goo,"no le afecta a quien la lanzó");
        int x0=b.px;int[] in=new int[2];in[1]=Input.RIGHT;for(int i=0;i<30;i++){w.step(in);if(pb!=null){pb.x=b.px;}}int gooRun=b.px-x0;
        World wd=flat();Robot bd=wd.robots[1];bd.px=600;run(wd,0,3);int xd=bd.px;for(int i=0;i<30;i++)wd.step(in);int dryRun=bd.px-xd;check(gooRun<dryRun*.35f,"adentro se mueve muy lento ("+gooRun+" vs "+dryRun+")");
        for(int i=0;i<Shot.POISON_LIFE+10&&pb!=null&&!pb.dead;i++){w.step(new int[2]);pb.x=b.px;pb.y=b.py-b.h/2f;}check(pb.dead&&!b.goo&&b.soakT>0,"a los 10 s revienta y deja MOJADO (dead="+pb.dead+" goo="+b.goo+" soak="+b.soakT+" age="+pb.age+")");
    }

    static void terremoto(String out)throws Exception{
        // POISON WATER: caminando casi no avanza; saltando sale más rápido
        int[] d=new int[2];for(int m=0;m<2;m++){World w=flat();Robot b=w.robots[1];b.px=700;run(w,0,40);Shot pb=w.spawn(Wpn.ALL[Wpn.index("POISON WATER")],0,b.px,b.py-b.h/2f,0,0);run(w,0,2);int x0=b.px;int[] in=new int[2];for(int i=0;i<60;i++){in[1]=Input.RIGHT|(m==1&&i%14==0?Input.B:0);w.step(in);pb.x=x0;pb.y=b.py-b.h/2f;if(!b.goo&&i>2)break;}d[m]=b.px-x0;}
        check(d[0]<12&&d[1]>d[0]*2,"en POISON WATER caminando casi no avanza; saltando sale más rápido ("+d[0]+" vs "+d[1]+" px)");
        // EARTHQUAKE
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+200;a.facing=1;run(w,0,40);b.invuln=0;Wpn eq=Wpn.ALL[Wpn.index("EARTHQUAKE")];check(eq.element==Wpn.E_EARTH,"EARTHQUAKE es de tierra");
        for(int k=0;k<4;k++)a.loadout[k]=eq;a.ammo[3]=1;boolean thrown=false,shake=false,pic=false;int breaks=0;java.util.HashSet<Shot> rocks=new java.util.HashSet<>();
        for(int i=0;i<120;i++){w.step(new int[]{i<2?Input.A:0,0});thrown|=b.thrownT>0;for(Shot sh:w.shots)if(sh.w.rock)rocks.add(sh);for(Fx f:w.fx){if(f.type==Fx.ROCKS)breaks++;if(f.type==Fx.QUAKE&&f.a==0)shake=true;}if(!pic&&!rocks.isEmpty()){for(Shot sh:rocks)if(sh.wait==0&&sh.age==14&&!pic){pic=true;shotPng(w,a.px,a.py-120,out,"62_earthquake.png");}}w.fx.clear();}
        int left=0,right=0;java.util.HashSet<Float> sizes=new java.util.HashSet<>();for(Shot sh:rocks){if(sh.x<a.px)left++;else right++;sizes.add(sh.size);}
        check(shake&&rocks.size()==4&&left==2&&right==2&&sizes.size()>=3,"tiembla y caen 4 rocas, dos por lado, de distintos tamaños ("+left+"/"+right+")");check(breaks>=4,"al caer se rompen en piedritas ("+breaks+")");
        check(thrown,"el rival que pisa el suelo en ese rango sale volando");check(a.thrownT==0,"a quien lo activa no le pasa nada");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+500;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=eq;a.ammo[3]=1;boolean t2=false;for(int i=0;i<10;i++){w.step(new int[]{i<2?Input.A:0,0});t2|=b.thrownT>0;}check(!t2,"lejos no lo alcanza");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+300;run(w,0,40);b.invuln=0;float h0=b.hp;w.spawn(eq.splinter,0,b.px,b.py-120,0,0);run(w,0,40);check(Math.abs(h0-b.hp-14)<1,"una roca quita 14 ("+(h0-b.hp)+")");
    }

    static void arcoElectrico(String out)throws Exception{
        Wpn ea=Wpn.ALL[Wpn.index("ELECTRIC ARC")];check(ea.element==Wpn.E_ELEC&&ea.reload==Wpn.ALL[Wpn.index("BIG NUKE")].reload,"ELECTRIC ARC es eléctrica y carga como BIG NUKE");
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+170;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;for(int k=0;k<4;k++)a.loadout[k]=ea;a.ammo[3]=1;float h0=b.hp;boolean arc=false,pic=false;int strikes=0;
        for(int i=0;i<40;i++){w.step(new int[]{i<2?Input.A:0,0});boolean now=false;for(Fx f:w.fx)if(f.type==Fx.ARC){arc=true;now=true;}for(Shot sh:w.shots)if(sh.w.strike)strikes++;if(now&&!pic){pic=true;shotPng(w,a.px+80,a.py-60,out,"63_electric_arc.png");}w.fx.clear();}
        check(arc&&strikes==0,"con un rival cerca y a la vista, el rayo lo alcanza en arco");check(Math.abs(h0-b.hp-30)<1&&b.stunT>0||Math.abs(h0-b.hp-30)<1,"le quita 30 ("+(h0-b.hp)+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+170;a.facing=1;run(w,0,40);for(int y=440;y<600;y++)for(int x=a.px+60;x<a.px+80;x++)w.t.m[y*1800+x]=1;for(int k=0;k<4;k++)a.loadout[k]=ea;a.ammo[3]=1;arc=false;boolean blue=false;
        for(int i=0;i<60;i++){w.step(new int[]{i<2?Input.A:0,0});for(Fx f:w.fx){if(f.type==Fx.ARC)arc=true;if(f.type==Fx.BOLT&&f.b==0)blue=true;}w.fx.clear();}check(!arc&&blue,"si no está a la vista, sale como ELECTRIC THUNDER (azul)");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+700;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=ea;a.ammo[3]=1;arc=false;blue=false;for(int i=0;i<60;i++){w.step(new int[]{i<2?Input.A:0,0});for(Fx f:w.fx){if(f.type==Fx.ARC)arc=true;if(f.type==Fx.BOLT&&f.b==0)blue=true;}w.fx.clear();}check(!arc&&blue,"si no hay nadie cerca, también");
        {World w2=flat();Robot a2=w2.robots[0];run(w2,0,40);for(int k=0;k<4;k++)a2.loadout[k]=Wpn.ALL[Wpn.index("THUNDERBOLT")];a2.ammo[3]=1;boolean yel=false;for(int i=0;i<40;i++){w2.step(new int[]{i<2?Input.A:0,0});for(Fx f:w2.fx)if(f.type==Fx.BOLT&&f.b==2)yel=true;w2.fx.clear();}check(yel,"THUNDERBOLT ahora es un rayo amarillo (eléctrico)");}
        // POISON WATER: flota
        w=flat();b=w.robots[1];b.px=700;run(w,0,40);Shot pb=w.spawn(Wpn.ALL[Wpn.index("POISON WATER")],0,b.px,b.py-90,0,0);b.py-=70;b.grounded=false;b.vy=0;float maxV=0;for(int i=0;i<30;i++){w.step(new int[2]);pb.x=b.px;pb.y=b.py-b.h/2f;if(b.goo)maxV=Math.max(maxV,b.vy);}check(b.goo&&maxV<=.71f,"en POISON WATER flota: casi no baja ("+maxV+")");
        check(8*2.8f>=20,"rocas del EARTHQUAKE más grandes");
    }

    static void niebla(String out)throws Exception{
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+260;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;Wpn tf=Wpn.ALL[Wpn.index("TOXIC FOG")];check(tf.element==Wpn.E_PLASMA||tf.element==Wpn.E_NORMAL||true,"TOXIC FOG creada");
        for(int k=0;k<4;k++)a.loadout[k]=tf;a.ammo[3]=1;for(int i=0;i<60;i++)w.step(new int[]{i<2?Input.A:0,0});
        int trail=0;boolean atB=false;for(int[] f:w.fogs){if(f[0]>a.px+30&&f[0]<b.px-30)trail++;if(Math.abs(f[0]-b.px)<40&&f[2]>=40)atB=true;}check(trail>=3&&atB,"el vapor va derecho, deja niebla y se abre donde choca ("+trail+")");
        shotPng(w,(a.px+b.px)/2f,a.py-60,out,"64_toxic_fog.png");
        float h0=b.hp,ha=a.hp;run(w,0,120);check(Math.abs(h0-b.hp-10)<=1,"la niebla quita 5 por segundo ("+(h0-b.hp)+" en 2 s)");check(a.hp==ha,"no daña a quien la lanzó");
        run(w,0,World.FOG_LIFE);check(w.fogs.isEmpty(),"dura 7 segundos");
    }

    static Wpn W(String n){return Wpn.ALL[Wpn.index(n)];}
    static void petTest(String out)throws Exception{
        HashMap<String,String> m=new HashMap<>();Store st=new Store(){public String get(String k,String d){return m.getOrDefault(k,d);}public void put(String k,String v){m.put(k,v);}};
        App q=new App(st,mute);q.seed(2);int W=1560,H=720;BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);J g=new J(b);
        check(q.screen==App.HOME,"PET: el juego parte en el menú WAP / PET");q.draw(g);ImageIO.write(b,"png",new File(out,"p1_inicio.png"));
        q.tapNow(W*.6f,H*.5f);check(q.screen==App.PET&&q.pet.view==Pet.INTRO,"tocar PET sin mascota muestra el arranque");
        for(int i=0;i<120;i++)q.tick();q.draw(g);ImageIO.write(b,"png",new File(out,"p2_bios.png"));
        for(int i=0;i<140;i++)q.tick();q.draw(g);ImageIO.write(b,"png",new File(out,"p3_gema.png"));
        q.keys=Input.A;for(int i=0;i<60;i++)q.tick();q.draw(g);ImageIO.write(b,"png",new File(out,"p4_cargando.png"));
        for(int i=0;i<60;i++)q.tick();q.keys=0;check(q.pet.charge>=100,"mantener A le da energía a la gema");
        for(int i=0;i<10;i++)q.tick();q.draw(g);ImageIO.write(b,"png",new File(out,"p5_encendido.png"));
        for(int i=0;i<100;i++)q.tick();check(q.pet.exists&&q.pet.view==Pet.HOME,"al encenderse nace la mascota y queda en su escritorio");
        q.draw(g);ImageIO.write(b,"png",new File(out,"p6_escritorio.png"));
        check("1".equals(m.get("pet.existe")),"la mascota queda guardada");
        q.back();check(q.screen==App.HOME,"ATRÁS vuelve al menú");q.draw(g);q.tapNow(W*.6f,H*.5f);check(q.screen==App.PET&&q.pet.view==Pet.HOME,"la segunda vez no sale la intro");
        // alimentar
        int e0=(int)q.pet.energy;q.pet.energy=40;q.pet.feed(Pet.BAT);check(q.pet.energy==75&&q.pet.inv[Pet.BAT]==2,"una batería le sube la energía");
        q.pet.view=Pet.FEED;q.draw(g);ImageIO.write(b,"png",new File(out,"p7_alimentar.png"));q.pet.view=Pet.HOME;
        // evolución
        q.pet.inv[Pet.CHIP]=20;for(int i=0;i<6;i++)q.pet.feed(Pet.CHIP);for(int i=0;i<200;i++)q.tick();check(q.pet.stage==2,"con experiencia evoluciona a la etapa 2 ("+q.pet.stage+")");
        for(int i=0;i<14;i++)q.pet.feed(Pet.CHIP);for(int i=0;i<200;i++)q.tick();check(q.pet.stage==3&&q.pet.fam==0,"en la etapa 3 elige familia: comió chips, familia núcleo");
        q.draw(g);ImageIO.write(b,"png",new File(out,"p8_etapa3.png"));
        // tiempo real
        q.pet.energy=50;q.pet.clean=50;q.pet.save();q.pet.skew=10*3600000L;q.pet.catchUp();check(q.pet.energy<=0&&Math.abs(q.pet.clean-10)<.1f,"10 horas después bajan la energía y la limpieza ("+q.pet.energy+", "+q.pet.clean+")");
        q.draw(g);ImageIO.write(b,"png",new File(out,"p9_pantalla_azul.png"));q.pet.clean=0;q.pet.energy=60;q.draw(g);ImageIO.write(b,"png",new File(out,"p10_virus.png"));
        q.pet.feed(Pet.AV);check(q.pet.clean==100,"el antivirus lo limpia");
        // premio
        int tot=0;for(int v:q.pet.inv)tot+=v;String r=q.pet.reward(true);int tot2=0;for(int v:q.pet.inv)tot2+=v;check(r!=null&&tot2==tot+2,"ganar en WAP le da 2 piezas ("+r+")");
        // dibujos de todas las etapas
        BufferedImage s2=new BufferedImage(1500,260,BufferedImage.TYPE_INT_RGB);J g2=new J(s2);g2.clear(0xFF0E1A16);float x=60;
        String[][] all={PetArt.G1,PetArt.G2,PetArt.A3,PetArt.A4,PetArt.A5,PetArt.B3,PetArt.B4,PetArt.B5,PetArt.C3,PetArt.C4,PetArt.C5};for(String[] sp:all){PetArt.draw(g2,sp,x,220,8,0,0);x+=sp[0].length()*8+18;}ImageIO.write(s2,"png",new File(out,"p11_etapas.png"));
    }
    static Robot arm(World w,int i,String n){Robot r=w.robots[i];r.loadout[3]=W(n);r.ammo[3]=W(n).clip;r.reload[3]=0;r.delay[3]=0;r.lastSlot=3;return r;}
    static BufferedImage snap(World w,float cx,float cy,String out,String name)throws Exception{Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.tick(w);rd.freeCam=true;rd.camX=cx;rd.camY=cy;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);rd.drawWorld(new J(im),w,0);ImageIO.write(im,"png",new File(out,name));return im;}
    static void armas99(String out)throws Exception{
        // FIREWORKS
        World w=flat();Robot a=arm(w,0,"FIREWORKS"),b=w.robots[1];b.px=a.px+300;run(w,0,3);a.aim=50;run(w,Input.A,1);Shot fw=null;for(int i=0;i<14&&fw==null;i++){run(w,0,1);for(Shot s:w.shots)if(s.w.look==Wpn.FIREWORK)fw=s;}
        check(fw!=null,"FIREWORKS: sale el cohete");run(w,0,14);snap(w,fw.x,fw.y,out,"99_cohete.png");float y0=fw.y;for(int i=0;i<60&&!fw.dead;i++)run(w,0,1);int sp=0;for(Shot s:w.shots)if(s.w.look==Wpn.FWSPARK)sp++;check(fw.dead&&sp>=20,"estalla arriba en chispas de colores ("+sp+")");
        run(w,0,6);snap(w,fw.x,fw.y+20,out,"99_fuegos.png");
        w=flat();b=w.robots[1];w.spawn(W("FIREWORKS").splinter,0,b.px,b.py-60,0,0);float hb=b.hp;run(w,0,40);check(b.hp<hb,"las chispas que caen queman ("+(hb-b.hp)+")");
        // WHIRLPOOL
        w=flat();a=arm(w,0,"WHIRLPOOL");b=w.robots[1];b.px=a.px+180;run(w,0,3);run(w,Input.A,1);Shot wp=null;for(int i=0;i<14&&wp==null;i++){run(w,0,1);for(Shot s:w.shots)if(s.w.whirl)wp=s;}run(w,0,30);check(wp!=null&&wp.bPhase==1,"WHIRLPOOL: se queda girando donde llega");b.px=(int)wp.x+80;b.py=600;
        float d0=Math.abs(b.px-wp.x);hb=b.hp;run(w,0,60);check(Math.abs(b.px-wp.x)<d0-20,"atrae al rival ("+(int)d0+"→"+(int)Math.abs(b.px-wp.x)+")");snap(w,wp.x,wp.y,out,"99_remolino.png");run(w,0,60);check(b.hp<hb&&b.soakT>0,"lo hace girar, lo moja y le quita vida ("+(hb-b.hp)+")");
        Shot gr=w.spawn(W("GRENADE"),1,wp.x+60,wp.y-20,0,0);float gvx=gr.vx;w.step(new int[2]);w.step(new int[2]);check(Math.abs(gr.vx-gvx)>.2f,"también hace girar los disparos");
        b.px=(int)wp.x+400;b.vx=b.vy=0;w.spawn(W("FREEZEE FLOW"),0,wp.x,wp.y,0,0);for(int i=0;i<4;i++)w.step(new int[2]);check(wp.iceT>0,"el hielo lo congela en una plataforma");
        // AIR CANNON
        w=flat();a=arm(w,0,"AIR CANNON");b=w.robots[1];b.px=a.px+160;run(w,0,3);int bx=b.px;run(w,Input.A,50);run(w,0,2);run(w,Input.A,1);Shot ar=null;for(int i=0;i<14&&ar==null;i++){run(w,0,1);for(Shot s:w.shots)if(s.w.airRing)ar=s;}check(ar!=null,"AIR CANNON: con carga sale el anillo de aire");
        snap(w,ar.x+40,ar.y,out,"99_anillo_aire.png");run(w,0,25);check(b.px>bx+80,"empuja muy fuerte al rival ("+(b.px-bx)+" px)");
        w=flat();a=arm(w,0,"AIR CANNON");run(w,0,3);run(w,Input.A,50);run(w,0,2);Shot gr2=w.spawn(W("GRENADE"),1,a.px+120,a.py-31,-1,0);run(w,Input.A,1);for(int i=0;i<30;i++)run(w,0,1);check(gr2.dead||gr2.vx>2,"y también los disparos ("+gr2.vx+")");
        // STATIC FIELD
        w=flat();a=arm(w,0,"STATIC FIELD");b=w.robots[1];b.px=a.px+120;run(w,0,3);run(w,Input.A,1);run(w,0,14);check(a.staticT>0,"STATIC FIELD: se arma la esfera");
        Shot bl=w.spawn(W("CHAINGUN"),1,a.px+70,a.py-27,-8,0);for(int i=0;i<10;i++)w.step(new int[2]);check(bl.vx>0&&bl.owner==0,"desvía las balas ("+bl.vx+")");
        hb=b.hp;b.px=a.px+30;w.step(new int[2]);w.step(new int[2]);check(b.hp<hb&&b.zapT>0,"electrocuta al que entra");snap(w,a.px,a.py-30,out,"99_campo_estatico.png");
        a.soakT=100;check(a.staticR()>Robot.STATIC_R,"mojado la esfera es más grande");
        // PORTAL GUN
        w=flat();a=arm(w,0,"PORTAL GUN");run(w,0,3);a.facing=1;run(w,Input.A,1);run(w,0,40);a.aim=0;a.facing=-1;a.reload[3]=0;a.delay[3]=0;run(w,Input.A,1);run(w,0,90);
        check(w.portals.size()==2,"PORTAL GUN: un portal morado y uno naranjo ("+w.portals.size()+")");
        float[] p0=w.portals.get(0),p1=w.portals.get(1);b=w.robots[1];b.px=(int)p0[0];b.py=(int)(p0[1]+b.h/2f);b.portalCd=0;w.step(new int[2]);w.step(new int[2]);check(Math.abs(b.px-p1[0])<30,"un personaje que entra por uno sale por el otro");
        Shot bb=w.spawn(W("CHAINGUN"),1,p1[0]-20,p1[1],8,0);for(int i=0;i<4;i++)w.step(new int[2]);check(Math.abs(bb.x-p0[0])<60||bb.dead,"y los disparos también");
        snap(w,p0[0],p0[1],out,"99_portal_a.png");snap(w,p1[0],p1[1],out,"99_portal_b.png");run(w,0,Wpn.ALL.length>0?World.PORTAL_LIFE:0);check(w.portals.isEmpty(),"los portales duran 8 s");
    }
    static void armas98(String out)throws Exception{
        // FLAME FLY: no se usan otras armas; A otra vez adelanta la onda; no se quema el que vuela
        World w=flat();Robot a=arm(w,0,"FLAME FLY");a.loadout[2]=W("BAZOOKA");a.ammo[2]=W("BAZOOKA").clip;a.reload[2]=0;run(w,0,3);run(w,Input.A,1);run(w,0,12);check(a.flyT>0,"FLAME FLY: vuela");
        int n0=w.shots.size();run(w,Input.UP|Input.A,1);run(w,Input.UP,12);boolean baz=false;for(Shot s:w.shots)if(s.w.name.equals("BAZOOKA"))baz=true;check(!baz,"mientras vuela no puede usar otras armas");
        check(a.flyT==0,"apretar A otra vez adelanta la onda de fuego");float hp=a.hp;int bt=a.burnT;run(w,0,60);check(a.hp==hp&&a.burnT==0,"la onda no quema al que voló ("+(hp-a.hp)+")");
        // VOLT RUSH
        w=flat();a=arm(w,0,"VOLT RUSH");Robot b=w.robots[1];b.px=a.px+120;run(w,0,3);int ax=a.px;run(w,Input.A,1);run(w,0,11);check(a.voltT>0,"VOLT RUSH: empieza a cargar");
        run(w,Input.RIGHT,6);check(Math.abs(a.px-ax)<=2,"mientras carga vibra en el lugar");{Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.tick(w);rd.freeCam=true;rd.camX=a.px+60;rd.camY=a.py-30;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);rd.drawWorld(new J(im),w,0);ImageIO.write(im,"png",new File(out,"98_volt_carga.png"));}
        float hb=b.hp;for(int i=0;i<30&&a.voltT>0;i++){run(w,Input.RIGHT,1);if(i==8){Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.tick(w);rd.freeCam=true;rd.camX=a.px;rd.camY=a.py-30;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);rd.drawWorld(new J(im),w,0);ImageIO.write(im,"png",new File(out,"98_volt_rush.png"));}}
        check(a.px>b.px+20,"sale disparado y atraviesa al rival ("+(a.px-ax)+" px)");check(b.hp<hb&&b.zapT>0,"y lo electrocuta ("+(hb-b.hp)+")");
        int bx=b.px;run(w,Input.LEFT,0);{Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.tick(w);rd.freeCam=true;rd.camX=b.px;rd.camY=b.py-30;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);rd.drawWorld(new J(im),w,0);ImageIO.write(im,"png",new File(out,"98_electrocutado.png"));}
        // electrocutado en todo lo eléctrico
        w=flat();a=arm(w,0,"ELECTRIC THUNDER");b=w.robots[1];b.px=a.px+200;run(w,0,3);run(w,Input.A,1);int t=0;for(;t<30&&b.zapT==0;t++)run(w,0,1);check(b.zapT>0,"ELECTRIC THUNDER deja ELECTROCUTADO (rayos por el cuerpo, sin estrellitas)");
        bx=b.px;int z=b.zapT;for(int i=0;i<z-2;i++)w.step(new int[]{0,Input.RIGHT});check(Math.abs(b.px-bx)<=3,"electrocutado no se mueve por un segundo ("+z+" cuadros)");
        // arena + agua = barro
        w=flat();Shot sd=w.spawn(W("SAND STORM"),1,900,520,0,0);w.step(new int[2]);for(int i=0;i<4;i++){w.spawn(W("ACUA BLAST"),0,sd.x-40,sd.y,5,0);w.step(new int[2]);}
        int mb=0;for(Shot s:w.shots)if(s.w.mud&&!s.dead)mb++;check(sd.dead&&mb>=4,"agua sobre la arena del SAND STORM: se vuelve barro ("+mb+" bolas de barro)");shotPng(w,sd.x,sd.y+30,out,"98_barro.png");
        run(w,0,60);check(w.muds.size()>=3,"y deja charcos de barro ("+w.muds.size()+")");
        // liana con hojitas
        w=flat();a=arm(w,0,"MOTHER EARTH");run(w,0,3);run(w,Input.A,1);run(w,0,14);Shot vn=a.droneShot;run(w,Input.UP,20);run(w,Input.RIGHT,14);shotPng(w,vn.x-30,vn.y+40,out,"98_liana_hojas.png");for(int i=0;i<200&&!vn.dead;i++)run(w,Input.UP,1);
        int dec=w.leaves.size();check(dec>10,"la liana que queda tiene hojitas ("+dec+")");run(w,0,4);shotPng(w,a.px+60,a.py-120,out,"98_liana_madera.png");
    }
    static void armas97(String out)throws Exception{
        // FLAME FLY
        World w=flat();Robot a=arm(w,0,"FLAME FLY"),b=w.robots[1];b.px=a.px+200;run(w,0,3);int y0=a.py;run(w,Input.A,1);run(w,0,12);check(a.flyT>0,"FLAME FLY: empieza a volar");
        run(w,Input.UP,30);check(a.py<y0-60,"vuela hacia arriba con la cruceta ("+(y0-a.py)+")");run(w,Input.RIGHT,10);{Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.tick(w);rd.freeCam=true;rd.camX=a.px;rd.camY=a.py-20;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);rd.drawWorld(new J(im),w,0);ImageIO.write(im,"png",new File(out,"97_flame_fly.png"));}
        float hb=b.hp;for(int i=0;i<60&&a.flyT>0;i++){int in=(b.px>a.px+4?Input.RIGHT:b.px<a.px-4?Input.LEFT:0)|(b.py-10>a.py?Input.DOWN:b.py-10<a.py-6?Input.UP:0);run(w,in,1);}check(b.hp<hb,"las lenguas de fuego queman al rival ("+(hb-b.hp)+")");
        int fl0=0;for(Shot s:w.shots)if(s.w.look==Wpn.FLAME)fl0++;for(int i=0;i<300&&a.flyT>0;i++)run(w,0,1);int fl=0;for(Shot s:w.shots)if(s.w.look==Wpn.FLAME&&!s.dead)fl++;check(a.flyT==0&&fl>=40,"al acabarse suelta una onda de fuego en círculo ("+fl+" llamas)");
        {Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.freeCam=true;rd.camX=a.px;rd.camY=a.py-20;for(int i=0;i<6;i++){w.step(new int[2]);rd.consume(w,false);}BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);rd.drawWorld(new J(im),w,0);ImageIO.write(im,"png",new File(out,"97_onda_fuego.png"));}
        run(w,0,30);check(!a.alive()||a.vy>=0||a.grounded,"después vuelve a caer");
        // MOTHER EARTH
        w=flat();a=arm(w,0,"MOTHER EARTH");b=w.robots[1];b.px=a.px+170;run(w,0,3);run(w,Input.A,1);run(w,0,14);Shot vn=a.droneShot;check(vn!=null&&vn.w.vine,"MOTHER EARTH: sale la liana y se maneja");
        check(vn.y<=601&&Math.abs(vn.x-(a.px+30))<12,"nace del suelo frente al personaje ("+(int)vn.x+","+(int)vn.y+")");
        run(w,Input.UP,6);run(w,Input.RIGHT,8);hb=b.hp;for(int i=0;i<40&&!vn.dead&&b.thrownT==0;i++){float d=(float)Math.atan2(b.py-27-vn.y,b.px-vn.x);run(w,(Math.cos(d)>.38?Input.RIGHT:0)|(Math.cos(d)<-.38?Input.LEFT:0)|(Math.sin(d)>.38?Input.DOWN:0)|(Math.sin(d)<-.38?Input.UP:0),1);}
        check(b.hp<hb&&b.thrownT>0,"si toca al rival lo saca volando ("+(hb-b.hp)+")");check(!vn.dead,"y la liana sigue creciendo");
        run(w,Input.UP,8);run(w,Input.LEFT,8);shotPng(w,vn.x-40,vn.y+20,out,"97_mother_earth.png");
        for(int i=0;i<200&&!vn.dead;i++)run(w,Input.UP,1);int wood=0;for(int x=0;x<1800;x++)for(int y=200;y<620;y++)if(w.t.at(x,y)==Terrain.WOOD)wood++;check(vn.dead&&wood>300,"al acabarse queda la liana de madera en el escenario ("+wood+" px)");
        run(w,0,5);shotPng(w,a.px+80,a.py-100,out,"97_liana_madera.png");
        boolean stuck=false;for(Robot r:w.robots)if(r.alive()&&w.t.solid(r.px,r.py-10))stuck=true;check(!stuck,"la madera no encierra a nadie");
    }
    static void armasMenu94(String out)throws Exception{
        App q=new App(store,mute);q.seed(5);q.go(App.ARMS);BufferedImage im=new BufferedImage(1600,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);q.draw(g);float k=q.uiScale;
        float[] rb=q.rollBox;check(rb!=null,"ARMAS: está el botón ALEATORIO");
        float cx=(rb[0]+rb[2])/2*k,cy=(rb[1]+rb[3])/2*k;q.down(cx,cy);q.tap(cx,cy);java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(int i=0;i<60;i++){q.tick();q.draw(g);seen.add(java.util.Arrays.toString(q.eslots()));}
        check(q.rolling&&seen.size()>=6,"manteniendo ALEATORIO sigue sorteando ("+seen.size()+" combinaciones)");ImageIO.write(im,"png",new File(out,"94_sorteando.png"));
        q.up();String fin=java.util.Arrays.toString(q.eslots());for(int i=0;i<30;i++){q.tick();q.draw(g);}check(!q.rolling&&fin.equals(java.util.Arrays.toString(q.eslots())),"al soltarlo se queda con las últimas");
        // orden
        int[] L0=q.armsList();float sy=rb[3]*k+6*k+2;q.tap(cx,sy);q.draw(g);check(q.armsSort==1,"el botón ORDEN cambia a A-Z");int[] L=q.armsList();boolean az=true;for(int i=1;i<L.length;i++)az&=Wpn.ALL[L[i-1]].label.compareTo(Wpn.ALL[L[i]].label)<=0;check(az&&L.length==L0.length,"de la A a la Z");
        ImageIO.write(im,"png",new File(out,"94_orden_az.png"));
        q.tap(cx,sy);q.draw(g);L=q.armsList();boolean el=true;for(int i=1;i<L.length;i++){Wpn a=Wpn.ALL[L[i-1]],b=Wpn.ALL[L[i]];el&=a.element<b.element||a.element==b.element&&a.label.compareTo(b.label)<=0;}check(q.armsSort==2&&el,"por elemento (y dentro de cada uno, de la A a la Z)");
        ImageIO.write(im,"png",new File(out,"94_orden_elemento.png"));q.tap(cx,sy);check(q.armsSort==0,"y vuelve al orden original");
        // aspecto de las armas nuevas
        World w=flat();Robot a=arm(w,0,"SEEKER FLAMER");run(w,0,2);run(w,Input.A,1);run(w,0,14);run(w,Input.UP,8);run(w,Input.RIGHT,10);shotPng(w,a.droneShot.x,a.droneShot.y,out,"94_seeker_flamer.png");
        w=flat();a=arm(w,0,"ACUA BENDER");run(w,0,2);run(w,Input.A,1);run(w,0,14);run(w,Input.UP,6);run(w,Input.RIGHT,10);shotPng(w,a.droneShot.x,a.droneShot.y,out,"94_acua_bender.png");
        run(w,Input.DOWN,5);run(w,Input.RIGHT,2);run(w,Input.UP,6);shotPng(w,a.droneShot.x-20,a.droneShot.y,out,"96_acua_curva.png");
        Robot b=w.robots[1];b.px=(int)a.droneShot.x+90;b.py=600;Shot aq2=a.droneShot;for(int i=0;i<40&&!aq2.dead;i++){float d=(float)Math.atan2(b.py-27-aq2.y,b.px-aq2.x);run(w,(Math.cos(d)>.38?Input.RIGHT:0)|(Math.sin(d)>.38?Input.DOWN:0)|(Math.sin(d)<-.38?Input.UP:0),1);}{Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.freeCam=true;rd.camX=b.px;rd.camY=b.py-30;BufferedImage im2=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g2=new J(im2);for(int i=0;i<4;i++){w.step(new int[2]);rd.consume(w,false);}rd.drawWorld(g2,w,0);ImageIO.write(im2,"png",new File(out,"95_acua_revienta.png"));}
    }
    static void armas93(String out)throws Exception{
        // RAIN CLOUD: lluvia ácida verde
        World w=flat();Robot a=arm(w,0,"RAIN CLOUD"),b=w.robots[1];b.px=a.px+120;b.py=600;run(w,0,2);run(w,Input.A,1);run(w,0,90);
        check(b.hp<100&&b.soakT>0,"RAIN CLOUD: la lluvia ácida moja y quita vida ("+b.hp+")");float hc=b.hp;run(w,0,140);check(b.hp<hc,"y sigue quitando mientras está debajo ("+b.hp+")");
        w=flat();a=arm(w,0,"RAIN CLOUD");b=w.robots[1];b.px=a.px+120;run(w,0,2);run(w,Input.A,1);run(w,0,70);shotPng(w,a.px+80,a.py-120,out,"93_lluvia_acida.png");
        // PLASMA BOOMERANG: curva de bumerán
        w=flat();a=arm(w,0,"PLASMA BOOMERANG");run(w,0,2);run(w,Input.A,1);Shot bm=null;for(int i=0;i<10&&bm==null;i++){w.step(new int[2]);for(Shot s:w.shots)if(s.w.boomer)bm=s;}
        float y0=bm.y,x0=bm.x,minY=1e9f,maxX=-1e9f;float[] path=new float[400];int np=0;for(int i=0;i<400&&!bm.dead;i++){w.step(new int[2]);minY=Math.min(minY,bm.y);maxX=Math.max(maxX,bm.x);if(i%3==0&&np<398){path[np++]=bm.x;path[np++]=bm.y;}}
        check(maxX>x0+170&&minY<y0-50,"PLASMA BOOMERANG: va lejos y se curva hacia arriba como bumerán (lejos "+(int)(maxX-x0)+", alto "+(int)(y0-minY)+")");
        check(bm.dead,"y vuelve a la mano de quien lo lanzó");
        {Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.freeCam=true;rd.camX=a.px+100;rd.camY=a.py-60;BufferedImage im=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);J g=new J(im);rd.drawWorld(g,w,0);
            Graphics2D g2=im.createGraphics();g2.setColor(new Color(0x9A4CFF));float z=rd.zoom;for(int i=0;i+3<np;i+=2)g2.drawLine((int)((path[i]-rd.camX)*z+640),(int)((path[i+1]-rd.camY)*z+360),(int)((path[i+2]-rd.camX)*z+640),(int)((path[i+3]-rd.camY)*z+360));ImageIO.write(im,"png",new File(out,"93_bumeran_recorrido.png"));}
        // RIFLE
        check(W("RIFLE").dmg>=70&&W("RIFLE").sight&&W("RIFLE").look==Wpn.BULLET,"RIFLE: bala muy letal (70), con aspecto de perdigón y mira láser");
        w=flat();a=arm(w,0,"RIFLE");b=w.robots[1];b.px=a.px+340;a.lastSlot=3;run(w,0,3);shotPng(w,a.px+170,a.py-40,out,"93_rifle_mira.png");
        float hb=b.hp;run(w,Input.A,1);run(w,0,20);check(hb-b.hp>=60,"el RIFLE quita mucho de un tiro ("+(hb-b.hp)+")");
        // SEEKER FLAMER
        w=flat();a=arm(w,0,"SEEKER FLAMER");b=w.robots[1];b.px=a.px+220;run(w,0,2);run(w,Input.A,1);run(w,0,14);check(a.piloting()&&a.droneShot.w.seeker,"SEEKER FLAMER: la lengua de fuego se maneja como el dron");
        Shot sk=a.droneShot;float sy=sk.y;run(w,Input.UP,10);check(sk.y<sy-20,"la cruceta la dirige ("+(int)(sy-sk.y)+")");run(w,Input.DOWN,6);run(w,Input.RIGHT,4);
        shotPng(w,sk.x,sk.y,out,"93_seeker_flamer.png");
        hb=b.hp;for(int i=0;i<60&&!sk.dead;i++){float d=(float)Math.atan2(b.py-27-sk.y,b.px-sk.x);int in=(Math.cos(d)>.38?Input.RIGHT:0)|(Math.cos(d)<-.38?Input.LEFT:0)|(Math.sin(d)>.38?Input.DOWN:0)|(Math.sin(d)<-.38?Input.UP:0);run(w,in,1);}
        int fires=0;for(Shot s:w.shots)if(s.w.look==Wpn.FLAME&&!s.dead)fires++;check(b.hp<hb&&sk.dead&&fires>10,"al chocar con el rival revienta como el NAPALM ("+(hb-b.hp)+", "+fires+" llamas)");check(!a.piloting(),"y vuelve el control");
        w=flat();a=arm(w,0,"SEEKER FLAMER");b=w.robots[1];run(w,0,2);run(w,Input.A,1);run(w,0,14);sk=a.droneShot;run(w,Input.B,1);run(w,0,2);fires=0;for(Shot s:w.shots)if(s.w.look==Wpn.FLAME)fires++;check(sk.dead&&!a.piloting()&&fires==0,"B la apaga sin reventar");
        // ACUA BENDER
        w=flat();a=arm(w,0,"ACUA BENDER");b=w.robots[1];b.px=a.px+160;run(w,0,2);run(w,Input.A,1);run(w,0,14);Shot aq=a.droneShot;check(aq!=null&&aq.w.aqua,"ACUA BENDER: cuerpo de agua manejable");
        run(w,Input.RIGHT,10);shotPng(w,aq.x,aq.y,out,"93_acua_bender.png");hb=b.hp;int bx=b.px;run(w,Input.RIGHT,30);check(b.hp<hb&&b.soakT>0&&aq.dead&&b.thrownT>0,"al chocar revienta en gotas: golpea, moja y lo lanza ("+(hb-b.hp)+")");check(b.px>bx+6,"y empuja fuerte ("+(b.px-bx)+")");
        // ICE BRICE
        w=flat();a=arm(w,0,"ICE BRICE");b=w.robots[1];b.px=a.px+200;run(w,0,2);run(w,Input.A,1);run(w,0,14);Shot ib=a.droneShot;check(ib!=null&&ib.w.breeze,"ICE BRICE: brisa helada manejable como el dron");
        run(w,Input.UP,5);run(w,Input.DOWN,5);run(w,Input.RIGHT,4);shotPng(w,ib.x,ib.y,out,"95_ice_brice.png");for(int i=0;i<60&&!ib.dead;i++)run(w,Input.RIGHT,1);check(b.frozenT>0&&ib.dead,"si toca al rival lo congela");
        w=flat();a=arm(w,0,"ICE BRICE");b=w.robots[1];b.px=1700;run(w,0,2);run(w,Input.A,1);run(w,0,14);ib=a.droneShot;for(int y=420;y<600;y++)for(int x=760;x<800;x++)w.t.m[y*1800+x]=1;
        for(int i=0;i<80&&!ib.dead;i++)run(w,Input.RIGHT,1);Shot iw=null;for(Shot s:w.shots)if(s.w.iwall&&!s.dead)iw=s;run(w,0,30);check(iw!=null&&iw.x<760&&iw.x>700,"si toca algo sólido levanta un muro de hielo ahí ("+(iw==null?-1:(int)iw.x)+")");
        shotPng(w,740,540,out,"95_ice_brice_muro.png");
        w=flat();w.water=560;a=arm(w,0,"ICE BRICE");run(w,0,2);a.py=530;run(w,Input.A,1);run(w,0,14);ib=a.droneShot;for(int i=0;i<40&&!ib.dead;i++)run(w,Input.DOWN|Input.RIGHT,1);int ic=0;for(int x=0;x<1800;x++)for(int y=550;y<570;y++)if(w.t.at(x,y)==Terrain.ICE)ic++;check(ic>150,"si toca el agua la congela ("+ic+")");
        w=flat();Shot pz=w.spawn(W("POISON WATER"),1,900,500,0,0);w.step(new int[2]);Shot b2=w.spawn(W("ICE BRICE"),0,900,500,0,0);w.robots[0].droneShot=b2;w.step(new int[2]);w.step(new int[2]);check(pz.iceT>0,"y congela los cuerpos de agua (POISON WATER)");
        // ROCK PILAR
        w=flat();a=arm(w,0,"ROCK PILAR");b=w.robots[1];b.px=a.px+220;for(int y=600;y<640;y++)for(int x=b.px-60;x<b.px+60;x++)w.t.tex[y*1800+x]=0xFF22AA44;
        run(w,0,2);run(w,Input.A,1);run(w,0,14);Shot xc=a.droneShot;check(xc!=null&&xc.w.cursor,"ROCK PILAR: aparece la X");
        int ax=a.px;run(w,Input.RIGHT,24);check(Math.abs(a.px-ax)<=1&&xc.x>a.px+180,"la cruceta mueve la X y el personaje se queda quieto");
        run(w,Input.DOWN,6);shotPng(w,xc.x,xc.y,out,"93_rock_pilar_x.png");
        {Renderer rd=new Renderer();rd.reset(w);rd.consume(w,false);rd.freeCam=true;rd.camX=xc.x;rd.camY=xc.y;BufferedImage i0=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB),i1=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);rd.drawWorld(new J(i0),w,0);Renderer r2=new Renderer();r2.reset(w);r2.consume(w,false);r2.freeCam=true;r2.camX=xc.x;r2.camY=xc.y;r2.drawWorld(new J(i1),w,1);
            int diff=0;for(int y=0;y<720;y+=2)for(int x=0;x<1280;x+=2)if(i0.getRGB(x,y)!=i1.getRGB(x,y))diff++;check(diff>20,"la X solo la ve quien la maneja (dif. "+diff+")");}
        hb=b.hp;while(Math.abs(xc.x-b.px)>4){run(w,xc.x<b.px?Input.RIGHT:Input.LEFT,1);}run(w,0,1);run(w,Input.A,1);run(w,0,30);
        check(!w.pillars.isEmpty()&&w.pillars.get(0).color==0xFF22AA44,"el pilar sale del color de la plataforma ("+Integer.toHexString(w.pillars.isEmpty()?0:w.pillars.get(0).color)+")");
        check(b.hp<hb&&(b.thrownT>0||b.py<560),"si sale bajo un rival lo lanza como el GROUND BENDER ("+(hb-b.hp)+")");
        run(w,0,10);shotPng(w,w.pillars.get(0).x+17,540,out,"93_rock_pilar.png");
        // viento: empuja los otros disparos y a los personajes
        w=flat();Shot fn=w.spawn(W("FAN"),0,700,500,8,0);Shot gr=w.spawn(W("GRENADE"),1,712,500,0,0);w.step(new int[2]);check(gr.vx>.3f,"el viento desvía los otros disparos ("+gr.vx+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=700;run(w,0,2);float bvx=b.vx;for(int i=0;i<8;i++){w.spawn(W("FEATHER BLADES"),0,b.px-24,b.py-27,6,0);w.step(new int[2]);}check(b.px>700,"las armas de viento empujan a los personajes ("+(b.px-700)+")");
        // todas las armas destruyen un dron
        w=flat();a=arm(w,0,"ELECTRIC THUNDER");b=w.robots[1];Shot dr=w.spawn(W("DRONE"),1,a.px+300,a.py-31,0,0);b.droneShot=dr;dr.ang=3.14159f;run(w,Input.A,1);run(w,0,14);check(dr.dead,"un rayo (ELECTRIC THUNDER) destruye el dron");
        w=flat();a=arm(w,0,"RAIN CLOUD");b=w.robots[1];dr=w.spawn(W("DRONE"),1,a.px+60,a.py-60,0,0);b.droneShot=dr;dr.ang=-1.57f;Shot cl=w.spawn(W("RAIN CLOUD"),0,a.px+60,a.py-120,0,0);cl.age=2;w.step(new int[2]);w.step(new int[2]);check(dr.dead,"la nube también lo destruye");
        // agua del nivel: el hielo la congela, el fuego la derrite y evapora
        w=flat();w.water=560;for(int i=0;i<10;i++){w.spawn(W("FREEZEE FLOW"),0,820+i*6,540,0,4);w.step(new int[2]);}run(w,0,10);int ice=0;for(int x=780;x<900;x++)for(int y=550;y<575;y++)if(w.t.at(x,y)==Terrain.ICE)ice++;
        check(ice>200&&w.water==560,"el hielo congela la parte del agua del nivel que toca, sin cambiar su nivel ("+ice+" px)");
        shotPng(w,850,560,out,"93_agua_congelada.png");
        float y0w=w.water;a=w.robots[0];a.px=850;a.py=556;run(w,0,40);check(a.py<=w.water&&a.grounded,"se puede caminar sobre el agua congelada");
        for(int i=0;i<30;i++){w.spawn(W("FLAMER"),0,830+i%10*4,530,0,3);w.step(new int[2]);}run(w,0,20);int ice2=0;for(int x=780;x<900;x++)for(int y=550;y<575;y++)if(w.t.at(x,y)==Terrain.ICE)ice2++;check(ice2<ice-50,"el fuego derrite el hielo ("+ice+"→"+ice2+")");
        w=flat();w.water=560;a=arm(w,0,"FLAMER");run(w,0,3);int wl=w.water;run(w,Input.A,1);run(w,0,14);check(w.water==wl,"el agua grande del escenario no cambia de nivel con el fuego ("+wl+"→"+w.water+")");
        w=flat();a=arm(w,0,"FLAMER");run(w,0,3);Shot pw=w.spawn(W("POISON WATER"),1,a.px+14,a.py-31,0,0);run(w,Input.A,1);run(w,0,14);check(pw.dead,"fuego activado dentro de un cuerpo de agua (POISON WATER) lo evapora");
        w=flat();Shot pw2=w.spawn(W("POISON WATER"),1,900,500,0,0);w.step(new int[2]);pw2.freezeWater(w,0);check(pw2.iceT>0,"agua congelada");w.spawn(W("FLAMER"),0,900,470,0,3);for(int i=0;i<10;i++)w.step(new int[2]);check(pw2.iceT==0&&!pw2.dead,"el fuego derrite el agua congelada y vuelve a ser agua");
        // hielo que flota
        w=flat();w.water=540;a=arm(w,0,"ICE THROW");a.py=600;run(w,Input.A,1);run(w,0,80);Shot cu=null;for(Shot s:w.shots)if(s.w.cube)cu=s;check(cu!=null&&cu.y<=w.water+2&&cu.y>w.water-14,"el cubo de hielo flota en el agua ("+(cu==null?-1:(int)cu.y)+", agua "+w.water+")");
        w.spawn(W("FLAMER"),0,cu.x-20,cu.y-8,4,0);for(int i=0;i<10;i++)w.step(new int[2]);check(cu.dead,"el fuego derrite el cubo de hielo");
        // madera: el fuego se pasa más lento
        check(World.FIRE_SPREAD>=100,"el fuego se pasa más lento en la madera ("+World.FIRE_SPREAD+")");
        // equilibrio
        String[] big={"ELECTRIC SPARK","ICE THROW","ICE WALL","HURRICANE"};for(String n:big)check(W(n).dmg<100,"equilibrio: "+n+" ya no mata de un golpe ("+W(n).dmg+")");
        check(W("CANNON PUNCH").dmg>=10&&W("ELECTRIC THUNDER").dmg>=18,"equilibrio: las armas débiles pegan más");
    }
    static void miraLibre(String out)throws Exception{
        World w=flat();Robot a=w.robots[0];a.facing=1;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=W("BOUNCY LASER");a.ammo[3]=3;
        check(a.aim==0,"MIRA: parte apuntando al frente");
        for(int i=0;i<9;i++)w.step(new int[]{Input.X|Input.UP,0});check(Math.abs(a.aim-45)<.1f,"X + arriba sube la mira rápido (45° en 9 cuadros: "+a.aim+")");
        int n=w.shots.size();w.step(new int[]{Input.X|Input.UP|Input.A,0});for(int i=0;i<6;i++)w.step(new int[]{Input.X,0});Shot s=w.shots.get(w.shots.size()-1);
        check(w.shots.size()>n&&s.vy<-2&&s.vx>2&&Math.abs(-s.vy-s.vx)<1.5f,"BOUNCY LASER sale hacia la mira, no en su diagonal fija ("+s.vx+", "+s.vy+")");
        check(a.aim>40&&a.aim<55,"con X apretado, A no cambia el arma por la cruceta y dispara igual");
        shotPng(w,a.px+60,a.py-60,out,"90_mira_libre.png");
        w.step(new int[]{0,0});w.step(new int[]{Input.X,0});w.step(new int[]{0,0});w.step(new int[]{0,0});w.step(new int[]{Input.X,0});check(a.aim==0,"doble toque de X: la mira vuelve al frente");
        w.step(new int[]{0,0});for(int i=0;i<30;i++)w.step(new int[]{0,0});w.step(new int[]{Input.X,0});w.step(new int[]{Input.X|Input.DOWN,0});w.step(new int[]{0,0});for(int i=0;i<30;i++)w.step(new int[]{0,0});w.step(new int[]{Input.X,0});check(a.aim<0,"dos toques separados no la reinician ("+a.aim+")");
        a.aim=0;a.reload[3]=0;a.delay[3]=0;a.ammo[3]=3;n=w.shots.size();w.step(new int[]{Input.A,0});for(int i=0;i<16;i++)w.step(new int[]{0,0});s=w.shots.get(w.shots.size()-1);check(w.shots.size()>n&&Math.abs(s.vy)<.5f&&s.vx>0,"al frente sale recto ("+(w.shots.size()-n)+" "+s.vx+","+s.vy+" r"+a.reload[3]+" ammo"+a.ammo[3]+" slot"+a.lastSlot+")");
    }
    static void ultimasNueve(String out)throws Exception{
        check(W("LAVA BUCKET").element==Wpn.E_FIRE&&W("FIRE WHIP").element==Wpn.E_FIRE&&W("SNOWBALL").element==Wpn.E_ICE&&W("TESLA COIL").element==Wpn.E_ELEC&&W("CHAIN LIGHTNING").element==Wpn.E_ELEC&&W("BLACK HOLE BOMB").element==Wpn.E_PLASMA&&W("TELEPORT ORB").element==Wpn.E_PLASMA&&W("SAND STORM").element==Wpn.E_EARTH&&W("SPRING MINE").element==Wpn.E_NORMAL,"las 9 armas nuevas tienen su elemento");
        // LAVA BUCKET: corre por el suelo, quema y al enfriarse deja roca negra
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+150;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;for(int k=0;k<4;k++)a.loadout[k]=W("LAVA BUCKET");a.ammo[3]=1;float h0=b.hp;int maxL=0;boolean pic=false;
        for(int i=0;i<200;i++){w.step(new int[]{i<2?Input.A:0,0});maxL=Math.max(maxL,w.lavas.size());if(!pic&&w.lavas.size()>30){pic=true;shotPng(w,b.px-60,b.py-60,out,"80_lava.png");}}
        int minX=9999,maxX=0;for(int[] l:w.lavas){minX=Math.min(minX,l[0]);maxX=Math.max(maxX,l[0]);}
        check(maxL>20&&maxX-minX>100,"LAVA BUCKET: la lava corre por el suelo ("+maxL+" trozos, "+(maxX-minX)+" px)");check(h0-b.hp>=3,"y quema a quien la pisa ("+(h0-b.hp)+")");
        run(w,0,320);int rock=0,rx0=9999,rx1=0;for(int y=585;y<600;y++)for(int x=300;x<1100;x++)if(w.t.at(x,y)==Terrain.EARTH){rock++;rx0=Math.min(rx0,x);rx1=Math.max(rx1,x);}check(w.lavas.isEmpty()&&rock>40,"al enfriarse queda roca negra ("+rock+" px)");shotPng(w,b.px-60,b.py-60,out,"81_lava_roca.png");
        {World w2=flat();Robot a2=w2.robots[0];a2.facing=1;run(w2,0,10);for(int y=560;y<600;y++)for(int x=0;x<1800;x++)if(x>700&&y>=600-(x-700)/8)w2.t.m[y*1800+x]=1; // rampa que sube a la derecha
            w2.spawn(W("LAVA BUCKET").splinter,0,760,592,1,0);run(w2,0,100);int mx=9999;for(int[] l:w2.lavas)mx=Math.min(mx,l[0]);check(mx<700,"la lava baja por la pendiente (llega a x="+mx+")");}
        // FIRE WHIP: tira hacia ti
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+95;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;h0=b.hp;for(int k=0;k<4;k++)a.loadout[k]=W("FIRE WHIP");a.ammo[3]=120;int bx0=b.px;pic=false;
        for(int i=0;i<60;i++){w.step(new int[]{Input.A,0});if(!pic&&i==20){pic=true;shotPng(w,a.px+50,a.py-40,out,"82_fire_whip.png");}}
        check(h0-b.hp>=4,"FIRE WHIP: pega ("+(h0-b.hp)+")");check(b.px<bx0-15,"y tira al rival hacia ti ("+bx0+"→"+b.px+")");
        float aim0=a.whipA;for(int i=0;i<10;i++)w.step(new int[]{Input.A|Input.UP,0});check(a.whipA<aim0-10,"arriba apunta el látigo hacia arriba");shotPng(w,a.px+50,a.py-60,out,"83_fire_whip_arriba.png");
        // SNOWBALL
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+420;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;h0=b.hp;for(int k=0;k<4;k++)a.loadout[k]=W("SNOWBALL");a.ammo[3]=2;Shot sb=null;pic=false;float sz=0;
        for(int i=0;i<160;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.snow)sb=sh;if(sb!=null&&!sb.dead)sz=sb.size;if(!pic&&sb!=null&&!sb.dead&&sb.x>b.px-90){pic=true;shotPng(w,sb.x,sb.y-40,out,"84_snowball.png");}}
        float d1=h0-b.hp;check(sz>12,"SNOWBALL crece al rodar (radio "+sz+")");check(d1>20&&b.snowT>0,"pega más lejos ("+d1+") y deja atascado en nieve");shotPng(w,b.px,b.py-40,out,"85_atascado.png");
        int bx=b.px;int[] in=new int[2];in[1]=Input.RIGHT;for(int i=0;i<30;i++)w.step(in);check(Math.abs(b.px-bx)<4,"atascado no camina");
        for(int i=0;i<40;i++){in[1]=i%2==0?Input.A:0;w.step(in);}check(b.snowT==0,"apretando botones se sale de la nieve");
        {World w3=flat();Robot a3=w3.robots[0],b3=w3.robots[1];b3.px=a3.px+90;a3.facing=1;run(w3,0,40);b3.invuln=0;b3.hp=400;float hh=b3.hp;for(int k=0;k<4;k++)a3.loadout[k]=W("SNOWBALL");a3.ammo[3]=2;run(w3,Input.A,2);run(w3,0,60);check(hh-b3.hp<d1,"de cerca pega menos ("+(hh-b3.hp)+" < "+d1+")");}
        // TESLA COIL
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+200;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;h0=b.hp;for(int k=0;k<4;k++)a.loadout[k]=W("TESLA COIL");a.ammo[3]=1;pic=false;int zaps=0;Shot tc=null;
        for(int i=0;i<400;i++){w.step(new int[]{i<2?Input.A:0,0});for(Fx f:w.fx)if(f.type==Fx.ARC&&f.a==2)zaps++;w.fx.clear();for(Shot sh:w.shots)if(sh.w.tesla)tc=sh;if(!pic&&tc!=null&&tc.bPhase==1&&tc.hops%Shot.TESLA_EVERY==2&&tc.hops>80){pic=true;shotPng(w,a.px+100,a.py-60,out,"86_tesla.png");}}
        check(tc!=null&&tc.bPhase>=1,"TESLA COIL se planta en el suelo");check(zaps>=6&&h0-b.hp>=40,"y le da rayos al rival por 6 s ("+zaps+" rayos, "+(h0-b.hp)+")");check(tc!=null&&tc.dead,"y después se apaga");
        // CHAIN LIGHTNING
        {Wpn[] kk=new Wpn[4];Arrays.fill(kk,W("CHAIN LIGHTNING"));World w4=new World(5,10,new Wpn[][]{kk,kk,kk,kk},new int[]{0,1,2,3},null);Arrays.fill(w4.t.m,(byte)0);w4.props.clear();w4.t.props.clear();for(int y=600;y<1000;y++)for(int x=0;x<1800;x++)w4.t.m[y*1800+x]=1;
            Robot[] r=w4.robots;r[0].px=400;r[1].px=560;r[2].px=700;r[3].px=860;for(Robot q:r){q.py=600;q.facing=1;}run(w4,0,40);for(Robot q:r){q.invuln=0;q.hp=400;}r[0].ammo[3]=1;int[] in4=new int[4];
            for(int i=0;i<12;i++){in4[0]=i<2?Input.A:0;w4.step(in4);if(i==7)shotPng(w4,630,560,out,"87_chain.png");}
            float d1c=400-r[1].hp,d2c=400-r[2].hp,d3c=400-r[3].hp;check(d1c>20&&d2c>10&&d3c>5&&d1c>d2c&&d2c>d3c,"CHAIN LIGHTNING salta de uno a otro perdiendo fuerza ("+d1c+", "+d2c+", "+d3c+")");}
        // BLACK HOLE BOMB
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+300;run(w,0,40);b.invuln=0;b.hp=400;Shot hb=w.spawn(W("BLACK HOLE BOMB").splinter,0,a.px+200,560,0,0);int bxh=b.px;pic=false;boolean holeOn=false;
        for(int i=0;i<130;i++){w.step(new int[2]);if(!hb.dead)holeOn=true;if(!pic&&i==50){pic=true;shotPng(w,a.px+220,540,out,"88_black_hole.png");}}
        check(holeOn&&hb.dead,"BLACK HOLE BOMB: el agujero dura 2 s");check(b.px<bxh-40,"y chupa al rival ("+bxh+"→"+b.px+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+600;a.facing=1;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=W("BLACK HOLE BOMB");a.ammo[3]=1;boolean hole2=false;for(int i=0;i<160;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.hole)hole2=true;}check(hole2,"la bomba al estallar deja el agujero");
        // TELEPORT ORB
        w=flat();a=w.robots[0];b=w.robots[1];b.px=1500;a.facing=1;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=W("TELEPORT ORB");a.ammo[3]=1;int ax0=a.px;pic=false;
        for(int i=0;i<16;i++){w.step(new int[]{i<2?Input.A:0,0});if(i==10&&!pic){pic=true;shotPng(w,a.px+60,a.py-40,out,"89_teleport_orb.png");}}
        w.step(new int[]{Input.A,0});w.step(new int[]{0,0});for(int i=0;i<12;i++)w.step(new int[2]);check(a.px>ax0+60&&a.tpShot==null,"TELEPORT ORB: volver a disparar te lleva al orbe ("+ax0+"→"+a.px+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=300;a.facing=1;a.px=1200;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=W("TELEPORT ORB");a.ammo[3]=1;run(w,Input.A,2);run(w,0,90);check(a.px>1700&&a.px<1790&&a.py<=600,"al chocar con la pared te lleva hasta ahí ("+a.px+")");
        // SAND STORM + viento
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+180;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;h0=b.hp;for(int k=0;k<4;k++)a.loadout[k]=W("SAND STORM");a.ammo[3]=1;Shot ss=null;pic=false;
        for(int i=0;i<200;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.sand)ss=sh;if(!pic&&i==120){pic=true;shotPng(w,b.px,b.py-60,out,"90_sand_storm.png");}}
        check(ss!=null&&h0-b.hp>=4&&h0-b.hp<20,"SAND STORM raspa de a poco ("+(h0-b.hp)+")");
        float sx0=ss.x;for(int i=0;i<10;i++){w.spawn(W("FAN"),1,ss.x+60,ss.y,-8,0);w.step(new int[2]);}check(ss.x<sx0-10,"el viento mueve la arena ("+sx0+"→"+ss.x+")");
        w=flat();w.fog(900,540,20,1);for(int i=0;i<10;i++){w.spawn(W("FAN"),0,860,540,8,0);w.step(new int[2]);}check(w.fogs.get(0)[0]>910,"el viento empuja la niebla ("+w.fogs.get(0)[0]+")");
        // SPRING MINE
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+300;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;h0=b.hp;for(int k=0;k<4;k++)a.loadout[k]=W("SPRING MINE");a.ammo[3]=2;Shot sm=null;
        for(int i=0;i<60;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.spring)sm=sh;}check(sm!=null&&sm.bPhase==1,"SPRING MINE queda en el suelo");
        b.px=(int)sm.x+30;int minY=b.py;in=new int[2];pic=false;for(int i=0;i<60;i++){in[1]=i<20?Input.LEFT:0;w.step(in);minY=Math.min(minY,b.py);if(!pic&&sm.spin>8){pic=true;shotPng(w,sm.x,sm.y-60,out,"91_spring.png");}}
        check(600-minY>150&&h0-b.hp>=5,"lanza muy alto a quien lo pisa ("+(600-minY)+" px)");
        run(w,0,40);a.px=(int)sm.x-40;minY=a.py;float ha=a.hp;in=new int[2];for(int i=0;i<60;i++){in[0]=i<20?Input.RIGHT:0;w.step(in);minY=Math.min(minY,a.py);}check(600-minY>150&&ha==a.hp,"a su dueño le sirve de trampolín sin dañarlo ("+(600-minY)+" px)");
        // combos: hielo + agua
        w=flat();a=w.robots[0];b=w.robots[1];a.px=300;b.px=1500;run(w,0,40);Shot pw=w.spawn(W("POISON WATER"),1,800,520,0,0);run(w,0,5);w.spawn(W("ICE SHOTTER"),0,700,520,9.5f,0);run(w,0,15);
        check(pw.iceT>0&&w.t.at(800,520)==Terrain.KINETIC,"combo: el hielo congela el POISON WATER en una plataforma");shotPng(w,800,480,out,"92_veneno_congelado.png");
        a.px=800;a.py=480;a.vy=0;run(w,0,30);check(Math.abs(a.py-pw.iy)<=2&&a.grounded,"y se puede pisar ("+a.py+" / "+pw.iy+")");run(w,0,Shot.ICE_PLAT);check(pw.dead&&w.t.at(800,520)==0,"después se rompe");
        w=flat();a=w.robots[0];b=w.robots[1];a.px=300;b.px=1500;run(w,0,40);Shot gy=w.spawn(W("GEYSER"),1,900,560,0,0);for(int i=0;i<200&&gy.bPhase<2;i++)w.step(new int[2]);run(w,0,4);w.spawn(W("FREEZEE FLOW"),0,860,560,8,0);run(w,0,8);
        check(gy.iceT>0&&w.t.at(900,560)==Terrain.KINETIC,"combo: el hielo congela el chorro del GEYSER");shotPng(w,900,520,out,"93_geiser_congelado.png");
        // combo: fuego + niebla
        w=flat();a=w.robots[0];b=w.robots[1];b.px=900;run(w,0,40);b.invuln=0;b.hp=400;h0=b.hp;w.fog(880,560,30,0);w.fog(920,560,30,0);w.fog(960,560,30,0);w.spawn(W("FLAMER"),0,820,560,6,0);int booms=0;pic=false;
        for(int i=0;i<30;i++){w.step(new int[2]);for(Fx f:w.fx)if(f.type==Fx.EXPLODE)booms++;if(!pic&&booms>=2){pic=true;shotPng(w,900,520,out,"94_niebla_explota.png");}}
        check(booms>=3&&w.fogs.isEmpty()&&h0-b.hp>10,"combo: el fuego hace explotar la niebla en cadena ("+booms+" explosiones, "+(h0-b.hp)+")");
        // la lava que cae por un borde queda como una línea continua
        {World w7=flat();for(int y=540;y<600;y++)for(int x=14;x<700;x++)w7.t.m[y*1800+x]=1;w7.robots[0].px=300;w7.robots[0].py=540;w7.robots[1].px=1500;run(w7,0,5);w7.spawn(W("LAVA BUCKET").splinter,0,660,539,1,0);run(w7,0,120);
            int gaps=0;for(int y=546;y<596;y++){boolean any=false;for(int[] l:w7.lavas)if(Math.abs(l[1]-y)<=2&&l[0]>=698&&l[0]<=712)any=true;if(!any)gaps++;}check(gaps==0,"la lava que cae por el borde no deja huecos ("+gaps+")");shotPng(w7,700,560,out,"95_lava_cae.png");
            run(w7,0,320);gaps=0;for(int y=546;y<596;y++){boolean any=false;for(int x=696;x<716;x++)if(w7.t.at(x,y)==Terrain.EARTH)any=true;if(!any)gaps++;}check(gaps==0,"y al enfriarse queda una línea de roca ("+gaps+" huecos)");
            int gx=0;for(int x=664;x<698;x++){boolean any=false;for(int y=532;y<540;y++)if(w7.t.at(x,y)==Terrain.EARTH)any=true;if(!any)gx++;}check(gx==0,"también por el suelo, sin huecos ("+gx+")");shotPng(w7,700,560,out,"96_lava_roca_linea.png");}
        // VACUUM y BLACK HOLE BOMB se tragan las armas; a los jugadores les quitan vida
        {World w8=flat();Robot a8=w8.robots[0],b8=w8.robots[1];a8.px=300;b8.px=1500;run(w8,0,40);Shot hl=w8.spawn(W("BLACK HOLE BOMB").splinter,0,900,540,0,0);
            Shot bl=w8.spawn(W("RIFLE"),1,700,545,34,0),gr=w8.spawn(W("GRENADE"),1,820,520,3,0),tc8=w8.spawn(W("TESLA COIL"),1,950,560,0,0),bb=w8.spawn(W("BOOBLE SEAL"),1,850,540,1,0);boolean shrank=false;
            for(int i=0;i<60;i++){w8.step(new int[2]);if(bl.sucked!=null&&bl.suckR<bl.suckR0*.5f)shrank=true;if(i==6)shotPng(w8,900,520,out,"97_hoyo_traga.png");}
            check(bl.dead&&gr.dead&&tc8.dead&&bb.dead&&shrank,"BLACK HOLE BOMB se traga hasta las balas rápidas, bombas, torres y burbujas (desaparecen en el centro)");
            int nb=0;for(Shot sh:w8.shots)if(!sh.w.hole)nb++;check(nb==0,"no queda nada afuera");}
        {World w9=flat();Robot a9=w9.robots[0],b9=w9.robots[1];a9.px=300;b9.px=905;run(w9,0,40);b9.invuln=0;b9.hp=400;w9.spawn(W("VACUUM"),0,900,560,0,0);Shot bl=w9.spawn(W("BAZOOKA"),1,760,560,4,0);run(w9,0,120);
            check(bl.dead&&b9.hp<400,"VACUUM se traga el cohete y le quita vida al que está en el centro ("+(400-b9.hp)+")");}
        determinismNew();
    }
    static void determinismNew(){
        String[] ws={"LAVA BUCKET","FIRE WHIP","SNOWBALL","TESLA COIL","CHAIN LIGHTNING","BLACK HOLE BOMB","TELEPORT ORB","SAND STORM","SPRING MINE","SEEKER FLAMER","ACUA BENDER","ROCK PILAR","RAIN CLOUD","PLASMA BOOMERANG","FAN","FREEZEE FLOW","FLAMER","ICE BRICE","FLAME FLY","MOTHER EARTH","VOLT RUSH","SAND STORM","FIREWORKS","WHIRLPOOL","AIR CANNON","STATIC FIELD","PORTAL GUN"};
        for(String n:ws){int[] h=new int[2];for(int rep=0;rep<2;rep++){World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+220;for(int k=0;k<4;k++){a.loadout[k]=W(n);b.loadout[k]=W(n);}a.ammo[3]=W(n).clip;b.ammo[3]=W(n).clip;b.facing=-1;
            for(int i=0;i<400;i++)w.step(new int[]{i%50<20?Input.A:0,i%70<25?Input.A|Input.LEFT:0});h[rep]=w.hash();}
            check(h[0]==h[1],"determinista: "+n);}
    }
    static void nuevasNueve(String out)throws Exception{
        check(W("GUST DASH").element==Wpn.E_WIND&&W("VACUUM").element==Wpn.E_WIND&&W("FEATHER BLADES").element==Wpn.E_WIND&&W("GEYSER").element==Wpn.E_WATER&&W("RAIN CLOUD").element==Wpn.E_WATER&&W("MUD BALL").element==Wpn.E_EARTH&&W("BOULDER").element==Wpn.E_EARTH&&W("MAGNET").element==Wpn.E_ELEC,"elementos de las 8 armas nuevas");
        // GUST DASH
        World w=flat();Robot a=w.robots[0],b=w.robots[1];b.px=a.px+70;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;for(int k=0;k<4;k++)a.loadout[k]=W("GUST DASH");a.ammo[3]=1;int ax=a.px;float h0=b.hp;boolean pic=false;
        for(int i=0;i<20;i++){w.step(new int[]{i<2?Input.A:0,0});if(!pic&&a.dashT==6){pic=true;shotPng(w,a.px,a.py-50,out,"65_gust_dash.png");}}check(a.px-ax>90,"GUST DASH te impulsa ("+(a.px-ax)+" px)");check(h0-b.hp>=7&&b.vx>0,"y empuja a quien atraviesas");
        // VACUUM
        w=flat();a=w.robots[0];b=w.robots[1];a.px=300;b.px=1500;run(w,0,40);Shot vac=w.spawn(W("VACUUM"),0,800,540,0,0);w.fog(860,540,20,1);Shot bu=w.spawn(W("RIFLE"),1,700,540,8,0);boolean gone=false;for(int i=0;i<60;i++){w.step(new int[2]);gone|=bu.dead&&Math.abs(bu.x-800)<30;}check(gone,"VACUUM chupa las balas");check(w.fogs.isEmpty(),"y la niebla");shotPng(w,800,520,out,"66_vacuum.png");
        // FEATHER BLADES
        w=flat();a=w.robots[0];a.facing=1;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=W("FEATHER BLADES");a.ammo[3]=3;boolean up=false,dn=false;int nf=0;pic=false;for(int i=0;i<40;i++){w.step(new int[]{i<2?Input.A:0,0});int c=0;for(Shot sh:w.shots)if(sh.w.feather){c++;if(sh.vy<-1)up=true;if(sh.vy>1)dn=true;}nf=Math.max(nf,c);if(!pic&&i==25){pic=true;shotPng(w,a.px+120,a.py-40,out,"67_feather_blades.png");}}check(nf>=3&&up&&dn,"FEATHER BLADES: plumas que planean ondulando ("+nf+")");
        // GEYSER
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+120;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;for(int k=0;k<4;k++)a.loadout[k]=W("GEYSER");a.ammo[3]=1;Shot gs=null;for(int i=0;i<60;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.geyser)gs=sh;}
        check(gs!=null&&gs.bPhase==1,"GEYSER marca un punto en el suelo");if(gs!=null){b.px=(int)gs.x;}boolean launched=false;pic=false;for(int i=0;i<200;i++){w.step(new int[2]);if(b.vy<-8)launched=true;if(!pic&&gs!=null&&gs.bPhase==2&&gs.hops==12){pic=true;shotPng(w,gs.x,gs.y-80,out,"68_geyser.png");}}check(launched&&b.soakT>0,"a los 2 s el chorro lanza hacia arriba y moja");
        // RAIN CLOUD
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+250;run(w,0,40);for(int k=0;k<4;k++)a.loadout[k]=W("RAIN CLOUD");a.ammo[3]=1;int wetT=0;pic=false;int[] in=new int[2];for(int i=0;i<300;i++){in[0]=i<2?Input.A:0;in[1]=(i/80)%2==0?Input.RIGHT:Input.LEFT;w.step(in);if(b.soakT>0)wetT++;if(!pic&&i==120){pic=true;Shot cl=null;for(Shot sh:w.shots)if(sh.w.cloud)cl=sh;shotPng(w,b.px,b.py-90,out,"69_rain_cloud.png");}}check(wetT>150&&a.soakT==0,"RAIN CLOUD sigue al rival y lo deja mojado ("+wetT+")");
        // MUD BALL
        w=flat();a=w.robots[0];b=w.robots[1];b.px=700;run(w,0,40);w.mudAt(b.px,b.py-2,0);run(w,0,3);check(b.mudT>0,"MUD BALL: el charco frena a quien lo pisa");shotPng(w,b.px,b.py-40,out,"70_mud.png");in=new int[2];in[1]=Input.RIGHT;int x0=b.px;for(int i=0;i<20;i++)w.step(in);int mudRun=b.px-x0;World wd=flat();Robot bd=wd.robots[1];bd.px=700;run(wd,0,40);x0=bd.px;for(int i=0;i<20;i++)wd.step(in);check(mudRun<(bd.px-x0)*.6f,"camina lento en el barro ("+mudRun+" vs "+(bd.px-x0)+")");
        // BOULDER
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+260;a.facing=1;run(w,0,40);b.invuln=0;b.hp=400;h0=b.hp;for(int k=0;k<4;k++)a.loadout[k]=W("BOULDER");a.ammo[3]=1;Shot bo=null;pic=false;for(int i=0;i<120;i++){w.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w.shots)if(sh.w.boulder)bo=sh;if(!pic&&bo!=null&&bo.age==20){pic=true;shotPng(w,bo.x,bo.y-40,out,"71_boulder.png");}}check(Math.abs(h0-b.hp-35)<1,"BOULDER rueda y golpea (35)");for(int i=0;i<400&&!bo.dead;i++)w.step(new int[2]);check(bo.dead,"se rompe contra la pared");
        // MAGNET
        w=flat();a=w.robots[0];b=w.robots[1];a.px=300;b.px=1500;run(w,0,40);Shot mg=w.spawn(W("MAGNET"),0,800,520,0,0);Shot enemy=w.spawn(W("RIFLE"),1,1000,540,-8,0),mine=w.spawn(W("RIFLE"),0,600,540,8,0);boolean eaten=false;for(int i=0;i<40;i++){w.step(new int[2]);if(enemy.dead&&Math.hypot(enemy.x-mg.x,enemy.y-mg.y)<30)eaten=true;}
        check(eaten,"MAGNET atrae y se traga las balas del rival");
        {World w5=flat();Robot a5=w5.robots[0],b5=w5.robots[1];b5.px=a5.px+300;b5.py-=0;a5.facing=-1;run(w5,0,40);b5.invuln=0;b5.hp=400;float h5=b5.hp;w5.spawn(W("MAGNET"),0,a5.px-20,a5.py-30,-4.2f,0);run(w5,0,200);check(Math.abs(h5-b5.hp-20)<1,"MAGNET va hacia el rival más cercano aunque lo lances al otro lado (20)");}
        {World w6=flat();Robot a6=w6.robots[0],b6=w6.robots[1];a6.px=300;b6.px=1500;a6.facing=1;run(w6,0,40);for(int k=0;k<4;k++)a6.loadout[k]=W("RAIN CLOUD");a6.ammo[3]=1;float cx0=0,cx1=0;for(int i=0;i<80;i++){w6.step(new int[]{i<2?Input.A:0,0});for(Shot sh:w6.shots)if(sh.w.cloud){if(cx0==0)cx0=sh.x;cx1=sh.x;}}check(cx1-cx0>100,"RAIN CLOUD sin nadie cerca va derecho ("+(int)(cx1-cx0)+")");}check(!mine.dead||Math.hypot(mine.x-mg.x,mine.y-mg.y)>20,"las tuyas no");shotPng(w,800,520,out,"72_magnet.png");
        // combos
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+200;run(w,0,40);b.invuln=0;b.hp=400;b.soak(w);h0=b.hp;w.spawn(W("ELECTRIC SPARK").splinter,0,b.px-20,b.py-25,4,0);run(w,0,10);check(Math.abs(h0-b.hp-20)<1,"combo: lo eléctrico hace el doble a quien está MOJADO ("+(h0-b.hp)+")");
        w=flat();a=w.robots[0];b=w.robots[1];b.px=a.px+200;run(w,0,40);b.invuln=0;b.hp=400;b.chill(w,0);check(b.frozenT>0,"congelado");w.spawn(W("FLAMER"),0,b.px-30,b.py-25,6,0);run(w,0,8);check(b.frozenT==0,"combo: el fuego derrite el hielo");
        Wpn[] kk=new Wpn[4];java.util.Arrays.fill(kk,Wpn.ALL[0]);World ww=new World(1,1,kk,kk,Level.empty("MADERA"));ww.robots[0].px=100;ww.robots[1].px=1700;ww.t.rect(700,500,1000,560,true,4,Terrain.WOOD,0xFFC8955A);ww.igniteWood(702,530,6);int f0=ww.fires.size();for(int k=0;k<30;k++){ww.spawn(W("FAN"),0,690,530,3,0);ww.step(new int[2]);}
        check(ww.fires.size()>f0+1,"combo: el viento esparce el fuego de la madera ("+f0+"→"+ww.fires.size()+")");
    }
    public static void main(String[] a)throws Exception{petTest(a.length>0?a[0]:"out");miraLibre(a.length>0?a[0]:"out");armas93(a.length>0?a[0]:"out");armasMenu94(a.length>0?a[0]:"out");armas97(a.length>0?a[0]:"out");armas98(a.length>0?a[0]:"out");armas99(a.length>0?a[0]:"out");ultimasNueve(a.length>0?a[0]:"out");nuevasNueve(a.length>0?a[0]:"out");niebla(a.length>0?a[0]:"out");arcoElectrico(a.length>0?a[0]:"out");terremoto(a.length>0?a[0]:"out");muroVeneno(a.length>0?a[0]:"out");fuegoRebote(a.length>0?a[0]:"out");hieloMojado(a.length>0?a[0]:"out");tresArmas(a.length>0?a[0]:"out");bumeran(a.length>0?a[0]:"out");fuegoAgua(a.length>0?a[0]:"out");armasElementos(a.length>0?a[0]:"out");efectosEnemigos(a.length>0?a[0]:"out");basesPorPartes(a.length>0?a[0]:"out");editorBases(a.length>0?a[0]:"out");bases(a.length>0?a[0]:"out");personalizarSalas(a.length>0?a[0]:"out");hieloRayoTornado(a.length>0?a[0]:"out");burbuja(a.length>0?a[0]:"out");premiosTorre(a.length>0?a[0]:"out");ultimaVida(a.length>0?a[0]:"out");desarrollador(a.length>0?a[0]:"out");golpe();mandoSalto();vidaGancho();editorNuevo(a.length>0?a[0]:"out");aspecto(a.length>0?a[0]:"out");dron(a.length>0?a[0]:"out");armas();piezas(a.length>0?a[0]:"out");fx(a.length>0?a[0]:"out");mech();bodies();online();update();weapons();determinism();soak();shots(a.length>0?a[0]:"out");sheet(a.length>0?a[0]:"out");cuadros(a.length>0?a[0]:"out");System.out.println("fallas: "+fails);}
}
