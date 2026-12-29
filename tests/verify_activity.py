from pathlib import Path
s=Path('src/id/pijar/game/MainActivity.java').read_text()
fields=s[s.index('    // Shared with the renderer'):s.index('    SensorManager sensors;')]+'''    void saveField(){} void trackMotion(boolean b){}
'''+s[s.index('    void rocket('):s.index('    final long[] smokeEnd')]
later=s[s.index('    final long[] smokeEnd'):s.index('    void zoomTo(')]
rx=s[s.index('    @Override public void signal('):s.index('    @Override public void cameraReady(')].replace('@Override ','')+s[s.index('    void receive('):s.index('    void error(')]
log=s[s.index('    void startLog()'):s.index('    void logMenu()')].replace('SharedPreferences prefs=', 'MainActivity prefs=')
game=s[s.index('    boolean nearHuman()'):]
stubs='''
package id.pijar.game;
import java.util.*;
class MainActivity{
   enum Screen{HOME,CONNECT,ROOM,PRACTICE,BATTLE,RESULTS}
   Screen screen=Screen.CONNECT;
   int id,mask,ready,stage=-1,personal,clip,tagValue,gunIndex,ticks;
   long tick=1000,toastEnd,remaining,lastSnapshot,lastDamage,feedback,charging,lastShot,flash;
   String notice="",address="",pin="";String[] addresses;
   int[] hp=new int[6],safe=new int[6],score=new int[6];
   boolean choosing,background,trigger;
   MainActivity overlay=this,net=this,feed=this,dialog=null;
   boolean live=true,hasLamp=true,failedLamp=false;
   final Focus.Signals signals=new Focus.Signals();
   long matchStart;
   void lamp(boolean on){if(on&&daylight())throw new AssertionError("unexpected flash");}
   void endDay(){day.clear();}
   void askDay(boolean b){throw new AssertionError("bad GPS status");}
   void message(String t,String m,String a,Runnable r){throw new AssertionError("unexpected request");}
   boolean cameraHealthy(){return true;}
   long time(){return tick;}
   Gun gun(){return Gun.ALL[gunIndex];}
   boolean inPlay(){return screen==Screen.PRACTICE||screen==Screen.BATTLE;}
   void send(String text){match.command(id,text,time());}
   MainActivity getPreferences(int i){return this;} MainActivity edit(){return this;}
   static final String LOG_ENABLED="fieldLogEnabled",LOG_ROWS="fieldLogRows";
   boolean logging;
   String rows="";
   int[] batterySample(){return new int[]{80,310};}
   boolean getBoolean(String k,boolean fallback){return LOG_ENABLED.equals(k)?logging:fallback;}
   String getString(String k,String fallback){return LOG_ROWS.equals(k)?rows:fallback;}
   MainActivity putBoolean(String text,boolean b){return this;}
   MainActivity putString(String text,String value){if(LOG_ROWS.equals(text))rows=value;return this;}
   MainActivity putInt(String text,int v){return this;}void apply(){}
   void clearTouch(){}void invalidate(){}void sound(String k){}void spatial(int a,int b){} void recordRound(){}void restoreLobby(){}void inheritRoom(int a,String b){}int vibrations;void vibrate(int k){vibrations++;}

   void makeCode(int i){}void gotoPage(Screen page){transitionLog(page);screen=page;}
   void zoomTo(int n){zoom=n;}void showGun(){}void dismiss(){}
   void home(){gotoPage(Screen.HOME);}
   void error(String s){if(logging&&s.equals("lost"))connectionLost();else throw new AssertionError(s);}float frameFov=40,imageRatio=1;int luma=124;Vision.Box target;
   void roster(int mask,int all,int i,boolean test){target=null;signals.reset();matchStart=-1;}
   void observe(int k){target=new Vision.Box(.22f,.12f,.78f,.88f,.87f,tick);target.steady=true;target.id=k;}
   static Room.Match match;
   static void check(boolean b){if(!b)throw new AssertionError();}
   static void verified(){
      MainActivity[] p={new MainActivity(),new MainActivity(),new MainActivity()};
      MainActivity admin=p[0];match=new Room.Match(admin::receive);
      admin.receive("ROOM 0 1234 192.168.0.5");match.add(p[1]::receive);match.add(p[2]::receive);
      admin.tick=40000;admin.send("SET 1 90000 3 1 1 0");match.cycle(40000);
      for(MainActivity u:p){u.tick=40000;u.identifying=u.calLight=true;u.checkLobby();}
      for(MainActivity u:p)u.tick=41650;
      p[1].signal(41650-p[1].matchStart);
      long slot=(41650-admin.matchStart)/800;
      check(admin.signals.confirms(2,slot,110,41650)==false);
      for(MainActivity u:p)u.tick=41650+800;
      int owner=Tracker.owner(7,42450);
      p[owner].signal(42450-p[owner].matchStart);
      MainActivity guest=p[(owner+1)%3];
      check(guest.signals.confirms(owner,(42450-guest.matchStart)/800,90,42500));
      for(MainActivity u:p){
          u.stopCheck();u.tick=44000;u.consent=true;u.send("LREADY 0 001 "+u.revision);
      }
      admin.send("START");
      for(MainActivity u:p)u.tick=47020;match.cycle(47020);for(MainActivity u:p){u.updateLight();check(u.matchStart==47000);}
      Focus f=new Focus();byte[] off=FocusTest.raw(75,235),on=FocusTest.raw(75,235,.50f);
      for(int player=1;player<=2;player++){
          int base=47000+player*800;
          for(int t=base-180;t<=base+540;t+=60){
             for(MainActivity u:p)u.tick=t;
             match.cycle(t);for(MainActivity u:p)u.updateLight();
             if(t==base+60)p[player].signal(t-p[player].matchStart);
             admin.target=f.update(FocusTest.v,FocusTest.bodies(t,.5f),t>=base+60&&t<base+370?on:off,7,7,0,admin.matchStart,true,t,true,admin.signals);
             admin.refreshAim();
          }
          check(admin.aimed==player&&admin.friend()==(player==2));
          admin.trigger=true;admin.play();admin.trigger=false;
          check(match.hp[1]==80&&match.hp[2]==100&&match.hits[0]==1);
      }
      System.out.println("Three simulated phones: calibration, camera pulse, host receipt, P2 hit, P3 friendly-fire protection OK");
   }
   static void field(){
      MainActivity[] p={new MainActivity(),new MainActivity(),new MainActivity()};
      MainActivity admin=p[0];match=new Room.Match(admin::receive);
      admin.receive("ROOM 0 1234 192.168.0.5");match.add(p[1]::receive);match.add(p[2]::receive);
      for(MainActivity u:p){u.tick=120000;u.hasLamp=false;}
      admin.send("SET 1 90000 3 1 0 0");
      match.cycle(admin.tick);
      for(MainActivity u:p){
          check(u.daylight()&&!u.needsLight());u.identifying=true;u.day.enabled=true;
          u.checkLobby();check(u.clockGood());
      }
      int steps=0;
      for(int k=0;k<=67;k++){
          long now=120000+k*100;
          for(MainActivity u:p)u.tick=now;
          match.cycle(now);
          for(MainActivity u:p){
              if(k%7==0)u.day.locate(-6.2+(u.id==1?.00011:0),106.8+(u.id==2?.00012:0),2.5f,now);
              for(int ms=80;ms>=0;ms-=20)u.day.heading(k<50?0:90,6,now-ms);
              u.target=DayTest.body(now-74);u.target.shirt=k<50?3:7;
              u.play();
              check(!u.lit);
          }
          if(k==5){
              check(admin.seenLamp==1&&admin.trialTarget()==1);
              admin.trialStart("aimTest1");check(p[1].asker==0&&p[2].asker<0);
              p[1].trialReply(true);check(admin.checkedMask==2&&match.hits[0]==0&&match.hp[1]==100);
              check(admin.day.shirts.hue[1]==3);
              admin.day.shirts.hue[2]=7;
              System.out.println("Daylight aim prompt: only P2 received P1 request, acknowledgement returned before round, no flash or damage OK");
              for(MainActivity u:p){u.stopCheck();u.readyUp();}
              check(admin.canStart());admin.send("START");
          }
          if(k==44){
              check(admin.aimed==1);
              admin.target.shirt=7;admin.trigger=true;admin.refreshAim();
              check(admin.aimed<0&&!admin.trigger&&admin.day.hint.contains("Baju berbeda"));
              System.out.println("PASS: confirmed shirt retained across round start, ally hue conflicts with GPS, trigger disabled");
          }
          if(k==41||k==60){
              int who=k==41?1:2;
              check(admin.aimed==who&&admin.friend()==(who==2));
              admin.trigger=true;admin.play();admin.trigger=false;
              check(match.hits[0]==1&&match.hp[1]==80&&match.hp[2]==100);steps++;
          }
      }
      p[2].send("GOFF");
      admin.refreshAim();check(admin.aimed<0&&steps==2);
      System.out.println("Daylight, 3 simulated phones, no LEDs: calibration, ready, start, TDM enemy P2, ally P3, grid loss OK");
   }
   static void outdoorTest(){
      for(int mode=17;mode<=24;mode++){
         MainActivity[] p=new MainActivity[6];for(int i=0;i<6;i++){p[i]=new MainActivity();p[i].hasLamp=false;p[i].tick=160000;}
         MainActivity host=p[0];match=new Room.Match(host::receive);host.receive("ROOM 0 1234 192.168.0.5");
         for(int i=1;i<6;i++)match.add(p[i]::receive);
         host.roomOptions("rules");host.roomOptions("category"+Room.category(mode));host.roomOptions("mode"+mode);
         host.roomOptions("tab1");host.roomOptions("spot");host.roomOptions("skills");host.roomOptions("saveRules");match.cycle(host.tick);
         for(MainActivity u:p){
            check(u.daylight()&&!u.needsLight()&&u.mode==mode&&u.spot==1&&!u.duel());
            u.day.enabled=true;u.identifying=true;u.skill=30;u.checkLobby();
         }
         host.send("ALIGN");
         for(int j=0;j<9;j++){
             long t=160100+700*j;
             for(MainActivity u:p)u.tick=t;
             match.cycle(t);
             for(MainActivity u:p){
                 double angle=(u.id-1)*Math.PI*2/5;
                 u.day.locate(-6.2+(u.id==0?0:.00015*Math.cos(angle)),106.8+(u.id==0?0:.00015*Math.sin(angle)),2,t);
                 DayTest.point(u.day,u.id==0?-4:Math.toDegrees(angle)+176,t);
                 u.target=DayTest.body(t-25);u.play();check(u.alignUntil>t&&!u.lit);
             }
         }
         check(host.day.calibrated&&host.linksReady());
         for(MainActivity u:p){u.stopCheck();u.readyUp();}
         check(host.canStart());host.send("START");
         for(MainActivity u:p)check(u.screen==Screen.BATTLE&&u.radar.r==25);
         for(int j=1;j<=7;j++){
             long t=165700+j*700;
             for(MainActivity u:p)u.tick=t;
             match.cycle(t);
             for(MainActivity u:p){
                 u.day.locate(-6.2+(u.id==1?.00015:0),106.8+(u.id>1?.00011*u.id:0),2,t);
                 DayTest.point(u.day,-4,t);u.target=DayTest.body(t-25);u.play();
             }
         }
         host.cast();match.cycle(host.tick+500);
         for(MainActivity u:p)check((u.radar.hunter&1)!=0&&!u.lit);
         match.cycle(match.start+match.duration+10);
         for(MainActivity u:p)check(u.screen==Screen.RESULTS);
         System.out.println("Six simulated phones, daylight, alignment, map and skill OK for "+Room.MODES[mode]);
      }
   }
   static void lobbyGuide(){
      MainActivity u=new MainActivity();u.screen=Screen.ROOM;u.id=0;u.mask=63;u.mode=Room.TDM;u.skills=true;u.limit=3;
      u.chooseKit("prep");check(u.bookTab==0&&u.preparing);
      boolean[] found=new boolean[Room.SKILL.length];
      for(int g=0;g<Handbook.GROUP.length;g++){
         u.chooseKit("group"+g);check(u.kitPage==g);
         for(int k:Handbook.PICKS[g]){
            check(!found[k]&&Handbook.group(k)==g&&!Handbook.USE[k].isEmpty()&&!Room.HELP[k].isEmpty());
            found[k]=true;int equipped=u.skill;
            u.chooseKit("peek"+k);check(u.preview==k&&u.skill==equipped);
            u.mode=k>=27?Room.FLAG:Room.TDM;
            check(u.unavailable().isEmpty());
            u.chooseKit("applyKit");check(u.skill==k);
            u.ready=1;u.chooseKit("peek0");u.chooseKit("applyKit");check(u.skill==k&&!u.unavailable().isEmpty());u.ready=0;
         }
      }
      for(boolean passed:found)check(passed);
      u.mode=Room.FFA;u.skill=0;u.chooseKit("peek30");u.chooseKit("applyKit");check(u.skill==0&&!u.unavailable().isEmpty());
      u.chooseKit("peek15");check(!u.unavailable().isEmpty());u.chooseKit("peek19");u.limit=0;check(!u.unavailable().isEmpty());
      u.skills=false;u.chooseKit("peek3");u.chooseKit("applyKit");check(u.skill==0&&!u.unavailable().isEmpty());
      u.chooseKit("bookTab1");u.chooseKit("peek2");u.chooseKit("applyKit");u.chooseKit("peek4");u.chooseKit("applyKit");
      check(u.grenade==2&&u.healthKit==1&&u.skill==0);u.chooseKit("peek6");check(!u.unavailable().isEmpty());
      u.chooseKit("bookTab2");u.chooseKit("peek4");u.chooseKit("applyKit");check(u.job==0);
      u.options=1;u.chooseKit("applyKit");check(u.job==4);
      u.chooseKit("bookTab3");u.chooseKit("peek5");u.chooseKit("applyKit");check(u.tool==0&&!u.unavailable().isEmpty());
      u.chooseKit("peek4");u.chooseKit("applyKit");check(u.tool==4);
      u.chooseKit("donekit");check(!u.preparing);u.roomOptions("rules");
      for(int g=0;g<Room.GROUPS.length;g++){
          u.roomOptions("category"+g);check(Room.category(u.draftMode)==g);
          for(int m:Room.GROUPS[g]){
              u.roomOptions("mode"+m);check(u.mode==Room.FFA&&u.draftMode==m&&!Handbook.WIN[m].isEmpty());
              check(Handbook.rules(0,m).contains(Handbook.TIP[m]));
          }
      }
      MainActivity guest=new MainActivity();guest.screen=Screen.ROOM;guest.id=1;guest.roomOptions("rules");check(!guest.editing);
      System.out.println("Lobby preview, guest lock, 28 guides, 32 skill mappings, equip, readiness lock and restricted gear OK");
   }
   static void trials(){
       MainActivity a=new MainActivity(),b=new MainActivity(),c=new MainActivity();
       match=new Room.Match(a::receive);
       a.receive("ROOM 0 1234 192.168.0.5");match.add(b::receive);match.cycle(1000);
       a.identifying=true;a.observe(-1);check(a.trialTarget()==1);
       a.target.people=2;check(a.trialTarget()<0);a.target.people=1;
       a.trialStart("aimTest2");check(b.asker<0);
       a.trialStart("aimTest1");check(b.asker==0&&a.waiting==1);
       match.command(0,"ANSWER 0 1 1",1100);match.command(1,"ANSWER 0 2 1",1200);
       check(a.waiting==1&&a.checkedMask==0);
       b.trialReply(true);check(a.checkedMask==2&&a.waiting<0&&a.report.contains("Lawan"));
       check(match.hp[1]==100&&match.scores[0]==0&&match.ready==0&&a.clip==0);
       a.tick=b.tick=3000;a.observe(-1);a.trialStart("aimTest1");b.trialReply(false);
       check(a.checkedMask==0&&a.report.contains("menolak"));
       a.tick=b.tick=5000;a.observe(-1);a.trialStart("aimTest1");check(b.asker==0);
       a.tick=b.tick=18000;a.trialTick();b.trialTick();b.trialReply(true);
       check(a.waiting<0&&b.asker<0&&a.checkedMask==0&&a.report.contains("balasan"));
       a.observe(-1);a.trialStart("aimTest1");b.trialReply(true);check(a.checkedMask==2);
       c.tick=18000;match.add(c::receive);match.cycle(18000);
       check(a.checkedMask==0&&a.trialTarget()<0&&a.trialName(2).contains("Kawan"));
       a.send("TEST 1 139");check(b.asker<0);
       a.send("SET 1 90000 3 1 1 0");a.identifying=a.calLight=true;
       a.observe(2);a.seenLamp=2;a.lastSignal=a.time();check(a.trialTarget()==2);
       a.trialStart("aimTest2");check(c.asker==0&&b.asker<0);
       b.send("TEST 2 432");check(c.asker==0);
       match.command(1,"ANSWER 0 "+a.trialCode+" 1",18100);check(a.checkedMask==0);
       c.trialReply(true);check(a.checkedMask==4&&a.report.contains("Kawan"));
       a.send("SET 2 90000 3 1 1 0");check(a.checkedMask==0);
       System.out.println("Aim check: duel, crowd veto, wrong target/code, confirm, reject, timeout, late answer, roster, missing GPS, team and rules reset OK");
   }
   static void hitInfo(){
       MainActivity u=new MainActivity();u.screen=Screen.BATTLE;u.mode=Room.FFA;u.tick=5000;
       u.receive("HIT 1 10 0");u.receive("IMPACT 1 0");check(u.impactText().isEmpty());
       u.showImpact=true;u.receive("HIT 1 10 0");check(u.impactText().endsWith("P2"));
       u.receive("IMPACT 2 1");u.receive("IMPACT 1 99");check(u.impactGun<0);
       u.receive("IMPACT 1 0");check(u.impactText().contains("P2 / Pistol"));
       u.receive("HIT 1 20 0");check(u.impactGun<0);
       u.tick+=1801;check(u.impactText().isEmpty());
       u.receive("DOWN 0 2");u.receive("HIT 2 40 0");u.receive("IMPACT 2 1");
       check(u.killerText().contains("P3 / Revolver"));
       u.tick+=2000;check(u.killerText().contains("Revolver"));
       u.receive("LINKDOWN");check(!u.killerText().contains("Revolver"));
       u.event=3;u.receive("HIT 1 10 0");u.receive("IMPACT 1 0");check(u.impactText().isEmpty());
       u.event=-1;
       for(int mode:new int[]{Room.TRAITOR,Room.CONTRACT}){
           u.mode=mode;u.showImpact=true;u.receive("HIT 1 10 0");u.receive("IMPACT 1 0");
           u.receive("DOWN 0 1");u.headlineEvent(1,0,1,0);
           check(u.impactText().isEmpty()&&u.killerText().isEmpty()&&u.news[0].isEmpty());
       }
       u.resetPlay();check(u.impactBy<0&&u.killerText().isEmpty());
       System.out.println("Victim HUD: off, legacy host, invalid sender, timeout, KO, blackout and reset OK");
   }
   static void cues(){
       hitInfo();
       MainActivity a=new MainActivity();
       a.screen=Screen.BATTLE;a.mode=Room.FFA;a.mask=a.roster=7;a.clip=4;
       a.tick=a.lastSnapshot=a.clockAt=5000;a.remaining=30000;
       Arrays.fill(a.hp,100);
       check(a.aimState()==AIM_NONE);
       a.observe(1);a.aimBox=a.target;check(a.aimState()==AIM_WAIT);
       a.aimed=1;check(a.aimState()==AIM_READY);
       a.feedbackCues(a.tick);a.feedbackCues(a.tick+600);check(a.vibrations==1);
       a.safe[1]=1;check(a.aimState()==AIM_SHIELD&&!a.wouldHit(1));a.safe[1]=0;
       a.mode=Room.CLASSIC;a.aimed=2;check(a.aimState()==AIM_FRIEND);
       a.mode=Room.FFA;a.aimed=1;a.gunIndex=6;a.shake=5;
       check(a.aimState()==AIM_WAIT&&!a.wouldHit(1));a.shake=0;
       a.charging=5100;check(a.aimState()==AIM_WAIT);a.charging=0;
       a.event=3;check(a.aimState()==AIM_NONE);a.event=-1;
       a.day.enabled=true;a.day.fix=a.tick;a.day.heading(0,6,a.tick);
       a.day.grid.put(0,2,100,10,a.tick,a.tick);
       Room.Zone z=new Room.Zone(1,0,0,999,100,1000,9500);
       a.zones[1]=z;a.zones[0]=new Room.Zone(0,1,0,2,100,1000,5200);
       check(a.radarZone(a.tick)==z&&Math.abs(a.exitAngle(z,a.tick)-90)<.01);
       a.day.heading(90,5,a.tick);check(Math.abs(a.exitAngle(z,a.tick))<.01);
       a.zones[2]=new Room.Zone(2,0,0,2,100,1000,6100);
       check(a.radarZone(a.tick)==a.zones[2]&&Double.isNaN(a.exitAngle(a.zones[2],a.tick)));
       a.feedbackCues(a.tick);a.feedbackCues(a.tick+100);check(a.vibrations==2);
       a.feedbackCues(a.tick+200);check(a.vibrations==3);
       a.cueBuzz=false;a.feedbackCues(a.tick+500);check(a.vibrations==3);
       a.day.grid.err[0]=45;check(Double.isNaN(a.exitAngle(z,a.tick)));
       a.day.grid.err[0]=10;check(Double.isNaN(a.exitAngle(z,a.tick+1300)));
       a.zones[1]=a.zones[2]=null;a.cueBuzz=true;a.aimed=-1;
       a.feedbackCues(a.tick);check(a.vibrations==3);
       System.out.println("Aim states, cue cooldown, zone priority, bearing, uncertainty and opt-out OK");
   }
   static void interruptedLogs(){
      MainActivity u=new MainActivity();
      u.gotoPage(Screen.BATTLE);u.receive("RESET");check(u.rows.isEmpty());
      u.logging=true;u.gotoPage(Screen.BATTLE);u.fieldLog.ping(22);
      u.fieldLog.attempt(false);u.fieldLog.attempt(true);
      u.receive("LINKDOWN");check(u.rows.isEmpty()&&u.fieldLog!=null);
      u.receive("PATH 0 443");check(u.rows.isEmpty()&&!u.relinking);
      u.receive("RESET");
      check(u.rows.startsWith("Ronde tidak selesai • dihentikan")&&u.rows.contains("22.0 ms")&&u.rows.contains("2 / 1"));
      String first=u.rows;
      u.receive("RESET");u.gotoPage(Screen.HOME);check(u.rows.equals(first));
      u.gotoPage(Screen.BATTLE);u.gotoPage(Screen.HOME);
      check(u.rows.startsWith("Ronde tidak selesai • keluar")&&u.rows.endsWith(first));
      u.gotoPage(Screen.BATTLE);u.receive("LINKDOWN");u.receive("ERROR lost");check(u.screen==Screen.HOME);
      check(u.rows.startsWith("Ronde tidak selesai • koneksi hilang")&&u.rows.split("\\n\\n").length==3);
      u.gotoPage(Screen.BATTLE);u.fieldLog.stats(7,4);u.finishLog("Ronde 1");u.gotoPage(Screen.RESULTS);
      u.gotoPage(Screen.HOME);check(u.rows.startsWith("Ronde 1 •")&&u.rows.contains("7 / 4")&&u.rows.split("\\n\\n").length==4);
      for(int i=0;i<22;i++){u.gotoPage(Screen.BATTLE);u.gotoPage(Screen.ROOM);}
      check(u.rows.split("\\n\\n").length==20&&!u.rows.contains("Ronde 1 •"));
      System.out.println("Field log: disabled, reset, exit, loss, reconnect, normal finish, deduplication and cap OK");
   }
   public static void main(String[] args){
      interruptedLogs();
      cues();trials();
      lobbyGuide();
      outdoorTest();
      field();verified();
      MainActivity walker=new MainActivity();walker.screen=Screen.PRACTICE;walker.net=null;walker.resetPlay();walker.hp[0]=66;
      for(int i=0;i<170;i++){
          walker.tick=1000+20*i;
          walker.motion(walker.tick,0,0,9.81f+2.1f*(float)Math.sin(.08*Math.PI*i));walker.play();
      }
      check(walker.trail.done&&walker.hp[0]==78);
      walker.tick=21001;walker.editHud=true;walker.play();
      check(!walker.motionAllowed());walker.editHud=false;walker.play();check(walker.trail.window==1&&walker.trail.steps==0);
      for(int kind=0;kind<3;kind++){
          MainActivity t=new MainActivity();t.screen=Screen.PRACTICE;t.net=null;t.resetPlay();t.grenade=kind;
          t.tick=8100;t.item(0);check(t.fuseEnd[0]==0&&t.fuseEnd[1]==t.tick+Room.FUSE);
          t.tick+=Room.FUSE;t.play();check(t.hp[0]==100&&!t.jammed()&&t.hp[1]==100-Room.bombPower(kind)&&t.blastAt<0);
          t.item(1);check(t.smokeEnd[1]>t.tick&&!t.smoke());
          t.skill=3;t.cast();check(!t.incoming()&&t.trainingRocket==t.tick+Escape.TIME);
          t.tick+=Escape.TIME;t.play();check(t.hp[0]==100&&t.hp[1]==100-Room.bombPower(kind)-46&&t.blastAt<0);
          t.skill=5;t.cast();check(t.blindEnd[1]>t.tick&&!t.blind());
          t.tick+=7000;t.skill=6;t.cast();check(t.stallEnd[1]>t.tick&&!t.stalled());
          t.tick+=7000;t.skill=7;t.item(0);check((t.bag&1)==0);t.cast();check(t.bag==15);
          t.tick+=7000;t.skill=8;t.rocket(1,0);t.cast();check(!t.incoming()&&t.hp[0]==100);
          t.localDisplay("display");for(String key:new String[]{"sight2","bigger","bigger","labels","hand","model","finishDisplay"})t.localDisplay(key);
          check(!t.tuning&&!t.showWeapon&&t.leftHand&&!t.showLabels&&t.sight==2&&t.buttonSize==110);
          t.localDisplay("display");t.localDisplay("defaults");t.localDisplay("finishDisplay");
          check(t.opacity==10&&t.showPing);t.localDisplay("display");t.localDisplay("pingGraph");t.localDisplay("thin");
          check(t.opacity==0&&!t.showPing);t.localDisplay("solid");t.localDisplay("defaults");t.localDisplay("finishDisplay");
          t.resetPing();for(int i=0;i<28;i++)t.recordPing(30+i,1);
          check(t.pingCount==28&&t.historyMs[9]==57&&t.pingMs==57);
          t.recordPing(-12,1);check(t.pingCount==28);t.resetPing();
          String packed=t.packPreset();t.sight=3;
          check(!t.usePreset("PA10/12")&&!t.usePreset(packed+"abc")&&t.sight==3&&t.usePreset(packed));
          String[] old=packed.split("/");old[0]="PA10";for(int k=6;k<8;k++)old[k]=String.join("|",Arrays.copyOf(old[k].split("[|]"),19))+"|";
          check(t.usePreset(String.join("/",old))&&t.packPreset().equals(packed));
          old=packed.split("/");old[0]="PA11";for(int k=6;k<8;k++)old[k]=String.join("|",Arrays.copyOf(old[k].split("[|]"),22))+"|";
          check(t.usePreset(String.join("/",old))&&t.packPreset().equals(packed));
          check(t.showWeapon&&!t.leftHand&&t.showLabels&&t.sight==0&&t.buttonSize==100);
      }
      System.out.println("All training items + outgoing and incoming effects + HUD OK");
      for(int mode=3;mode<=16;mode++){
          MainActivity[] p=new MainActivity[6];for(int i=0;i<6;i++)p[i]=new MainActivity();
          MainActivity a=p[0];match=new Room.Match(a::receive);a.receive("ROOM 0 1234 192.168.0.5");
          for(int i=1;i<6;i++)match.add(p[i]::receive);
          a.roomOptions("rules");a.roomOptions("strict");a.roomOptions("mode"+mode);a.roomOptions("skills");a.roomOptions("walking");a.roomOptions("saveRules");
          match.cycle(1000);
          for(MainActivity u:p){
              u.identifying=true;u.checkLobby();check(u.calCount==1);u.stopCheck();
              u.consent=true;u.skill=11;u.gunIndex=3;u.send("LREADY 3 0011 "+u.revision);
          }
          check(a.canStart());a.send("START");
          for(MainActivity u:p){check(u.screen==Screen.BATTLE&&u.mode==mode);u.tick=4250;}
          if(mode>=9){
              for(MainActivity u:p){
                  if(mode==Room.CONTRACT)check(u.secret==match.target[u.id]);
                  if(mode==Room.TRAITOR)check(u.secret==Room.side(match.roles,u.id)&&u.roles==0);
                  if(mode==Room.HOT)check(u.hot==match.hot);
              }
              p[3].send("PAUSE");for(MainActivity u:p){check(u.paused);u.tick+=5000;}
              a.send("RESUME");for(MainActivity u:p)check(!u.paused);
              match.cycle(69001);
              for(MainActivity u:p)check(u.screen==Screen.RESULTS);
              a.send("AGAIN");check(a.screen==Screen.ROOM);
              System.out.println("Six client UIs, pause, results OK for "+Room.MODES[mode]);
              continue;
          }
          if(mode==Room.HUNT)check(a.duelLocked()&&a.hunter());
          if(mode==Room.ROYAL)check(a.bag==9);
          if(mode==Room.GUN)check(a.gunIndex==0);
          if(mode==Room.VIP)check(a.vips==3);
          if(mode==Room.ZOMBIE)check(a.roles==1&&a.rival(2));
          for(MainActivity u:p)u.tick=15000;match.cycle(15000);a.play();
          a.cast();check(a.energy==70&&p[1].silenceUntil>15000);
          a.tick=15400;match.cycle(15400);a.observe(1);a.trigger=true;a.play();check(match.hits[0]==1);
          if(mode==Room.VIP){
              match.hp[2]=1;match.command(1,"SHOT 2",16000);
              check(p[2].savable());a.trigger=false;
              for(int t=16300;t<=21600;t+=240){a.tick=t;match.cycle(t);a.observe(2);a.play();}
              check(match.saves[0]==1&&p[2].hp[2]==45);
          }
          match.cycle(64001);
          for(MainActivity u:p)check(u.screen==Screen.RESULTS&&u.figures[0][2]==1&&u.figures[0][3]>0);
          a.send("AGAIN");check(a.screen==Screen.ROOM);
          System.out.println("Six client UIs from calibration through results OK for "+Room.MODES[mode]);
      }
      for(int mode=0;mode<=2;mode++){
        MainActivity[] p=new MainActivity[6];for(int i=0;i<6;i++)p[i]=new MainActivity();
        MainActivity a=p[0];match=new Room.Match(a::receive);a.receive("ROOM 0 1234 192.168.0.5");
        for(int i=1;i<6;i++)match.add(p[i]::receive);
        a.roomOptions("rules");a.roomOptions("mode"+mode);a.roomOptions("extend");a.roomOptions("more");a.roomOptions("skills");a.roomOptions("walking");a.roomOptions("strict");a.roomOptions("saveRules");
        for(MainActivity u:p){
            check(u.mode==mode&&u.duration==90000&&u.limit==1&&u.skills&&u.walking&&u.strictDuel);
            u.consent=true;u.gunIndex=3;u.send("LREADY 3 000 "+u.revision);
        }
        check(a.canStart());a.send("START");
        for(MainActivity u:p){check(u.screen==Screen.BATTLE&&u.left()==93000);u.tick=4250;}
        match.cycle(4250);
        a.trigger=true;a.play();check(a.clip==8&&a.aimed<0);
        a.observe(-1);a.play();check(a.clip==8&&a.aimed<0);
        if(mode!=2){a.observe(2);a.play();check(a.friend()&&a.clip==8);}
        a.target=null;a.play();a.observe(5);a.trigger=true;a.play();check(a.aimed==5&&a.clip==7);
        for(MainActivity u:p)check(u.hp[mode==0?1:5]==50);
        a.tick+=1100;match.cycle(a.tick);a.observe(5);a.play();
        check(p[5].defeated()&&p[5].killer==0&&!a.defeated());
        if(mode!=0){
          for(MainActivity u:p){check(u.hp[5]==0&&u.ko[0]==1&&u.screen==Screen.BATTLE&&u.lives[5]==0);}
          check(!a.trigger&&!a.canTarget(a.aimed)&&p[5].out());
          a.localDisplay("display");a.localDisplay("thin");a.localDisplay("dark");a.localDisplay("finishDisplay");
          check(a.opacity==0&&a.brightness==90&&p[1].opacity==10&&p[1].brightness==100&&!a.tuning);
          match.cycle(94000);
        }
        for(MainActivity u:p)check(u.screen==Screen.RESULTS&&u.winner==0);
        a.send("AGAIN");
        for(MainActivity u:p)check(u.screen==Screen.ROOM&&u.ready==0);
        if(mode==1){
            for(MainActivity u:p){u.tick=95000;u.skill=3;u.send("LREADY 3 003 "+u.revision);}
            a.send("START");for(MainActivity u:p)u.tick=98200;
            match.cycle(98200);a.updateLight();a.observe(2);a.cast();check(!p[2].incoming());
            a.observe(1);a.cast();check(p[1].incoming()&&!p[3].incoming()&&a.cooldown==122200);
            p[1].tick=102600;p[1].dodge(1);check(!p[1].incoming()&&match.until[1]==0);
            a.roster=a.mask=3;a.strictDuel=false;a.observe(-1);a.refreshAim();check(a.aimed==1);
            a.target.people=2;a.refreshAim();check(a.aimed<0);a.target.people=1;
            a.strictDuel=true;a.refreshAim();check(a.aimed<0);
            a.mask=3;a.roster=7;a.strictDuel=false;a.refreshAim();check(a.aimed<0);a.strictDuel=true;
        }
        if(mode==1){match.cycle(190500);a.send("AGAIN");}
        for(MainActivity u:p){u.tick=200000;u.skill=new int[]{5,2,6,8,7,3}[u.id];u.send("LREADY 3 00"+u.skill+" "+u.revision);}
        a.send("START");for(MainActivity u:p)u.tick=203201;
        match.cycle(203201);a.updateLight();a.cast();
        for(MainActivity u:p)check(u.blind()==Room.enemy(mode,0,u.id));
        check(a.cooldown==a.time()+Room.cd(5));
        p[1].cast();check(!p[1].blind());
        for(MainActivity u:p){u.tick+=5000;u.updateLight();}
        match.cycle(a.tick);
        p[2].observe(1);p[2].cast();check(p[1].stalled()&&!p[3].stalled()&&!p[2].stalled());
        p[1].observe(0);p[1].trigger=true;p[1].play();check(p[1].clip==8);
        a.observe(1);a.item(0);
        for(MainActivity u:p)u.tick+=Room.FUSE+30;
        match.cycle(a.tick);
        check(p[1].blastAt==a.tick&&a.blastAt<0&&a.hp[0]==100&&p[1].hp[1]==60);
        p[4].observe(3);p[4].item(0);p[4].cast();check(p[4].bag==15);
        p[3].cast();check(p[3].fuseEnd[p[3].me()]<=a.tick);
        System.out.println("Six activity state machines OK for "+Room.MODES[mode]);
      }
   }
'''
Path('tmp/MainActivity.java').write_text(stubs+fields+log+later+s[s.index('    void readyUp(){'):s.index('    private final Runnable temperature=')]+s[s.index('    void blast('):s.index('    Room net;')]+rx+game)
