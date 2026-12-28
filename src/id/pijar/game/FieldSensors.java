package id.pijar.game;

import android.content.Context;
import android.hardware.*;
import android.location.*;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.Arrays;

/** Foreground only. Convert the fix to a repeating grid immediately; keep no Location history. */
final class FieldSensors implements LocationListener,SensorEventListener {
    private final Daylight day;
    private final LocationManager loc;
    private final SensorManager sm;
    private final float[] matrix=new float[9],acc=new float[3],mag=new float[3];
    private long gravityAt,fieldAt;
    private double declination;
    FieldSensors(Context context,Daylight d){
        day=d;
        loc=(LocationManager)context.getSystemService(Context.LOCATION_SERVICE);
        sm=(SensorManager)context.getSystemService(Context.SENSOR_SERVICE);
    }
    String start(){
        stop();
        try{
            if(loc==null||!loc.isProviderEnabled(LocationManager.GPS_PROVIDER))return "Nyalakan Lokasi di HP, lalu coba lagi.";
            if(sm==null)return "Sensor arah tidak tersedia.";
            Sensor vector=sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            if(vector==null||!sm.registerListener(this,vector,SensorManager.SENSOR_DELAY_GAME)){
                Sensor g=sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),m=sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
                if(g==null||m==null||!sm.registerListener(this,g,SensorManager.SENSOR_DELAY_GAME)||
                        !sm.registerListener(this,m,SensorManager.SENSOR_DELAY_GAME)){
                    stop();return "HP perlu kompas. Admin bisa memilih Senter atau mencoba duel kamera.";
                }
            }
            loc.requestLocationUpdates(LocationManager.GPS_PROVIDER,500L,0f,this);
            day.enabled=true;return "";
        }catch(RuntimeException ex){stop();return "Periksa GPS dan izin lokasi presisi di Setelan HP.";}
    }
    void stop(){
        day.clear();gravityAt=fieldAt=0;declination=0;
        Arrays.fill(acc,0);Arrays.fill(mag,0);
        try{if(sm!=null)sm.unregisterListener(this);}catch(RuntimeException ignored){}
        try{if(loc!=null)loc.removeUpdates(this);}catch(RuntimeException ignored){}
    }
    static long sampleTime(long stamp){
        long age=SystemClock.elapsedRealtimeNanos()-stamp;
        if(age< -100000000L||age>3500000000L)return -1;
        return SystemClock.uptimeMillis()-Math.max(0,age/1000000L);
    }
    @Override public void onLocationChanged(Location l){
        if(!day.enabled||l==null||!l.hasAccuracy())return;
        long t=sampleTime(l.getElapsedRealtimeNanos());
        if(t<0||t<=day.fix)return;
        day.locate(l.getLatitude(),l.getLongitude(),l.getAccuracy(),t);
        declination=new GeomagneticField((float)l.getLatitude(),(float)l.getLongitude(),
                l.hasAltitude()?(float)l.getAltitude():0,System.currentTimeMillis()).getDeclination();
    }
    @Override public void onProviderDisabled(String provider){day.fix=-1;day.resetAim("GPS tidak aktif");}
    @Override public void onProviderEnabled(String provider){}
    @Override public void onStatusChanged(String p,int s,Bundle b){}
    @Override public void onAccuracyChanged(Sensor s,int a){}
    @Override public void onSensorChanged(SensorEvent e){
        if(!day.enabled)return;
        long t=sampleTime(e.timestamp);if(t<0)return;
        if(e.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE){
            day.ground.stamp=-1;day.heading(Double.NaN,99,t);return;
        }
        double err=e.accuracy>=SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM?9:16;
        int type=e.sensor.getType();
        if(type==Sensor.TYPE_ROTATION_VECTOR){
            SensorManager.getRotationMatrixFromVector(matrix,e.values);
            if(e.values.length>=5&&e.values[4]>0)err=Math.toDegrees(e.values[4]);
        }else{
            float[] dst=type==Sensor.TYPE_MAGNETIC_FIELD?mag:acc;
            boolean first=(dst==mag?fieldAt:gravityAt)==0;
            for(int i=0;i<3;i++)dst[i]=first?e.values[i]:.72f*dst[i]+.28f*e.values[i];
            if(dst==acc)gravityAt=t;else fieldAt=t;
            if(t-gravityAt>150||t-fieldAt>150||!SensorManager.getRotationMatrix(matrix,null,acc,mag))return;
            double size=Math.sqrt(mag[0]*mag[0]+mag[1]*mag[1]+mag[2]*mag[2]);
            if(size<20||size>75)err=99;
            err=Math.max(12,err);
        }
        day.ground.sample(matrix,declination,err,t);
        day.heading(Daylight.bearing(matrix,declination),err,t);
    }
}
