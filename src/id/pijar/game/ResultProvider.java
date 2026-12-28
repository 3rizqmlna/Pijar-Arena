package id.pijar.game;
import android.content.*;
import android.net.Uri;
import android.database.*;
import android.os.ParcelFileDescriptor;
import java.io.*;
/** Read-only URI grant to the one scorecard selected in the Android share sheet. */
public final class ResultProvider extends ContentProvider {
    public boolean onCreate(){return true;}
    private File file(Uri uri){
        if(!"/Pijar-hasil.png".equals(uri.getPath()))throw new IllegalArgumentException();
        return new File(getContext().getCacheDir(),"Pijar-hasil.png");
    }
    public String getType(Uri u){file(u);return "image/png";}
    public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        if(!mode.equals("r"))throw new FileNotFoundException();
        return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri u,String[] fields,String where,String[] args,String sort){
        File f=file(u);if(fields==null)fields=new String[]{"_display_name","_size"};
        MatrixCursor out=new MatrixCursor(fields);MatrixCursor.RowBuilder row=out.newRow();
        for(String field:fields)if(field.equals("_display_name"))row.add(f.getName());else if(field.equals("_size"))row.add(f.length());else row.add(null);
        return out;
    }
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int delete(Uri u,String w,String[] args){return 0;}
    public int update(Uri u,ContentValues v,String w,String[] args){return 0;}
}
