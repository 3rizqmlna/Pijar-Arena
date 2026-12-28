package id.pijar.game;

import java.io.*;
import java.net.ProtocolException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** RFC 6455 binary streams over an already authenticated TLS socket. */
final class WebTunnel extends InputStream {
    final DataInputStream input;
    final OutputStream output;
    private boolean fragmented;
    private int left;
    WebTunnel(DataInputStream in,OutputStream out){input=in;output=out;}
    static String accept(String key)throws IOException{
        try{
            byte[] data=(key+"258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII);
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest(data));
        }catch(java.security.NoSuchAlgorithmException e){throw new IOException(e);}
    }
    static String header(DataInputStream in)throws IOException{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        int last=0;
        for(int k=0;k<8192;k++){
            int b=in.readUnsignedByte();
            bytes.write(b);last=(last<<8)|b;
            if(last==0x0d0a0d0a)return bytes.toString("US-ASCII");
        }
        throw new ProtocolException("invalid headers");
    }
    void start(String host,int port)throws IOException{start(host,port,false);}
    void start(String host,int port,boolean pijar)throws IOException{
        byte[] nonce=new byte[16];Online.RAND.nextBytes(nonce);
        String key=Base64.getEncoder().encodeToString(nonce);
        String domain=host+(port==443?"":":"+port);
        String req="GET "+(pijar?"/api/ws":"/mqtt")+" HTTP/1.1\r\nHost: "+domain+"\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
            +"Sec-WebSocket-Key: "+key+"\r\nSec-WebSocket-Version: 13\r\n"+(pijar?"":"Sec-WebSocket-Protocol: mqtt\r\n")+"\r\n";
        output.write(req.getBytes(StandardCharsets.US_ASCII));output.flush();
        String[] lines=header(input).split("\r\n");
        Map<String,String> h=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for(int i=1;i<lines.length;i++){
            int j=lines[i].indexOf(':');
            if(j>0)h.put(lines[i].substring(0,j).trim(),lines[i].substring(j+1).trim());
        }
        if(!lines[0].matches("HTTP/1\\.1 101( .*)?")||!"websocket".equalsIgnoreCase(h.get("upgrade"))
            ||!accept(key).equals(h.get("sec-websocket-accept"))
            ||!Arrays.asList(h.getOrDefault("connection","").toLowerCase(Locale.ROOT).split("\\s*,\\s*")).contains("upgrade")
            ||(pijar?h.containsKey("sec-websocket-protocol"):!"mqtt".equals(h.get("sec-websocket-protocol")))||h.containsKey("sec-websocket-extensions"))
            throw new ProtocolException("websocket");
    }
    synchronized void send(int op,byte[] p)throws IOException{
        if(p.length>16384)throw new ProtocolException("frame length");
        output.write(128|op);
        if(p.length<126)output.write(128|p.length);
        else{output.write(254);output.write(p.length>>8);output.write(p.length);}
        byte[] mask=new byte[4],bytes=new byte[p.length];
        Online.RAND.nextBytes(mask);output.write(mask);
        for(int k=0;k<p.length;k++)bytes[k]=(byte)(p[k]^mask[k&3]);
        output.write(bytes);output.flush();
    }
    private void more()throws IOException{
        while(left==0){
            int op=input.readUnsignedByte(),len=input.readUnsignedByte();
            boolean fin=(op&128)!=0;
            if((op&112)!=0||(len&128)!=0||len==127)throw new ProtocolException();
            op&=15;
            if(len==126)len=input.readUnsignedShort();
            if(len>16384)throw new ProtocolException("frame too long");
            if(op>=8){
                if(!fin||len>125)throw new ProtocolException();
                byte[] b=new byte[len];input.readFully(b);
                if(op==8)throw new EOFException();
                if(op==9)send(10,b);else if(op!=10)throw new ProtocolException();
            }else{
                if(op!=(fragmented?0:2))throw new ProtocolException("expected binary frame");
                fragmented=!fin;left=len;
            }
        }
    }
    public int read()throws IOException{more();left--;return input.readUnsignedByte();}
    public int read(byte[] b,int off,int len)throws IOException{
        if(len==0)return 0;
        more();int n=Math.min(left,len);
        input.readFully(b,off,n);left-=n;return n;
    }
}
