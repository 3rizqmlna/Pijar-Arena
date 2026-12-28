package id.pijar.game;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
final class Code {
    static BitMatrix generate(String ip,String pin){
        try{return new QRCodeWriter().encode((ip.startsWith("NEAR/")?Nearby.PREFIX+ip.substring(5):"PIJAR1D@"+ip)+"#"+pin,BarcodeFormat.QR_CODE,1,1);}
        catch(WriterException e){throw new IllegalStateException(e);}
    }
}
