package id.pijar.game;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.net.ssl.*;

/** Small MQTT 3.1.1 clean session. Two exact topics, no retained messages or wildcard subscriptions. */
class Mqtt implements Closeable {
    final String host;final int port;final boolean web;
    WebTunnel tunnel;
    volatile Socket socket;
    DataInputStream in;OutputStream out;
    String incoming, outgoing;
    volatile boolean closed;
    Mqtt(String host,int port){this(host,port,false);}
    Mqtt(String host,int port,boolean web){this.host=host;this.port=port;this.web=web;}
    void timeout(int ms)throws IOException{socket.setSoTimeout(ms);}
    Mqtt fresh(){return new Mqtt(host,port,web);}
    static void writeString(DataOutputStream d,String s)throws IOException{
        byte[] bytes=s.getBytes(StandardCharsets.US_ASCII);
        d.writeShort(bytes.length);d.write(bytes);
    }
    static byte[] packet(int type,byte[] payload)throws IOException{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        buf.write(type);int n=payload.length;
        do{int d=n%128;n/=128;buf.write(n>0?d|128:d);}while(n>0);
        buf.write(payload);return buf.toByteArray();
    }
    void send(int type,byte[] payload)throws IOException{
        byte[] b=packet(type,payload);
        if(tunnel!=null)tunnel.send(2,b);else{out.write(b);out.flush();}
    }
    static byte[] read(DataInputStream in)throws IOException{
        int type=in.readUnsignedByte(),length=0;
        for(int i=0;i<3;i++){
            int d=in.readUnsignedByte();length|=(d&127)<<(7*i);
            if(d<128){
                if(length>8192)throw new IOException("packet length");
                byte[] p=new byte[1+length];p[0]=(byte)type;in.readFully(p,1,length);return p;
            }
        }
        throw new IOException("invalid packet");
    }
    void connect(String id,String rx,String tx)throws IOException{
        incoming=rx;outgoing=tx;
        openSocket(false);
        ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(b);
        writeString(d,"MQTT");d.writeByte(4);d.writeByte(2);d.writeShort(20);writeString(d,id);send(16,b.toByteArray());
        if(!Arrays.equals(read(in),new byte[]{32,0,0}))throw new ProtocolException("connect");
        b.reset();d.writeShort(1);writeString(d,incoming);d.writeByte(0);send(130,b.toByteArray());
        if(!Arrays.equals(read(in),new byte[]{(byte)144,0,1,0}))throw new ProtocolException("subscribe");
    }
    void openSocket(boolean pijar)throws IOException{
        // Some mobile connections return a non-routable IPv6 address first.
        // Try the other address family before abandoning the endpoint.
        InetAddress[] addrs=InetAddress.getAllByName(host);
        if(addrs.length==0)throw new UnknownHostException(host);
        for(int j=2;j<addrs.length;j++)if(addrs[j].getClass()!=addrs[0].getClass()&&addrs[1].getClass()==addrs[0].getClass()){
            InetAddress t=addrs[1];addrs[1]=addrs[j];addrs[j]=t;break;
        }
        Socket tcp=null;
        for(int j=0;j<Math.min(3,addrs.length);j++){
            if(closed)throw new EOFException();
            tcp=new Socket();socket=tcp;
            if(closed){tcp.close();throw new EOFException();}
            try{tcp.connect(new InetSocketAddress(addrs[j],port),addrs.length==1?3600:1900);break;}
            catch(IOException e){tcp.close();if(j+1>=Math.min(3,addrs.length))throw e;}
        }
        tcp.setTcpNoDelay(true);tcp.setSoTimeout(5700);
        SSLSocket s=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(tcp,host,port,true);
        socket=s;if(closed){s.close();throw new EOFException();}
        SSLParameters params=s.getSSLParameters();params.setEndpointIdentificationAlgorithm("HTTPS");
        if(!host.matches("[0-9.]+"))params.setServerNames(java.util.Collections.singletonList(new SNIHostName(host)));
        s.setSSLParameters(params);s.setSoTimeout(5700);s.startHandshake();
        out=new BufferedOutputStream(s.getOutputStream());in=new DataInputStream(new BufferedInputStream(s.getInputStream()));
        if(web){
            tunnel=new WebTunnel(in,out);tunnel.start(host,port,pijar);
            in=new DataInputStream(tunnel);
        }
    }
    // Private WebSocket relay. Never send the invitation or a key in the URL.
    static final class Cloud extends Mqtt {
        final String access;
        Cloud(String name,int port,String access){super(name,port,true);this.access=access;}
        @Override Mqtt fresh(){return new Cloud(host,port,access);}
        @Override void connect(String id,String rx,String tx)throws IOException{
            if(!Relay.validAccess(access)||!rx.matches("pijar1d/[a-f0-9]{32}/(up|down)"))throw new ProtocolException("settings");
            incoming=rx;outgoing=tx;openSocket(true);
            String join="PA125 "+rx.split("/")[1]+" "+(rx.endsWith("/up")?"0":"1")+" "+access;
            tunnel.send(2,join.getBytes(StandardCharsets.US_ASCII));
            int status=in.readUnsignedShort();
            if(status==65535)throw new IOException("access");
            if(status==65534)throw new IOException("redis");
            if(status!=0)throw new ProtocolException("handshake");
        }
        @Override void publish(byte[] b)throws IOException{
            if(b.length<29||b.length>7000)throw new ProtocolException("size");
            tunnel.send(2,b);
        }
        @Override void ping()throws IOException{tunnel.send(9,new byte[0]);}
        @Override byte[] receive()throws IOException{
            int n=in.readUnsignedShort();
            if(n<29||n>7000)throw new ProtocolException("length");
            byte[] frame=new byte[n];in.readFully(frame);return frame;
        }
    }
    void publish(byte[] msg)throws IOException{publishTo(outgoing,msg);}
    void publishTo(String topic,byte[] msg)throws IOException{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        writeString(new DataOutputStream(buf),topic);buf.write(msg);send(48,buf.toByteArray());
    }
    void ping()throws IOException{send(192,new byte[0]);}
    byte[] receive()throws IOException{
        byte[] b=read(in);
        if(b[0]!=48||b.length<4)return null;
        int n=((b[1]&255)<<8)+(b[2]&255);
        if(n!=incoming.length()||n+3>=b.length||!new String(b,3,n,StandardCharsets.US_ASCII).equals(incoming))return null;
        return Arrays.copyOfRange(b,n+3,b.length);
    }
    public void close(){closed=true;try{if(socket!=null)socket.close();}catch(Exception ignored){}}
}
