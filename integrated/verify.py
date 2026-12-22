import struct as s,zipfile,re,collections,hashlib,zlib
from pathlib import Path
src=zipfile.ZipFile('input.apk')
new=zipfile.ZipFile('MaTcha-48.3.3.apk')
def inspect(b):
 def I(pos):return s.unpack_from('<I',b,pos)[0]
 def string(pos):
  while b[pos]>127:pos+=1
  return b[pos+1:b.index(b'\0',pos+1)]
 types=[string(I(I(60)+4*I(i))) for i in range(I(68),I(68)+I(64)*4,4)]
 classes={types[I(i)] for i in range(I(100),I(100)+I(96)*32,32)}
 req=set()
 for i in range(I(92),I(92)+I(88)*8,8):
  idx,proto,ni=s.unpack_from('<HHI',b,i)
  if types[idx].startswith(b'Lcom/feath3red/matcha/hooks/') and b'/internal/' not in types[idx]:
   p=I(76)+proto*12
   j=I(p+8)
   params=() if not j else tuple(types[x]for x in s.unpack_from('<%dH'%I(j),b,j+4))
   req.add((types[idx],string(I(I(60)+4*ni)),params,types[I(p+4)]))
 return classes,req
calls=set(); allclasses=set(); count=0
assert len(new.namelist())==len(set(new.namelist()))
for f in src.namelist():
 if re.fullmatch(r'classes\d*.dex',f):
  b=new.read(f)
  assert zlib.adler32(b[12:])==s.unpack_from('<I',b,8)[0]
  assert s.unpack_from('<I',b,32)[0]==len(b)
  c,refs=inspect(b)
  assert c==inspect(src.read(f))[0],f
  count+=len(c)
  allclasses|=c;calls|=refs
 elif f.startswith('lib/') or f.startswith('assets/'):
  assert new.getinfo(f).CRC==src.getinfo(f).CRC
additional=new.read('classes58.dex')
c,refs=inspect(additional)
assert not c & allclasses,c & allclasses
assert calls<=refs,calls-refs
assert all(x.startswith(b'Lcom/feath3red/matcha/hooks/') for x in c),list(x for x in c if not x.startswith(b'Lcom/feath3red/matcha/hooks/'))[:10]
assert b'Lcom/feath3red/matcha/hooks/Daily;' in c
assert b'Lcom/feath3red/matcha/hooks/ModScreen;' in c
assert new.read('assets/matcha/mark.png')==Path('assets/mark.png').read_bytes()
assert set('advance first resume clock complete stop hold filter boot'.split())<={r[1].decode() for r in calls}
for marker in ['android.permission.SCHEDULE_EXACT_ALARM','android.permission.RECEIVE_BOOT_COMPLETED','com.feath3red.matcha.hooks.ModScreen']:
 assert marker.encode('utf-16le') in new.read('AndroidManifest.xml')
assert new.read('res/ar/a.png')==Path('logo.png').read_bytes()
print('Host classes:',count,'new classes:',len(c),'link targets:',len(calls))
print('Matched calls:',[r[1].decode() for r in calls])
print('Host native libraries and assets unchanged')
