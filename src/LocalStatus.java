package dev.reviva.robot;
import java.io.*;
import java.security.*;
import java.time.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Legacy B8 status query only. No actuator operations. */
final class LocalStatus {
    final int battery,state;
    private LocalStatus(int b,int s){battery=b;state=s;}
    String movement(){
        switch(state){
            case 2:return "running";
            case 3:return "stopped";
            case 4:case 7:return "charging";
            case 6:return "charged";
            case 8:return "paused";
            case 11:return "error";
            default:return "B8 #"+state;
        }
    }
    static byte[] query(){
        byte[] frame=new byte[13];frame[0]=(byte)170;frame[1]=12;frame[2]=(byte)184;
        frame[9]=3;frame[10]=50;frame[11]=1;
        for(int i=1;i<12;i++)frame[12]-=frame[i];
        return frame;
    }
    static LocalStatus parse(byte[] frame)throws IOException{
        if(frame.length<24||frame.length>256||(frame[0]&255)!=170||(frame[1]&255)!=frame.length-1||
           (frame[2]&255)!=184||frame[9]!=3||frame[10]!=50||frame[11]!=1)throw new IOException();
        byte sum=0;for(int i=1;i<frame.length;i++)sum+=frame[i];
        int b=frame[22]&255,s=frame[12]&255;
        if(sum!=0||b>100||s>64)throw new IOException();
        return new LocalStatus(b,s);
    }
    static byte[] checksum(byte[] data,int n)throws Exception{
        // Public protocol checksum constant, unrelated to any user's token.
        MessageDigest d=MessageDigest.getInstance("MD5");
        d.update(data,0,n);
        return d.digest(Protocol.hex("78686469776a6e6368656b6434643531326368646a783564386534633339344432443753"));
    }
    static byte[] pack(byte[] device,byte[] frame)throws Exception{
        if(device.length!=6)throw new IOException();
        byte[] block=Protocol.codec(Cipher.ENCRYPT_MODE).doFinal(frame);
        byte[] packet=new byte[56+block.length];
        packet[0]=packet[1]=90;packet[2]=1;packet[3]=17;packet[4]=(byte)packet.length;
        packet[5]=(byte)(packet.length>>8);packet[6]=32;
        ZonedDateTime t=ZonedDateTime.now(ZoneOffset.UTC);
        int[] fields={t.getNano()/10000000,t.getSecond(),t.getMinute(),t.getHour(),t.getDayOfMonth(),t.getMonthValue(),t.getYear()%100,t.getYear()/100};
        for(int i=0;i<8;i++)packet[12+i]=(byte)fields[i];
        System.arraycopy(device,0,packet,20,6);System.arraycopy(block,0,packet,40,block.length);
        int n=packet.length-16;System.arraycopy(checksum(packet,n),0,packet,n,16);
        return packet;
    }
    static LocalStatus unpack(byte[] packet,byte[] device)throws Exception{
        int n=packet.length;
        if(n<88||Protocol.u16(packet,0)!=0x5a5a||Protocol.u16(packet,4)!=n||
           !Arrays.equals(device,Arrays.copyOfRange(packet,20,26))||
           !MessageDigest.isEqual(checksum(packet,n-16),Arrays.copyOfRange(packet,n-16,n)))throw new IOException();
        return parse(Protocol.codec(Cipher.DECRYPT_MODE).doFinal(packet,40,n-56));
    }
    static Cipher crypt(byte[] session,int mode)throws Exception{
        Cipher c=Cipher.getInstance("AES/CBC/NoPadding");
        c.init(mode,new SecretKeySpec(session,"AES"),new IvParameterSpec(new byte[16]));return c;
    }
    static byte[] envelope(byte[] body,byte[] session,int kind)throws Exception{
        int pad=(16-((body.length+2)%16))%16;
        int size=body.length+pad+32;
        byte[] header={(byte)131,112,(byte)(size>>8),(byte)size,32,(byte)((pad<<4)|kind)};
        byte[] raw=new byte[body.length+pad+2],padding=new byte[pad];
        new SecureRandom().nextBytes(padding);
        System.arraycopy(body,0,raw,2,body.length);System.arraycopy(padding,0,raw,2+body.length,pad);
        MessageDigest digest=MessageDigest.getInstance("SHA-256");digest.update(header);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(header);out.write(crypt(session,Cipher.ENCRYPT_MODE).doFinal(raw));out.write(digest.digest(raw));
        return out.toByteArray();
    }
    static LocalStatus read(InputStream input,byte[] session,byte[] device)throws Exception{
        DataInputStream in=new DataInputStream(input);
        byte[] header=new byte[6];in.readFully(header);
        int pad=(header[5]&255)>>4,size=((header[2]&255)<<8)+(header[3]&255)-30;
        if(Protocol.u16(header,0)!=0x7083||header[4]!=32||(header[5]&15)!=3||size<96||size>1024||size%16!=0)throw new IOException();
        byte[] enc=new byte[size],sig=new byte[32];in.readFully(enc);in.readFully(sig);
        byte[] plain=crypt(session,Cipher.DECRYPT_MODE).doFinal(enc);
        MessageDigest digest=MessageDigest.getInstance("SHA-256");digest.update(header);
        if(!MessageDigest.isEqual(sig,digest.digest(plain)))throw new IOException();
        return unpack(Arrays.copyOfRange(plain,2,size-pad),device);
    }
    static LocalStatus request(InputStream in,OutputStream out,byte[] session,byte[] device)throws Exception{
        out.write(envelope(pack(device,query()),session,6));out.flush();
        return read(in,session,device);
    }
}
