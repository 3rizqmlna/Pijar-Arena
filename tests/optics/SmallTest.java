package id.pijar.game;
import java.nio.file.*;
import java.io.*;
import java.nio.*;
import java.util.Arrays;
public class SmallTest{
 static Vision.Box[] boxes(Vision v,DataInputStream in)throws Exception{
   int n=in.readInt();float[][] xy=new float[n][4];float[] cls=new float[n],con=new float[n];
   for(int j=0;j<n;j++){
     for(int k=0;k<4;k++)xy[j][k]=in.readFloat();
     cls[j]=in.readFloat();con[j]=in.readFloat();
   }
   return v.people(xy,cls,con,n,1000);
 }
 public static void main(String[]args)throws Exception{
  boolean write=args.length==0;
  DataInputStream in=write?null:new DataInputStream(new FileInputStream("tmp/tiny.bin"));
  int found=0,after=0,inputs=0;
  for(int rot:new int[]{0,90,180,270}){
   int w=rot%180==0?480:640,h=rot%180==0?640:480;
   byte[] v=Files.readAllBytes(Paths.get("tmp/img"+rot+".nv21"));
   for(int z:new int[]{4,5,6,7,8,9,10}){
    int dw=w/z/4*4,dh=h/z/4*4,px=(w-dw)/2,py=(h-dh)/2;
    byte[] d=new byte[v.length];Arrays.fill(d,(byte)128);
    for(int y=0;y<dh;y++)for(int x=0;x<dw;x++){
      d[(y+py)*w+x+px]=v[(y*z)*w+x*z];
      if(y%2==0&&x%2==0)System.arraycopy(v,w*h+(y*z/2)*w+x*z,d,w*h+((y+py)/2)*w+x+px,2);
    }
    Vision full=new Vision(w,h,rot,1),crop=new Vision(w,h,rot,2);
    if(write){
     for(Vision cam:new Vision[]{full,crop}){
        ByteBuffer input=ByteBuffer.allocate(320*320*3);
        cam.convert(d,input);
        Files.write(Paths.get("tmp/tiny"+rot+"_"+z+"_"+cam.zoom+".rgb"),input.array());
     }
    }else{
     Vision.Box[] old=boxes(full,in), enlarged=boxes(crop,in), combined=Vision.refine(old,enlarged);
     boolean a=old.length>0&&old[0].onTarget(),b=combined.length>0&&combined[0].onTarget()&&!combined[0].crowded&&(!combined[0].refined||!full.blocksCrop(combined[0]));
     if(a&&!b)throw new AssertionError();
     if(a)found++;if(b)after++;inputs++;
    }
   }
  }
  if(!write){
   System.out.println("Synthetic small, centered subject / "+inputs+" crops, single source image, uniform background");
   System.out.println("On reticle at 1x = "+found+"; with optional 2x second pass = "+after);
   System.out.println("Detector only, ideal second-pass availability. No field identification or motion measurement.");
  }
 }
}
