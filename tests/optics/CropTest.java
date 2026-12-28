package id.pijar.game;
import java.nio.file.*;
import java.nio.*;
import java.util.Arrays;
public class CropTest {
 public static void main(String[]args)throws Exception{
  for(int rot:new int[]{0,90,180,270}){
   int w=rot%180==0?480:640,h=rot%180==0?640:480;
   byte[] v=Files.readAllBytes(Paths.get("tmp/img"+rot+".nv21"));
   for(int z:new int[]{1,2,4}){
    byte[] d=new byte[v.length];Arrays.fill(d,(byte)128);
    int padX=(w-w/z)/2,padY=(h-h/z)/2;
    for(int y=0;y<h/z;y++)for(int x=0;x<w/z;x++){
      d[(y+padY)*w+x+padX]=v[(y*z)*w+x*z];
      if(y%2==0&&x%2==0){
        int offset=w*h+((y+padY)/2)*w+x+padX;
        System.arraycopy(v,w*h+(y*z/2)*w+x*z,d,offset,2);
      }
    }
    ByteBuffer crops=ByteBuffer.allocate(320*320*3);
    new Vision(w,h,rot,z).convert(d,crops);
    Files.write(Paths.get("tmp/cropped"+rot+"x"+z+".rgb"),crops.array());
   }
  }
 }
}
