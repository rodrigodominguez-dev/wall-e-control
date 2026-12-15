import struct,io,sys,zipfile,hashlib
def read(s):return s.read(int.from_bytes(s.read(4),'little'))
def num(x):return int.from_bytes(x,'little')
def u(n):return struct.pack('<I',n)
def sha(x):return hashlib.sha256(x).digest()
b=open(sys.argv[1],'rb').read()
cd=num(b[-6:-2]);off=cd-8-num(b[cd-24:cd-16])
assert b[cd-16:cd]==b'APK Sig Block 42' and b[off:off+8]==b[cd-24:cd-16]
assert num(b[off+16:off+20])==0x7109871a
s=io.BytesIO(b[off+20:cd-24])
signer=io.BytesIO(read(io.BytesIO(read(s))))
data=read(signer); signatures=io.BytesIO(read(signer));pub=read(signer)
sig=io.BytesIO(read(signatures));assert num(sig.read(4))==259
signature=read(sig)
digests=io.BytesIO(read(io.BytesIO(data)))
d=io.BytesIO(read(digests));assert num(d.read(4))==259
sections=[b[:off],b[cd:-22],b[-22:-6]+u(off)+b[-2:]]
assert read(d)==sha(bytes([90])+u(3)+b''.join(sha(bytes([165])+u(len(x))+x) for x in sections))
# RSA-2048 SPKI, exponent 65537
assert pub[-5:]==bytes.fromhex('0203010001')
mod=int.from_bytes(pub[-261:-5],'big')
assert pow(int.from_bytes(signature,'big'),65537,mod).to_bytes(256,'big')==bytes([0,1])+bytes([255])*202+bytes.fromhex('003031300d060960864801650304020105000420')+sha(data)
with zipfile.ZipFile(sys.argv[1]) as z:
 assert z.testzip() is None
 dex=z.read('classes.dex')
 assert dex[12:32]==hashlib.sha1(dex[32:]).digest()
 xml=z.read('AndroidManifest.xml')
 assert num(xml[4:8])==len(xml)
print('APK v2 digest, RSA signature, ZIP CRC, DEX SHA1, XML size OK')
