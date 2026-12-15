package dev.reviva.robot;
import java.io.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
class Test {
 static int checks;
 static void check(boolean ok){if(!ok)throw new AssertionError(checks);checks++;}
 static byte[] frame(String name,int offset)throws Exception{
   byte[] b=new byte[112];b[4]=44;b[5]=25;b[40]=(byte)name.length();
   System.arraycopy(name.getBytes("US-ASCII"),0,b,41,name.length());
   b[57+name.length()]=12;
   byte[] f=new byte[offset==8?208:184];
   f[0]=(byte)131;f[1]=112;f[offset]=90;f[offset+1]=90;f[offset+4]=(byte)184;
   System.arraycopy(Protocol.codec(1).doFinal(b),0,f,offset+40,128);return f;
 }
 static void reject(byte[] f)throws Exception{
   try{new Protocol(f);throw new AssertionError();}catch(IOException|GeneralSecurityException ok){checks++;}
 }
 public static void main(String[] args)throws Exception{
   check(Protocol.QUERY.length==72);
   Protocol p=new Protocol(frame("robot_b8_1234",8));
   check(p.v3 && p.port==6444 && p.subtype==12);
   check(!p.compatible());
   byte[] sample=frame("robot_b8_1234",8);
   byte[] body=Protocol.codec(2).doFinal(sample,48,128);
   body[57+13]=2;
   System.arraycopy(Protocol.codec(1).doFinal(body),0,sample,48,128);
   check(new Protocol(sample).compatible());
   check(!new Protocol(frame("midea_B8_0000",0)).v3);
   reject(frame("midea_ac_0000",8));reject(new byte[5]);
   reject(Arrays.copyOf(frame("robot_b8_1234",8),200));
   check(Protocol.sameNetwork(new byte[4],new byte[]{0,0,0,1},31));
   check(!Protocol.sameNetwork(new byte[4],new byte[]{0,0,0,2},31));
   byte[] key=new byte[32],plain=new byte[32],token=new byte[64];
   new SecureRandom().nextBytes(plain);
   Cipher c=Cipher.getInstance("AES/CBC/NoPadding");
   c.init(1,new SecretKeySpec(key,"AES"),new IvParameterSpec(new byte[16]));
   ByteArrayOutputStream r=new ByteArrayOutputStream(),tx=new ByteArrayOutputStream();
   r.write(Protocol.hex("8370004020010000"));r.write(c.doFinal(plain));r.write(MessageDigest.getInstance("SHA-256").digest(plain));
   check(Protocol.authenticate(new ByteArrayInputStream(r.toByteArray()),tx,token,key));
   check(tx.size()==72);
   byte[] bad=r.toByteArray();bad[71]^=1;
   check(!Protocol.authenticate(new ByteArrayInputStream(bad),tx,token,key));
   System.out.println(checks+" checks OK");
 }
}
