import struct,zipfile,xml.etree.ElementTree as ET
def u(*v):return struct.pack('<'+'I'*len(v),*v)
def h(*v):return struct.pack('<'+'H'*len(v),*v)
def chunk(t,head,body):return h(t,8+len(head))+u(8+len(head)+len(body))+head+body
ids=dict(theme=16842752,label=16842753,name=16842755,permission=16842758,exported=16842768,minSdkVersion=16843276,versionCode=16843291,versionName=16843292,targetSdkVersion=16843376,allowBackup=16843392)
strings=list(ids)
def idx(s):
 if s not in strings:strings.append(s)
 return strings.index(s)
nil=0xffffffff
uri=idx('http://schemas.android.com/apk/res/android')
ns=u(idx('android'),uri)
def node(t,b):return chunk(t,u(1,nil),b)
def tree(e):
 tag=u(nil,idx(e.tag))
 attrs=[]
 for k,v in e.attrib.items():
  name=k.split('}')[-1]
  ns=uri if '}' in k else nil
  t,value=3,idx(v)
  if name in ['minSdkVersion','targetSdkVersion','versionCode']:t,value=16,int(v)
  if v in ['true','false']:t,value=18,nil if v=='true' else 0
  if name=='theme':t,value=1,16974382
  attrs.append((ids.get(name,nil),u(ns,idx(name),idx(v) if t==3 else nil,8+(t<<24),value)))
 return node(258,tag+h(20,20,len(attrs),0,0,0)+b''.join(x for _,x in sorted(attrs)))+b''.join(map(tree,e))+node(259,tag)
nodes=node(256,ns)+tree(ET.parse('wall/AndroidManifest.xml').getroot())+node(257,ns)
data=offsets=b''
for s in strings:
 offsets+=u(len(data))
 data+=h(len(s))+s.encode('utf-16le')+h(0)
pool=chunk(1,u(len(strings),0,0,28+len(offsets),0),offsets+data+bytes(-len(data)%4))
xml=chunk(3,b'',pool+chunk(384,b'',u(*ids.values()))+nodes)
with zipfile.ZipFile('unsigned.zip','w',8) as z:
 z.writestr('AndroidManifest.xml',xml)
 z.write('classes.dex')

