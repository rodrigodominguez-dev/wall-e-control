package dev.reviva.robot;
import android.content.*;
import android.security.keystore.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.*;

final class Vault {
    private final SharedPreferences prefs;
    private static final String ALIAS="reviva.beta.credentials";
    Vault(Context ctx){prefs=ctx.getSharedPreferences("vault",0);}
    private SecretKey key() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance("AES","AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());
        return generator.generateKey();
    }
    boolean has(String id){return prefs.contains(id);}
    synchronized void save(String id,byte[] plain)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
        c.updateAAD(id.getBytes("UTF-8"));
        String data=Base64.getEncoder().encodeToString(c.getIV())+"."+Base64.getEncoder().encodeToString(c.doFinal(plain));
        if(!prefs.edit().putString(id,data).commit())throw new java.io.IOException();
    }
    synchronized byte[] load(String id)throws Exception{
        String[] data=prefs.getString(id,"").split("\\.");
        if(data.length!=2)throw new java.io.IOException();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.getDecoder().decode(data[0])));
        c.updateAAD(id.getBytes("UTF-8"));
        return c.doFinal(Base64.getDecoder().decode(data[1]));
    }
    synchronized void remove(String... ids){
        SharedPreferences.Editor edit=prefs.edit();
        for(String id:ids)edit.remove(id);
        edit.apply();
    }
    void writeObject(String id,org.json.JSONObject obj)throws Exception{
        byte[] raw=obj.toString().getBytes("UTF-8");
        try{save(id,raw);}finally{Arrays.fill(raw,(byte)0);}
    }
    org.json.JSONObject readObject(String id)throws Exception{
        byte[] raw=load(id);
        try{return new org.json.JSONObject(new String(raw,"UTF-8"));}finally{Arrays.fill(raw,(byte)0);}
    }
    synchronized boolean clear(){
        try{
            KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
            store.deleteEntry(ALIAS);return prefs.edit().clear().commit();
        }catch(Exception e){return false;}
    }
}
