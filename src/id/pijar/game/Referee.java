package id.pijar.game;

import android.app.AlertDialog;
import android.text.InputType;
import android.widget.*;
import android.graphics.Typeface;

/** Optional read-only local scoreboard with a single emergency pause command. */
final class Referee {
    static void open(MainActivity a){
        LinearLayout form=new LinearLayout(a);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad=(int)(20*a.getResources().getDisplayMetrics().density);
        form.setPadding(pad,0,pad,0);
        EditText host=new EditText(a),token=new EditText(a);
        host.setSingleLine(true);host.setHint("IP lokal admin");
        host.setText(a.getPreferences(0).getString("address",""));
        token.setInputType(InputType.TYPE_CLASS_NUMBER);token.setHint("PIN wasit 6 digit");
        form.addView(host);form.addView(token);
        a.dialogShow(new AlertDialog.Builder(a).setTitle("Wasit Wi-Fi lokal")
            .setMessage("Admin membuka + Undang lalu memilih Aktifkan wasit. Gunakan PIN khusus wasit.")
            .setView(form).setNegativeButton("Batal",null)
            .setPositiveButton("Lihat skor",(d,i)->{
                String ip=host.getText().toString().trim(),pin=token.getText().toString().trim();
                if(!pin.matches("[0-9]{6}")){a.say("Periksa PIN wasit");return;}
                a.overlay.post(()->board(a,ip,pin));
            }));
    }
    static String render(String line){
        String[] parts=line.split(" ");
        if(parts.length!=49)throw new IllegalArgumentException();
        int[] v=new int[parts.length];
        for(int i=1;i<v.length;i++)v[i]=Integer.parseInt(parts[i]);
        int mode=v[1],stage=v[2],members=v[3];
        StringBuilder b=new StringBuilder(Room.SHORT[mode]).append("   ").append(stage==0?"Lobi":
            stage==2?"Selesai":(v[4]==1?"Jeda  ":"")+Room.timer(v[5])).append("\n\n");
        if(stage==0)return b.append(Integer.bitCount(members)+" pemain • Menunggu ronde").toString();
        if(Room.split(mode)&&(Room.outdoor(mode)||mode==Room.HILL||mode==Room.RELAY))
            b.append("Biru "+v[10]+"   •   Merah "+v[11]+"\n");
        boolean map=v[6]>0;
        b.append("ID     HP   KO  Poin  Misi"+(map?"    T/U (m)":"")+"\n");
        for(int i=0;i<6;i++)if((members&(1<<i))!=0){
            int k=13+6*i;
            String team=Room.split(mode)?(Room.side(v[12],i)==1?"M":"B"):" ";
            b.append(String.format(java.util.Locale.ROOT,"P%d %s  %3d  %3d  %4d  %4d",i+1,team,v[k],v[k+1],v[k+2],v[k+3]));
            if(map)b.append(v[k+4]==999?"    —":"    "+v[k+4]+"/"+v[k+5]);
            b.append("\n");
        }
        if(v[7]>=0&&v[8]>=0)b.append("\nKO terakhir   P"+(1+v[7])+" → P"+(1+v[8])+"\n");
        if(map)b.append("\nT/U = timur/utara dari pusat.\nAngka negatif = barat/selatan.");
        else if(Room.outdoor(mode)&&stage==1)b.append("\nPosisi disembunyikan.");
        return b.toString();
    }
    private static void board(MainActivity a,String host,String code){
        if(a.destroyed||a.isFinishing()||a.dialog!=null)return;
        TextView text=new TextView(a);text.setText("Menghubungkan…");
        text.setTypeface(Typeface.MONOSPACE);text.setTextColor(0xffdeeeff);text.setTextSize(14);
        text.setPadding(30,25,30,26);
        ScrollView scroll=new ScrollView(a);scroll.setBackgroundColor(0xff0c1e34);scroll.addView(text);
        AlertDialog box=new AlertDialog.Builder(a).setTitle("Pijar Arena   /   Wasit")
            .setView(scroll).setNegativeButton("Keluar",null).setPositiveButton("Jeda",null).create();
        Room room=new Room(line->a.runOnUiThread(()->{
            if(!box.isShowing())return;
            try{
                text.setText(line.startsWith("ERROR")?"Tidak tersambung. Periksa IP dan PIN wasit.":render(line));
                box.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(line.startsWith("BOARD")&&line.split(" ")[2].equals("1"));
            }catch(Exception e){text.setText("Data ruang tidak sesuai.");}
        }));
        a.dialog=box;
        box.setOnDismissListener(d->{new Thread(room::close).start();if(a.dialog==box)a.dialog=null;a.full();});
        box.show();
        box.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->room.send("PAUSE"));
        room.observe(host,code);
    }
}
