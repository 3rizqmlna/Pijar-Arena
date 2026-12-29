package id.pijar.game;
import android.Manifest;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorManager;
import android.hardware.SensorEventListener;
import android.content.pm.ActivityInfo;
import android.hardware.display.DisplayManager;
import android.content.res.Configuration;
import android.app.*;
import android.view.*;
import android.media.*;
import android.os.*;
import android.graphics.*;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.content.pm.PackageManager;
import android.widget.*;
import android.text.*;
import java.util.*;
import java.io.*;
import com.google.zxing.common.BitMatrix;

public final class MainActivity extends Activity implements CameraFeed.Listener {
    enum Screen { HOME, GUIDE, SCAN, CONNECT, ROOM, BATTLE, RESULTS, PRACTICE }
    Screen screen=Screen.HOME;
    CameraFeed feed;
    Arena overlay;
    ArmView arms;
    // Shared with the renderer.
    final Room.Zone[] zones=new Room.Zone[6];
    final long[] zoneDone=new long[6];
    boolean pictureGuide;
    int pendingHue=-1;
    int waiting=-1,asker=-1,askCode,trialCode,checkedMask;
    long waitEnd,askEnd,reportEnd,trialNext;
    String report="";
    int trialTarget(){
        if(!identifying||screen!=Screen.ROOM||relinking||id<0||(mask&1<<id)==0||!cameraHealthy())return -1;
        Vision.Box b=feed.target;
        if(b==null||time()<b.stamp||time()-b.stamp>=280||!b.steady||!b.onTarget()||b.crowded)return -1;
        if(!daylight()&&!needsLight()){
            return Integer.bitCount(mask)==2&&b.people==1?Integer.numberOfTrailingZeros(mask&~(1<<id)):-1;
        }
        int k=seenLamp;
        if(k<0||k>5||k==id||(mask&1<<k)==0||time()-lastSignal>=280)return -1;
        if(daylight())return dayGood()&&missingGPS()<0?k:-1;
        return calLight&&b.id==k?k:-1;
    }
    String trialName(int k){
        String kind=mode==Room.CLASSIC||Room.split(mode)?(rival(k)?"Lawan":"Kawan"):
            Room.solo(mode)?"Lawan":"Peran saat mulai";
        return player(k)+"  •  "+kind;
    }
    int missingGPS(){
        int k=day.grid.missing(mask,time()+dayOffset);
        if(k>=0)return k;
        if(Room.outdoor(mode))for(int i=0;i<6;i++)if((mask&1<<i)!=0&&day.grid.err[i]>65)return i;
        return -1;
    }
    String waitLink(){
        if(time()-linkStamp<4600&&linkStamp>0)
            for(int k=1;k<6;k++)if((mask&1<<k)!=0&&latency[k]<0)return "Menunggu balasan "+player(k)+"…";
        return "Menunggu balasan jaringan…";
    }
    int level=1;
    String rank(){return level>=15?"Legenda":level>=10?"Elite":level>=6?"Veteran":level>=3?"Spesialis":"Pemula";}
    final int[] latency={-1,-1,-1,-1,-1,-1};
    long alignUntil,linkStamp;
    int alignRound,alignTarget;
    final FieldGame.Map radar=new FieldGame.Map();
    boolean linksReady(){
        if(!online||relinking)return !relinking;
        if(time()-linkStamp>4600||linkStamp<=0)return false;
        for(int i=1;i<6;i++)if((mask&1<<i)!=0&&latency[i]<0)return false;
        return true;
    }
    String alignHint(){
        if(!day.enabled)return "Nyalakan GPS di semua HP";
        if(time()>=alignUntil)return day.calibrated?"Arah terkoreksi • Bidik teman untuk memeriksa":"Sebar pemain. Bidik dada dengan stabil.";
        return ((alignUntil-time()+999)/1000)+" dtk  •  "+(day.calibrated?"Arah terkoreksi":("Bidik P"+(alignTarget+1)+" dari 12–48 m  •  "+day.samplesCal+"/5"));
    }
    long calibrationBase,calBest=Long.MAX_VALUE;
    String nearbyAddress="";
    int serverBackup=-1,serverPick=-1,serverUsed=-1,serverPort;
    boolean relinking,opening;
    String routeText(){
        return serverUsed<0?"Online":Relay.NAMES[serverUsed]+"  /  "+serverPort+(serverBackup>=0?" + "+Relay.NAMES[serverBackup]:"");
    }
    String routeChoice(){
        return "Server   ·   "+(serverPick<0?"Otomatis":Relay.NAMES[serverPick])+"    ›";
    }
    int roles,vips,bounty=-1,hidden,spent,energy=100,idle,footCount,kitPage;
    int assistTarget=-1,seenLamp=-1,readyGun=-1;
    long silenceUntil,canSaveUntil,evadeReady,slipping,decoy,aidStart,aidLast,nextAid,nextStep,nextPulse,streakEnd;
    long checkAt,calStamp,roundTrip=-1,offset,lastSignal,swipeAt,surgeAt;
    int series,lastDrop=-1,calCount;
    int[] pingLog=new int[4];
    int[][] figures=new int[6][8];
    long[] roundsAt=new long[6],newsAt=new long[3];
    String[] news={"","",""};
    boolean quiet,calLight,swipePrimed;
    float tilt,priorTilt;
    int red=42,options,events=127,bombs=1,rate=100,respawn=2200,seriesLength=1,banned,spot,job,tool;
    int dRed,dOpt,dEvents,dBombs,dRate,dRespawn,dSeries,dBanned,dSpot,tab,category;
    int event=-1,hot=-1,zone,secret=-1,seriesWinner=-1,gameNo,uses,extraBomb,returnNeed=-1,returnSteps,tempGun=-1;
    int quality=1,fps=60,commentary,aimDir=-1;
    long resultTime;
    int stepSpan=480;
    int cameraDetail=1,detectorDetail=1,batteryTemp=-1,markX,markY,markId;
    long markUntil;
    boolean thermal,hasRef;
    int refConsents;
    String refPin="";
    boolean saving(){return thermal||eco;}
    boolean inviting,outdoor,eco,paused,sun=true,calMotion,sharing,medals,details;
    long pauseWall,eventEnd,burnEnd,stealth,lastBreath,inspectAt=-10000,stepBob=-10000,swapAt=-10000,steadyEnd,panAt,lowAt,sampleAt,downWall,aidBoost,netAge;
    float shake,baseline=1,sensePeak;
    long pingMs=-1;
    FieldLog fieldLog;
    FieldKit.Aim practiceAim=new FieldKit.Aim();
    final FieldKit.Effects effects=new FieldKit.Effects();
    final FieldKit.Replay replay=new FieldKit.Replay();
    FieldKit.Network roundNetwork=new FieldKit.Network();
    FieldKit.Cup cup;
    int replayConsent,roundDown,initialGun,roundPlayers,peakTemp;
    long lastDownAt=-10000;
    String lastSummary="";
    long roundStart;
    boolean pendingCup,localReplay;
    String route132(){return !online?"Wi-Fi lokal":serverUsed==5?"Online • jalur Wi-Fi":"Online";}
    int effectsLevel(){return saving()||effects.reduced?0:quality;}
    boolean showPing=true;
    final int[] historyMs=new int[18];
    int pingCount,slowPeer=-1;
    void resetPing(){pingCount=0;slowPeer=-1;pingMs=-1;netAge=0;}
    void recordPing(long value,int who){
        if(value<0||value>30000)return;
        if(!paused&&!background&&screen==Screen.BATTLE){
            roundNetwork.add((int)value);
            if(fieldLog!=null)fieldLog.ping((int)value);
        }
        if(time()-netAge>4300)pingCount=0;
        historyMs[pingCount++%historyMs.length]=(int)value;
        netAge=time();pingMs=value;slowPeer=who;
    }
    void peerPing(){
        int slow=-1;
        for(int i=1;i<6;i++)if((mask&(1<<i))!=0&&latency[i]>=0&&(slow<0||latency[slow]<latency[i]))slow=i;
        if(slow>=0)recordPing(latency[slow],slow);
    }
    int changePanel(int direction){
        int[] values={0,10,20,35,50,65};
        for(int i=0;i<values.length;i++)if(opacity==values[i])return values[Math.max(0,Math.min(values.length-1,i+direction))];
        return 10;
    }
    int[] jobs=new int[6],carrier=new int[2],pointsField=new int[2],plates=new int[6],buff=new int[6],progress=new int[6],confirm={-1,-1,-1,-1,-1,-1},objectives=new int[6],wins=new int[6],campers=new int[6],survivors=new int[6];
    final String[] prize={"MVP","Sharpshooter","Marathon Man","Guardian","Terminator","Camper","Lucky Survivor","Bullet Donation"};
    boolean opt(int flag){return (options&flag)!=0;}
    boolean hazard(){return mode==Room.HOT||mode==Room.TRAITOR||mode==Room.CONTRACT||mode==Room.CHAMBER;}
    int colorSide(int i){return Room.split(mode)?Room.side(red,i):i&1;}
    int mySide(){return colorSide(id);}
    int members(int k){return (k==1?red:~red)&mask;}
    int maxHP(int k){return mode==Room.CROWN&&Room.side(roles,k)==1?160:mode==Room.CHAMBER?100:mode==Room.BOSS&&Room.side(roles,k)==1?350:mode==0||screen==Screen.PRACTICE?100:Room.jobHP(jobs[k],opt(1));}
    boolean has(int bit){return screen==Screen.BATTLE&&(buff[id]&bit)!=0;}
    boolean canUseJob(int k){return screen==Screen.BATTLE&&mode!=Room.CHAMBER&&opt(1)&&jobs[id]==k;}
    boolean skillPassive(){return Handbook.passive(skill);}
    // Browsing and actually equipping an item are separate operations.
    int bookTab,preview;
    boolean gearLocked(){return screen==Screen.ROOM&&((ready&(1<<id))!=0||dayPending);}
    int equipped(int page){
        return page==0?skill:page==1?grenade:page==2?job:tool;
    }
    void openKitTab(int page){
        bookTab=page;preview=equipped(page);
        if(page==0)kitPage=Handbook.group(skill);
    }
    boolean equippedNow(){
        if(bookTab==1)return preview<3?grenade==preview:preview<5?healthKit==preview-3:true;
        return preview==equipped(bookTab);
    }
    String unavailable(){
        int k=preview;
        boolean demo=screen==Screen.PRACTICE;
        if(bookTab==0){
            if(!enabled())return hazard()?"Mode ini tanpa skill.":"Skill dimatikan admin di tab Ronde.";
            if(k>=27&&(demo||!Room.outdoor(mode)))return "Khusus mode Lapangan dengan GPS.";
            if(!perkAllowed(k)){
                if(k==31)return "Perlu rekan satu tim di Lapangan.";
                if(k==19)return "Perlu nyawa terbatas di TDM, FFA atau Bounty.";
                return "Butuh rekan setim dan minimal 3 pemain.";
            }
            if(demo&&(k==15||k==26||k==19))return "Gunakan saat bermain bersama teman.";
        }else if(bookTab==1){
            if(!demo&&hazard())return "Mode ini tanpa item.";
            if(k>=5)return !demo&&mode==Room.ROYAL?"Tidak tersedia di Battle Royale.":"Otomatis dibawa setiap ronde.";
        }else if(bookTab==2){
            if(mode==Room.CHAMBER)return "Mode satu peluru tanpa class.";
            if(!opt(1))return "Admin bisa mengaktifkan Class di tab Tim.";
        }else{
            if(hazard()||mode==Room.ROYAL)return "Tanpa alat taktis di mode ini.";
            if(!toolAllowed(k))return k==5?"Perlu nyawa terbatas di TDM atau VIP.":"Aktifkan misi langkah atau Black Market.";
        }
        return gearLocked()?"Batalkan siap untuk mengganti pilihan.":"";
    }
    boolean kitAction(String key){
        if(key.startsWith("bookTab"))openKitTab(key.charAt(7)-48);
        else if(key.startsWith("group")){
            kitPage=key.charAt(5)-48;
            preview=Handbook.group(skill)==kitPage?skill:Handbook.PICKS[kitPage][0];
        }else if(key.startsWith("peek"))preview=Integer.parseInt(key.substring(4));
        else if(key.equals("applyKit")&&unavailable().isEmpty()){
            if(bookTab==0){
                skill=preview;
                if(!toolAllowed(tool))tool=4;
            }else if(bookTab==1){
                if(preview<3)grenade=preview;else healthKit=preview-3;
            }else if(bookTab==2)job=preview;
            else tool=preview;
            return true;
        }
        return false;
    }
    boolean perkAllowed(int k){
        if(k>=27)return Room.outdoor(mode)&&(k!=31||Room.split(mode)&&Integer.bitCount(members(mySide()))>=2);
        if(screen==Screen.PRACTICE)return true;
        if(k==19)return Room.secondChance(mode,limit);
        if(k==15||k==26)return Room.teammateMode(mode)&&Integer.bitCount(mask)>2&&(Room.special(mode)||Integer.bitCount(mode==0?mask&((id&1)==0?21:42):members(mySide()))>1);
        return true;
    }
    boolean toolAllowed(int k){return k==5?Room.canAid(mode)&&limit>0:k!=3||walking||enabled()&&skill==23;}
    boolean blocked(int n){return mode!=Room.GUN&&mode!=Room.CHAMBER&&(banned&(1<<n))!=0;}
    boolean teamsOk(){int n=Room.minimum(mode);
        if(Integer.bitCount(mask)<n)return false;
        if(Room.split(mode))return Integer.bitCount(members(0))>=n/2&&Integer.bitCount(members(1))>=n/2;
        return mode!=0||(mask&21)!=0&&(mask&42)!=0;
    }
    String whoAmI(){
        if(mode==Room.TRAITOR)return secret==1?"Kamu penyusup":"Kamu warga";
        if(mode==Room.CONTRACT)return secret<0?"Kontrak baru":"Targetmu  •  "+player(secret);
        if(mode==Room.BOSS||Room.infected(mode)||mode==Room.HUNT||mode==Room.SPY)return meRole();
        return Room.solo(mode)?"Solo":mySide()==0?"Tim Biru":"Tim Merah";
    }
    int capacity(){return mode==Room.CHAMBER&&screen==Screen.BATTLE?1:gun().capacity;}
    int reloadMs(){return mode==Room.CHAMBER&&screen==Screen.BATTLE?6000:Room.reloadTime(gunIndex,canUseJob(0)||has(4));}
    boolean confirmSelf(){return screen==Screen.BATTLE&&mode==Room.CONFIRM&&confirm[id]>=0;}
    int helpMs(){return aidBoost>time()?1500:canUseJob(1)?3000:5000;}
    int stepDelay(){return saving()?42:fps==30?32:fps==45?22:16;}
    float instability(){return Math.min(1,shake/(2.6f*baseline))*(canUseJob(4)?.48f:1)*(time()<steadyEnd?.48f:1);}
    String teamTitle(int s){
        return s<0?"Seri":Room.solo(mode)?player(s):mode==Room.BOSS?(s==1?"Raksasa":"Skuad"):
          mode==Room.SPY?(s==1?"Agen":"Penjaga"):mode==Room.TRAITOR?(s==1?"Penyusup":"Warga"):Room.infected(mode)?(s==1?"Zombie":"Manusia"):
          mode==Room.HUNT?(s==1?"Pemburu":"Pelari"):s==0?"Tim Biru":"Tim Merah";
    }
    int medal(int n){
        if(n==0)return mvp();
        int best=-1,top=0;
        for(int i=0;i<6;i++)if((roster&(1<<i))!=0&&(mask&(1<<i))!=0){
            int[] v=figures[i];
            int score=n==1?(v[1]>=3?v[2]*10000/v[1]:0):n==2?v[5]:n==3?v[6]:n==4?v[0]:n==5?campers[i]:n==6?(survivors[i]>0?400-survivors[i]:0):v[1]-v[2];
            if(score>top){top=score;best=i;}
        }
        return best;
    }
    String metric(int n,int i){
        if(i<0)return "—";
        int[] v=figures[i];
        return n==0?v[7]+" poin":n==1?Math.round(v[2]*100f/Math.max(1,v[1]))+"%":n==2?v[5]+" langkah":n==3?v[6]+" revive":n==4?v[0]+" KO":n==5?campers[i]+" dtk":n==6?survivors[i]+" HP":(v[1]-v[2])+" luput";
    }
    boolean sunlit(){return sun&&feed.luma>=153;}
    
    boolean duelLocked(){return screen==Screen.BATTLE&&mode==Room.HUNT&&elapsedWalk()<Room.HIDE;}
    boolean hunter(){return mode==Room.HUNT&&(roles&(1<<id))!=0;}
    boolean savable(){return out()&&time()<canSaveUntil;}
    boolean rival(int k){return mode==Room.TRAITOR?id!=k:Room.split(mode)?colorSide(k)!=mySide():Room.rivals(mode,roles,id,k);}
    String meRole(){return mode==Room.TRAITOR?(secret==1?"Penyusup":"Warga"):Room.role(mode,roles,vips,id);}
    boolean isGhost(int k){return k>=0&&(hidden&(1<<k))!=0;}
    int mvp(){
        int best=-1,top=-1;
        for(int j=0;j<6;j++)if((roster&(1<<j))!=0&&(mask&(1<<j))!=0){
            int[] v=figures[j];
            int total=v[7]+v[4]*12+v[6]*30;
            if(total>0&&total>top){top=total;best=j;}
        }
        return best;
    }
    boolean seesBody(){Vision.Box b=feed.target;return cameraHealthy()&&b!=null&&time()>=b.stamp&&time()-b.stamp<280&&b.steady&&b.onTarget()&&!b.crowded;}
    String lightLevel(){return !cameraHealthy()?"Menunggu kamera":feed.luma<43?"Terlalu gelap":feed.luma>205?"Terlalu terang":"Cukup terang";}
    String ping(){
        if(id==0)return slowPeer>0&&time()-netAge<4300?"P"+(slowPeer+1)+"  •  "+pingMs+" ms":"Menunggu tamu";
        if(calCount==0||time()-calStamp>3200)return "Menunggu respons";
        if(pingCount>=6 && time()-netAge<3200){
            int n=Math.min(pingCount,historyMs.length), fast=0;
            for(int i=0;i<n;i++)if(historyMs[i]<60)fast++;
            return roundTrip+" ms • "+fast+"/"+n+" <60";
        }
        int lo=99999,hi=0;
        for(int i=0;i<Math.min(4,calCount);i++){lo=Math.min(lo,pingLog[i]);hi=Math.max(hi,pingLog[i]);}
        return (serverUsed==5?"Wi-Fi cepat":calCount<3?"Mengukur":lo>700?"Lambat":hi>300||hi-lo>145?"Fluktuatif":"Stabil")+"  •  "+roundTrip+" ms";
    }
    void headlineEvent(int who,int target,int stamp,int bonus){
        if(Room.secret(mode))return;
        for(int i=2;i>0;i--){news[i]=news[i-1];newsAt[i]=newsAt[i-1];}
        newsAt[0]=time();news[0]=player(who)+"   ›   "+(mode==Room.CLASSIC?target==0?"Biru":"Merah":player(target))+(bonus==1?"  +50":"");
        if(stamp>0&&(stamp==1||id==who)){series=stamp;streakEnd=time()+1500;}
    }
    final long[] rescueEnd=new long[6];
    long activeUntil;
    int lastFeet;
    final int[] buzz={14,32,21,36,48,9,52,17,41,12};
    final Deck[] layouts={new Deck(),new Deck()};
    final Trail trail=new Trail();
    boolean walking,draftWalking,noSensor,editHud;
    long practiceStart,lastWalkRequest;
    int elapsedWalk(){return (int)(screen==Screen.PRACTICE?time()-practiceStart:duration-left());}
    boolean mission(){return screen==Screen.PRACTICE||screen==Screen.BATTLE&&walking;}
    int mode,limit,duration=60000,revision,aimed=-1,winner=-1,roster;
    int draftMode,draftLife,draftDuration;
    int opacity=10,brightness=100,buttonSize=100,sight;
    boolean leftHand,showLabels=true,showWeapon=true;
    final long[] blindEnd=new long[6],stallEnd=new long[6];
    long trainingRocket,deathUntil;
    int killer=-1;
    boolean showImpact;
    int impactBy=-1,impactGun=-1;
    void clearImpact(){impactBy=impactGun=-1;}
    boolean visibleImpact(){return showImpact&&!Room.secret(mode)&&event!=3&&!has(16)&&!blind();}
    String impactText(){
        if(!visibleImpact()||impactBy<0||time()-lastDamage>=1800)return "";
        return Gun.valid(impactGun)?"Kena  •  "+player(impactBy)+" / "+Gun.ALL[impactGun].name:
            "Kena  •  "+player(impactBy);
    }
    String killerText(){
        if(killer<0||Room.secret(mode))return "";
        String gun=visibleImpact()&&killer==impactBy&&Gun.valid(impactGun)?" / "+Gun.ALL[impactGun].name:"";
        return "Dikalahkan "+player(killer)+gun+"    •    ";
    }
    boolean blind(){return blindEnd[me()]>time();}
    boolean stalled(){return stallEnd[id]>time();}
    boolean defeated(){
        return screen==Screen.BATTLE&&(out()||safe[me()]>0||time()<deathUntil)||
               screen==Screen.RESULTS&&time()<deathUntil;
    }
    boolean identifying,editing,tuning,draftSkills;
    final int[] lives=new int[6],ko=new int[6],teamKo=new int[2],teamScore=new int[2];
    int slot(int i){return Room.slot(mode,i);}
    int me(){return slot(id);}
    boolean out(){return screen==Screen.BATTLE&&hp[me()]<=0;}
    boolean strictDuel,draftDuel,online=true,consent,lit;
    long nextSync;
    final Tracker.Sync sync=new Tracker.Sync();
    final Daylight day=new Daylight();
    boolean dayConsent,dayPending,resumeDay;
    long nextClock,clockAt,clockWindow,clockBest=Long.MAX_VALUE,dayOffset,lastGridSend;
    String testStage="";
    boolean needsLight(){return strictDuel;}
    boolean daylight(){return !strictDuel&&(screen==Screen.ROOM||screen==Screen.BATTLE)&&(Room.outdoor(mode)||opt(16)||Integer.bitCount(screen==Screen.BATTLE?roster:mask)>2);}
    boolean clockGood(){return clockAt>0&&time()-clockAt<4200;}
    boolean dayGood(){return day.enabled&&clockGood()&&(!Room.outdoor(mode)||day.err<=65)&&day.device(time()).isEmpty()&&day.grid.fresh(id,time()+dayOffset);}
    String dayStatus(){
        String msg=day.device(time());
        if(msg.isEmpty()&&Room.outdoor(mode)&&day.err>65)return "GPS ±"+Math.round(day.err/10f)+" m • Tunggu";
        if(!msg.isEmpty())return msg;
        if(!clockGood())return "Menyinkronkan…";
        if(!day.grid.fresh(id,time()+dayOffset))return "Mengirim posisi…";
        return day.meter(time());
    }
    int dayAim(Vision.Box b){
        if(Room.outdoor(mode)&&day.err>65)return day.resetAim("Tunggu GPS lebih presisi");
        if(!clockGood()||relinking)return day.resetAim(day.enabled?"Menyinkronkan…":"Aktifkan GPS");
        day.aspect=feed.imageRatio;return day.aim(id,mask,b,time(),dayOffset,feed.frameFov,zoom);
    }
    boolean linked(){return !relinking&&needsLight()&&consent&&sync.valid(time())&&time()-lastSnapshot<1350&&feed.hasLamp;}
    boolean available(){return feed.hasLamp&&!feed.failedLamp;}
    final Escape escape=new Escape();
    Vision.Box aimBox;
    long rocketEnd;
    int rocketFrom=-1;
    boolean dodged;
    boolean incoming(){return rocketEnd>time();}
    boolean duel(){return !Room.outdoor(mode)&&!opt(16)&&!strictDuel&&Integer.bitCount(roster)==2&&roster==mask;}
    boolean friend(){return aimed>=0&&aimed!=id&&!rival(aimed);}
    boolean canTarget(int k){return k>=0&&k<6&&(mask&(1<<k))!=0&&k!=id&&(rival(k)||opt(4)&&Room.split(mode))&&(mode!=Room.HOT||hot==id)&&(mode!=Room.CONTRACT||secret==k)&&!isGhost(k)&&hp[slot(k)]>0;}
    int other(){return screen==Screen.PRACTICE?1:canTarget(aimed)?slot(aimed):me();}
    boolean centered(){return aimBox!=null&&aimBox.confidence>0&&aimBox.onTarget()&&!aimBox.crowded;}
    void refreshAim(){
        int prior=aimed;
        aimed=-1;
        Vision.Box b=feed.target;
        aimBox=feed.live&&b!=null&&time()>=b.stamp&&time()-b.stamp<280?b:null;
        if(screen!=Screen.BATTLE||relinking){if(prior>=0)trigger=false;return;}
        if(daylight()&&(!centered()||!b.steady||time()-lastSnapshot>1600))
            day.resetAim(aimBox!=null&&aimBox.crowded?"Pemain bertumpuk":time()-lastSnapshot>1600?"Tunggu jaringan":"Bidik satu tubuh");
        if(centered()&&b.steady&&time()-lastSnapshot<=1600){
            int k=daylight()?dayAim(b):duel()?(b.people==1?Integer.numberOfTrailingZeros(mask&~(1<<id)):Tracker.NONE):linked()?b.id:Tracker.NONE;
            if(k>=0&&k<6&&k!=id&&(mask&(1<<k))!=0){
                int cue=day.shirts.check(k,mask,daylight()&&b.track!=0?b.consensus:b.shirt);
                if(daylight()&&b.track!=0&&cue==0&&day.shirts.check(k,mask,b.shirt)<0){
                    day.resetAim("Cek ulang warna");trigger=false;return;
                }
                if(cue<0){day.resetAim("Baju berbeda • Bidik ulang");trigger=false;return;}
                if(cue>0&&daylight())day.hint=player(k)+" • Baju cocok";
                aimed=k;
            }
        }
        if(prior>=0&&prior!=aimed)trigger=false;
    }
    boolean winnerIsMe(){return winner==(Room.solo(mode)?id:Room.special(mode)?(roles>>id)&1:mySide());}
    String player(int k){return "P"+(k+1);}
    static final int AIM_NONE=0,AIM_WAIT=1,AIM_READY=2,AIM_FRIEND=3,AIM_SHIELD=4;
    boolean cueBuzz=true,aimShapes=false;
    int buzzTarget=-1;
    long nextAimBuzz,lastZoneBuzz=-10000;
    boolean wouldHit(int dest){
        return onHuman()&&safe[dest]<=0&&!guarded(dest)&&!(gunIndex==6&&instability()>.67f);
    }
    int shotInterval(){
        return has(8)||screen==Screen.PRACTICE&&skill==20&&activeUntil>time()?gun().interval*80/100:gun().interval;
    }
    int aimState(){
        if(event==3||aimBox==null||!aimBox.onTarget()||impaired())return AIM_NONE;
        if(friend())return AIM_FRIEND;
        if(!nearHuman())return AIM_WAIT;
        int dest=other();
        if(safe[dest]>0||guarded(dest))return AIM_SHIELD;
        if(!wouldHit(dest)||charging>0||clip<=0||stalled()||time()-lastShot<shotInterval()
                ||paused||defeated()||duelLocked()||!feed.live||screen==Screen.BATTLE&&
                (left()<=0||left()>duration||time()-lastSnapshot>1600))return AIM_WAIT;
        return AIM_READY;
    }
    // Select the earliest danger first, using the same host clock as the radar.
    Room.Zone radarZone(long clock){
        Room.Zone show=null;
        int priority=-1;
        for(Room.Zone z:zones){
            if(z==null||z.end<=clock||z.source!=id&&!rival(z.source))continue;
            int rank=z.source==id?1:!Room.Zone.usable(day.grid,id,clock)?2:
                z.meters(day.grid,id)<=Room.Zone.RADIUS?4:z.meters(day.grid,id)<10?3:0;
            if(rank>priority||rank==priority&&z.end<show.end){priority=rank;show=z;}
        }
        return show;
    }
    // Half the diagonal of a GPS grid cell adds about 0.8 m of rounding uncertainty.
    double zoneError(){return day.grid.err[id]*.1+.8;}
    double exitAngle(Room.Zone z,long t){
        long clock=t+dayOffset;
        if(!clockGood()||!day.device(t).isEmpty()||day.n==0||day.accuracy[(day.n-1)%day.when.length]>18
                ||!z.inside(day.grid,id,clock)||z.meters(day.grid,id)<=zoneError())return Double.NaN;
        return Daylight.wrap(Math.toDegrees(Math.atan2(z.east(day.grid,id),z.north(day.grid,id)))-day.facing());
    }
    void feedbackCues(long t){
        if(!cueBuzz||paused||background||editHud||tuning||outdoor||blind())return;
        long clock=t+dayOffset;
        Room.Zone z=daylight()&&clockGood()?radarZone(clock):null;
        if(z!=null&&day.enabled&&z.inside(day.grid,id,clock)){
            long wait=Math.max(160,Math.min(800,(z.end-clock)/5));
            if(t-lastZoneBuzz>=wait){vibrate(32);lastZoneBuzz=t;}
            return;
        }
        lastZoneBuzz=-10000;
        int target=screen==Screen.PRACTICE?6:aimed;
        if(aimState()!=AIM_READY){
            if(!onHuman()||friend()||event==3)buzzTarget=-1;
            return;
        }
        if(target!=buzzTarget&&t>=nextAimBuzz&&!trigger){vibrate(16);nextAimBuzz=t+500;}
        buzzTarget=target;
    }
    // End of renderer helpers.
    void persistDeck(){
        getPreferences(0).edit().putString("portrait9",layouts[0].pack()).putString("landscape9",layouts[1].pack()).apply();
    }
    String packPreset(){
        return "PA12/"+opacity+"/"+brightness+"/"+buttonSize+"/"+sight+"/"+(leftHand?1:0)+(showLabels?1:0)+(showWeapon?1:0)+"/"+layouts[0].pack()+"/"+layouts[1].pack();
    }
    boolean usePreset(String code){
        if(code==null||code.length()>1600)return false;
        try{
            String[] t=code.trim().split("/",-1);
            if(t.length!=8||!("PA10".equals(t[0])||"PA11".equals(t[0])||"PA12".equals(t[0]))||!t[1].matches("0|10|20|35|50|65")||!t[2].matches("60|70|80|90|100")||
               !t[3].matches("80|90|100|110")||!t[4].matches("[0-3]")||!t[5].matches("[01]{3}"))return false;
            Deck[] test={new Deck(),new Deck()};
            for(int k=0;k<2;k++){test[k].load(t[k+6]);if(!"PA12".equals(t[0])){if(!test[k].pack().startsWith(t[k+6])||!t[k+6].endsWith("|")||t[k+6].split("[|]").length!=("PA10".equals(t[0])?19:22))return false;}
                else if(!test[k].pack().equals(t[k+6]))return false;}
            opacity=Integer.parseInt(t[1]);brightness=Integer.parseInt(t[2]);
            buttonSize=Integer.parseInt(t[3]);sight=Integer.parseInt(t[4]);
            leftHand=t[5].charAt(0)=='1';showLabels=t[5].charAt(1)=='1';showWeapon=t[5].charAt(2)=='1';
            layouts[0]=test[0];layouts[1]=test[1];persistDeck();tuning=true;localDisplay("finishDisplay");return true;
        }catch(RuntimeException bad){return false;}
    }
    void localDisplay(String name){
        if(name.equals("display")){
            tuning=true;trigger=false;
        }else if(tuning){
            if(name.equals("arrange")){
                tuning=false;editHud=true;trigger=false;
            }
            if(name.equals("aimShapes"))aimShapes=!aimShapes;
            if(name.equals("cueBuzz"))cueBuzz=!cueBuzz;
            if(name.equals("quiet"))quiet=!quiet;
            if(name.equals("pingGraph"))showPing=!showPing;
            if(name.equals("impact")||name.equals("defaults")&&showImpact){
                showImpact=!showImpact;clearImpact();
                if(net!=null)net.send(showImpact?"DETAIL 1":"DETAIL 0");
            }
            if(name.equals("dark"))brightness=Math.max(60,brightness-10);
            if(name.equals("bright"))brightness=Math.min(100,brightness+10);
            if(name.equals("thin"))opacity=changePanel(-1);
            if(name.equals("solid"))opacity=changePanel(1);
            if(name.equals("smaller"))buttonSize=Math.max(80,buttonSize-10);
            if(name.equals("bigger"))buttonSize=Math.min(110,buttonSize+10);
            if(name.equals("hand"))leftHand=!leftHand;
            if(name.equals("labels"))showLabels=!showLabels;
            if(name.equals("model"))showWeapon=!showWeapon;
            if(name.matches("sight[0-3]"))sight=name.charAt(5)-48;
            if(name.equals("defaults")){
                sight=0;aimShapes=false;buttonSize=brightness=100;opacity=10;showPing=cueBuzz=true;
                leftHand=false;showLabels=showWeapon=true;
            }
            if(name.equals("finishDisplay"))tuning=false;
            showGun();
            getPreferences(0).edit().putInt("light5",brightness).putInt("panel123",opacity).putBoolean("ping123",showPing)
                .putBoolean("showImpact",showImpact)
                .putInt("size8",buttonSize).putInt("sight8",sight).putBoolean("left8",leftHand)
                .putBoolean("labels8",showLabels).putBoolean("model8",showWeapon).putBoolean("quiet10",quiet).putBoolean("cueBuzz",cueBuzz)
                .putBoolean("aimShapes",aimShapes).apply();
        }
        overlay.clearTouch();overlay.invalidate();
    }
    void editRules(String n){
        if(!editing)return;
        if(n.startsWith("tab"))tab=n.charAt(3)-48;
        if(n.startsWith("category")){
            category=n.charAt(8)-48;
            if(Room.category(draftMode)!=category)draftMode=Room.category(mode)==category?mode:Room.GROUPS[category][0];
        }
        if(n.startsWith("flag"))dOpt^=Integer.parseInt(n.substring(4));
        if(n.startsWith("event"))dEvents^=1<<(n.charAt(5)-48);
        if(n.startsWith("ban")){
            int next=dBanned^(1<<Integer.parseInt(n.substring(3)));
            if(next<1023)dBanned=next;else say("Sisakan satu senjata.");
        }
        if(n.startsWith("side"))dRed^=1<<(n.charAt(4)-48);
        if(n.equals("mix")){
            ArrayList<Integer> ids=new ArrayList<>();
            for(int i=0;i<6;i++)if((mask&(1<<i))!=0)ids.add(i);
            Collections.shuffle(ids);dRed=42&~mask;for(int i=1;i<ids.size();i+=2)dRed|=1<<ids.get(i);
        }
        if(n.equals("std"))dRed=42;
        if(n.equals("bombs"))dBombs=dBombs%3+1;
        if(n.equals("cd"))dRate=dRate==125?75:dRate+25;
        if(n.equals("respawn"))dRespawn=dRespawn==2200?4000:dRespawn==4000?6000:2200;
        if(n.equals("series"))dSeries=dSeries==5?1:dSeries+2;
        if(n.equals("spot"))dSpot=(dSpot+1)%Room.FIELD.length;
    }
    void tactical(String n){
        if(net==null||screen!=Screen.BATTLE||!motionAllowed()||impaired())return;
        refreshAim();int j=aimed;
        if(n.equals("goal")){
            if(Room.outdoor(mode)&&Room.split(mode)){net.send("MARK");return;}
            if(mode==Room.HILL){net.send("CLAIM");say("Zona aktif  •  Perbarui tiap 5 detik");}
            if(mode==Room.RELAY){
                if(carrier[mySide()]!=id||progress[id]<8){say("Pembawa perlu 8 langkah.");return;}
                if(!friend()||hp[j]<1){say("Bidik rekan yang masih aktif.");return;}
                net.send("PASS "+j);
            }
            if(mode==Room.CONFIRM){
                if(j<0||confirm[j]!=id||aimBox==null||zoom!=1||aimBox.b-aimBox.t<.42f){say("Pada 1×, bidik tubuh lebih dekat.");return;}
                net.send("TAKE "+j);
            }
        }else if(n.equals("tactic")){
            if(uses<=0)return;
            if(tool==2&&Room.outdoor(mode)){net.send("TOOL");return;}
            if(tool==5){
                if(!friend()||rescueEnd[j]<=time()){say("Bidik rekan yang bisa ditolong.");return;}
            }else if(tool<=2||tool==6){
                if(!nearHuman()||!rival(j)){say("Kunci satu lawan dahulu.");return;}
            }else if(tool==3&&energy>=100){say("Stamina penuh.");return;}
            net.send("TOOL"+(tool==3||tool==4?"":" "+j));
        }
    }
    void setPause(boolean freeze){
        long t=time();if(paused==freeze)return;
        paused=freeze;trigger=false;overlay.clearTouch();assistTarget=-1;trackMotion(false);lit=false;feed.lamp(false);feed.matchStart=-1;sync.reset();
        if(freeze){
            pauseWall=t;outdoor=calMotion=editHud=tuning=false;zoomTo(1);nextSync=0;
        }else{
            long delta=Math.max(0,t-pauseWall);nextSync=0;
            if(charging>0)charging+=delta;
            if(rocketEnd>pauseWall)rocketEnd+=delta;
            if(cooldown>pauseWall)cooldown+=delta;
            if(deathUntil>pauseWall)deathUntil+=delta;
            if(stealth>pauseWall)stealth+=delta;
            if(activeUntil>pauseWall)activeUntil+=delta;
        }
    }
    void weaponChange(int n){
        gunIndex=n;clip=capacity();charging=flash=lastShot=-10000;swapAt=time();trigger=false;zoomTo(1);
    }
    void sampleMovement(long t,float x,float y,float z){
        float g=(float)Math.sqrt(x*x+y*y+z*z);
        if(calMotion){
            if(g>6&&g<16)sensePeak=Math.max(sensePeak,Math.abs(g-9.81f));
            if(t-sampleAt>3500){baseline=Math.max(.65f,Math.min(1.6f,sensePeak/3));calMotion=false;saveField();}
            return;
        }
        shake=.88f*shake+.12f*Math.abs(g-9.81f);
        if(g<7.85f)lowAt=t;
        if(lowAt>0&&g>11.4f&&t-lowAt>100&&t-lowAt<610){steadyEnd=t+1900;lowAt=0;}
    }
    void roomOptions(String name){
        if(screen!=Screen.ROOM||id!=0||net==null)return;
        if(name.equals("rules")){
            dRed=red;dOpt=options;dEvents=events;dBombs=bombs;dRate=rate;dRespawn=respawn;dSeries=seriesLength;dBanned=banned;dSpot=spot;
            tab=0;category=Room.category(mode);
            draftMode=mode;draftLife=limit;draftDuration=duration;draftSkills=skills;draftDuel=strictDuel;draftWalking=walking;editing=true;
        }else if(editing){
            editRules(name);if(name.startsWith("mode")){draftMode=Integer.parseInt(name.substring(4));category=Room.category(draftMode);}
            if(name.equals("skills"))draftSkills=!draftSkills;
            if(name.equals("strict")&&!Room.outdoor(draftMode)){
                if(draftDuel){draftDuel=false;dOpt|=16;}
                else if((dOpt&16)!=0)dOpt&=~16;
                else draftDuel=true;
            }
            if(name.equals("saveRules")&&Room.outdoor(draftMode)){draftDuel=false;dOpt&=~16;}
            if(name.equals("walking"))draftWalking=!draftWalking;
            if(name.equals("shorten"))draftDuration=draftDuration<=30000?600000:draftDuration-30000;
            if(name.equals("extend"))draftDuration=draftDuration>=600000?30000:draftDuration+30000;
            if(name.equals("fewer"))draftLife=(draftLife+15)%16;
            if(name.equals("more"))draftLife=(draftLife+1)%16;
            if(name.equals("saveRules")){
                editing=false;
                net.send("CFG "+dOpt+" "+dEvents+" "+dBombs+" "+(dRate/25-3)+" "+(dRespawn==2200?0:dRespawn/2000-1)+" "+dSeries+" "+dBanned+" "+dSpot);
                net.send("TEAMS "+dRed);
                net.send("SET "+draftMode+" "+draftDuration+" "+draftLife+" "+(draftSkills?1:0)+" "+(draftDuel?1:0)+" "+(draftWalking?1:0));
            }
        }
        overlay.clearTouch();overlay.invalidate();
    }
    void updateLight(){
        if(screen!=Screen.BATTLE||net==null||background||paused||relinking)return;
        long t=time();
        if(t>=nextSync){
            nextSync=t+(!needsLight()?1120:sync.valid(t)?(left()>duration?450:1250):490);
            if(id>0&&pingMs>=0&&pingMs<10000&&t-netAge<4100)net.send("LAT "+pingMs);
            net.send("SYNC "+t);
        }
        if(!needsLight()||!consent)return;
        boolean active=linked()&&(!defeated()||savable()||confirmSelf())&&!duelLocked()&&feed.live&&left()>0&&cameraHealthy();
        feed.matchStart=active?sync.start:-1;
        boolean on=active&&Tracker.emit(id,roster,t-sync.start);
        if(on!=lit){lit=on;feed.lamp(on);}
    }
    int zoom=1,bag=15;
    boolean skills,preparing;
    int grenade,healthKit,skill;
    final long[] jamEnd=new long[6],armorEnd=new long[6],clearEnd=new long[6];
    final int[] healing=new int[6],incomingType=new int[6];
    long cooldown,healTick;
    static final String[] SKILL=Room.SKILL;
    boolean jammed(){return jamEnd[me()]>time();}
    boolean impaired(){return smoke()||jammed()||blind();}
    boolean enabled(){return screen==Screen.PRACTICE||skills&&!hazard();}
    void applySkill(int who,int k){
        int team=slot(who);
        if(k==1)armorEnd[team]=time()+3000;
        if(k==2){smokeEnd[team]=jamEnd[team]=blindEnd[team]=0;if(!rival(who))stallEnd[id]=0;clearEnd[team]=time()+4000;}
        if(who==id){
            cooldown=time()+(screen==Screen.PRACTICE?6500:Room.castDelay(k,rate));
            if(k==17)stealth=time()+6000;
            if(k>=9){
                activeUntil=time()+(k==9?3000:k==13?5000:k==10||k==11||k==20?4000:k==17?6000:0);
                say(SKILL[k]+"  •  "+(screen==Screen.PRACTICE?"Simulasi":"Aktif"));
            }
            if(k==5)say(screen==Screen.PRACTICE?"Gelap mengenai target":"Gelap  •  Pandangan lawan tertutup");
            if(k==6)say(screen==Screen.PRACTICE?"Macet mengenai target":"Macet  •  Senjata lawan terkunci");
            if(k==7)say("Pasok  •  Satu alat kembali");
            if(k==8)say("Redam  •  Serangan dibatalkan");
            if(k==4){medAt=time();say("Pulih  •  Hingga +24 HP");}
            if(k==0){charging=-10000;clip=capacity();sound("load");}
            else sound("tag");
            vibrate(18);
        }
    }
    void cast(){
        if(!inPlay()||out()||!enabled()||choosing||preparing||time()<cooldown)return;
        if(screen==Screen.BATTLE&&(left()<=0||left()>duration||safe[me()]>0||time()-lastSnapshot>1600))return;
        if(skillPassive()){say(SKILL[skill]+" aktif otomatis.");return;}
        if(event==6&&screen==Screen.BATTLE){say("Skill dinonaktifkan sementara.");return;}
        if(skill>=27&&!Room.outdoor(mode)){say("Pilih skill lain di luar mode Lapangan.");return;}
        if(skill==23&&energy<40){say("Perlu 40 stamina.");return;}
        if(skill==26&&screen==Screen.BATTLE){
            refreshAim();if(!friend()||impaired()||hp[slot(aimed)]<1){say("Bidik satu rekan.");return;}
            if(net!=null)net.send("CAST "+aimed);return;
        }
        if((skill==25||skill==27)&&screen==Screen.BATTLE){
            refreshAim();if(!nearHuman()||!rival(aimed)||impaired()){say("Bidik lawan dahulu.");return;}
            if(net!=null)net.send("CAST "+aimed);return;
        }
        if(time()<silenceUntil&&skill!=22){say("Skill terkena EMP.");return;}
        if(screen==Screen.BATTLE&&walking&&energy<30){say("Butuh 30 stamina. Coba melangkah.");return;}
        if(skill==15&&screen==Screen.BATTLE){
            refreshAim();
            if(!friend()||impaired()||hp[slot(aimed)]<=0||hp[slot(aimed)]>=maxHP(slot(aimed))){say("Bidik rekan yang terluka.");return;}
            if(net!=null)net.send("CAST "+aimed);return;
        }
        if(skill==0&&clip>=gun().capacity){say("Peluru masih penuh.");return;}
        if((skill==1&&armorEnd[me()]>time())||(skill==2&&clearEnd[me()]>time())){say("Skill masih aktif.");return;}
        if(skill==4&&hp[me()]>=maxHP(me())){say("HP masih penuh.");return;}
        if(skill==5&&impaired()){say("Tunggu gangguan berakhir.");return;}
        if(skill==7&&Room.supply(mode,bag)==0){say("Perlengkapan masih penuh.");return;}
        if(skill==3||skill==6||skill==14||skill==16){
            if(screen==Screen.PRACTICE){
                if(skill==3){
                    if(trainingRocket>time()){say("Rudal masih meluncur.");return;}
                    trainingRocket=time()+Escape.TIME;say("Rudal menuju target latihan");
                }else if(skill==6)stallEnd[1]=time()+Room.STALL;
                else if(skill==14)stallEnd[1]=time()+gun().load;
                else decoy=time()+3100;
                applySkill(id,skill);return;
            }
            refreshAim();
            if(skill==3&&left()<=Escape.TIME){say("Waktu tersisa terlalu singkat.");return;}
            if(!nearHuman()||impaired()){say("Kunci satu lawan dahulu.");return;}
            if(guarded(other())||safe[other()]>0){say("Lawan terlindungi.");return;}
            if(net!=null)net.send("CAST "+aimed);return;
        }
        if(screen==Screen.PRACTICE){
            if(skill==20)activeUntil=time()+4000;
            if(skill==11)jamEnd[1]=time()+4000;
            if(skill==15){say("Medics perlu rekan di pertandingan tim.");return;}
            if(skill==5)blindEnd[1]=time()+Room.BLACKOUT;
            if(skill==7)bag|=Room.stockBit(bag);
            if(skill==8){
                if(!incoming()){say("Tekan Uji rudal dahulu.");return;}
                endRocket(rocketFrom,id,3);
            }
            if(skill==4)hp[me()]=Math.min(100,hp[me()]+24);
            applySkill(id,skill);
        }else if(net!=null)net.send("CAST");
    }
    boolean motionAllowed(){
        return inPlay()&&!outdoor&&!paused&&!background&&!duelLocked()&&!defeated()&&!blind()&&!editHud&&!tuning&&!preparing&&!choosing
            &&(screen==Screen.PRACTICE||left()>0&&left()<=duration&&time()-lastSnapshot<1600);
    }
    void checkWalk(){
        if(!mission()||!motionAllowed()||screen==Screen.BATTLE&&hazard())return;
        int elapsed=elapsedWalk();
        if(elapsed<0)return;
        trail.change(elapsed);
        if(!smoke()){trail.air=0;trail.clearing=false;}
        else if(trail.air>=4&&!trail.clearing&&smokeEnd[me()]-time()<Room.SMOKE-4*Trail.MIN_STEP-120&&net!=null){
            trail.clearing=true;net.send("AIR");
        }
        if(trail.steps<trail.goal()||trail.done||elapsed%Trail.PERIOD<trail.goal()*Trail.MIN_STEP+90)return;
        if(trail.sent&&time()-lastWalkRequest<1200)return;
        trail.sent=true;lastWalkRequest=time();
        if(screen==Screen.PRACTICE){
            int kind=trail.window%3;
            if(kind==0&&hp[0]==100||kind==2&&bag==15)kind=1;
            if(kind==0)hp[0]=Math.min(100,hp[0]+12);
            if(kind==1)armorEnd[0]=Math.max(armorEnd[0],time()+4000);
            if(kind==2)bag|=Room.stockBit(bag);
            won(trail.window,kind);
        }else if(net!=null)net.send("WALK "+trail.window);
    }
    void won(int period,int kind){
        if(trail.window!=period||trail.done)return;
        trail.done=true;say(kind==2&&lastDrop>=0?"Pasokan  •  "+new String[]{"Bom","Asap","Perisai","Medis"}[lastDrop]:Trail.reward(kind));sound("tag");vibrate(38);
    }
    void motion(long t,float x,float y,float z){
        if(paused||background)return;
        sampleMovement(t,x,y,z);
        if(screen==Screen.BATTLE&&out()&&returnNeed>=0){
            if(trail.foot(t,x,y,z)&&returnSteps<6){returnSteps++;footCount++;if(net!=null)net.send("RETURN "+returnSteps);}
            return;
        }
        if(!motionAllowed())return;
        if(incoming()&&!dodged&&escape.motion(t,x,y,z)&&escape.steps==Escape.STEPS)dodge(0);
        sideStep(t,landscapeSensor?y:x);
        if(!trail.foot(t,x,y,z))return;
        stepSpan=(int)Math.max(260,Math.min(480,t-stepBob));stepBob=t;footCount++;
        if(!mission())return;
        int elapsed=elapsedWalk();if(elapsed<0)return;
        trail.change(elapsed);
        if(smoke()&&trail.air<4)trail.air++;
        if(trail.steps<trail.goal())trail.steps++;
        checkWalk();
    }
    void dayTick(){
        if(background||paused||net==null||relinking||
              (screen!=Screen.BATTLE&&screen!=Screen.ROOM))return;
        long t=time();
        if(screen==Screen.BATTLE&&(!daylight()||!day.enabled))return;
        if(t>=nextClock){
            nextClock=t+(clockGood()||!day.enabled?1350:540);
            if(!identifying)net.send("PINGCAL "+t);
        }
        if(!daylight()||!day.enabled)return;
        if(fieldLog!=null&&day.fix<=t&&t-day.fix<=Daylight.MAXAGE)fieldLog.accuracy(day.fix,day.err);
        if(clockGood()&&t-lastGridSend>=400){
            String packet=day.packet(t,dayOffset);
            if(packet!=null){if(id==0&&screen==Screen.ROOM&&daylight())net.send("SCALE "+Math.round(day.cos*1000));net.send(packet);lastGridSend=t;}
        }
        if(screen==Screen.ROOM&&dayPending&&dayGood()&&cameraHealthy()){
            dayPending=false;
            if((ready&1<<id)==0)readyUp();
        }
    }
    void clearTrials(){
        waiting=asker=-1;checkedMask=0;report="";reportEnd=waitEnd=askEnd=trialNext=0;
    }
    void trialReport(String text){
        report=text;reportEnd=time()+5200;waiting=-1;overlay.invalidate();
    }
    void trialTick(){
        if(asker>=0&&time()>=askEnd){asker=-1;overlay.clearTouch();overlay.invalidate();}
        if(waiting>=0&&time()>=waitEnd){
            practiceAim.timeout++;trialReport("Tak ada balasan. Cek koneksi dan versi kedua HP.");
        }
    }
    void trialReply(boolean yes){
        int k=asker;asker=-1;overlay.clearTouch();overlay.invalidate();
        if(k<0||time()>=askEnd||screen!=Screen.ROOM||net==null||relinking||background)return;
        net.send("ANSWER "+k+" "+askCode+" "+(yes?1:0));
    }
    void trialStart(String tap){
        if(screen!=Screen.ROOM||!identifying||net==null||background||relinking||waiting>=0||
                asker>=0||time()<trialNext)return;
        checkLobby();
        int k=trialTarget();
        if(daylight()&&(lastCheckFrame==null||!lastCheckFrame.sameObservation(feed.target)))k=-1;
        if(k<0||!tap.equals("aimTest"+k)){practiceAim.noLock++;trialReport("Tanpa kunci tercatat • Bidik ulang");return;}
        trialCode=(trialCode%99999999)+1;waiting=k;waitEnd=time()+12000;trialNext=time()+1500;
        Vision.Box capture=daylight()?lastCheckFrame:feed.target;
        pendingHue=capture!=null&&capture.steady&&capture.onTarget()&&!capture.crowded?(capture.track==0?capture.shirt:capture.consensus):-1;
        checkedMask&=~(1<<k);reportEnd=0;
        net.send("TEST "+k+" "+trialCode);
    }
    void trialEvent(String[] items){
        if(screen!=Screen.ROOM||relinking||background||items.length<3)return;
        int k=Integer.parseInt(items[1]),seq=Integer.parseInt(items[2]);
        if(k<0||k>5||k==id||(mask&1<<k)==0||seq<=0)return;
        if(items[0].equals("CHECK")&&items.length==3){
            if(asker==k&&askCode==seq)return;
            if(dialog!=null||editing||choosing||inviting||preparing||details||outdoor||tuning||asker>=0||waiting>=0){
                net.send("ANSWER "+k+" "+seq+" 2");return;
            }
            askCode=seq;asker=k;askEnd=time()+10000;overlay.clearTouch();overlay.invalidate();sound("tick");
        }else if(items[0].equals("CHECKED")&&items.length==4&&waiting==k&&trialCode==seq&&time()<waitEnd){
            if(items[3].equals("1")){
                practiceAim.yes++;checkedMask|=1<<k;day.shirts.hue[k]=pendingHue;
                trialReport(trialName(k)+(pendingHue>=0?" terkonfirmasi • Warna baju tersimpan di HP ini.":" mengonfirmasi bidikan."));
            }else if(items[3].equals("0")){
                practiceAim.no++;
                if((mode==Room.CLASSIC||Room.split(mode))&&!rival(k))practiceAim.friendNo++;
                trialReport(player(k)+" menolak. Cek posisi dan bidik ulang.");
            }
            else if(items[3].equals("2"))trialReport(player(k)+" sedang sibuk. Uji bergantian.");
            else if(items[3].equals("3"))trialReport("Tunggu GPS semua pemain, lalu ulangi.");
        }
    }
    Vision.Box lastCheckFrame;
    void checkLobby(){
        if(!identifying||screen!=Screen.ROOM||net==null||background||relinking)return;
        long t=time();
        if(t>=checkAt){checkAt=t+580;net.send("PINGCAL "+t);}
        if(daylight()){
            if(alignUntil>t&&dayGood()){
                day.startCal(alignRound,alignTarget);day.aspect=feed.imageRatio;day.sample(id,mask,feed.target,t,dayOffset,feed.frameFov,zoom);
            }
            lastCheckFrame=feed.target;seenLamp=dayAim(lastCheckFrame);
            if(seenLamp>=0)lastSignal=t;
            return;
        }
        boolean on=calLight&&needsLight()&&calCount>0&&t-calStamp<1500&&cameraHealthy()&&available();
        // Shift both clocks into a shared positive epoch aligned to a full flash cycle.
        long period=Math.max(1,Integer.bitCount(mask))*Tracker.SLOT;
        long epoch=(t+offset)/period*period-offset-period*2;
        if(on&&feed.matchStart<0){
            feed.signals.reset();
            feed.matchStart=Math.max(0,epoch);
            calibrationBase=(feed.matchStart+offset)/Tracker.SLOT;
        }
        if(!on&&feed.matchStart>=0){feed.matchStart=-1;feed.signals.reset();}
        boolean nowLit=on&&Tracker.emit(id,mask,t-feed.matchStart);
        if(nowLit!=lit){lit=nowLit;feed.lamp(lit);}
        Vision.Box snap=feed.target;if(on&&snap!=null&&seesBody()&&snap.id>=0&&snap.id!=id){seenLamp=snap.id;lastSignal=t;}
        else seenLamp=-1;
    }
    void stopCheck(){
        practiceAim.clearFrame();waiting=-1;reportEnd=0;
        identifying=calLight=lit=false;feed.matchStart=-1;feed.lamp(false);
        feed.roster(mask,roster,id,false);overlay.clearTouch();
    }
    void aid(long t){
        int k=aimed;
        if(net==null||screen!=Screen.BATTLE||!Room.canAid(mode))return;
        boolean clear=motionAllowed()&&!impaired()&&(linked()||daylight()&&dayGood())&&centered()&&!trigger&&charging<=0;
        // During the gap between flash slots, only bridge an uninterrupted centered track.
        if(needsLight()&&k<0&&clear&&assistTarget>=0&&aimBox.steady&&aimBox.id!=Tracker.CONFLICT&&t-aidLast<260)k=assistTarget;
        if(clear&&k>=0&&k!=id&&!rival(k)&&hp[k]==0&&(mask&(1<<k))!=0&&rescueEnd[k]>t){
            if(aimed==k)aidLast=t;
            if(assistTarget!=k){assistTarget=k;aidStart=t;nextAid=0;}
            if(t>=nextAid){nextAid=t+220;net.send("HELP "+k);}
        }else if(assistTarget>=0){assistTarget=-1;net.send("STOP");}
    }
    void sideStep(long t,float lateral){
        if(!walking||hazard()||screen!=Screen.BATTLE||t<evadeReady||smoke()||t<swipeAt+700)return;
        if(priorTilt==0||t-priorSensor>360){tilt=lateral;swipePrimed=false;priorTilt=1;}
        priorSensor=t;
        float delta=lateral-tilt;
        tilt+=.13f*delta;
        if(Math.abs(delta)>12){swipePrimed=false;return;}
        if(swipePrimed&&t-surgeAt>400)swipePrimed=false;
        if(!swipePrimed&&Math.abs(delta)>4.2f){swipePrimed=true;surgeAt=t;direction=delta;}
        else if(swipePrimed&&t-surgeAt>=55&&delta*direction<0&&Math.abs(delta)>2.65f){
            swipePrimed=false;swipeAt=t;
            if(net!=null)net.send("SWERVE");
        }
    }
    long priorSensor;
    float direction;
    boolean landscapeSensor;
    SensorManager sensors;
    boolean measuring;
    final SensorEventListener movementGame=new SensorEventListener(){
        public void onAccuracyChanged(Sensor sensor,int value){}
        public void onSensorChanged(SensorEvent e){
            motion(time(),e.values[0],e.values[1],e.values[2]);
        }
    };
    void trackMotion(boolean on){
        if(sensors==null){noSensor=true;return;}
        if(measuring&&!on){sensors.unregisterListener(movementGame);measuring=false;trail.pause();}
        if(!measuring&&!noSensor&&on&&!background){
            Sensor sensor=sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if(sensor!=null)measuring=sensors.registerListener(movementGame,sensor,SensorManager.SENSOR_DELAY_GAME);
            noSensor=!measuring;
        }
    }
    void rocket(int source,int dest){
        if(id==dest&&source!=id){
            trigger=editHud=tuning=preparing=choosing=outdoor=calMotion=false;overlay.clearTouch();zoomTo(1);
            rocketFrom=source;dodged=false;escape.reset(time());rocketEnd=escape.started+Escape.TIME;
            trackMotion(true);vibrate(180);sound("load");toastEnd=0;
        }else if(id==source)say("Rudal menuju "+player(dest));
    }
    void dodge(int method){
        if(dodged||!incoming())return;
        dodged=true;trackMotion(false);
        if(screen==Screen.PRACTICE)endRocket(rocketFrom,id,0);
        else if(net!=null)net.send("DODGE "+method);
    }
    void endRocket(int source,int dest,int outcome){
        if(dest==id&&source!=id){
            rocketEnd=0;trackMotion(false);overlay.clearTouch();
            if(screen==Screen.PRACTICE&&outcome==1){
                int hurt=armorEnd[me()]>time()?24:46;
                if(skill==10&&activeUntil>time())trainingHit(hurt*3/10);
                hp[me()]=Math.max(0,hp[me()]-hurt);lastDamage=time();
                if(skill==12&&hp[me()]==0&&spent==0){hp[me()]=1;spent=1;}
            }
        }
        if(id==dest||id==source){
            if(id==dest&&id!=source&&(outcome==1||outcome==3))blast(outcome==3);else if(outcome==0||outcome==1)sound("tag");
            say(outcome==1?"Rudal mengenai "+player(dest):outcome==3?"Rudal ditangkis":outcome==2?"Rudal dibatalkan":id==dest?"Kamu lolos dari rudal!":player(dest)+" berhasil lolos");
        }
    }
    void chooseKit(String key){
        if(screen!=Screen.ROOM&&screen!=Screen.PRACTICE)return;
        if(screen==Screen.ROOM&&mode==Room.CHAMBER){say("Pistol satu peluru • Tanpa item, skill dan class");return;}
        if(key.equals("prep")||key.equals("fieldKit")){
            preparing=true;trigger=false;zoomTo(1);
            openKitTab(key.equals("fieldKit")?(opt(1)?2:3):(enabled()?0:1));
        }else if(preparing){
            if(key.equals("donekit")){preparing=false;showGun();}
            else if(kitAction(key)){
                getPreferences(0).edit().putInt("bomb4",grenade).putInt("aid4",healthKit).putInt("perk4",skill).apply();
                saveField();
            }
        }
        overlay.clearTouch();overlay.invalidate();
    }
    final long[] smokeEnd=new long[6],guardEnd=new long[6],fuseEnd=new long[6],stockAt=new long[4];
    long throwAt=-10000,burstAt=-10000; int throwKind,throwTarget=-1;
    long lastUse=-10000,blastAt=-10000,medAt=-10000;
    boolean blastBlocked;
    boolean smoke(){return smokeEnd[me()]>time();}
    boolean guarded(int team){return guardEnd[team]>time();}
    void zoomTo(int x){
        zoom=x;
        feed.magnify(x);
        showGun();
    }
    void showGun(){
        boolean show=showWeapon&&inPlay()&&!out()&&!preparing&&!choosing&&zoom==1&&!background;
        int goal=show?View.VISIBLE:View.INVISIBLE;
        if(arms.getVisibility()!=goal)arms.setVisibility(goal);
    }
    private void scope(){
        if(gunIndex!=6||!inPlay()||choosing||charging>0)return;
        zoomTo(zoom==1?2:zoom==2?4:1);
    }
    void blast(boolean blocked){
        blastAt=time();blastBlocked=blocked;sound(blocked?"tick":"blast");if(!blocked&&!quiet)sound("ring");vibrate(blocked?25:68);
    }
    void deployed(int who,int k,int kind,int target){
        int own=slot(who);
        if(who==id){bag&=~(1<<k);lastUse=time();vibrate(19);}
        if(k==0){
            if(who==id){
                throwAt=lastUse;throwKind=kind;throwTarget=target;burstAt=-10000;
                if(!daylight())fuseEnd[target]=throwAt+Room.FUSE;
            }
            incomingType[target]=kind;
            if(who==id||target==me())sound("load");
        }
        if(k==1&&target==me()){trail.air=0;trail.clearing=false;sound("smoke");}
        else if(k==1&&who==id){sound("tag");say("Asap mengenai "+(screen==Screen.PRACTICE?"target":"lawan"));}
        if(k==2&&own==me())sound("tag");
        if(k==3&&own==me()){medAt=time();sound("tag");}
    }
    void item(int k){
        if(!inPlay()||out()||preparing||choosing||k<0||k>3)return;
        refreshAim();long t=time();int us=me(),them=other();
        boolean demo=screen==Screen.PRACTICE;
        if(!demo&&(left()>duration||left()<=0||t-lastSnapshot>1600||safe[us]>0)){say("Tunggu sampai siap bermain.");return;}
        if((bag&(1<<k))==0){say(demo?"Tunggu perlengkapan terisi.":"Sudah dipakai di ronde ini.");return;}
        if(t-lastUse<Room.COOLDOWN){say("Tunggu sebentar.");return;}
        if(!demo){
            if(k<2&&(impaired()||!nearHuman()||!rival(aimed))){say("Kunci satu lawan dahulu.");return;}
            if(k==0){
                if(daylight()){
                    long clock=t+dayOffset;
                    if(!clockGood()||!Room.Zone.usable(day.grid,id,clock)||!Room.Zone.usable(day.grid,aimed,clock)){
                        say("Tunggu GPS stabil dan akurat hingga 5 m");return;
                    }
                    if(left()<=Room.Zone.DELAY||zones[id]!=null&&zones[id].end>clock){say("Tunggu bom atau ronde berikutnya");return;}
                }else if(fuseEnd[them]>t||safe[them]>0||(guarded(them)&&grenade!=2)||left()<=Room.FUSE){say("Bom belum bisa digunakan.");return;}
            }
            if(k==1&&safe[them]>0){say("Lawan masih dalam perlindungan.");return;}
            if(k==1&&clearEnd[them]>t){say("Lawan kebal asap.");return;}
            if(k==1&&smokeEnd[them]>t){say("Asap masih aktif.");return;}
            if(k==2&&guarded(us)){say("Tameng masih aktif.");return;}
            if(k==3&&healthKit==1&&healing[us]>0){say("Pemulihan masih berjalan.");return;}
            if(k==3&&hp[us]>=maxHP(us)){say("HP masih penuh.");return;}
            if(net!=null)net.send("USE "+k+(k<2?" "+aimed:""));
        }else{
            deployed(id,k,k==0?grenade:k==3?healthKit:0,k<2?them:us);stockAt[k]=t+6000;
            if(k==0)fuseEnd[them]=t+Room.FUSE;
            if(k==1&&clearEnd[them]<=t)smokeEnd[them]=t+Room.SMOKE;
            if(k==2)guardEnd[us]=t+Room.GUARD;
            if(k==3&&healthKit==0){hp[us]=Math.min(100,hp[us]+40);say("Medis • Maksimal +40 HP");}
            if(k==3&&healthKit==1){healing[us]=6;healTick=t+1000;}
        }
        if(zoom>1)zoomTo(1);
    }
    Room net;
    int epoch,id,mask,ready,stage,clip,personal,tagValue;
    int gunIndex,choice,orient;
    boolean choosing;
    Gun gun(){return Gun.ALL[gunIndex];}
    DisplayManager displays;
    private final DisplayManager.DisplayListener movement=new DisplayManager.DisplayListener(){
        public void onDisplayAdded(int id){}
        public void onDisplayRemoved(int id){}
        public void onDisplayChanged(int id){updateRotation();}
    };
    private void updateRotation(){
        if(feed!=null&&!background){feed.adjustRotation();overlay.invalidate();}
    }
    @Override public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);landscapeSensor=c.orientation==Configuration.ORIENTATION_LANDSCAPE;
        if(overlay!=null){overlay.clearTouch();overlay.post(this::updateRotation);}
    }
    private void applyOrientation(){
        setRequestedOrientation(orient==1?ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:
            orient==2?ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
    }
    private void orientationDialog(){
        dialogShow(new AlertDialog.Builder(this).setTitle("Posisi layar").setSingleChoiceItems(
            new String[]{"Otomatis sesuai putaran HP","Mendatar (landscape)","Tegak (potret)"},orient,(d,i)->{
              orient=i;getPreferences(0).edit().putInt("position",i).apply();d.dismiss();applyOrientation();
            }).setNegativeButton("Tutup",null));
    }
    final int[] score=new int[6],hp=new int[6],safe=new int[6];
    long remaining,lastSnapshot,flash,lastDamage,feedback,charging,lastShot,toastEnd,clickTime;
    boolean trigger,muted,background,destroyed,permissionDialog;
    private Runnable afterPermission;
    private SoundPool audio;
    long lastPreview=-500;
    private final Map<String,Integer> sounds=new HashMap<>();
    int ticks;
    Bitmap qr;
    String address="",pin="",notice="",roomCode="",detectorError="";
    String[] addresses={};
    int addressIndex;
    AlertDialog dialog;
    FieldSensors field;
    LinkTest probe;
    boolean requestReady;
    int requestRoom=-1;
    void endDay(){
        if(field!=null&&day.enabled)field.stop();else day.clear();
        dayPending=dayConsent=resumeDay=false;clockBest=Long.MAX_VALUE;clockWindow=clockAt=nextClock=lastGridSend=0;
    }
    boolean precise(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    void runDay(boolean wait){
        if(!daylight()||!precise()||net==null||screen!=Screen.ROOM&&screen!=Screen.BATTLE)return;
        if(background){resumeDay=true;dayPending=wait;return;}
        String error=field.start();
        if(!error.isEmpty()){dayConsent=dayPending=false;message("Sensor lapangan",error,"Oke",null);return;}
        dayConsent=true;dayPending=wait;clockAt=nextClock=0;clockBest=Long.MAX_VALUE;
        say("GPS aktif  •  Tetap di area terbuka");
    }
    void askDay(boolean wait){
        if(!daylight()||net==null||screen!=Screen.ROOM)return;
        if(day.enabled){
            dayPending=wait;
            say(dayStatus());return;
        }
        int requested=epoch;
        message("Main tanpa senter?", "Untuk kelompok atau mode Lapangan, aktifkan lokasi presisi dan kompas. Saat lobi dan ronde terbuka, HP membagikan petak posisi dan akurasi GPS ke pemain di ruang ini. Posisi asli bisa diperkirakan oleh orang di sekitar.\n\nFoto, arah kamera, dan koordinat lengkap tetap di HP. Hanya main bersama teman yang kamu percaya. "+(online?"Data ruang online dienkripsi.":"Gunakan Wi-Fi pribadi karena data lokal tidak dienkripsi.")+"\n\nMatikan lewat Kalibrasi atau keluar dari ruang.", "Aktifkan GPS",()->overlay.post(()->{
            if(requested!=epoch||screen!=Screen.ROOM||!daylight())return;
            if(precise())runDay(wait);
            else{
                requestRoom=requested;requestReady=wait;
                requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},22);
            }
        }));
    }
    void cancelTest(){
        LinkTest stop=probe;probe=null;testStage="";
        if(stop!=null)new Thread(stop::close).start();
    }
    void localRoute(){
        if(screen!=Screen.HOME||destroyed)return;
        online=false;getPreferences(0).edit().putBoolean("online7",false).apply();
        overlay.invalidate();
    }
    void testConnection(){
        if(probe!=null||screen!=Screen.HOME)return;
        final LinkTest pending=new LinkTest();probe=pending;
        final int selected=serverPick;
        testStage="Menguji koneksi";serverUsed=-1;opening=true;gotoPage(Screen.CONNECT);
        new Thread(()->{
            String answer=pending.run(selected,Relay.routes(selected),str->runOnUiThread(()->{
                if(probe==pending){testStage=str;overlay.invalidate();}
            }));
            runOnUiThread(()->{
                if(probe!=pending||destroyed)return;
                probe=null;testStage="";gotoPage(Screen.HOME);
                boolean ok=answer.startsWith("OK");
                String info=answer.substring(answer.indexOf('\n')+1);
                if(!ok){
                    String text=info.substring(info.lastIndexOf('\n')+1);
                    String detail;
                    switch(text){
                        case "access":detail="Kunci grup ditolak. Periksa PIJAR_KEY pada semua HP.";break;
                        case "redis":detail="Server belum siap. Periksa REDIS_URL dan status Redis di Vercel.";break;
                        case "dns":detail="Nama server tidak ditemukan. Periksa internet atau DNS.";break;
                        case "route":detail="Server tak terjangkau dari jaringan ini.";break;
                        case "tls":detail="Sertifikat ditolak. Periksa tanggal dan jam HP.";break;
                        case "protocol":detail=selected==6?"Cek domain produksi, akses publik dan Fluid compute.":"Server menolak koneksi. Coba Pijar HTTPS.";break;
                        case "invite":detail="Admin tidak membalas di ruang uji.";break;
                        case "timeout":detail="Waktu menunggu respons habis.";break;
                        case "resume":detail="Ruang berhasil dibuat, tetapi pemulihan skor gagal.";break;
                        case "skor":detail="Skor kedua pemain belum sama.";break;
                        default:detail="Koneksi uji terputus.";
                    }
                    info=info.substring(0,info.lastIndexOf('\n')+1)+detail+" ("+text+")";
                }
                if(ok)message("Uji online berhasil",info+"\n\nDi lobi, coba Kalibrasi → Uji bidik bergantian dengan teman.","Oke",null);
                else dialogShow(new AlertDialog.Builder(this).setTitle("Uji online gagal")
                    .setMessage(info+"\n\nCoba Pijar HTTPS atau Otomatis di menu Server. Untuk bermain lewat hotspot, pilih Wi-Fi lokal di semua HP.")
                    .setPositiveButton("Wi-Fi lokal",(d,i)->localRoute())
                    .setNegativeButton("Tutup",null));
            });
        },"PijarLinkTest").start();
    }
    long time(){return SystemClock.uptimeMillis();}
    boolean inPlay(){return screen==Screen.BATTLE||screen==Screen.PRACTICE;}
    boolean permission(){return checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);field=new FieldSensors(this,day);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(Build.VERSION.SDK_INT>=28){
            WindowManager.LayoutParams attr=getWindow().getAttributes();
            attr.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER;
            getWindow().setAttributes(attr);
        }
        FrameLayout container=new FrameLayout(this);
        container.setBackgroundColor(0xff061019);
        feed=new CameraFeed(this,this);
        arms=new ArmView(this);overlay=new Arena(this);overlay.intro=b==null;
        container.addView(feed);container.addView(arms);container.addView(overlay);
        setContentView(container);
        displays=(DisplayManager)getSystemService(DISPLAY_SERVICE);
        job=getPreferences(0).getInt("job11",0);tool=getPreferences(0).getInt("tool11",0);
        quality=getPreferences(0).getInt("quality11",1);fps=getPreferences(0).getInt("fps11",60);eco=getPreferences(0).getBoolean("eco11",false);
        sun=getPreferences(0).getBoolean("sun11",true);commentary=getPreferences(0).getInt("comm11",0);
        cameraDetail=getPreferences(0).getInt("cam13",1);detectorDetail=getPreferences(0).getInt("detect13",1);
        overlay.post(temperature);
        baseline=getPreferences(0).getFloat("baseline11",1);saveField();
        gunIndex=getPreferences(0).getInt("gun3",0);if(!Gun.valid(gunIndex))gunIndex=0;
        grenade=getPreferences(0).getInt("bomb4",0);
        healthKit=getPreferences(0).getInt("aid4",0);
        skill=getPreferences(0).getInt("perk4",0);
        if(skill<0||skill>=SKILL.length)skill=0;
        if(grenade<0||grenade>2)grenade=0;
        if(healthKit<0||healthKit>1)healthKit=0;
        buttonSize=Math.min(110,Math.max(80,getPreferences(0).getInt("size8",100)));
        sight=Math.min(3,Math.max(0,getPreferences(0).getInt("sight8",0)));
        leftHand=getPreferences(0).getBoolean("left8",false);
        showLabels=getPreferences(0).getBoolean("labels8",true);
        showWeapon=getPreferences(0).getBoolean("model8",true);
        orient=getPreferences(0).getInt("position",0);
        applyOrientation();
        layouts[0].load(getPreferences(0).getString("portrait9",""));
        layouts[1].load(getPreferences(0).getString("landscape9",""));
        sensors=(SensorManager)getSystemService(SENSOR_SERVICE);
        brightness=getPreferences(0).getInt("light5",100);
        int previous=getPreferences(0).getInt("alpha6",35);
        opacity=getPreferences(0).getInt("panel123",previous==35?10:previous);
        showImpact=getPreferences(0).getBoolean("showImpact",false);
        showPing=getPreferences(0).getBoolean("ping123",true);
        level=1+getPreferences(0).getInt("xp12",0)/120;
        arms.skin=getPreferences(0).getInt("skin12",0);
        online=getPreferences(0).getBoolean("online7",true);
        Relay.custom=getPreferences(0).getString("server12","");
        Relay.vercel=Relay.domain(getPreferences(0).getString("cloud125",""));
        Relay.access=getPreferences(0).getString("access125","");
        if(Relay.configured()&&getPreferences(0).getBoolean("use125",false))serverPick=6;
        landscapeSensor=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        aimShapes=getPreferences(0).getBoolean("aimShapes",false);
        cueBuzz=getPreferences(0).getBoolean("cueBuzz",true);
        quiet=getPreferences(0).getBoolean("quiet10",false);
        muted=getPreferences(0).getBoolean("silent",false);
        try{
            audio=new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            for(String name:new String[]{"blast","smoke","shot0","shot1","shot2","shot3","shot4","shot5","shot6","shot7","shot8","shot9","tag","ouch","tick","win","load","pulse","call1","call2","call3","second1","second2","second3","breath","ring","reload0","reload1","reload2","reload3","reload4","reload5","reload6","reload7","reload8","reload9"}){
                try(AssetFileDescriptor fd=getAssets().openFd(name+".wav")){sounds.put(name,audio.load(fd,1));}
            }
        }catch(Exception e){}
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        full();
    }
    void full(){getWindow().getDecorView().setSystemUiVisibility(5894);}
    @Override public void onWindowFocusChanged(boolean has){super.onWindowFocusChanged(has);if(has)full();else trigger=false;}
    void spatial(int source,int index){
        if(source==id||!Gun.valid(index)||muted||audio==null||background||!dayGood())return;
        Daylight.Grid g=day.grid;
        if(!g.fresh(source,time()+dayOffset))return;
        double east=Daylight.STEP*day.cos*Daylight.delta(g.x[source],g.x[id]);
        double north=Daylight.STEP*Daylight.delta(g.y[source],g.y[id]);
        double theta=Math.atan2(east,north)-Math.toRadians(day.facing());
        float pan=(float)Math.sin(theta)*.83f,amp=(float)(.47/(1+Math.hypot(east,north)*.057));
        if(quiet)amp*=.28f;
        Integer ref=sounds.get(Gun.ALL[index].sound);
        if(ref!=null)audio.play(ref,amp*(1-Math.max(0,pan)),amp*(1+Math.min(0,pan)),0,0,1);
    }
    private static final String LOG_ENABLED="fieldLogEnabled", LOG_ROWS="fieldLogRows";
    int[] batterySample(){
        try{
            Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(b!=null){
                int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
                return new int[]{level>=0&&scale>0?Math.round(100f*level/scale):-1,
                    b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1)};
            }
        }catch(RuntimeException ignored){}
        return new int[]{-1,-1};
    }
    void startLog(){
        if(!getPreferences(0).getBoolean(LOG_ENABLED,false))return;
        int[] b=batterySample();
        fieldLog=new FieldLog(time(),b[0],b[1]);
        fieldLog.players=Integer.bitCount(mask);fieldLog.route=route132();
    }
    void transitionLog(Screen next){
        if(next==Screen.BATTLE){
            if(screen!=Screen.BATTLE)startLog();
        }else if(next!=Screen.RESULTS){
            interruptLog(next==Screen.HOME?"keluar":"dihentikan");
        }
    }
    void connectionLost(){
        interruptLog("koneksi hilang");
        home();
    }
    void interruptLog(String reason){
        finishLog("Ronde tidak selesai • "+reason);
    }
    void finishLog(String label){
        if(fieldLog==null)return;
        int[] b=batterySample();
        String row=label+" • "+fieldLog.finish(time(),Room.SHORT[mode],id==0,b[0],b[1]);
        fieldLog=null;
        SharedPreferences prefs=getPreferences(0);
        String[] old=prefs.getString(LOG_ROWS,"").split("\n\n");
        StringBuilder rows=new StringBuilder(row);
        for(int i=0;i<Math.min(19,old.length);i++)if(!old[i].isEmpty())rows.append("\n\n").append(old[i]);
        prefs.edit().putString(LOG_ROWS,rows.toString()).apply();
    }
    void logMenu(){
        SharedPreferences prefs=getPreferences(0);
        boolean active=prefs.getBoolean(LOG_ENABLED,false);
        String rows=prefs.getString(LOG_ROWS,"");
        String report="Pijar Arena • "+Build.MANUFACTURER+" "+Build.MODEL+" • Android "+Build.VERSION.RELEASE+"\n\n"+rows;
        AlertDialog.Builder menu=new AlertDialog.Builder(this).setTitle("Catatan uji • "+(active?"aktif":"mati"))
            .setMessage("20 ronde multiplayer terakhir, termasuk yang tidak selesai. Estimasi lokal belum dikonfirmasi host. Tanpa koordinat. Mematikan pencatatan tidak menghapus riwayat. Tanda — berarti data tidak tersedia.\n\n"+
                (rows.isEmpty()?"Belum ada ronde tercatat.":report))
            .setPositiveButton(active?"Matikan":"Aktifkan",(d,i)->{
                prefs.edit().putBoolean(LOG_ENABLED,!active).apply();
                say(active?"Catatan uji mati":"Catatan uji aktif");
            });
        if(!rows.isEmpty()){
            menu.setNeutralButton("Bagikan",(d,i)->{
                Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report);
                try{startActivity(Intent.createChooser(send,"Bagikan catatan uji"));}
                catch(ActivityNotFoundException e){say("Tidak ada aplikasi berbagi");}
            });
            menu.setNegativeButton("Hapus",(d,i)->overlay.post(()->message("Hapus semua catatan uji?",
                "Statistik karier tetap tersimpan.","Hapus",()->prefs.edit().remove(LOG_ROWS).apply())));
        }else menu.setNegativeButton("Tutup",null);
        dialogShow(menu);
    }
    void recordRound(){
        SharedPreferences prefs=getPreferences(0);
        int[] v=figures[id];boolean won=winner>=0&&winnerIsMe();
        int matches=prefs.getInt("matches12",0)+1;
        finishLog("Ronde "+matches);
        if(cup!=null&&id==0&&!cup.done()&&mode==Room.TDM&&cup.red()==red&&cup.roster==mask)
            cup.finish(winner,teamKo[1]-teamKo[0]);
        int bonus=careerBonus(prefs,v,won);
        lastSummary=Room.SHORT[mode]+"  •  "+route132()+"  •  "+roundPlayers+" pemain\n"+
            Math.max(0,time()-roundStart)/1000+" dtk termasuk jeda   •   "+v[0]+" KO   •   "+roundDown+" gugur\n"+
            v[2]+"/"+v[1]+" tembakan kena   •   "+v[5]+" langkah\n\n"+
            (id==0?"Tamu paling lambat tiap sampel":"Ping ke admin")+"\n"+roundNetwork.report()+
            "\nSuhu baterai puncak  "+(peakTemp<0?"—":FieldLog.decimal(peakTemp/10.)+" °C")+
            "\n\n"+practiceAim.report()+"\nSeluruh sesi kalibrasi ini"+(bonus>0?"\nBonus +"+bonus+" XP":"");
        int xp=prefs.getInt("xp12",0)+bonus+20+(won?20:0)+Math.min(30,3*v[0]+v[4]+2*objectives[id]);
        level=1+xp/120;
        String row=Room.SHORT[mode]+"   ·   "+(winner<0?"Seri":won?"Menang":"Kalah")+"   ·   "+v[0]+" KO   ·   "+v[7]+" pt";
        SharedPreferences.Editor e=prefs.edit().putInt("matches12",matches).putInt("xp12",xp)
            .putInt("wins12",prefs.getInt("wins12",0)+(won?1:0)).putString("round12_"+matches%10,row);
        for(int j=0;j<8;j++)e.putInt("stat12_"+j,prefs.getInt("stat12_"+j,0)+v[j]);
        e.apply();
    }

    // 13.2 • Competition tools stay outside the camera HUD.
    void panel(String title,String[] options,java.util.function.IntConsumer action){
        dialogShow(new AlertDialog.Builder(this).setTitle(title).setItems(options,(d,k)->
            overlay.post(()->{if(!destroyed&&!isFinishing())action.accept(k);})).setNegativeButton("Tutup",null));
    }
    void arenaTools(){
        if(screen!=Screen.ROOM)return;
        String[] options={"Panduan tiga langkah","Cek jaringan & GPS","Hasil uji bidik","Preset siang • Terapkan",
            "Replay 2D  •  "+((replayConsent&1<<id)!=0?"Diizinkan":"Mati")+"  ("+Integer.bitCount(mask&replayConsent)+"/"+Integer.bitCount(mask)+")",
            "Preset pertandingan","Turnamen bergilir"};
        panel("Fitur lobi",id==0?options:Arrays.copyOf(options,5),k->{
            if(screen!=Screen.ROOM||net==null)return;
            switch(k){
                case 0:pictureGuide=true;overlay.clearTouch();overlay.invalidate();break;
                case 1:preflight(false);break;
                case 2:aimReport();break;
                case 3:
                    brightness=100;sun=true;aimShapes=true;showPing=true;opacity=20;saveField();
                    getPreferences(0).edit().putInt("light5",100).putInt("panel123",20)
                        .putBoolean("aimShapes",true).putBoolean("ping123",true).apply();
                    say("Preset siang • Bentuk bidik, kontras, panel 20% dan ping");break;
                case 4:
                    if(!daylight()){message("Replay 2D","Aktifkan Siang + GPS untuk semua HP di Mode & aturan.","Oke",null);return;}
                    if(localReplay||(replayConsent&1<<id)!=0){
                        localReplay=false;net.send("REPLAYOK 0");say("Izin replay dicabut");return;
                    }
                    message("Izinkan replay satu ronde?","Setelah semua peserta setuju, tiap HP menyimpan lintasan relatif di memori untuk peta hasil. Tanpa video atau file GPS. Keluar dari hasil akan menghapus peta. Ketuk lagi di lobi untuk membatalkan.","Izinkan",()->{
                        if(screen==Screen.ROOM&&net!=null&&daylight()){localReplay=true;net.send("REPLAYOK 1");}
                    });break;
                case 5:matchPresets();break;
                case 6:cupMenu();break;
            }
        });
    }
    void aimReport(){
        dialogShow(new AlertDialog.Builder(this).setTitle("Uji akurasi lapangan")
            .setMessage(practiceAim.report()+"\n\nSelama sesi ini. Di Kalibrasi, bidik satu teman lalu ketuk Uji bidik. Minta teman memilih Ya atau Bukan saya. Ketuk Tanpa kunci saat gagal. Waktu dihitung sejak tubuh berada di tengah. Jawaban pemain menentukan persentase.")
            .setPositiveButton("Tutup",null).setNeutralButton("Reset",(d,i)->practiceAim=new FieldKit.Aim()));
    }
    void preflight(boolean start){
        if(screen!=Screen.ROOM||net==null)return;
        StringBuilder b=new StringBuilder(route132()).append("   •   ").append(Integer.bitCount(mask)).append(" pemain\n");
        boolean caution=false;
        for(int i=0;i<6;i++)if((mask&1<<i)!=0){
            int ms=linkStamp>0&&time()-linkStamp<4600?latency[i]:-1;
            b.append("\n").append(player(i)).append("    ").append(i==0?"Admin":ms<0?"Menunggu":ms+" ms");
            if(i>0&&(ms<0||ms>=60)){caution=true;if(ms>=60)b.append("  •  ≥60");}
            if(daylight()){
                boolean good=day.enabled&&clockGood()&&day.grid.fresh(i,time()+dayOffset);
                b.append(good?"    GPS ±"+FieldLog.decimal(.1*day.grid.err[i])+" m":"    GPS belum siap");
                if(!good||day.grid.err[i]>65)caution=true;
            }
        }
        if(start&&id==0&&!caution){startChecked();return;}
        if(caution)b.append("\n\nCoba satu hotspot, dekatkan HP yang lambat, atau tunggu GPS stabil.");
        else b.append("\n\nSampel lobi terbaru. Jaringan bisa berubah saat main.");
        if(start&&id==0)message("Cek sebelum mulai",b.toString(),"Mulai",this::startChecked);
        else message("Kondisi pemain",b.toString(),"Oke",null);
    }
    void startChecked(){
        if(net==null||screen!=Screen.ROOM||id!=0)return;
        if(!linksReady()||!canStart()||!cameraHealthy()){say("Cek jaringan, kamera dan kesiapan semua HP");return;}
        if(cup!=null&&!cup.done()&&(mode!=Room.TDM||red!=cup.red()||mask!=cup.roster)){
            say("Susunan tim berubah • Cek Turnamen");return;
        }
        net.send("START");
    }
    String roomCode(){
        return "PA132/"+mode+"/"+duration+"/"+limit+"/"+(skills?1:0)+"/"+(strictDuel?1:0)+"/"+(walking?1:0)+
            "/"+options+"/"+events+"/"+bombs+"/"+(rate/25-3)+"/"+(respawn==2200?0:respawn/2000-1)+"/"+seriesLength+"/"+banned+"/"+spot+"/"+red;
    }
    void useRoomCode(String raw){
        if(screen!=Screen.ROOM||id!=0||net==null||cup!=null&&!cup.done())return;
        int[] p=FieldKit.rules(raw.trim());
        if(p==null){say("Kode preset tidak valid");return;}
        message("Pakai "+Room.SHORT[p[0]]+"?",p[1]/1000+" detik   •   "+(p[3]==1?"Skill aktif":"Tanpa skill")+
            "\nSemua pemain perlu memeriksa tim dan siap lagi.","Pakai",()->{
            if(screen!=Screen.ROOM||net==null||id!=0)return;
            net.send("CFG "+p[6]+" "+p[7]+" "+p[8]+" "+p[9]+" "+p[10]+" "+p[11]+" "+p[12]+" "+p[13]);
            net.send("TEAMS "+p[14]);net.send("SET "+p[0]+" "+p[1]+" "+p[2]+" "+p[3]+" "+p[4]+" "+p[5]);
        });
    }
    void matchPresets(){
        if(cup!=null&&!cup.done()){say("Selesaikan turnamen dahulu");return;}
        SharedPreferences prefs=getPreferences(0);
        panel("Preset pertandingan",new String[]{"Simpan aturan sekarang","Pakai preset","Bagikan kode","Masukkan kode"},action->{
            if(screen!=Screen.ROOM||id!=0)return;
            if(action<2){
                String[] labels=new String[4];
                for(int i=0;i<4;i++){
                    int[] p=FieldKit.rules(prefs.getString("room132_"+i,""));
                    labels[i]=(i+1)+"    "+(p==null?"Kosong":Room.SHORT[p[0]]+"   •   "+p[1]/1000+" dtk");
                }
                panel(action==0?"Simpan atau timpa":"Muat aturan",labels,index->{
                    if(screen!=Screen.ROOM)return;
                    String key="room132_"+index;
                    if(action==0){prefs.edit().putString(key,roomCode()).apply();say("Aturan disimpan");}
                    else useRoomCode(prefs.getString(key,""));
                });
            }else if(action==2){
                Intent share=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,roomCode());
                startActivity(Intent.createChooser(share,"Bagikan aturan"));
            }else{
                EditText input=new EditText(this);input.setSingleLine(true);input.setHint("PA132/…");
                input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(96)});
                dialogShow(new AlertDialog.Builder(this).setTitle("Kode pertandingan").setView(input)
                    .setPositiveButton("Periksa",(d,i)->overlay.post(()->useRoomCode(input.getText().toString())))
                    .setNegativeButton("Batal",null));
            }
        });
    }
    void cupMenu(){
        if(cup!=null){
            AlertDialog.Builder view=new AlertDialog.Builder(this).setTitle("Turnamen • TDM").setMessage(cup.report()).setPositiveButton("Tutup",null);
            if(screen==Screen.ROOM)view.setNegativeButton(cup.done()?"Tutup turnamen":"Akhiri turnamen",(d,i)->{
                if(cup!=null&&cup.done())cup=null;
                else overlay.post(()->message("Hentikan turnamen?","Klasemen di HP admin akan dihapus.","Akhiri",()->{cup=null;pendingCup=false;}));
            });
            dialogShow(view);return;
        }
        int n=Integer.bitCount(mask);
        if(n!=4&&n!=6){message("Turnamen TDM","Kumpulkan 4 atau 6 pemain. Semua ikut setiap ronde. Tim berganti otomatis dan klasemen ada di HP admin.","Oke",null);return;}
        int members=mask;
        message("Turnamen "+(n/2)+" lawan "+(n/2),(n==4?3:10)+" ronde bergilir dan 1 final. Menang 3 poin, seri 1. Selisih KO lalu nomor pemain memutus peringkat sama. Tim final ditentukan dari klasemen. Final seri diulang. Keluar dari ruang atau ganti peserta mengakhiri turnamen.","Buat",()->{
            if(screen==Screen.ROOM&&id==0&&members==mask&&net!=null){
                cup=new FieldKit.Cup(mask);applyCup();
            }
        });
    }
    void applyCup(){
        if(screen!=Screen.ROOM||net==null||id!=0||cup==null||cup.done()||cup.roster!=mask)return;
        net.send("CFG "+((options&~4)|16)+" "+events+" "+bombs+" "+(rate/25-3)+" "+(respawn==2200?0:respawn/2000-1)+" 1 "+banned+" "+spot);
        net.send("TEAMS "+cup.red());
        net.send("SET "+Room.TDM+" "+duration+" 0 "+(skills?1:0)+" 0 "+(walking?1:0));
        say("Turnamen • "+(cup.played+1)+" / "+cup.teams.length+"   •   Cek tim");
    }
    void roundMenu(){
        String[] entries={"Performa ronde","Replay 2D","Bagikan gambar","Klasemen turnamen"};
        panel("Laporan pertandingan",cup==null?Arrays.copyOf(entries,3):entries,k->{
            if(screen!=Screen.RESULTS)return;
            if(k==0)message("Performa ronde",lastSummary,"Tutup",null);
            else if(k==1)replayMap();
            else if(k==2)shareResults();
            else cupMenu();
        });
    }
    void replayMap(){
        if(replay.frames.size()<2){
            message("Replay belum tersedia","Di lobi Siang + GPS, semua pemain perlu menyetujui Fitur → Replay 2D untuk ronde itu. Perubahan peserta dan putus sambungan membatalkan rekaman.","Tutup",null);return;
        }
        dialogShow(new AlertDialog.Builder(this).setTitle("Replay 2D • Utara di atas").setView(new ReplayView(this,replay))
            .setPositiveButton("Tutup",null).setNeutralButton("Hapus",(d,i)->replay.clear()));
    }
    void careerMenu(){
        panel("Karier   •   Level "+level,new String[]{"Statistik & riwayat","Misi dan Battle Pass","Skin senjata","Uji akurasi lapangan","Catatan uji"},k->{
            if(screen!=Screen.HOME)return;
            if(k==0)profile();else if(k==1)passMenu();else if(k==2)skinMenu();else if(k==3)aimReport();else logMenu();
        });
    }
    int dayKey(){
        Calendar t=Calendar.getInstance();return t.get(Calendar.YEAR)*1000+t.get(Calendar.DAY_OF_YEAR);
    }
    String mission(int date){
        return new String[]{"Selesaikan 2 ronde","Catat 5 tembakan kena","Raih 2 KO","Kumpulkan 40 langkah"}[date%4];
    }
    int goal(int date){return new int[]{2,5,2,40}[date%4];}
    int daily(SharedPreferences p,int date){return p.getInt("today",0)==date?p.getInt("daily",0):0;}
    int careerBonus(SharedPreferences p,int[] v,boolean won){
        int today=dayKey(),prev=daily(p,today),goal=goal(today);
        int next=Math.min(goal,prev+new int[]{1,v[2],v[0],v[5]}[today%4]);
        boolean complete=prev<goal&&next>=goal;
        int badges=p.getInt("badges",0);
        int earned=(won?1:0)|(v[0]>=3?2:0)|(v[5]>=50?4:0)|(v[4]>0?8:0);
        SharedPreferences.Editor edit=p.edit().putInt("today",today).putInt("daily",next).putInt("badges",badges|earned)
            .putInt("deaths",p.getInt("deaths",0)+roundDown);
        if(Gun.valid(initialGun)&&mode!=Room.GUN&&mode!=Room.CHAMBER)
            edit.putInt("played"+initialGun,p.getInt("played"+initialGun,0)+1);
        edit.apply();
        return (complete?40:0)+Integer.bitCount(earned&~badges)*15;
    }
    String moreCareer(SharedPreferences p,int ko,int wins,int n){
        int fav=-1,top=0;
        for(int i=0;i<Gun.ALL.length;i++){
            int count=p.getInt("played"+i,0);if(count>top){top=count;fav=i;}
        }
        int deaths=p.getInt("deaths",0);
        return "\nMenang "+(n==0?"—":Math.round(100.*wins/n)+"%")+"   •   KO/gugur "+(deaths==0?ko+"/0":FieldLog.decimal((double)ko/deaths))+
            "\nFavorit awal   "+(fav<0?"—":Gun.ALL[fav].name+" • "+top+" ronde")+
            "\nJarak perkiraan   "+Math.round(p.getInt("stat12_5",0)*.75)+" m (75 cm/langkah)\n\n";
    }
    void passMenu(){
        SharedPreferences p=getPreferences(0);
        int day=dayKey(),badges=p.getInt("badges",0),xp=p.getInt("xp12",0);
        StringBuilder s=new StringBuilder("HARI INI   •   +40 XP\n"+mission(day)+"   "+daily(p,day)+"/"+goal(day)+
            "\n\nPENCAPAIAN   •   +15 XP per lencana\n");
        String[] labels={"Kemenangan pertama","3 KO dalam satu ronde","50 langkah dalam satu ronde","Assist pertama"};
        for(int i=0;i<labels.length;i++)s.append((badges&1<<i)!=0?"✓   ":"○   ").append(labels[i]).append('\n');
        s.append("\nLEVEL "+level+"   •   "+xp%120+"/120 XP\n");
        int[] levels={1,3,5,7,10};String[] prizes={"Biru laut","Tembaga","Salju","Safir","Senja"};
        for(int i=0;i<levels.length;i++)s.append(level>=levels[i]?"✓   ":"○   ").append("Lv ").append(levels[i]).append("   ").append(prizes[i]).append('\n');
        dialogShow(new AlertDialog.Builder(this).setTitle("Battle Pass gratis").setMessage(s.toString())
            .setPositiveButton("Pilih skin",(d,i)->overlay.post(this::skinMenu)).setNegativeButton("Tutup",null));
    }

    void profile(){
        SharedPreferences p=getPreferences(0);
        int n=p.getInt("matches12",0),xp=p.getInt("xp12",0),wins=p.getInt("wins12",0);
        int ko=p.getInt("stat12_0",0),shots=p.getInt("stat12_1",0),hits=p.getInt("stat12_2",0);
        StringBuilder b=new StringBuilder("Level "+level+"   •   "+xp%120+" / 120 XP\n"+n+" ronde   •   "+wins+" menang   •   "+ko+" KO\nAkurasi "+(shots>0?Math.round(100f*hits/shots)+"%":"—")+"   •   "+p.getInt("stat12_5",0)+" langkah\n\n");
        b.append(moreCareer(p,ko,wins,n));
        if(n==0)b.append("Selesaikan ronde pertama untuk menyimpan hasil di HP ini.");
        else for(int i=n;i>Math.max(0,n-10);i--)b.append(p.getString("round12_"+i%10,"")).append("\n");
        dialogShow(new AlertDialog.Builder(this).setTitle("Karier  /  "+rank()).setMessage(b.toString())
            .setNegativeButton("Catatan uji",(d,i)->overlay.post(this::logMenu))
            .setPositiveButton("Tutup",null).setNeutralButton("Skin senjata",(d,i)->overlay.post(this::skinMenu)));
    }
    void skinMenu(){
        int max=level>=10?6:level>=7?5:level>=5?4:level>=3?3:2;
        dialogShow(new AlertDialog.Builder(this).setTitle("Skin  •  Hanya tampilan")
            .setSingleChoiceItems(new String[]{"Baja klasik","Biru laut","Tembaga"+(max<3?"  ·  Level 3":""),"Salju"+(max<4?"  ·  Level 5":""),"Safir"+(max<5?"  ·  Level 7":""),"Senja"+(max<6?"  ·  Level 10":"")},arms.skin,
            (d,i)->{d.dismiss();if(i>=max){say("Naikkan level untuk membuka skin");return;}
                arms.skin=i;getPreferences(0).edit().putInt("skin12",i).apply();say("Skin terpasang • Buka Coba kamera");})
            .setNegativeButton("Batal",null));
    }

    void sound(String n){
        if(n.startsWith("call")){if(commentary==2)return;if(commentary==1)n="second"+n.charAt(4);}
        if(n.startsWith("shot")&&inPlay()&&stealth>time())return;
        if("load".equals(n)&&charging>0)n="reload"+gunIndex;
        Integer ref=sounds.get(n);
        if(!muted&&!background&&ref!=null&&audio!=null){
            boolean shot=n.startsWith("shot");
            float vol=shot?(Gun.ALL[n.charAt(4)-48].interval<250?.53f:.67f):.72f;
            if(quiet&&shot)vol*=.28f;
            if(n.startsWith("call")||n.startsWith("second"))vol=.66f;if(n.equals("breath"))vol=.39f;if(n.equals("ring"))vol=quiet?0:.25f;
            float pitch=shot?.975f+(float)Math.random()*.05f:1;
            audio.play(ref,vol,vol,1,0,pitch);
        }
    }
    void vibrate(int duration){
        if(muted||background)return;
        try{Vibrator vib=(Vibrator)getSystemService(VIBRATOR_SERVICE);if(vib!=null&&vib.hasVibrator())vib.vibrate(VibrationEffect.createOneShot(duration,110));}catch(Exception ignored){}
    }
    @Override protected void onResume(){super.onResume();background=false;
        if(resumeDay){resumeDay=false;if(precise())runDay(dayPending);}
        trackMotion(incoming()&&!dodged);if(displays!=null)displays.registerDisplayListener(movement,new Handler(Looper.getMainLooper()));if(feed!=null){cameraForPage();showGun();overlay.invalidate();}}
    @Override protected void onPause(){clearTrials();
        if(identifying)stopCheck();
        if(day.enabled){
            if(net!=null)net.send("GOFF");
            field.stop();resumeDay=dayConsent;clockAt=0;dayPending=false;
        }
        background=true;trigger=false;trackMotion(false);lit=false;feed.matchStart=-1;feed.lamp(false);sync.reset();if(displays!=null)displays.unregisterDisplayListener(movement);
        if(feed!=null){feed.stop();showGun();}
        if(screen==Screen.ROOM&&net!=null)net.send("WAIT");
        super.onPause();
    }
    @Override protected void onDestroy(){interruptLog("keluar");destroyed=true;if(dialog!=null)dialog.dismiss();overlay.removeCallbacks(temperature);disconnect();feed.shutdown();arms.shutdown();if(audio!=null)audio.release();super.onDestroy();}
    @Override public void onBackPressed(){back();}
    void requireCamera(Runnable r){
        if(permission()){r.run();return;}
        if(permissionDialog)return;
        afterPermission=r;permissionDialog=true;requestPermissions(new String[]{Manifest.permission.CAMERA},21);
    }
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] result){
        super.onRequestPermissionsResult(code,perms,result);
        if(code==22){
            if(screen!=Screen.ROOM||requestRoom!=epoch||!daylight())return;
            requestRoom=-1;
            if(precise())runDay(requestReady);
            else message("Lokasi presisi diperlukan","Pilih Lokasi presisi di izin aplikasi untuk mode lapangan. Duel kamera tetap bisa dimainkan tanpa GPS.","Setelan aplikasi",()->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))));
            return;
        }
        if(code==21){
            permissionDialog=false;Runnable r=afterPermission;afterPermission=null;
            if(permission()&&r!=null)r.run();
            else message("Izin kamera dibutuhkan","Pijar memakai kamera belakang untuk membaca QR dan mendeteksi lawan. Izinkan kamera di Setelan aplikasi Pijar Arena, lalu coba lagi.","Buka setelan",()->{
                Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()));startActivity(i);
            });
        }
    }
    void cameraForPage(){
        boolean scan=screen==Screen.SCAN;
        boolean analyze=screen==Screen.ROOM||inPlay();
        feed.scanning=scan;feed.analyze=analyze;
        if(!background&&permission()&&(scan||analyze))feed.start();else feed.stop();
    }
    void gotoPage(Screen next){pictureGuide=false;clearTrials();
        if(next!=Screen.RESULTS&&next!=Screen.BATTLE){replay.clear();localReplay=false;replayConsent=0;}
        if(next==Screen.ROOM&&pendingCup){pendingCup=false;overlay.post(this::applyCup);}
        if(next==Screen.HOME||next==Screen.CONNECT){cup=null;pendingCup=false;}
        trigger=false;choosing=preparing=editHud=editing=tuning=false;notice="";toastEnd=0;if(overlay!=null)overlay.clearTouch();
        inviting=outdoor=calMotion=medals=details=false;
        if(next!=Screen.BATTLE){paused=false;if(tempGun>=0){gunIndex=tempGun;tempGun=-1;}}
        if(next!=Screen.BATTLE&&readyGun>=0){gunIndex=readyGun;readyGun=-1;}
        if(identifying)stopCheck();
        identifying=false;aimBox=null;aimed=-1;trackMotion(false);rocketEnd=0;
        if(next!=Screen.BATTLE){consent=false;radar.reset();}
        if(next!=Screen.BATTLE&&next!=Screen.ROOM||next==Screen.ROOM&&!Room.outdoor(mode)&&!opt(16)&&Integer.bitCount(mask)<3)endDay();
        day.resetAim("Bidik satu tubuh");
        transitionLog(next);
        screen=next;nextSync=0;sync.reset();lit=false;
        feed.roster(mask,roster,id,next==Screen.BATTLE&&needsLight()&&consent);zoomTo(1);detectorError="";cameraForPage();overlay.invalidate();
    }
    void disconnect(){day.shirts.clear();refPin="";refConsents=0;hasRef=false;
        cancelTest();endDay();requestRoom=-1;
        epoch++;
        if(net!=null){Room old=net;net=null;new Thread(old::close).start();}
        qr=null;
    }
    void restoreLobby(){
        if(id==0&&handoffRule!=null){
            int current=epoch;overlay.post(()->{
                if(epoch==current&&net!=null&&handoffRule!=null){net.send(handoffConfig);net.send(handoffRule);handoffRule=null;say("Kamu admin baru • Periksa tim");}
            });
        }
    }
    void exitRoom(){
        if(online&&id==0&&net!=null&&net.link!=null&&net.link.handover()){
            Room old=net;net=null;
            new Thread(()->{try{Thread.sleep(900);}catch(InterruptedException ignored){}old.close();}).start();
        }
        home();
    }
    void inheritRoom(int successor,String key){
        if(!online||net==null||id<=0||!Online.valid(key))return;
        int savedMode=mode,savedLife=limit,savedDur=duration;
        boolean host=successor==id;
        String cfg="CFG "+options+" "+events+" "+bombs+" "+(rate/25-3)+" "+(respawn==2200?0:respawn/2000-1)+" "+seriesLength+" "+banned+" "+spot;
        String rule="SET "+savedMode+" "+savedDur+" "+savedLife+" "+(skills?1:0)+" "+(strictDuel?1:0)+" "+(walking?1:0);
        if(dialog!=null)dialog.dismiss();
        disconnect();int current=epoch;
        gotoPage(Screen.CONNECT);testStage=host?"Mengambil alih lobi":"Beralih ke admin baru";
        overlay.postDelayed(()->{
            if(current!=epoch||destroyed)return;
            testStage="";
            connect(host,"ONLINE",key);
            if(host){handoffRule=rule;handoffConfig=cfg;}
        },host?60:1900);
    }
    String handoffRule,handoffConfig;
    void home(){
        disconnect();stage=-1;mask=ready=0;gotoPage(Screen.HOME);
    }
    @Override public void signal(long elapsed){
        if(net==null||background||paused||relinking||elapsed<0||feed.matchStart<0)return;
        boolean test=screen==Screen.ROOM&&identifying&&calLight;
        if(!test&&(screen!=Screen.BATTLE||!consent||!needsLight()))return;
        long slot=elapsed/Tracker.SLOT+(test?calibrationBase:0);
        net.send("PULSE "+(test?0:1)+" "+slot+" "+(elapsed%Tracker.SLOT));
    }
    @Override public void cameraReady(){overlay.invalidate();}
    @Override public void cameraProblem(String text){
        if(destroyed||background)return;
        detectorError=text;
        if(screen==Screen.ROOM&&net!=null)net.send("WAIT");
        feed.stop();trigger=false;
        message("Kamera belum siap",text,"Ulangi",()->{detectorError="";cameraForPage();});
    }
    @Override public void codeRead(String ip,String code){
        if(screen==Screen.SCAN&&dialog==null){
            if(ip.equals("OLD")){say("QR lama. Pakai versi 13.2 di semua HP.");return;}
            if(online!=(ip.equals("ONLINE")||ip.startsWith("NEAR/"))){say("Pilih "+(online?"Wi-Fi lokal":"Online")+" di menu utama.");return;}
            join(ip,code);
        }
    }
    void dialogShow(AlertDialog.Builder builder){
        if(dialog!=null&&dialog.isShowing())return;
        trigger=false;
        AlertDialog d=builder.create();dialog=d;
        d.setOnDismissListener(x->{if(dialog==d)dialog=null;full();});d.show();
    }
    void message(String title,String msg,String action,Runnable r){
        if(destroyed||isFinishing())return;
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(title).setMessage(msg);
        if(r==null)b.setPositiveButton("Oke",null);
        else b.setPositiveButton(action,(unused,which)->r.run()).setNegativeButton("Batal",null);
        dialogShow(b);
    }
    void back(){
        if(asker>=0){trialReply(false);return;}
        if(pictureGuide){pictureGuide=false;overlay.clearTouch();overlay.invalidate();return;}
        if(outdoor||inviting||details||medals){
            if(outdoor){calMotion=false;trackMotion(false);saveField();}
            outdoor=inviting=details=medals=false;overlay.clearTouch();overlay.invalidate();return;
        }
        if(editHud){editHud=false;tuning=true;overlay.clearTouch();overlay.invalidate();return;}
        if(identifying){stopCheck();overlay.invalidate();return;}
        if(tuning||editing){tuning=editing=false;overlay.clearTouch();overlay.invalidate();return;}
        if(preparing){preparing=false;showGun();overlay.invalidate();return;}
        if(choosing){choosing=false;showGun();overlay.invalidate();return;}
        if(screen==Screen.HOME){finish();return;}
        if(screen==Screen.RESULTS){exitRoom();return;}
        if(screen==Screen.BATTLE||screen==Screen.ROOM){
            message("Keluar dari ruang?",id==0?online&&Integer.bitCount(mask)>1?"Ronde berakhir. Lobi baru akan dialihkan ke pemain yang tersambung.":"Ruang akan ditutup untuk seluruh pemain.":"Kamu akan meninggalkan permainan.","Keluar",this::exitRoom);return;
        }
        home();
    }
    void readyUp(){
        if(relinking){say("Tunggu hingga terhubung.");return;}
        if(screen!=Screen.ROOM||net==null||!cameraHealthy()){say("Tunggu sampai kamera siap.");return;}
        if((ready&(1<<id))!=0){net.send("WAIT");consent=dayPending=false;return;}
        if(blocked(gunIndex)){say("Pilih senjata yang diizinkan.");return;}
        if(enabled()&&!perkAllowed(skill)){say("Pilih skill yang tersedia di Skill & item.");return;}
        if(!hazard()&&mode!=Room.ROYAL&&!toolAllowed(tool)){say("Ganti alat taktis untuk mode ini.");return;}
        if(daylight()&&dayPending){dayPending=false;say("Siap otomatis dibatalkan");return;}
        if(daylight()&&!dayGood()){askDay(true);return;}
        if(needsLight()&&!available()){say("Minta admin memilih Siang di tab Ronde.");return;}
        if(needsLight()&&!consent){
            message("Izinkan sinyal lampu?","Senter belakang setiap HP akan menyala singkat bergiliran selama pertandingan. Jangan arahkan ke mata. Hindari mode ini jika ada yang sensitif terhadap cahaya berkedip. Untuk bermain tanpa lampu, pilih Siang di tab Ronde.","Izinkan dan siap",()->{
                if(screen==Screen.ROOM&&net!=null){consent=true;readyUp();}
            });return;
        }
        net.send((needsLight()?"LREADY ":daylight()?"DREADY ":"READY ")+gunIndex+" "+grenade+healthKit+skill+" "+revision+" "+job+tool);
    }
    private final Runnable temperature=new Runnable(){
        public void run(){
            if(destroyed)return;
            if(!background){
                try{
                    Intent status=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                    if(status!=null){
                        batteryTemp=status.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);
                        if(fieldLog!=null)fieldLog.temperature(batteryTemp);
                        if(screen==Screen.BATTLE)peakTemp=Math.max(peakTemp,batteryTemp);
                    }
                    PowerManager power=(PowerManager)getSystemService(POWER_SERVICE);
                    int level=Build.VERSION.SDK_INT>=29?power.getCurrentThermalStatus():0;
                    boolean hot=level>=3||batteryTemp>=430||thermal&&(level>=2||batteryTemp>=400);
                    if(thermal!=hot){thermal=hot;adjustBudget();say(hot?"HP panas • Hemat otomatis":"Suhu turun • Pengaturan dipulihkan");}
                }catch(RuntimeException ignored){}
            }
            overlay.postDelayed(this,10000);
        }
    };
    void adjustBudget(){
        feed.eco=saving();feed.sun=sun;arms.delay=Math.max(12,stepDelay()-2);
        feed.desiredWidth=cameraDetail==2?1920:cameraDetail==0?854:1280;
        feed.detection=detectorDetail;
    }
    void saveField(){
        getPreferences(0).edit().putBoolean("sun11",sun).putInt("cam13",cameraDetail).putInt("detect13",detectorDetail).putInt("fps11",fps).putInt("quality11",quality)
          .putBoolean("eco11",eco).putFloat("baseline11",baseline).putInt("comm11",commentary)
          .putInt("job11",job).putInt("tool11",tool).apply();
        adjustBudget();
    }
    void fieldSettings(String n){
        if(n.equals("outdoor")){outdoor=true;trigger=false;}
        if(n.equals("sun"))sun=!sun;
        if(n.equals("quality"))quality=(quality+1)%3;
        if(n.equals("fps"))fps=fps==60?30:fps==30?45:60;
        if(n.equals("sensor13")){
            dialogShow(new AlertDialog.Builder(this).setTitle("Kamera & deteksi")
              .setItems(new String[]{"Kamera • 480p","Kamera • 720p","Kamera • 1080p","Deteksi • Hemat","Deteksi • Seimbang","Deteksi • Cepat"},(d,k)->{
                if(k<3){cameraDetail=k;say("Resolusi terdekat saat kamera dibuka lagi");}
                else{detectorDetail=k-3;say("Kecepatan deteksi diubah");}
                saveField();overlay.invalidate();
              }).setNegativeButton("Kembali",null));
        }
        if(n.equals("eco"))eco=!eco;
        if(n.equals("commentary")){commentary=(commentary+1)%3;if(commentary!=2)sound("call1");}
        if(n.equals("testMotion")){
            calMotion=true;sampleAt=time();sensePeak=0;trackMotion(true);
            if(!measuring){calMotion=false;say("Sensor gerak tidak tersedia.");}
        }
        if(n.equals("fieldBack")){outdoor=calMotion=false;trackMotion(false);}
        overlay.clearTouch();saveField();overlay.invalidate();
    }
    void shareResults(){
        if(screen!=Screen.RESULTS||sharing)return;
        sharing=true;
        try{
            Bitmap summary=Bitmap.createBitmap(1120,1180,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(summary);c.drawColor(Arena.INK2);
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(0xff173e72);c.drawRect(0,0,1120,225,p);
            p.setTypeface(overlay.bold);p.setTextSize(31);p.setColor(Arena.SKY);
            c.drawText("PIJAR ARENA     /     13.2     •     "+Room.MODES[mode].toUpperCase(Locale.ROOT),60,70,p);
            p.setTextSize(62);p.setTypeface(overlay.heavy);p.setColor(Arena.WHITE);
            c.drawText(teamTitle(winner)+(winner<0?"":" menang"),57,163,p);
            String[] head={"Pemain","Poin","KO","Akurasi","DMG","Assist","Revive","Langkah"};
            p.setTypeface(overlay.bold);p.setTextSize(27);int row=0;
            for(int j=0;j<8;j++){p.setColor(Arena.SKY);c.drawText(head[j],60+127*j,294,p);}
            for(int i=0;i<6;i++)if((roster&(1<<i))!=0){
                int[] v=figures[i];float y=360+(row++)*61;
                String[] data={player(i),""+v[7],""+v[0],v[1]==0?"—":Math.round(100f*v[2]/v[1])+"%",""+v[3],""+v[4],""+v[6],""+v[5]};
                p.setColor(i==mvp()?Arena.LOCK:Arena.WHITE);for(int j=0;j<8;j++)c.drawText(data[j],60+127*j,y,p);
            }
            for(int j=0;j<8;j++){
                int i=medal(j);float x=58+(j%2)*514,y=780+(j/2)*92;
                p.setColor(0xff142b47);c.drawRoundRect(x,y-40,x+488,y+34,12,12,p);
                p.setColor(Arena.SKY);c.drawText(prize[j],x+17,y+7,p);
                p.setColor(Arena.WHITE);c.drawText(i<0?"—":player(i)+"   "+metric(j,i),x+235,y+7,p);
            }
            File dest=new File(getCacheDir(),"Pijar-hasil.png");
            try(FileOutputStream out=new FileOutputStream(dest)){summary.compress(Bitmap.CompressFormat.PNG,100,out);}
            summary.recycle();
            android.net.Uri uri=android.net.Uri.parse("content://"+getPackageName()+".hasil/Pijar-hasil.png");
            Intent send=new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM,uri);
            send.setClipData(ClipData.newRawUri("Hasil Pijar Arena",uri));send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send,"Bagikan hasil pertandingan"));
        }catch(Exception ex){say("Gambar belum bisa dibagikan.");}finally{sharing=false;}
    }
    void presetMenu(){
        String[] options={"Simpan ke slot","Muat dari slot","Bagikan tata letak","Tempel kode dari teman"};
        dialogShow(new AlertDialog.Builder(this).setTitle("Preset kontrol").setItems(options,(d,k)->{
            d.dismiss();
            overlay.post(()->{
                if(!tuning||destroyed)return;
                if(k<2){
                    String[] list=new String[3];
                    for(int i=0;i<3;i++)list[i]="Slot "+(i+1)+(getPreferences(0).contains("p10"+i)?"   •   Tersimpan":"   •   Kosong");
                    dialogShow(new AlertDialog.Builder(this).setTitle(k==0?"Simpan atau timpa slot":"Muat preset").setItems(list,(q,i)->{
                        if(k==0){getPreferences(0).edit().putString("p10"+i,packPreset()).apply();Toast.makeText(this,"Tersimpan di slot "+(i+1),Toast.LENGTH_SHORT).show();}
                        else if(!usePreset(getPreferences(0).getString("p10"+i,"")))Toast.makeText(this,"Slot kosong",Toast.LENGTH_SHORT).show();
                    }).setNegativeButton("Batal",null));
                }else if(k==2){
                    Intent share=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,packPreset());
                    startActivity(Intent.createChooser(share,"Bagikan kode preset"));
                }else{
                    EditText input=new EditText(this);input.setHint("PA12/…");input.setMaxLines(4);
                    input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1600)});
                    dialogShow(new AlertDialog.Builder(this).setTitle("Masukkan kode preset").setView(input)
                      .setPositiveButton("Pakai",(q,i)->{if(!usePreset(input.getText().toString()))Toast.makeText(this,"Kode preset tidak valid",Toast.LENGTH_SHORT).show();})
                      .setNegativeButton("Batal",null));
                }
            });
        }).setNegativeButton("Tutup",null));
    }
    void selectRoute(int value){
        serverPick=value;
        getPreferences(0).edit().putBoolean("use125",value==6).apply();
        overlay.invalidate();
    }
    void vercelSettings(){
        int pad=(int)(22*getResources().getDisplayMetrics().density);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(pad,pad/3,pad,0);
        EditText domain=new EditText(this),secret=new EditText(this);
        domain.setHint("namaserver.vercel.app");domain.setSingleLine(true);
        domain.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        domain.setText(Relay.vercel);
        secret.setHint("Kunci grup (PIJAR_KEY)");secret.setSingleLine(true);
        secret.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        secret.setText(Relay.access);
        secret.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        box.addView(domain);box.addView(secret);
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        dialogShow(new AlertDialog.Builder(this).setTitle("Vercel • WebSocket")
            .setMessage("Pakai domain produksi dan kunci grup yang sama di semua HP. Data disimpan di HP ini. Gunakan kunci khusus game, jangan masukkan kata sandi Redis.")
            .setView(scroll).setPositiveButton("Simpan",(d,i)->{
                String host=Relay.domain(domain.getText().toString()),token=secret.getText().toString().trim();
                if(host.isEmpty()){say("Tempel alamat HTTPS beranda server");return;}
                if(!Relay.validAccess(token)){say("Kunci 12–64 karakter berupa huruf, angka, - atau _");return;}
                Relay.vercel=host;Relay.access=token;
                getPreferences(0).edit().putString("cloud125",host).putString("access125",token).apply();
                selectRoute(6);say("Vercel dipilih. Ketuk Uji online.");
            }).setNegativeButton("Batal",null).setNeutralButton("Lupakan",(d,i)->{
                Relay.vercel=Relay.access="";
                getPreferences(0).edit().remove("cloud125").remove("access125").apply();
                selectRoute(-1);
            }));
    }
    void inspectModel(){
        final int k=choice;
        final FrameLayout frame=new FrameLayout(this);
        frame.setBackgroundColor(0xff1c3756);
        final ArmView model=new ArmView(this);model.preview=true;model.skin=arms.skin;
        model.setVisibility(View.VISIBLE);
        int height=Math.min(getResources().getDisplayMetrics().heightPixels*48/100,
            getResources().getDisplayMetrics().widthPixels*62/100);
        frame.addView(model,new FrameLayout.LayoutParams(-1,height));
        final float[] last={0,0};
        model.setOnTouchListener((v,event)->{
            float x=event.getX(),y=event.getY();
            if(event.getActionMasked()==MotionEvent.ACTION_MOVE){
                model.azimuth+=(x-last[0])*5/Math.max(1,model.getWidth());
                model.tilt=Math.max(-1.4f,Math.min(1.4f,model.tilt+(y-last[1])*3/Math.max(1,model.getHeight())));
            }
            last[0]=x;last[1]=y;return true;
        });
        AlertDialog window=new AlertDialog.Builder(this).setTitle(Gun.ALL[k].name+"   /   3D")
             .setView(frame).setPositiveButton("Kembali",null).create();
        dialog=window;
        window.setOnDismissListener(d->{model.shutdown();if(dialog==window)dialog=null;full();});
        window.show();
        model.post(new Runnable(){
            public void run(){
                if(!window.isShowing()||destroyed)return;
                if(model.failed){window.dismiss();say("Pratinjau 3D tidak tersedia di HP ini");return;}
                model.submit(k,0,0,0,0);model.postDelayed(this,saving()?48:24);
            }
        });
    }
    void manual(){
        if(online){
            EditText input=new EditText(this);input.setHint("Kode 16 karakter atau tempel undangan");
            input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            input.setSingleLine(true);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
            dialogShow(new AlertDialog.Builder(this).setTitle("Gabung online").setView(input).setNegativeButton("Batal",null)
                .setPositiveButton("Gabung",(d,i)->{
                    String raw=input.getText().toString().trim().toUpperCase(Locale.ROOT);
                    String[] local=Nearby.decode(raw);
                    if(local!=null){join("NEAR/"+local[0],local[1]);return;}
                    String key=raw.replace(" ","").replace("-","");
                    if(Online.valid(key))join("ONLINE",key);else say("Periksa kode atau tempel undangan utuh.");
                }));return;
        }
        int margin=(int)(24*getResources().getDisplayMetrics().density);
        LinearLayout group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);group.setPadding(margin,margin/2,margin,0);
        EditText ip=new EditText(this),code=new EditText(this);
        ip.setHint("IP pembuat ruang");ip.setSingleLine(true);ip.setText(getPreferences(0).getString("address",""));
        ip.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        code.setHint("PIN 4 digit");code.setInputType(InputType.TYPE_CLASS_NUMBER);code.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        group.addView(ip);group.addView(code);
        dialogShow(new AlertDialog.Builder(this).setTitle("Gabung manual").setView(group).setPositiveButton("Hubungkan",(d,i)->{
            String a=ip.getText().toString().trim().replace(',','.'),s=code.getText().toString().trim();
            if(a.matches("([0-9]{1,3}\\.){3}[0-9]{1,3}")&&s.matches("[0-9]{4}"))join(a,s);
            else say("Periksa lagi IP dan 4 digit PIN.");
        }).setNegativeButton("Batal",null));
    }
    void act(String name){
        if(destroyed||dialog!=null)return;
        trialTick();
        if(asker>=0){if(name.equals("trialYes")||name.equals("trialNo"))trialReply(name.equals("trialYes"));return;}
        if(name.equals("watch13")&&screen==Screen.HOME&&!online){Referee.open(this);return;}
        if(name.equals("ref13")&&id==0&&screen==Screen.ROOM&&!online&&net!=null){
            if(!refPin.isEmpty())refPin=net.referee(false);
            else message("Izinkan satu HP wasit?","Wasit bisa melihat skor dan menjeda ronde. Hanya admin yang bisa melanjutkan. Peta relatif perlu izin semua pemain di Cara main. Bagikan PIN wasit secara pribadi.","Aktifkan",()->{
                if(net!=null&&!online&&screen==Screen.ROOM){refPin=net.referee(true);overlay.invalidate();}
            });
            overlay.invalidate();return;
        }
        if(name.equals("allow13")&&screen==Screen.ROOM&&net!=null&&hasRef){
            if((refConsents&1<<id)!=0)net.send("MAPOK 0");
            else message("Bagikan posisi ke wasit?","Jika semua pemain setuju, wasit melihat perkiraan posisi dalam meter dari pusat arena selama mode GPS. Izin berlaku di ruang ini. Batalkan dari Cara main di lobi.","Izinkan",()->{
                if(net!=null&&hasRef&&screen==Screen.ROOM)net.send("MAPOK 1");
            });
            return;
        }
        if(name.equals("steps")&&screen==Screen.ROOM){arenaTools();return;}
        if(name.startsWith("aimTest")){trialStart(name);return;}
        if(name.equals("rotate13")&&choosing){inspectModel();return;}
        if(name.equals("preview")&&choosing){
            if(time()-lastPreview>=360){
                lastPreview=time();sound(Gun.ALL[choice].sound);
            }
            return;
        }
        if(!name.equals("fire")&&!name.equals("reload"))sound("tick");
        if(name.equals("back")){back();return;}
        if(screen==Screen.BATTLE&&net!=null){
            if(name.equals("pause")){net.send("PAUSE");return;}
            if(paused){if(id==0&&name.equals("resume"))net.send("RESUME");
                if(id==0&&name.equals("abort"))message("Akhiri ronde?","Semua pemain akan kembali ke lobi.","Akhiri",()->{if(net!=null)net.send("ABORT");});return;}
        }
        if(defeated())return;
        if(screen==Screen.RESULTS){
            if(name.equals("medals")){medals=!medals;overlay.clearTouch();return;}
            if(name.equals("share")){roundMenu();return;}
        }
        if(name.equals("outdoor")||outdoor){fieldSettings(name);return;}
        if(name.equals("invite")||name.equals("extraInvite")||inviting&&name.equals("inviteDone")){inviting=!inviting;overlay.clearTouch();return;}
        if(name.equals("details")){details=!details;overlay.clearTouch();return;}
        if(name.equals("explain")&&editing){
            message(new String[]{"Cara main","Pengaturan ronde","Class dan tim","Panduan event","Batas senjata"}[tab],
               Handbook.rules(tab,draftMode),"Oke",null);return;
        }
        if(name.equals("fieldKit")||name.equals("prep")||preparing){chooseKit(name);return;}
        if(name.equals("inspect")){if(!blind()&&charging<=0&&zoom==1&&time()-inspectAt>1600)inspectAt=time();return;}
        if(name.equals("tactic")||name.equals("goal")){tactical(name);return;}
        if(name.equals("trial")&&screen==Screen.PRACTICE&&!incoming()){
            if(hp[me()]<47&&(skill!=12||spent!=0))hp[me()]=100;
            rocket(1,id);return;
        }
        if(name.equals("presets")&&tuning){presetMenu();return;}
        if(duelLocked()&&!tuning&&!name.equals("silent")&&!name.equals("display"))return;
        if(name.equals("display")||tuning){localDisplay(name);return;}
        if(name.equals("rules")&&cup!=null&&!cup.done()){cupMenu();return;}
        if(name.equals("rules")||editing){roomOptions(name);return;}
        if(name.startsWith("dodge")&&incoming()&&!dodged){
            if(escape.tap(time(),name.charAt(5)-48)){
                vibrate(16);
                if(escape.taps==Escape.TAPS)dodge(1);
            }
            return;
        }
        if((name.equals("identity")||identifying)&&screen==Screen.ROOM){
            if(name.equals("identity")){
                identifying=true;day.resetAim("Bidik satu tubuh");calLight=false;calCount=0;calBest=Long.MAX_VALUE;seenLamp=-1;checkAt=0;feed.matchStart=-1;
                feed.roster(mask,mask,id,false);
            }else if(name.equals("align")&&daylight()&&id==0){net.send("ALIGN");
            }else if(name.equals("testGPS")&&daylight()){
                if(day.enabled){clearTrials();net.send("GOFF");net.send("WAIT");endDay();seenLamp=-1;say("GPS dimatikan");}
                else askDay(false);
            }else if(name.equals("testLamp")){
                if(calLight){calLight=false;lit=false;feed.lamp(false);feed.matchStart=-1;feed.roster(mask,mask,id,false);}
                else message("Uji lampu bergilir?","Buka Kalibrasi dan aktifkan uji di setiap HP. Pegang HP di depan dada. Hindari mata dan jangan gunakan jika sensitif terhadap kedipan.","Izinkan",()->{
                    if(identifying&&screen==Screen.ROOM&&needsLight()&&available()){calLight=true;seenLamp=-1;feed.matchStart=-1;feed.roster(mask,mask,id,true);}
                });
            }else stopCheck();
            overlay.clearTouch();overlay.invalidate();return;
        }
        if(assistTarget>=0&&(name.equals("cast")||name.startsWith("gear")||name.equals("reload"))){assistTarget=-1;if(net!=null)net.send("STOP");}
        if(name.equals("cast")){cast();return;}
        if(name.startsWith("gear")){item(Integer.parseInt(name.substring(4)));overlay.invalidate();return;}
        if(name.startsWith("pick")){
            int index=Integer.parseInt(name.substring(4));
            if(choosing&&Gun.valid(index))choice=index;
            overlay.invalidate();return;
        }
        switch(name){
            case "scope":scope();break;
            case "tools":message("Bidikan otomatis","Siang  •  Berdua, bidik satu tubuh di tengah kamera. Pastikan area bebas orang lain.\n\nBertiga atau lebih dan di mode Lapangan, aktifkan GPS presisi di Kalibrasi pada tiap HP. Untuk duel dengan posisi, pilih Siang + GPS di tab Ronde. Berdiri menyebar. Bidik dada dan tahan sampai muncul nomor pemain. Jika arah tumpang tindih, geser posisi lalu bidik lagi.\n\nAdmin bisa memulai Uji 30 dtk setelah GPS aktif.\n\nDi Kalibrasi, tekan Uji bidik. Minta teman menjawab di HP yang menerima permintaan. Jika salah orang, pilih Bukan saya dan ulangi dari posisi lain.","Oke",null);break;
            case "profile":if(screen==Screen.HOME)careerMenu();break;
            case "probe":if(online)testConnection();break;
            case "online":case "local":
                if(screen==Screen.HOME){online=name.equals("online");getPreferences(0).edit().putBoolean("online7",online).apply();}
                break;
            case "orient":orientationDialog();break;
            case "armory":
                if(gearLocked()){say("Batalkan siap untuk ganti senjata.");break;}
                if(screen==Screen.BATTLE)break;
                choice=gunIndex;trigger=false;choosing=true;zoomTo(1);break;
            case "prev":case "next":case "equip":
                if(screen==Screen.BATTLE||gearLocked()){choosing=false;break;}
                if(name.equals("equip")&&screen==Screen.ROOM&&blocked(choice)){say("Senjata dibatasi admin.");return;}
                if(name.equals("equip"))gunIndex=choice;
                else gunIndex=(gunIndex+(name.equals("next")?1:Gun.ALL.length-1))%Gun.ALL.length;
                getPreferences(0).edit().putInt("gun3",gunIndex).apply();
                choosing=false;
                if(screen==Screen.PRACTICE){clip=capacity();charging=lastShot=flash=-10000;}
                break;
            case "copyNear":
            case "copy":
                if(online&&screen==Screen.ROOM&&id==0){
                    android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                    boolean fast=name.equals("copyNear")&&!nearbyAddress.isEmpty();
                    ClipData data=ClipData.newPlainText("Undangan Pijar Arena",fast?Nearby.invitation(nearbyAddress,pin):pin);
                    if(Build.VERSION.SDK_INT>=33){PersistableBundle b=new PersistableBundle();b.putBoolean("android.content.extra.IS_SENSITIVE",true);data.getDescription().setExtras(b);}
                    clipboard.setPrimaryClip(data);say(fast?"Kode dan IP lokal disalin • Hanya untuk teman":"Kode disalin • Hanya bagikan ke teman");
                }
                break;
            case "server":
                if(screen==Screen.HOME&&online){
                    dialogShow(new AlertDialog.Builder(this).setTitle("Server online").setSingleChoiceItems(
                        new String[]{"Otomatis · 4 jalur","Eclipse · termasuk port 443","EMQX","Mosquitto","Pribadi · MQTT TLS","Pijar HTTPS · port 443","Vercel · WebSocket pribadi"},serverPick==6?6:serverPick+1,
                        (d,i)->{d.dismiss();if(i==6)overlay.post(this::vercelSettings);else if(i==4)overlay.post(()->{
                            EditText input=new EditText(this);input.setSingleLine(true);input.setHint("arena.contoh.id:8883");input.setText(Relay.custom);
                            dialogShow(new AlertDialog.Builder(this).setTitle("Server pribadi").setMessage("Masukkan alamat yang sama di semua HP. Gunakan TLS dengan sertifikat tepercaya.").setView(input)
                                .setPositiveButton("Simpan",(u,j)->{String val=input.getText().toString().trim();
                                    if(!Relay.validHost(val)){say("Periksa nama domain dan port");return;}
                                    Relay.custom=val;selectRoute(3);getPreferences(0).edit().putString("server12",val).apply();overlay.invalidate();})
                                .setNegativeButton("Batal",null));
                        });else selectRoute(i-1);overlay.invalidate();})
                        .setNegativeButton("Batal",null));
                }
                break;
            case "host":requireCamera(()->connect(true,"",""));break;
            case "scan":requireCamera(()->gotoPage(Screen.SCAN));break;
            case "practice":requireCamera(()->{mode=0;limit=0;duration=60000;id=0;gotoPage(Screen.PRACTICE);resetPlay();});break;
            case "guide":gotoPage(Screen.GUIDE);break;
            case "silent":muted=!muted;getPreferences(0).edit().putBoolean("silent",muted).apply();if(!muted)sound("tick");break;
            case "ip":if(addresses.length>1)makeCode((addressIndex+1)%addresses.length);break;
            case "manual":manual();break;
            case "retry":detectorError="";cameraForPage();break;
            case "back":back();break;
            case "home":exitRoom();break;
            case "ready":readyUp();break;
            case "start":preflight(true);break;
            case "again":if(net!=null&&id==0){pendingCup=cup!=null&&!cup.done();net.send("AGAIN");}break;
            case "reload":reload();break;
        }
        showGun();overlay.invalidate();
    }
    void connect(boolean create,String ip,String code){
        disconnect();int key=epoch;
        handoffRule=handoffConfig=null;radar.reset();alignUntil=linkStamp=0;Arrays.fill(latency,-1);serverUsed=-1;serverBackup=-1;serverPort=0;relinking=false;opening=create;
        red=42;options=spot=banned=gameNo=0;rate=100;respawn=2200;seriesLength=bombs=1;events=127;seriesWinner=secret=-1;
        id=-1;stage=-1;mask=ready=0;roster=0;strictDuel=walking=false;personal=0;skills=false;mode=limit=revision=0;duration=60000;
        gotoPage(Screen.CONNECT);clickTime=time();
        net=new Room(new Room.Receiver(){
            final java.util.ArrayDeque<String> inbox=new java.util.ArrayDeque<>();
            final Handler main=new Handler(Looper.getMainLooper());
            boolean scheduled;
            public synchronized void onEvent(String line){
                inbox.addLast(line);
                if(!scheduled){scheduled=true;main.post(this::drain);}
            }
            void drain(){
                for(int i=0;i<64;i++){
                    String msg;
                    synchronized(this){
                        msg=inbox.pollFirst();
                        if(msg==null){scheduled=false;return;}
                    }
                    if(epoch==key&&!destroyed)receive(msg);
                }
                main.post(this::drain);
            }
        });
        // Default to a camera duel or the opt-in outdoor group mode.
        nearbyAddress="";resetPing();
        if(online){
            net.shortcut=create;
            if(!create&&ip.startsWith("NEAR/"))net.viaCode(code,ip.substring(5));
            else net.internet(create,code,create?(Online.valid(code)?Relay.group(code):serverPick):-1);
        }else if(create)net.host();else net.join(ip,code);
        overlay.postDelayed(()->{
            if(epoch==key&&screen==Screen.CONNECT)error(online?serverUsed<0?"timeout":"invite":"join");
        },online?35000:10000);
    }
    void join(String addr,String key){
        if(screen!=Screen.SCAN)return;
        if(online&&Relay.group(key)==6&&!Relay.configured()){
            message("Server Vercel","Pilih Online → Server → Vercel. Isi alamat dan kunci grup yang sama dengan admin, lalu pindai lagi.","Kembali",this::home);return;
        }
        if(online&&Relay.group(key)==3&&!Relay.validHost(Relay.custom)){
            message("Server pribadi","Masukkan domain dan port yang sama dengan admin melalui Server di menu utama.","Kembali",this::home);return;
        }
        address=addr;connect(false,addr,key);
    }
    void makeCode(int index){
        addressIndex=index;address=addresses[index];BitMatrix bits=Code.generate(online&&!nearbyAddress.isEmpty()?"NEAR/"+nearbyAddress:address,pin);
        int s=bits.getWidth();int[] rgb=new int[s*s];
        for(int j=0;j<s;j++)for(int i=0;i<s;i++)rgb[j*s+i]=bits.get(i,j)?0xff071219:0xffffffff;
        qr=Bitmap.createBitmap(rgb,s,s,Bitmap.Config.ARGB_8888);
    }
    void receive(String line){
        if(net==null)return;
        String[] items=line.split(" ");
        try{
            if(items[0].equals("TRANSFER")&&items.length==3){inheritRoom(Integer.parseInt(items[1]),items[2]);return;}
            if(items[0].equals("BACKUP")&&items.length==3){serverBackup=Integer.parseInt(items[1]);return;}
            if(items[0].equals("PATH")&&items.length==3){
                serverUsed=Integer.parseInt(items[1]);serverPort=Integer.parseInt(items[2]);
                if(relinking){relinking=false;say("Terhubung lagi  •  "+routeText());}
                overlay.invalidate();return;
            }
            if(items[0].equals("LINKDOWN")){replay.clear();localReplay=false;replayConsent=0;clearImpact();serverBackup=-1;clearTrials();
                clockAt=nextClock=0;day.grid.clear();day.resetAim("Menyambung…");relinking=true;resetPing();trigger=false;aimed=-1;aimBox=null;lit=false;feed.matchStart=-1;feed.signals.reset();
                feed.lamp(false);sync.reset();nextSync=0;say("Menyambung ulang…");return;
            }
            if(items[0].equals("ERROR")){error(items[1]);return;}
            if(items[0].equals("ROOM")&&screen==Screen.CONNECT){
                id=Integer.parseInt(items[1]);if(id<0||id>5)throw new IllegalArgumentException();
                if(id==0){pin=items[2];addresses=items[3].split(",");nearbyAddress=online&&items.length==5&&Nearby.local(items[4])?items[4]:"";makeCode(0);}
                else if(!online)getPreferences(0).edit().putString("address",address).apply();
                mask=1|(1<<id);stage=0;gotoPage(Screen.ROOM);sound("tag");
                if(showImpact)net.send("DETAIL 1");
                restoreLobby();return;
            }
            if(id<0)return;
            if(items[0].equals("ROOM")&&showImpact)net.send("DETAIL 1");
            if(items[0].equals("REPLAY")&&items.length==2&&items[1].matches("[0-9]{1,2}")){
                replayConsent=Integer.parseInt(items[1])&63;
                if((replayConsent&(1<<id))==0)localReplay=false;
                if((screen==Screen.BATTLE||screen==Screen.RESULTS)&&(replayConsent&roster)!=roster)replay.clear();
                return;
            }
            if(items[0].equals("REFSTATE")&&items.length==3&&!online){
                hasRef=items[1].equals("1");refConsents=Integer.parseInt(items[2]);overlay.invalidate();return;
            }
            if(items[0].equals("CHECK")||items[0].equals("CHECKED")){trialEvent(items);return;}
            if(items[0].equals("NET")&&items.length==3&&id==0){recordPing(Long.parseLong(items[2]),Integer.parseInt(items[1]));return;}
            if(items[0].equals("LINK")&&items.length==7){
                linkStamp=time();for(int k=0;k<6;k++)latency[k]=Integer.parseInt(items[k+1]);if(id==0&&screen==Screen.ROOM)peerPing();return;
            }
            if(items[0].equals("ALIGN")&&items.length==3&&screen==Screen.ROOM&&daylight()){
                clearTrials();
                alignRound=Integer.parseInt(items[1]);alignTarget=id==0?Integer.parseInt(items[2]):0;
                alignUntil=time()+30000;
                if(!background&&!editing&&!preparing&&!choosing&&!inviting&&!details&&!identifying&&day.enabled){identifying=true;seenLamp=-1;checkAt=0;feed.roster(mask,mask,id,false);}
                say("Kalibrasi bersama • Bidik "+player(alignTarget));return;
            }
            if(items[0].equals("MAP")){radar.read(items,time());return;}
            if(items[0].equals("SFX")&&screen==Screen.BATTLE){spatial(Integer.parseInt(items[1]),Integer.parseInt(items[2]));return;}
            if(screen==Screen.BATTLE&&daylight()){
                if(items[0].equals("ZGPS")){say("Tunggu GPS stabil dan akurat hingga 5 m");return;}
                if(items[0].equals("ZONE")){
                    Room.Zone z=Room.Zone.read(items);
                    if(z!=null&&z.end>zoneDone[z.source]&&z.end>time()+dayOffset
                        &&(zones[z.source]==null||z.end>=zones[z.source].end))zones[z.source]=z;
                    return;
                }
                if(items[0].equals("ZEND")&&items.length==5){
                    int from=Integer.parseInt(items[1]),hit=Integer.parseInt(items[3]),blocked=Integer.parseInt(items[4]);
                    long end=Long.parseLong(items[2]);
                    if(from<0||from>=6||zoneDone[from]>=end)return;
                    zoneDone[from]=end;
                    if(zones[from]!=null&&zones[from].end>end)return;
                    Room.Zone prior=zones[from];
                    zones[from]=null;
                    if(from==id){
                        throwTarget=-1;if(hit>=0)burstAt=time();
                        say(hit<0?"Bom dibatalkan":hit!=0?"Bom mengenai lawan":blocked!=0?"Bom ditangkis":"Bom tidak mengenai lawan");
                    }else if(hit>=0&&rival(from)&&((hit|blocked)&(1<<me()))!=0)blast((blocked&(1<<me()))!=0);
                    else if(hit>=0&&prior!=null&&prior.mark==id&&rival(from)&&Room.Zone.usable(day.grid,id,time()+dayOffset)
                            &&prior.meters(day.grid,id)>Room.Zone.RADIUS)say("Di luar area bom");
                    return;
                }
            }
            if(items[0].equals("GRID")&&items.length==6){
                if(daylight()&&day.enabled&&clockGood())day.grid.put(Integer.parseInt(items[1]),Integer.parseInt(items[2]),Integer.parseInt(items[3]),Integer.parseInt(items[4]),Long.parseLong(items[5]),time()+dayOffset);
                return;
            }
            if(items[0].equals("DROPGRID")&&items.length==2){
                int k=Integer.parseInt(items[1]);if(k>=0&&k<6)day.grid.forget(k);return;
            }
            if(items[0].equals("LIGHT")&&items.length==5){
                boolean test=screen==Screen.ROOM&&identifying&&calLight;
                if((!test&&screen!=Screen.BATTLE)||!items[1].equals(test?"0":"1")||feed.matchStart<0)return;
                int sender=Integer.parseInt(items[2]),phase=Integer.parseInt(items[4]);
                long slot=Long.parseLong(items[3])-(test?calibrationBase:0);
                long local=time()-feed.matchStart;
                if(sender<0||sender>5||sender==id||slot<0||slot>999999999L||phase<0||phase>=Tracker.ON)return;
                long when=slot*Tracker.SLOT+phase;
                if((mask&(1<<sender))==0||Tracker.owner(test?mask:roster,when)!=sender||local-when< -180||local-when>1500)return;
                feed.signals.record(sender,slot,phase,time());
                return;
            }
            if(items[0].equals("FIELD")&&items.length==10){
                red=Integer.parseInt(items[1]);options=Integer.parseInt(items[2]);events=Integer.parseInt(items[3]);bombs=Integer.parseInt(items[4]);
                rate=Integer.parseInt(items[5]);respawn=Integer.parseInt(items[6]);seriesLength=Integer.parseInt(items[7]);banned=Integer.parseInt(items[8]);spot=Integer.parseInt(items[9]);return;
            }
            if(items[0].equals("SECRET")){secret=Integer.parseInt(items[1]);return;}
            if(items[0].equals("REVEAL")){roles=Integer.parseInt(items[1]);return;}
            if(items[0].equals("WARN")){
                say(items[1].equals("1")?"Senjata dibatasi admin. Pilih yang lain.":items[1].equals("2")?"Class sudah dipilih rekan. Ganti class.":"Salah sasaran! Kamu kehilangan HP.");return;
            }
            if(items[0].equals("PLAY")&&items.length==65){
                setPause(items[1].equals("1"));
                int lastEvent=event;event=Integer.parseInt(items[2]);eventEnd=time()+Integer.parseInt(items[3]);
                hot=Integer.parseInt(items[4]);burnEnd=time()+Integer.parseInt(items[5]);
                for(int k=0;k<2;k++){carrier[k]=Integer.parseInt(items[6+k]);pointsField[k]=Integer.parseInt(items[8+k]);}
                zone=Integer.parseInt(items[10]);
                for(int i=0;i<6;i++){
                    int p=11+9*i;
                    if(i==id){
                        uses=Integer.parseInt(items[p]);extraBomb=Integer.parseInt(items[p+1]);int req=Integer.parseInt(items[p+8]);
                        if(returnNeed<0&&req>=0)returnSteps=0;returnNeed=req;
                    }
                    plates[i]=Integer.parseInt(items[p+2]);buff[i]=Integer.parseInt(items[p+3]);progress[i]=Integer.parseInt(items[p+4]);confirm[i]=Integer.parseInt(items[p+5]);
                    jobs[i]=Integer.parseInt(items[p+6]);objectives[i]=Integer.parseInt(items[p+7]);
                }
                if(screen==Screen.BATTLE&&lastEvent!=event){
                    if(lastEvent==1&&tempGun>=0){weaponChange(tempGun);tempGun=-1;}
                    if(event==1){tempGun=gunIndex;weaponChange(0);}
                    if(event==2||lastEvent==2){clip=capacity();charging=-10000;}
                    if(event==5){feed.signals.reset();sync.reset();nextSync=0;lit=false;feed.lamp(false);feed.matchStart=-1;}
                    if(event>=0){sound("tag");say("Event  •  "+Room.EVENT[event]);}
                }
                return;
            }
            if(items[0].equals("MEDALS")&&items.length==21){
                gameNo=Integer.parseInt(items[1]);seriesWinner=Integer.parseInt(items[2]);
                for(int j=0;j<6;j++){wins[j]=Integer.parseInt(items[3+j*3]);campers[j]=Integer.parseInt(items[4+j*3]);survivors[j]=Integer.parseInt(items[5+j*3]);}
                return;
            }
            if(screen==Screen.BATTLE){
                switch(items[0]){
                    case "AVENGE":say("Revenge siap • Aktifkan dalam 10 dtk");return;
                    case "SCORED":sound("tag");say(player(Integer.parseInt(items[1]))+" mencetak poin");return;
                    case "CRATE":sound("tag");say("Suplai lapangan diterima");return;
                    case "POP":sound("blast");say("Bom meledak pada P"+(Integer.parseInt(items[1])+1));return;
                    case "PASS":sound("tag");say(player(Integer.parseInt(items[1]))+"  ›  "+player(Integer.parseInt(items[2])));return;
                    case "BONUS":say(new String[]{"Reload cepat  •  6 detik","Adrenalin  •  Benteng","Suplai diterima","Bebas gas","Konfirmasi  •  +50 poin"}[Integer.parseInt(items[1])]);return;
                    case "RING":sound("ring");return;
                    case "TOOLED":if(tool==5)aidBoost=time()+6000;say(Room.TOOL[tool]+"  •  Aktif");sound("tick");return;
                    case "FAKE":headlineEvent(Integer.parseInt(items[1]),Integer.parseInt(items[1]),0,0);news[0]=player(Integer.parseInt(items[1]))+"  •  Gugur";return;
                    case "PLANTED":say("Ranjau dipasang • 30 dtk");return;
                    case "MARK":markId=Integer.parseInt(items[1]);markX=Integer.parseInt(items[2]);markY=Integer.parseInt(items[3]);
                        markUntil=time()+6000;say(player(markId)+" menandai lokasi");return;
                    case "CROWN":say(player(Integer.parseInt(items[1]))+" jadi raksasa");return;
                    case "REFILL":clip=Math.min(capacity(),Integer.parseInt(items[1]));charging=-10000;sound("tick");say("Peluru terisi");return;
                    case "DRAIN":clip=Math.min(clip,Integer.parseInt(items[1]));say("Amunisi berkurang");return;
                }
            }
            if(items[0].equals("CAL")&&items.length==3&&(screen==Screen.ROOM||daylight()&&day.enabled)){
                long delay=time()-Long.parseLong(items[1]);
                if(daylight()&&day.enabled&&delay>=0&&delay<=1450){
                    if(time()-clockWindow>=8500){clockWindow=time();clockBest=Long.MAX_VALUE;}
                    if(delay<=clockBest){
                        dayOffset=Long.parseLong(items[2])-time()+delay/2;
                        clockBest=delay;
                    }
                    clockAt=time();
                }
                long t=time(),sent=Long.parseLong(items[1]);roundTrip=t-sent;
                if(roundTrip>=0&&roundTrip<5000){
                    if(screen==Screen.ROOM){net.send("LAT "+roundTrip);if(id>0)recordPing(roundTrip,0);}calStamp=t;pingLog[calCount%4]=(int)roundTrip;calCount++;
                    if(roundTrip<calBest){
                        calBest=roundTrip;
                        offset=Long.parseLong(items[2])-sent-roundTrip/2;
                    }
                }
                return;
            }
            if(items[0].equals("X")&&items.length==36){
                roles=Integer.parseInt(items[1]);vips=Integer.parseInt(items[2]);bounty=Integer.parseInt(items[3]);
                hidden=Integer.parseInt(items[4]);spent=Integer.parseInt(items[5]);
                int b=6+5*id;long t=time();
                energy=Integer.parseInt(items[b]);silenceUntil=t+Integer.parseInt(items[b+1]);idle=Integer.parseInt(items[b+3]);evadeReady=t+Integer.parseInt(items[b+4]);
                for(int k=0;k<6;k++)rescueEnd[k]=t+Integer.parseInt(items[8+5*k]);
                canSaveUntil=rescueEnd[id];return;
            }
            if(items[0].equals("STATS")&&items.length==49){
                for(int i=0;i<6;i++)for(int j=0;j<8;j++)figures[i][j]=Integer.parseInt(items[1+i*8+j]);
                if(fieldLog!=null)fieldLog.stats(figures[id][1],figures[id][2]);
                return;
            }
            if(screen==Screen.BATTLE){
                switch(items[0]){
                    case "KILL":
                        int scorer=Integer.parseInt(items[1]),label=Integer.parseInt(items[3]);
                        headlineEvent(scorer,Integer.parseInt(items[2]),label,Integer.parseInt(items[4]));
                        if(label==1||label>1&&label<=3&&id==scorer)sound("call"+label);
                        return;
                    case "SWAP":
                        swapAt=time();gunIndex=Integer.parseInt(items[1]);clip=capacity();charging=lastShot=flash=-10000;trigger=false;
                        zoomTo(1);say("Senjata baru  •  "+gun().name);sound("load");return;
                    case "SAVED":{
                        int k=Integer.parseInt(items[2]);
                        if(k==id){clearImpact();killer=-1;deathUntil=0;say(Integer.parseInt(items[1])==id?"Second Chance  •  25 HP":"Diselamatkan "+player(Integer.parseInt(items[1])));}
                        if(k==assistTarget){assistTarget=-1;say("Berhasil menolong "+player(k));}
                        return;
                    }
                    case "TURN":if(Integer.parseInt(items[1])==id)say("Sekarang kamu zombie");return;
                    case "SLIP":slipping=time()+650;evadeReady=time()+12000;say("Mengelak  •  0,65 dtk");vibrate(23);return;
                    case "CURED":medAt=time();say("Medics dari "+player(Integer.parseInt(items[1])));sound("tag");return;
                    case "DECOY":decoy=time()+3100;sound("load");vibrate(62);return;
                    case "DROP":lastDrop=Integer.parseInt(items[1]);return;
                    case "SURVIVE":if(slot(Integer.parseInt(items[1]))==me())say("Last Stand  •  1 HP");return;
                    case "FORCE":charging=time();trigger=false;zoomTo(1);sound("load");say("Sabotase  •  Isi ulang paksa");return;
                }
            }
            if(items[0].equals("PONG")&&items.length==3&&screen==Screen.BATTLE){
                if(id>0)recordPing(time()-Long.parseLong(items[1]),0);sync.observe(Long.parseLong(items[1]),time(),Long.parseLong(items[2]),duration);return;
            }
            if(items[0].equals("BUSY")){say("Sasaran sedang dikejar rudal.");return;}
            if(items[0].equals("ROCKET")&&items.length==3&&screen==Screen.BATTLE){
                rocket(Integer.parseInt(items[1]),Integer.parseInt(items[2]));return;
            }
            if(items[0].equals("ENDROCKET")&&items.length==4&&screen==Screen.BATTLE){
                endRocket(Integer.parseInt(items[1]),Integer.parseInt(items[2]),Integer.parseInt(items[3]));return;
            }
            if(items[0].equals("RULE")&&items.length==8&&screen==Screen.ROOM){
                boolean on=items[1].equals("1");
                int kind=Integer.parseInt(items[2]),len=Integer.parseInt(items[3]),stock=Integer.parseInt(items[4]);
                if(!Room.validRules(kind,len,stock))throw new IllegalArgumentException();
                int version=Integer.parseInt(items[5]);
                if(version!=revision){clearTrials();alignUntil=0;dayPending=false;if(identifying)stopCheck();consent=false;if(ready!=0)say("Aturan baru. Tekan Saya siap lagi.");ready=0;}
                strictDuel=items[6].equals("1");walking=items[7].equals("1");skills=on;mode=kind;duration=len;limit=stock;revision=version;
                if(!daylight()&&(day.enabled||dayConsent))endDay();
                if((skill==19||skill>=27)&&!perkAllowed(skill))skill=0;
                if(!toolAllowed(tool))tool=4;
                overlay.invalidate();return;
            }
            if(items[0].equals("WON")&&items.length==3&&screen==Screen.BATTLE){
                won(Integer.parseInt(items[1]),Integer.parseInt(items[2]));return;
            }
            if(items[0].equals("AIR")&&screen==Screen.BATTLE){say("Bebas dari asap");return;}
            if(items[0].equals("DOWN")&&items.length==3&&screen==Screen.BATTLE){
                if(Integer.parseInt(items[1])==me()){
                    if(time()-lastDownAt>600)roundDown++;
                    lastDownAt=time();
                    down(Room.secret(mode)?-1:Integer.parseInt(items[2]));
                }
                return;
            }
            if(items[0].equals("DENY")&&items.length==2&&screen==Screen.BATTLE){
                say(items[1].equals("15")?"Bidik rekan yang terluka.":items[1].equals("8")?"Tidak ada bom atau rudal masuk.":items[1].equals("7")?"Alat masih penuh.":"Belum ada lawan yang bisa terkena.");return;
            }
            if(items[0].equals("FAULT")&&items.length==2&&screen==Screen.BATTLE){
                trigger=false;vibrate(55);sound("tick");return;
            }
            if(items[0].equals("CAST")&&items.length==3&&screen==Screen.BATTLE){
                applySkill(Integer.parseInt(items[1]),Integer.parseInt(items[2]));return;
            }
            if(items[0].equals("USE")&&items.length==5&&screen==Screen.BATTLE){
                deployed(Integer.parseInt(items[1]),Integer.parseInt(items[2]),Integer.parseInt(items[3]),Integer.parseInt(items[4]));return;
            }
            if(items[0].equals("BLAST")&&items.length==4&&screen==Screen.BATTLE){
                int who=Integer.parseInt(items[1]),target=Integer.parseInt(items[3]);
                boolean blocked="0".equals(items[2]);
                if(target==me()&&rival(who))blast(blocked);
                else if(who==id){if(target==throwTarget){throwTarget=-1;if(!blocked)burstAt=time();}say(blocked?"Bom ditangkis":"Bom mengenai lawan");sound(blocked?"tick":"tag");}
                return;
            }
            if(items[0].equals("E")&&items.length==67&&screen==Screen.BATTLE){
                long t=time();
                for(int i=0;i<6;i++){
                    int u=i<2?1+i*3:21+(i-2)*7,v=i<2?13+i*4:u+3;
                    smokeEnd[i]=t+Integer.parseInt(items[u]);guardEnd[i]=t+Integer.parseInt(items[u+1]);
                    fuseEnd[i]=t+Integer.parseInt(items[u+2]);jamEnd[i]=t+Integer.parseInt(items[v]);
                    armorEnd[i]=t+Integer.parseInt(items[v+1]);clearEnd[i]=t+Integer.parseInt(items[v+2]);
                    blindEnd[i]=t+Integer.parseInt(items[55+i]);stallEnd[i]=t+Integer.parseInt(items[61+i]);
                    healing[i]=Integer.parseInt(items[v+3]);incomingType[i]=Integer.parseInt(items[49+i]);
                }
                if(impaired()||stalled())trigger=false;
                bag=Integer.parseInt(items[7+id])&15;
                return;
            }
            if(items[0].equals("IMPACT")){
                // Optional suffix to a received HIT. Ignore unsolicited or stale details.
                if(screen==Screen.BATTLE&&showImpact&&impactBy>=0&&impactGun<0&&time()-lastDamage<1800
                        &&line.matches("IMPACT [0-5] [0-9]")&&line.charAt(7)-48==impactBy){
                    int gun=line.charAt(9)-48;
                    if(Gun.valid(gun))impactGun=gun;
                }
                return;
            }
            if(items[0].equals("HIT")&&items.length==4&&screen==Screen.BATTLE){
                int who=Integer.parseInt(items[1]),points=Integer.parseInt(items[2]);
                if(who==id){feedback=time();tagValue=points;sound("tag");vibrate(26);}
                else if(Integer.parseInt(items[3])==me()){lastDamage=time();sound("ouch");vibrate(60);
                    clearImpact();
                    if(visibleImpact()&&who>=0&&who<6)impactBy=who;
                    if(who>=0&&!Room.secret(mode)&&who==aimed&&aimBox!=null&&time()-aimBox.stamp<360){
                        panAt=time();float u=(aimBox.l+aimBox.r)*.5f;aimDir=u<.46f?0:u>.54f?2:1;
                    }else aimDir=-1;}
                return;
            }
            if(items[0].equals("RESET")){ready=0;stage=0;gotoPage(Screen.ROOM);say("Ronde dihentikan. Kembali ke lobi.");return;}
            if(!items[0].equals("S")||items.length!=47)return;
            boolean wasAlive=screen==Screen.BATTLE&&!out()&&safe[me()]==0;
            int oldMask=mask,next=Integer.parseInt(items[1]);mask=Integer.parseInt(items[2]);ready=Integer.parseInt(items[3]);
            if(oldMask!=mask){
                if(cup!=null){cup=null;pendingCup=false;say("Susunan pemain berubah • Turnamen dihentikan");}
                replay.clear();replayConsent=0;localReplay=false;day.shirts.clear();clearTrials();alignUntil=0;
                for(int k=0;k<6;k++)if(((oldMask^mask)&1<<k)!=0)latency[k]=-1;
                dayPending=false;
                if(identifying)stopCheck();
                if(stage==0&&(ready&(1<<id))==0)consent=false;
                if(!daylight()&&(day.enabled||dayConsent))endDay();
                for(int k=0;k<6;k++)if(((oldMask^mask)&(1<<k))!=0)day.grid.forget(k);
                lit=false;feed.roster(mask,roster,id,screen==Screen.BATTLE&&needsLight()&&consent);
            }
            lastSnapshot=time();remaining=Integer.parseInt(items[4]);
            for(int i=0;i<6;i++){
                int u=i<2?5+3*i:17+3*(i-2);
                score[i]=Integer.parseInt(items[u]);hp[i]=Integer.parseInt(items[u+1]);safe[i]=Integer.parseInt(items[u+2]);
                lives[i]=Integer.parseInt(items[29+i]);ko[i]=Integer.parseInt(items[35+i]);
            }
            winner=Integer.parseInt(items[41]);roster=Integer.parseInt(items[42]);
            for(int i=0;i<2;i++){teamKo[i]=Integer.parseInt(items[43+i*2]);teamScore[i]=Integer.parseInt(items[44+i*2]);}
            personal=Integer.parseInt(items[11+id]);
            if(wasAlive&&(safe[me()]>0||hp[me()]<=0)&&deathUntil<=time())down(-1);
            if(screen==Screen.BATTLE&&safe[me()]==0&&hp[me()]>0)deathUntil=0;
            if(next!=stage){clearTrials();
                stage=next;
                if(stage==1){
                    replay.clear();
                    replay.allowed=localReplay&&daylight()&&mask!=0&&(replayConsent&mask)==mask;
                    alignUntil=0;if(dialog!=null)dialog.dismiss();gotoPage(Screen.BATTLE);resetPlay();}
                else if(stage==0){gotoPage(Screen.ROOM);}
                else if(stage==2){if(dialog!=null)dialog.dismiss();resultTime=time();recordRound();gotoPage(Screen.RESULTS);sound("win");}
            }
            if(screen==Screen.BATTLE){
                if(aimed>=0&&!canTarget(aimed))trigger=false;
                if(!out()&&!wasAlive)showGun();
                if(out()){trigger=false;if(!savable()&&!confirmSelf()){feed.matchStart=-1;if(lit){lit=false;feed.lamp(false);}}if(zoom!=1)zoomTo(1);showGun();}
            }
        }catch(Exception e){error("lost");}
    }
    void error(String reason){
        String text;
        switch(reason){
            case "access":text="Periksa kunci grup PIJAR_KEY pada pengaturan Vercel.";break;
            case "redis":text="Belum tersambung ke Redis. Periksa konfigurasi server Vercel.";break;
            case "dns":text="Nama server tidak ditemukan. Cek internet atau DNS di HP, lalu coba jaringan lain.";break;
            case "tls":text="Sertifikat server tidak bisa diverifikasi. Periksa tanggal dan jam otomatis di HP atau pilih server lain.";break;
            case "protocol":text="Server menolak sesi permainan. Coba server lain di layar utama.";break;
            case "route":text="Jaringan tidak bisa mencapai server. Coba ganti dari Wi-Fi ke data seluler atau sebaliknya.";break;
            case "timeout":text="Server terlalu lama merespons. Coba jaringan lain atau gunakan hotspot untuk Wi-Fi lokal.";break;
            case "transport":case "online":text="Sambungan terhenti sebelum ruang siap. Coba server lain atau ganti jaringan.";break;
            case "invite":text="Ruang tidak merespons. Periksa kode, pastikan admin masih di lobi atau gunakan Wi-Fi lokal.";break;
            case "wifi": text="Hubungkan kedua HP ke Wi-Fi pribadi yang sama atau nyalakan hotspot di HP pembuat ruang.";break;
            case "pin":text="PIN salah. Periksa empat angka di HP pembuat ruang.";break;
            case "address":text="Gunakan alamat IP jaringan lokal yang tampil di HP pembuat ruang.";break;
            case "host":text="Ruang belum bisa dibuat. Periksa Wi-Fi dan coba lagi.";break;
            case "full":text="Pertandingan sudah dimulai atau ruang sudah penuh.";break;
            case "join":text="Pastikan semua HP memakai Pijar Arena versi 13.2 dan Wi-Fi yang sama. Hindari jaringan tamu yang memisahkan perangkat.";break;
            default:text="Koneksi terputus atau pembuat ruang keluar.";
        }
        if(dialog!=null)dialog.dismiss();
        boolean create=opening;
        String code=reason.equals("invite")?"":serverUsed<0?"":routeText()+"\n";
        connectionLost();
        if(online&&!reason.equals("full")&&!reason.equals("lost")){
            String hint=create?"Ketuk Server di layar utama untuk mengganti jalur. Coba Pijar HTTPS atau Otomatis.":"Jika masih gagal, minta admin memilih Pijar HTTPS dan membagikan QR baru.";
            dialogShow(new AlertDialog.Builder(this).setTitle(reason.equals("invite")?"Ruang tidak ditemukan":"Koneksi online gagal")
                .setMessage(code+text+"\n\n"+hint)
                .setPositiveButton(create?"Coba lagi":"Pindai ulang",(d,i)->overlay.post(()->{
                    if(screen!=Screen.HOME||destroyed||isFinishing())return;
                    if(dialog!=null&&!dialog.isShowing())dialog=null;
                    if(create){requireCamera(()->connect(true,"",""));}else requireCamera(()->gotoPage(Screen.SCAN));
                })).setNeutralButton("Wi-Fi lokal",(d,i)->localRoute())
                .setNegativeButton("Tutup",null));
        }else message("Ruang tidak tersedia",text,"",null);
    }
    boolean cameraHealthy(){return feed.live&&feed.modelReady&&time()-feed.frameAt<1400&&feed.analyzedAt!=0&&time()-feed.analyzedAt<1500;}
    boolean nearHuman(){return centered()&&(screen==Screen.PRACTICE||canTarget(aimed));}
    boolean onHuman(){return !impaired()&&nearHuman()&&Gun.accepts(gunIndex,aimBox);}
    boolean canStart(){return teamsOk()&&ready==mask&&(!daylight()||dayGood()&&missingGPS()<0);}
    long left(){return remaining-(time()-lastSnapshot);}
    void down(int who){
        clearImpact();
        assistTarget=-1;activeUntil=decoy=slipping=0;killer=who;downWall=time();deathUntil=time()+respawn;trigger=editHud=tuning=outdoor=calMotion=false;toastEnd=0;
        overlay.clearTouch();zoomTo(1);lit=false;feed.lamp(false);
        rocketEnd=0;trackMotion(false);
    }
    void resetPlay(){
        roundNetwork=new FieldKit.Network();lastDownAt=-10000;roundDown=0;initialGun=gunIndex;
        roundPlayers=Integer.bitCount(mask);peakTemp=batteryTemp;roundStart=time();
        clearImpact();
        buzzTarget=-1;nextAimBuzz=0;lastZoneBuzz=-10000;
        Arrays.fill(zones,null);Arrays.fill(zoneDone,0);
        if(screen==Screen.PRACTICE){if(skill>=27||skill==15||skill==19||skill==26)skill=0;event=hot=-1;returnNeed=-1;extraBomb=0;Arrays.fill(buff,0);}
        aimDir=-1;aidBoost=lowAt=steadyEnd=0;inspectAt=swapAt=stepBob=-10000;stealth=nextPulse=lastBreath=0;shake=0;resetPing();
        if(screen==Screen.BATTLE&&(mode==Room.GUN||mode==Room.CHAMBER)){readyGun=gunIndex;gunIndex=0;showGun();}
        if(screen==Screen.PRACTICE){hidden=spent=roles=vips=idle=0;energy=100;silenceUntil=evadeReady=0;bounty=-1;}
        Arrays.fill(newsAt,-10000);Arrays.fill(roundsAt,-10000);Arrays.fill(news,"");
        activeUntil=nextPulse=slipping=decoy=streakEnd=aidStart=nextStep=swipeAt=0;
        assistTarget=lastDrop=-1;lastFeet=footCount=series=0;swipePrimed=false;priorTilt=0;
        killer=-1;deathUntil=trainingRocket=0;trail.reset();practiceStart=time();
        Arrays.fill(blindEnd,0);Arrays.fill(stallEnd,0);
        aimed=-1;
        cooldown=0;Arrays.fill(jamEnd,0);Arrays.fill(clearEnd,0);Arrays.fill(armorEnd,0);Arrays.fill(healing,0);
        bag=screen==Screen.BATTLE&&hazard()?0:mode==Room.ROYAL?9:15;throwTarget=-1;burstAt=throwAt=lastUse=blastAt=medAt=-10000;
        Arrays.fill(smokeEnd,0);Arrays.fill(fuseEnd,0);Arrays.fill(guardEnd,0);Arrays.fill(stockAt,0);
        markUntil=0;clip=capacity();flash=lastDamage=charging=lastShot=feedback=-10000;ticks=5;
        if(screen==Screen.PRACTICE){personal=0;id=0;safe[0]=safe[1]=0;score[0]=score[1]=0;hp[0]=hp[1]=100;}
    }
    void say(String msg){notice=msg;toastEnd=time()+2100;}
    void reload(){
        if(!inPlay()||event==2||out()||clip==capacity()||charging>0)return;
        if(screen==Screen.BATTLE&&(left()<=0||left()>duration||safe[me()]>0))return;
        zoomTo(1);charging=time();sound("load");if(net!=null)net.send("RELOAD");
    }
    void trainingHit(int power){
        int n=Math.min(hp[1],power);hp[1]-=n;tagValue=Gun.points(n,hp[1]==0);personal+=tagValue;
        if(skill==13&&activeUntil>time())hp[0]=Math.min(100,hp[0]+n/4);
        if(hp[1]<=0)hp[1]=100;
        feedback=time();sound("tag");vibrate(25);
    }
    void play(){
        trialTick();checkLobby();dayTick();updateLight();
        if(screen==Screen.ROOM&&identifying&&!background&&waiting<0){
            Vision.Box obs=feed.target;
            practiceAim.observe(obs!=null&&obs.onTarget()&&time()-obs.stamp<280,trialTarget(),time());
        }
        if(inPlay()&&!background&&!paused&&!tuning&&!editHud)effects.frame(time(),fps);
        if(screen==Screen.BATTLE&&!paused&&!background&&!relinking&&day.enabled&&clockGood())
            replay.capture(day,mask,time()+dayOffset,(int)(duration-left()));
        if(paused||background)return;
        if(calMotion&&time()-sampleAt>4300){calMotion=false;trackMotion(false);}
        if(screen==Screen.BATTLE&&out()){
            trackMotion(returnNeed>=0);
            if(returnNeed>0&&returnSteps>=6&&net!=null&&time()>nextStep){net.send("RETURN 6");nextStep=time()+550;}
            return;
        }
        if(!inPlay()||defeated())return;
        if(rocketEnd>0&&!incoming()){
            trackMotion(false);
            if(screen==Screen.PRACTICE)endRocket(rocketFrom,id,guarded(me())?3:1);
        }
        trackMotion(calMotion||motionAllowed());
        if(duelLocked()){trigger=false;return;}
        checkWalk();
        if(choosing||preparing)return;
        refreshAim();
        long t=time();int team=me(),other=other();
        feedbackCues(t);
        aid(t);
        if(net!=null&&screen==Screen.BATTLE&&t>=nextStep&&lastFeet!=footCount){nextStep=t+500;net.send("STEP "+footCount);lastFeet=footCount;}
        if(energy<30&&t-lastBreath>=3900){lastBreath=t;sound("breath");}
        if(hp[team]>0&&hp[team]<=25&&t>=nextPulse){sound("pulse");nextPulse=t+950;}
        if(screen==Screen.PRACTICE){
            for(int k=0;k<4;k++)if(t>=stockAt[k])bag|=1<<k;
            while(healing[team]>0&&t>=healTick){hp[team]=Math.min(100,hp[team]+10);healTick+=1000;healing[team]--;}
            if(fuseEnd[1]>0&&t>=fuseEnd[1]){
                int kind=incomingType[1];
                if(kind==1)jamEnd[1]=t+1400;
                throwTarget=-1;burstAt=t;trainingHit(Room.bombPower(kind));fuseEnd[1]=0;say("Bom mengenai target");
            }
            if(trainingRocket>0&&t>=trainingRocket){
                trainingRocket=0;trainingHit(46);say("Rudal mengenai target");
            }
        }
        if(charging>0&&t-charging>=reloadMs()){clip=capacity();charging=-10000;}
        if(screen==Screen.BATTLE){
            long ms=left();
            if(ms>duration){int k=(int)Math.ceil((ms-duration)/1000.);if(k!=ticks){ticks=k;sound("tick");}return;}
            if(ms<=0||safe[team]>0||t-lastSnapshot>1600||!nearHuman()||impaired())return;
        }
        if(editHud||outdoor||tuning||stalled()||!trigger||charging>0||t-lastShot<shotInterval()||clip==0||!feed.live)return;
        inspectAt=-10000;lastShot=flash=t;if(event!=2)clip--;sound(gun().sound);
        System.arraycopy(roundsAt,0,roundsAt,1,5);roundsAt[0]=t;vibrate(buzz[gunIndex]);
        boolean hit=wouldHit(other);
        if(fieldLog!=null)fieldLog.attempt(hit);
        if(net!=null)net.send(hit?"SHOT "+aimed:"MISS");
        else if(hit)trainingHit(gun().power);
        if(clip==0){zoomTo(1);charging=t;sound("load");}
    }
}
