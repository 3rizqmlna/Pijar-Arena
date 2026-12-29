package id.pijar.game;

import java.util.Locale;

/** One multiplayer round, including an interrupted round. Only scalar accuracy enters this accumulator. */
final class FieldLog {
    static final class Metric {
        long sum;
        int count,max;
        void add(int value){
            sum+=value;
            count++;
            max=Math.max(max,value);
        }
        String summary(int scale,String unit){
            if(count==0)return "—";
            return decimal(sum/(double)count/scale)+" / "+decimal(max/(double)scale)+" "+unit+" (n="+count+")";
        }
    }
    final FieldKit.Network link=new FieldKit.Network();
    String route="";int players;
    private final Metric ping=new Metric(),gps=new Metric();
    private final long start;
    private long lastFix;
    private final int initial;
    private int peak=-1,shots=-1,hits=-1;
    FieldLog(long start,int percent,int temp){
        this.start=start;
        lastFix=start-1;
        initial=percent;
        temperature(temp);
    }
    void temperature(int tenths){peak=Math.max(peak,tenths);}
    void ping(int ms){if(ms>=0&&ms<=30000){ping.add(ms);link.add(ms);}}
    void accuracy(long fix,int tenths){
        if(fix<=lastFix||tenths<=0)return;
        lastFix=fix;
        gps.add(tenths);
    }
    // The host sends STATS only at the end. Never count bomb/skill HIT packets as shots.
    private int attempts,predicted;
    void attempt(boolean onTarget){
        attempts++;
        if(onTarget)predicted++;
    }
    void stats(int fired,int landed){
        if(fired<0||landed<0||landed>fired)return;
        shots=fired;
        hits=landed;
    }
    static String decimal(double x){return String.format(Locale.ROOT,"%.1f",x);}
    static String percent(int p){return p>=0&&p<=100?p+"%":"—";}
    private String shootingSummary(){
        if(shots>=0)return "Tembakan / kena  "+shots+" / "+hits+(shots>0?" ("+decimal(100.*hits/shots)+"%)":"");
        if(attempts==0)return "Tembakan / kena  —";
        return "Estimasi lokal (tembakan / kena)  "+attempts+" / "+predicted;
    }
    String finish(long now,String mode,boolean host,int battery,int temp){
        temperature(temp);
        return FieldKit.VERSION+" • "+route+" • "+players+" pemain • "+mode+" • "+(host?"Host":"Tamu")+" • "+Math.max(0,now-start)/1000+" dtk (termasuk jeda)"
            +"\n"+shootingSummary()
            +"\nPing "+(host?"tamu terlama per sampel":"ke host")+" rata-rata / maks  "+ping.summary(1,"ms")+"\n"+link.report()
            +"\nGalat GPS rata-rata / maks  "+gps.summary(10,"m")
            +"\nBaterai  "+percent(initial)+" → "+percent(battery)
            +" • Suhu baterai puncak  "+(peak<0?"—":decimal(peak/10.)+" °C");
    }
}
