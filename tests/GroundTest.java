package id.pijar.game;
public class GroundTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void near(double x,double y){check(Math.abs(x-y)<.001);}
    public static void main(String[] args){
        Daylight.Ground g=new Daylight.Ground();
        float[] r={1,0,0,0,0,-1,0,1,0},p=new float[4];
        check(!g.prepare(1000,0,0,90,1,800,800,1));
        g.sample(r,0,5,1000);
        for(int rot=0;rot<360;rot+=90){
            check(g.prepare(1000,rot,0,90,1,800,800,1));
            check(g.segment(0,5,1,5,p));
            near(p[0],-116*Math.sin(Math.toRadians(rot)));
            near(p[1],116*Math.cos(Math.toRadians(rot)));
            check(!g.segment(0,-1,1,-3,p));
            check(g.segment(0,-1,1,1,p));
            for(float v:p)check(Float.isFinite(v));
        }
        check(g.prepare(1020,0,0,90,1.5,1500,800,2));near(g.fx,1000);
        check(g.segment(0,5,1,5,p));near(p[1],290);near(p[2],200);
        g.sample(r,85,8,1050);check(g.prepare(1050,0,5,90,1,800,800,1));
        check(g.segment(5,0,5,1,p));near(p[0],0);near(p[1],116);near(p[2],-80);
        check(!g.prepare(1301,0,0,90,1,800,800,1));
        check(!g.prepare(1050,0,0,0,1,800,800,1));
        g.sample(r,0,80,1100);check(!g.prepare(1100,0,0,90,1,800,800,1));
        g.sample(new float[]{1,0,0,0,1,0,0,0,1},0,2,1200);
        check(g.prepare(1200,0,0,90,1,800,800,1));
        check(g.segment(0,0,1,0,p));near(p[0],0);near(p[1],0);near(p[2],400/1.45);
        System.out.println("Ground projection OK: four orientations, declination, bias, roll, nadir, zoom, crop, near plane, stale and invalid pose");
    }
}
