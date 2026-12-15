package dev.reviva.robot;
import java.util.*;
import java.io.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
public class LocalTest {
    static int count;
    static void ok(boolean v){if(!v)throw new AssertionError("local "+(count+1)); count++;}
    interface Check{void call()throws Exception;}
    static void reject(Check fn)throws Exception{try{fn.call();}catch(IOException expected){count++;return;}throw new AssertionError("accepted invalid packet");}
    static byte[] sample(int b,int s){
        byte[] f=new byte[32];f[0]=(byte)170;f[1]=31;f[2]=(byte)184;f[9]=3;f[10]=50;f[11]=1;f[12]=(byte)s;f[22]=(byte)b;
        for(int i=1;i<31;i++)f[31]-=f[i];
        return f;
    }
    public static void main(String[] args)throws Exception{
        byte[] session=new byte[32],device={1,2,3,4,5,6},plain=new byte[32],key=new byte[32];
        new SecureRandom().nextBytes(key);new SecureRandom().nextBytes(plain);
        for(int i=0;i<32;i++)session[i]=(byte)(key[i]^plain[i]);
        ByteArrayOutputStream handshake=new ByteArrayOutputStream();
        handshake.write(Protocol.hex("8370004020010000"));
        handshake.write(LocalStatus.crypt(key,Cipher.ENCRYPT_MODE).doFinal(plain));
        handshake.write(MessageDigest.getInstance("SHA-256").digest(plain));
        ok(MessageDigest.isEqual(session,Protocol.handshake(new ByteArrayInputStream(handshake.toByteArray()),new ByteArrayOutputStream(),new byte[64],key)));
        ok(Arrays.equals(LocalStatus.query(),Protocol.hex("aa0cb800000000000003320106")));
        ok(LocalStatus.parse(sample(0,8)).movement().equals("paused"));
        ok(LocalStatus.parse(sample(100,4)).movement().equals("charging"));
        reject(()->LocalStatus.parse(sample(101,2)));
        reject(()->LocalStatus.parse(LocalStatus.query()));
        byte[] invalid=sample(56,2);invalid[19]^=1;
        reject(()->LocalStatus.parse(invalid));
        byte[] packet=LocalStatus.pack(device,sample(63,2));
        reject(()->LocalStatus.unpack(packet,new byte[6]));
        byte[] response=LocalStatus.envelope(packet,session,3);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        LocalStatus report=LocalStatus.request(new ByteArrayInputStream(response),out,session,device);
        ok(report.battery==63);ok(report.movement().equals("running"));
        ok((out.toByteArray()[5]&15)==6);ok(out.size()==118);
        reject(()->LocalStatus.read(new ByteArrayInputStream(response),new byte[32],device));
        reject(()->LocalStatus.read(new ByteArrayInputStream(out.toByteArray()),session,device));
        reject(()->LocalStatus.read(new ByteArrayInputStream(Arrays.copyOf(response,16)),session,device));
        response[response.length-1]^=1;
        reject(()->LocalStatus.read(new ByteArrayInputStream(response),session,device));
        System.out.println(count+" local checks OK");
    }
}
