package id.pijar.game;
import java.nio.*;
import java.nio.file.*;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.*;
public class DetectorTest {
 static void verify(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  for(int rot:new int[]{0,90,180,270}){
    int w=640,h=360;
    Vision v=new Vision(w,h,rot);
    byte[] gray=new byte[w*h*3/2];java.util.Arrays.fill(gray,(byte)128);
    for(int y=0;y<h;y++)for(int x=0;x<w;x++){
      int i=rot==0?x:rot==90?h-1-y:rot==180?w-1-x:y;
      int j=rot==0?y:rot==90?x:rot==180?h-1-y:w-1-x;
      gray[y*w+x]=(byte)((i<(rot%180==0?w:h)/2?0:60)+(j<(rot%180==0?h:w)/2?0:110)+24);
    }
    ByteBuffer rgb=ByteBuffer.allocate(320*320*3);v.convert(gray,rgb);
    for(int y=0;y<2;y++)for(int x=0;x<2;x++){
        int c=rgb.get(3*((100+y*120)*320+100+x*120))&255;
        verify(Math.abs(c-(x*60+y*110+8)*1.164f)<1.5);
    }
    // White central quarter in each dimension. Its area must scale with zoom squared.
    for(int y=0;y<h;y++)for(int x=0;x<w;x++)
        gray[y*w+x]=(byte)((x>=3*w/8&&x<5*w/8&&y>=3*h/8&&y<5*h/8)?235:16);
    for(int zoom:new int[]{1,2,4}){
        Vision scoped=new Vision(w,h,rot,zoom);
        scoped.convert(gray,rgb);
        verify((rgb.get(3*(160*320+160))&255)>220);
        int bright=0;
        for(int k=0;k<320*320;k++)if((rgb.get(3*k)&255)>220)bright++;
        verify(Math.abs(bright/(float)(scoped.sizeX*scoped.sizeY)-zoom*zoom/16f)<.03f);
    }
    Vision.Box small=new Vision.Box(.465f,.38f,.535f,.62f,.89f,100);
    Vision.Box[] tiny=Vision.refine(Focus.EMPTY,new Vision.Box[]{small});
    verify(tiny.length==1&&tiny[0].refined&&tiny[0].onTarget()&&Math.abs(tiny[0].l-.4825f)<.001f);
    verify(!Gun.accepts(4,tiny[0]));
    Vision.Box[] crowded=new Vision.Box[]{small,small};
    verify(Vision.refine(crowded,tiny)==crowded);
    Tracker tr=new Tracker();
    Vision.Box followed=null;
    for(int n=1;n<=3;n++){
      Vision.Box b=new Vision.Box(.465f,.38f,.535f,.62f,.89f,n*100);
      followed=tr.track(v,Vision.refine(Focus.EMPTY,new Vision.Box[]{b})[0],null,7,7,0,-1,false,n*100);
    }
    verify(followed.steady&&followed.onTarget());
    Vision.Box o=v.select(new float[][]{{.18f,.42f,.87f,.58f}},new float[]{0},new float[]{.82f},1,12);
    verify(o!=null&&o.onTarget());
    verify(v.select(new float[][]{{.1f,.3f,.9f,.7f}},new float[]{1},new float[]{.99f},1,12)==null);
    verify(v.select(new float[][]{{.1f,.3f,.9f,.7f}},new float[]{0},new float[]{.15f},1,12)==null);
    verify(!new Vision.Box(.1f,.1f,.38f,.7f,.9f,0).onTarget());
  }
  System.out.println("NV21, 1x/2x/4x central crop, all rotations, aspect transforms, class gate, out-of-reticle and confidence filters OK");
  for(int angle=0;angle<4;angle++)for(String ip:new String[]{"192.168.1.83","10.42.0.1","172.18.254.252","ONLINE"}){
    String key=ip.equals("ONLINE")?Online.token(16):"0278";BitMatrix bm=Code.generate(ip,key);
    int n=400,k=n/bm.getWidth(),pad=(n-k*bm.getWidth())/2;
    byte[] y=new byte[n*n];java.util.Arrays.fill(y,(byte)242);
    for(int j=0;j<bm.getWidth()*k;j++)for(int i=0;i<bm.getWidth()*k;i++)if(bm.get(i/k,j/k)){
      int u=i+pad,v=j+pad;
      for(int step=0;step<angle;step++){int keep=u;u=n-v-1;v=keep;}
      y[v*n+u]=20;
    }
    PlanarYUVLuminanceSource lum=new PlanarYUVLuminanceSource(y,n,n,0,0,n,n,false);
    String s=new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(lum))).getText();
    verify(s.equals("PIJAR1D@"+ip+"#"+key));if(ip.equals("ONLINE"))verify(Online.valid(s.substring(15)));
  }
  System.out.println("Sixteen QR samples, including all rotations, OK");
  if(args.length>0) {
    for(int rot:new int[]{0,90,180,270}){
        Vision v=new Vision(rot%180==0?480:640,rot%180==0?640:480,rot);
        ByteBuffer buf=ByteBuffer.allocate(320*320*3);
        v.convert(Files.readAllBytes(Paths.get("tmp/img"+rot+".nv21")),buf);
        Files.write(Paths.get("tmp/in"+rot+".rgb"),buf.array());
    }
  }
 }
}
