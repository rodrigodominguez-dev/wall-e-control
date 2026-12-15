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
    cls=string(u(u(68)+4*cl))
    if re.search(r'midea|msmart',cls,re.I) and re.search(r'mqtt|directconnection|tcp|devicecontrol|udpid|devicepush|deviceconnection|devicecommand|devicetoken|appliancestatus|pushmessage|tokenkey|lanconnect',cls+'.'+method,re.I):
     if re.fullmatch('[A-Za-z]{3,50}',method):names.add(cls.split('/')[-1][:-1]+'.'+method)
  print(' '.join(sorted(names))[:5000])
