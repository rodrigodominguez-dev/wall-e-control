import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
public class Sign {
 static byte[] i(int v){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array();}
 static byte[] join(byte[]... parts)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();for(byte[] b:parts)out.write(b);return out.toByteArray();}
 static byte[] lp(byte[] p)throws Exception{return join(i(p.length),p);}
 static byte[] digest(byte[] z,int cd,int e)throws Exception{
   MessageDigest md=MessageDigest.getInstance("SHA-256");
   ByteArrayOutputStream chunks=new ByteArrayOutputStream();
   int pos=0;
   for(int end:new int[]{cd,e,z.length}){
     int n=end-pos;if(n>=1048576)throw new IOException();
     md.update((byte)0xa5);md.update(i(n));md.update(z,pos,n);chunks.write(md.digest());pos=end;
   }
   return md.digest(join(new byte[]{0x5a},i(3),chunks.toByteArray()));
 }
 public static void main(String[] args)throws Exception{
   byte[] z=Files.readAllBytes(Paths.get("unsigned.zip"));int e=z.length-22;
   int cd=ByteBuffer.wrap(z).order(ByteOrder.LITTLE_ENDIAN).getInt(e+16);
   char[] pwd=System.getenv("PASS").toCharArray();
   KeyStore ks=KeyStore.getInstance("PKCS12");try(InputStream f=new FileInputStream("beta02.p12")){ks.load(f,pwd);}
   var cert=ks.getCertificate("beta");
   byte[] alg=i(0x103);
   byte[] data=join(lp(lp(join(alg,lp(digest(z,cd,e))))),lp(lp(cert.getEncoded())),i(0));
   Signature sig=Signature.getInstance("SHA256withRSA");
   sig.initSign((PrivateKey)ks.getKey("beta",pwd));sig.update(data);byte[] signature=sig.sign();
   sig.initVerify(cert);sig.update(data);if(!sig.verify(signature))throw new IOException();
   byte[] value=lp(lp(join(lp(data),lp(lp(join(alg,lp(signature)))),lp(cert.getPublicKey().getEncoded()))));
   byte[] pair=join(i(value.length+4),i(0),i(0x7109871a),value);
   byte[] size=join(i(pair.length+24),i(0));
   byte[] block=join(size,pair,size,"APK Sig Block 42".getBytes("US-ASCII"));
   System.arraycopy(i(cd+block.length),0,z,e+16,4);
   Files.write(Paths.get("outputs/Wall-E-0.10.apk"),join(Arrays.copyOf(z,cd),block,Arrays.copyOfRange(z,cd,z.length)));
 }
}

