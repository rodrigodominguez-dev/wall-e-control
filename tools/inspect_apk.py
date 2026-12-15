import zipfile,sys,re,struct,hashlib,pathlib
def strings(b):
 p=8
 n,_,flags,start=struct.unpack_from('<4I',b,p+8)
 for i in range(n):
  o=p+start+struct.unpack_from('<I',b,p+28+i*4)[0]
  if flags&256:
   o+=1+(b[o]>>7)
   o+=1+(b[o]>>7)
   yield b[o:b.index(b'\0',o)].decode('utf8','replace')
  else:
   size=struct.unpack_from('<H',b,o)[0]
   yield b[o+2:o+2+size*2].decode('utf-16le','replace')
for file in sys.argv[1:]:
 print(pathlib.Path(file).name,hashlib.file_digest(open(file,'rb'),'sha256').hexdigest())
 z=zipfile.ZipFile(file)
 s=list(strings(z.read('AndroidManifest.xml')))
 print([x for x in s if re.fullmatch(r'(?:com\.[\w.]{2,30}|\d+\.[.\d]+|dev.reviva.robot)',x)][:10])
 print([x for x in z.namelist() if re.search(r'(/b8/|robot_b8|midea_b8|i5[_ -]?sr|lib.*(midea|iot|smartlink).*so$)',x,re.I)][:12])
 terms=['robot_b8','midea_b8','robot_','midea_','i5 sr','i5sr','12345678','com.midea.app.oem','mqtt','getApplianceStatus','smartlink','getDeviceStatus','sendControl','sendTransparent','udpBroadcast','getToken','subscribe','onDeviceStatus','mSmart','8370']
 hits=dict.fromkeys(terms,0)
 for name in z.namelist():
  if not name.endswith(('.dex','.so','.js','.json','.lua','.bundle')):continue
  data=z.read(name).lower()
  for t in terms:hits[t]+=data.count(t.lower().encode())
 print(hits,flush=True)

