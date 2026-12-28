package id.pijar.game;
import android.graphics.Rect;
import android.os.Build;
import android.view.*;
final class Safe {
    static void get(View view,Rect r){
        r.setEmpty();
        if(Build.VERSION.SDK_INT>=28){
            WindowInsets wi=view.getRootWindowInsets();
            DisplayCutout cut=wi==null?null:wi.getDisplayCutout();
            if(cut!=null)r.set(cut.getSafeInsetLeft(),cut.getSafeInsetTop(),cut.getSafeInsetRight(),cut.getSafeInsetBottom());
        }
    }
}
