"""Check the offline v2 packages for signing certificate continuity."""
from pathlib import Path
import zipfile,struct,io,sys,hashlib
def take(s):
    return s.read(int.from_bytes(s.read(4),'little'))
def inspect(path):
    raw=Path(path).read_bytes()
    cd=int.from_bytes(raw[-6:-2],'little')
    off=cd-8-int.from_bytes(raw[cd-24:cd-16],'little')
    assert raw[cd-16:cd]==b'APK Sig Block 42'
    assert int.from_bytes(raw[off+16:off+20],'little')==0x7109871a
    pair=io.BytesIO(raw[off+20:cd-24])
    signer=io.BytesIO(take(io.BytesIO(take(pair))))
    signed=io.BytesIO(take(signer))
    take(signed)
    cert=take(io.BytesIO(take(signed)))
    take(signer)
    public=take(signer)
    assert public in cert and len(public)>250
    with zipfile.ZipFile(path) as z:
        manifest=z.read("AndroidManifest.xml")
        assert "dev.reviva.robot.beta".encode("utf-16le") in manifest
        assert "dev.reviva.robot.Main".encode("utf-16le") in manifest
        count=struct.unpack_from("<I",manifest,16)[0]
        res=8+struct.unpack_from("<I",manifest,12)[0]
        pos=res+struct.unpack_from("<I",manifest,res+4)[0]
        while pos<len(manifest):
            kind,_,size=struct.unpack_from("<HHI",manifest,pos)
            assert size>=8
            if kind==258:
                for j in range(struct.unpack_from("<H",manifest,pos+28)[0]):
                    _,key,_,_,value=struct.unpack_from("<5I",manifest,pos+36+20*j)
                    if key<count and res+12+key*4<=pos and struct.unpack_from("<I",manifest,res+8+key*4)[0]==16843291:
                        return cert,value
                break
            pos+=size
    raise ValueError("versionCode missing")
before,after=map(inspect,sys.argv[1:3])
assert before[0]==after[0] and (before[1],after[1])==(9,10)
print("Matching certificate",hashlib.sha256(after[0]).hexdigest(),"versionCode 9 -> 10")
