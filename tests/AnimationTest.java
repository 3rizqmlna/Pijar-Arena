package id.pijar.game;
import static id.pijar.game.MatchTest.ensure;
public class AnimationTest {
    public static void main(String[] args){
        Pose p=new Pose();
        for(int n=0;n<Gun.ALL.length;n++){
            Arms model=new Arms(n);
            for(Arms.Mesh m:model.group){
                ensure(m.used%21==0);
                for(int i=0;i<m.used;i++)ensure(Float.isFinite(m.data[i]));
            }
            ensure(model.group[0].used>0&&model.group[4].used>0&&model.group[5].used>0);
            for(int[] sz:new int[][]{{960,432},{432,960},{1080,1080}}){
                float[] origin=null;
                for(int j=0;j<=100;j++){
                    float t=j/100f;
                    p.set(sz[0],sz[1],model,1,0,t,0);
                    for(float v:p.lens)ensure(Float.isFinite(v));
                    for(float[] part:p.part)for(float v:part)ensure(Float.isFinite(v));
                    ensure(Float.isFinite(p.muzzleX)&&Float.isFinite(p.muzzleY));
                    if(j==0)origin=p.part[0].clone();
                    if(j==50)ensure(Math.abs(p.part[0][13]-origin[13])>1);
                    if(j==100)for(int k=0;k<16;k++)ensure(Math.abs(p.part[0][k]-origin[k])<.001f);
                    p.set(sz[0],sz[1],model,1,0,0,-1-t);
                    for(float[] part:p.part)for(float v:part)ensure(Float.isFinite(v));
                    if(j==100)ensure(p.part[0][13]-origin[13]>2);
                }
            }
        }
        System.out.println("All ten meshes and 3030 reload and 3030 inspection poses OK");
    }
}
