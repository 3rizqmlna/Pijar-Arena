package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
import static id.pijar.game.DayTest.*;
public final class Field122Test {
 public static void main(String[] args){
    Daylight d=prepare(3,0,12,0); ensure(sense(d,7,0)==1);
    d=prepare(3,0,12,0); d.grid.stamp[1]=t-2400;ensure(sense(d,7,0)<0);
    d=prepare(3,0,12,0); d.grid.forget(2);
    ensure(d.grid.put(2,(d.u+1)%1000,(d.v+12)%1000,24,t-250,t));ensure(sense(d,7,0)<0);
    d=prepare(3,0,12,0);d.n=0;
    for(int i=0;i<12;i++)d.heading(0,20,t-220+i*20);
    ensure(sense(d,7,0)<0);
    Daylight.Grid g=new Daylight.Grid();
    ensure(g.put(1,999,10,20,1000,1000));ensure(g.put(1,1,10,20,2000,2000));
    ensure(g.motion(1,1500,true)==-1);
    d=prepare(3,0,12,0);
    for(int i=0;i<3;i++){
        Vision.Box b=body(t-160+i*60); b.refined=true;
        int id=d.aim(0,7,b,t-80+i*60,0,45,1);ensure(i==2?id==1:id<0);
    }
    Vision.Box edge=new Vision.Box(.1f,.2f,.25f,.8f,.8f,t);
    Vision.Box center=new Vision.Box(.465f,.38f,.535f,.62f,.89f,t);
    Vision.Box[] result=Vision.refine(new Vision.Box[]{edge},new Vision.Box[]{center});
    ensure(result.length==2&&result[0].refined&&result[1]==edge);
    ensure(!Vision.openCenter(result));
    ensure(Math.abs(Vision.verticalAngle(70,55,1280,720,0)-43)<1);
    ensure(Math.abs(Vision.verticalAngle(70,55,1280,720,90)-70)<1);
    System.out.println("Field 12.2 OK: stale fixes, line-up ambiguity, weak compass, interpolation across grid edge, three frames, edge bystander retained, portrait/landscape FOV");
 }
}
