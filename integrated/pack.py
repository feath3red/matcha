import fast
import struct as s,zipfile,os,re,hashlib
from pathlib import Path
z=zipfile.ZipFile('input.apk')
b=z.read('AndroidManifest.xml')
def I(pos):return s.unpack_from('<I',b,pos)[0]
n=I(16);p=8+I(28);end=8+I(12)
assert I(20)==0 and I(24)==0 and p==36+n*4
strings=[]; offsets=[]
for i in range(n):
 o=p+I(36+4*i); offsets.append(o-p)
 l=s.unpack_from('<H',b,o)[0]; assert l<32768
 strings.append(b[o+2:o+2+l*2].decode('utf-16le'))
raw=bytearray(b[p:end])
def key(k):
 if k not in strings:
  offsets.append(len(raw));raw.extend(s.pack('<H',len(k))+k.encode('utf-16le')+b'\0\0');strings.append(k)
 return strings.index(k)
ns=key('http://schemas.android.com/apk/res/android');null=0xffffffff
def attr(name,value):
 if type(value)==str:
  v=key(value);return s.pack('<IIIHBBI',ns,key(name),v,8,0,3,v)
 return s.pack('<IIIHBBI',ns,key(name),null,8,0,18,int(value))
def tag(name,attrs,inner=b''):
 return s.pack('<IIIIIIHHHHHH',0x100102,36+20*len(attrs),1,null,null,key(name),20,20,len(attrs),0,0,0)+b''.join(attrs)+inner+s.pack('<IIIIII',0x100103,24,1,null,null,key(name))
actions=b''.join(tag('action',[attr('name','android.intent.action.'+a)]) for a in ['MY_PACKAGE_REPLACED','TIME_SET','TIMEZONE_CHANGED','BOOT_COMPLETED'])
receiver=tag('receiver',[attr('name','com.feath3red.matcha.hooks.Daily'),attr('exported',False)],tag('intent-filter',[],actions))
screen=tag('activity',[attr('name','com.feath3red.matcha.hooks.ModScreen'),attr('exported',False)])
permissions=b''.join(tag('uses-permission',[attr('name','android.permission.'+x)]) for x in ('RECEIVE_BOOT_COMPLETED','SCHEDULE_EXACT_ALARM'))
payload=bytearray()
i=end
while i<len(b):
 k,size=I(i),I(i+4)
 part=bytearray(b[i:i+size])
 if k==0x100102:
  nm=strings[I(i+20)]
  if nm=='application':payload+=permissions
  for j in range(36,size,20):
   a=strings[I(i+j+4)]
   if a=='label' and nm=='application':
    part[j:j+20]=attr('label','MaTcha')
   if a=='minSdkVersion' and nm=='uses-sdk':s.pack_into('<I',part,j+16,26)
 if k==0x100103 and strings[I(i+20)]=='application':payload+=receiver+screen
 payload+=part;i+=size
assert i==len(b)
raw+=bytes(-len(raw)%4)
pool=s.pack('<7I',0x1c0001,28+4*len(strings)+len(raw),len(strings),0,0,28+4*len(strings),0)+s.pack('<%dI'%len(offsets),*offsets)+raw
manifest=s.pack('<II',0x80003,8+len(pool)+len(payload))+pool+payload
assert len(list(Path('out').glob('*.dex')))==47
logo=Path('logo.png').read_bytes()
with zipfile.ZipFile('unsigned.apk','w',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as out:
 for x in z.infolist():
  f=x.filename
  if f in ['META-INF/MANIFEST.MF','META-INF/BNDLTOOL.RSA','META-INF/BNDLTOOL.SF','stamp-cert-sha256']:continue
  if f=='AndroidManifest.xml':data=manifest
  elif f=='resources.arsc':
   data=z.read(x);assert data.count(b'res/ar/a.xml')==1;data=data.replace(b'res/ar/a.xml',b'res/ar/a.png')
  elif f=='res/ar/a.xml':f='res/ar/a.png';data=logo
  elif f in ['res/ap/a.png','res/am/b.png','res/an/b.png','res/ao/b.png','res/aq/a.png']:data=logo
  elif re.fullmatch(r'classes\d*.dex',f) and Path('out',f).is_file():data=Path('out',f).read_bytes()
  else:data=z.read(x)
  out.writestr(f,data,compress_type=x.compress_type)
 out.write('assets/mark.png','assets/matcha/mark.png')
 out.write('dexout/classes.dex','classes58.dex')
print('assembled',os.path.getsize('unsigned.apk'))
