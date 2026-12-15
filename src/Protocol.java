package dev.reviva.robot;
import java.io.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

final class Protocol {
    static boolean sameNetwork(byte[] a,byte[] b,int bits){
        if(bits<1 || bits>32 || a.length!=4 || b.length!=4)return false;
        for(int i=0;i<bits;i++)if(((a[i/8]^b[i/8])&(128>>(i%8)))!=0)return false;
        return true;
    }
    static byte[] hex(String s) {
        if (!s.matches("[a-fA-F0-9]+") || s.length()%2!=0) throw new IllegalArgumentException();
        byte[] b=new byte[s.length()/2];
        for(int i=0;i<b.length;i++) b[i]=(byte)Integer.parseInt(s.substring(2*i,2*i+2),16);
        return b;
    }
    static final byte[] QUERY=hex("5A5A01114800920000000000000000000000000000000000000000000000000000000000000000007F75BD6B3E4F8B762E849C6E578D6590036E9D4342A50F1F569EB8EC918E92E5");
    // Fixed public discovery codec, independent of device credentials.
    static Cipher codec(int mode) throws Exception {
        Cipher c=Cipher.getInstance("AES/ECB/PKCS5Padding");
        c.init(mode,new SecretKeySpec(hex("6a92ef406bad2f0359baad994171ea6d"),"AES"));
        return c;
    }
    static int u16(byte[] b,int i){return (b[i]&255)+256*(b[i+1]&255);}
    final boolean v3;
    final String fingerprint;
    final byte[] device;
    boolean compatible(){return v3&&port==6444&&subtype==2&&family.equals("robot_b8");}
    final int port, subtype;
    final String family;
    Protocol(byte[] wire) throws Exception {
        if(wire.length<104 || wire.length>2048) throw new IOException();
        v3=u16(wire,0)==0x7083;
        int at=v3?8:0, end=wire.length-(v3?16:0);
        if(u16(wire,at)!=0x5a5a || u16(wire,at+4)!=end-at || end-at<104) throw new IOException();
        device=Arrays.copyOfRange(wire,at+20,at+26);
        fingerprint=Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(device));
        byte[] body=codec(Cipher.DECRYPT_MODE).doFinal(wire,at+40,end-at-56);
        if(body.length<42) throw new IOException();
        int n=body[40]&255;
        if(n>32 || n+41>body.length) throw new IOException();
        String ssid=new String(body,41,n,StandardCharsets.US_ASCII).toLowerCase(Locale.ROOT);
        if(!ssid.matches("(robot|midea|net)_b8_[a-z0-9_-]+")) throw new IOException();
        family=ssid.split("_")[0]+"_b8";
        port=u16(body,4);
        if(port==0 || u16(body,6)!=0) throw new IOException();
        subtype=body.length>=59+n?u16(body,57+n):-1;
    }
    static boolean authenticate(InputStream input,OutputStream out,byte[] token,byte[] key) throws Exception {
        byte[] session=handshake(input,out,token,key);
        if(session==null)return false;
        Arrays.fill(session,(byte)0);return true;
    }
    static byte[] handshake(InputStream input,OutputStream out,byte[] token,byte[] key)throws Exception{
        if(token.length!=64 || key.length!=32) throw new IllegalArgumentException();
        out.write(hex("8370004020000000"));
        out.write(token);
        out.flush();
        DataInputStream in=new DataInputStream(input);
        if(in.readInt()!=0x83700040 || in.readUnsignedShort()!=0x2001) return null;
        in.readUnsignedShort();
        byte[] payload=new byte[32], digest=new byte[32];
        in.readFully(payload); in.readFully(digest);
        Cipher cipher=Cipher.getInstance("AES/CBC/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new IvParameterSpec(new byte[16]));
        byte[] plain=cipher.doFinal(payload);
        try {
            if(!MessageDigest.isEqual(MessageDigest.getInstance("SHA-256").digest(plain),digest))return null;
            byte[] session=new byte[32];
            for(int i=0;i<32;i++)session[i]=(byte)(plain[i]^key[i]);
            return session;
        }
        finally { Arrays.fill(plain,(byte)0); }
    }
}
