"""Offline DEX inventory. Only allowlisted literals, class and method names are printed.
The instruction scan is a candidate index, not proof of runtime execution."""
import re,sys,struct,zipfile,pathlib
def scan(d):
    def u(p):return struct.unpack_from("<I",d,p)[0]
    def h(p):return struct.unpack_from("<H",d,p)[0]
    def var(p):
        v=0
        for shift in range(0,35,7):
            b=d[p];p+=1;v|=(b&127)<<shift
            if b<128:return v,p
        raise ValueError()
    def string(i):
        _,q=var(u(u(60)+4*i))
        return d[q:d.index(b'\0',q)].decode("utf8","ignore")
    strings=[string(i) for i in range(u(56))]
    types=[strings[u(u(68)+4*i)] for i in range(u(64))]
    methods=[(types[h(i)],strings[u(i+4)]) for i in range(u(92),u(92)+u(88)*8,8)]
    prefix={i:s for i,s in enumerate(strings) if s.lower() in {"robot_","midea_","robot_b8","midea_b8","robot","midea","_b8_","i5 sr","i5sr","i5c","vr05r5050wk/az"}}
    for cls,method in methods:
        if re.search('midea|msmart',cls,re.I) and re.search(r'APConfig|ConfigWifi|WifiConfig|DeviceDirectConnection|MSDeviceControlManager|DeviceBind|ApplianceBind|DeviceDiscover|SoftAp|MqttManager|DeviceAuth|SmartLink|ApplianceConfig|DeviceConfigTask|DeviceSearch|DeviceConnectManager|DeviceTypeUtil|NetworkConfig',cls,re.I):
            if re.fullmatch(r'[A-Za-z]{4,48}',method) and re.search('ssid|bind|auth|config|start|connect|model|subtype|appliance|device|subscribe|status|login|token|task|notify|control|discover|direct|udp|tcp',method,re.I):
                found.add(cls.split('/')[-1][:-1]+'.'+method)
    if prefix:print('literal',sorted(set(prefix.values())))
    for start in range(u(100),u(100)+32*u(96),32):
        p=u(start+24)
        if not p:continue
        a,p=var(p);b,p=var(p);c,p=var(p);e,p=var(p)
        for _ in range(a+b):_,p=var(p);_,p=var(p)
        for count in (c,e):
            idx=0
            for _ in range(count):
                k,p=var(p);idx+=k;_,p=var(p);addr,p=var(p)
                if not addr or not prefix:continue
                cls,name=methods[idx]
                if not re.search('midea|msmart|wifi|robot|connect|config|device|smarthome',cls,re.I):continue
                if not re.fullmatch(r'[A-Za-z0-9_$<>]{1,70}',name):continue
                code=d[addr+16:addr+16+2*u(addr+12)]
                for m in re.finditer(b'[\x1a\x1b]',code):
                    j=m.start()
                    if j%2 or j+6>len(code):continue
                    ref=int.from_bytes(code[j+2:j+(4 if code[j]==26 else 6)],"little")
                    if ref in prefix:
                        hits.add(prefix[ref]+' '+cls[1:-1].replace('/','.')+'.'+name)
for path in sys.argv[1:]:
    print(pathlib.Path(path).name,flush=True)
    found=set();hits=set()
    with zipfile.ZipFile(path) as z:
        for n in z.namelist():
            if re.fullmatch(r'classes\d*\.dex',n):scan(z.read(n))
    for hit in sorted(hits):print('candidate',hit)
    for symbol in sorted(found):print('method',symbol)
