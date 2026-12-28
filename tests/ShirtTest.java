package id.pijar.game;
public class ShirtTest{
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  byte[] image=new byte[320*240*3/2];
  Vision.Box b=new Vision.Box(.35f,.16f,.65f,.86f,.87f,1);
  for(int angle:new int[]{0,90,180,270})for(int zoom:new int[]{1,2,4}){
   Vision v=new Vision(320,240,angle,zoom);
   java.util.Arrays.fill(image,(byte)128);
   check(v.shirt(image,b)==-1);
   for(int i=320*240;i<image.length;i+=2)image[i]=(byte)180;
   check(v.shirt(image,b)==3);
   for(int i=320*240;i<image.length;i+=2)image[i]=(byte)(i%320<160?80:180);
   check(v.shirt(image,b)==-1);
   b.crowded=true;check(v.shirt(image,b)==-1);b.crowded=false;
  }
  Daylight.Shirts c=new Daylight.Shirts();c.hue[1]=0;c.hue[2]=5;
  check(c.check(1,7,11)==1&&c.check(1,7,5)==-1&&c.check(1,7,-1)==0);
  check(c.check(1,3,5)==0&&c.check(0,7,5)==0);
  c.hue[2]=1;check(c.check(1,7,0)==0);c.clear();check(c.check(1,7,0)==0);
  System.out.println("PASS: local shirt sampling, rotation, zoom, abstention, colour conflicts and reset");
 }
}
