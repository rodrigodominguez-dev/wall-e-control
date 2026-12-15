"""Inventory of API names only. Does not inspect account data."""
import sys, zipfile, re, struct
for file in sys.argv[1:]:
 with zipfile.ZipFile(file) as z:
  print(file)
  names=set()
  for n in z.namelist():
   if not re.fullmatch(r'classes\d*\.dex',n):continue
   d=z.read(n)
   def u(i):return struct.unpack_from('<I',d,i)[0]
   def string(i):
    p=u(u(60)+4*i)
    while d[p]>=128:p+=1
    return d[p+1:d.index(b'\0',p+1)].decode('utf8','ignore')
   for i in range(u(88)):
    cl,_,m=struct.unpack_from('<HHI',d,u(92)+8*i)
    method=string(m)
    if not re.fullmatch(r'(?:get|query|refresh|request|check|on|do|start)?(?:login(?:Id|ByPassword|ByToken|WithToken)?|cloudLogin|deviceToken|deviceKey|tokenKey|tokenAndKey|localToken|lanToken|applianceToken|applianceKey|accessToken|deviceAuth|deviceLogin|lanAuth|udpId|deviceStatus|applianceStatus|authDevice|tcpKey|apConfig|authenticate)',method,re.I):continue
    cls=string(u(u(68)+4*cl))
    if re.search(r'midea|msmart|smarthome',cls,re.I):
     names.add(cls.split('/')[-1][:-1]+'.'+method)
  print(' '.join(sorted(names))[:1500])
