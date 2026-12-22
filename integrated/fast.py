import zipfile,ctypes as c
d=c.CDLL("libdeflate.so.0")
d.libdeflate_alloc_compressor.argtypes=[c.c_int];d.libdeflate_alloc_compressor.restype=c.c_void_p
d.libdeflate_deflate_compress.argtypes=[c.c_void_p,c.c_char_p,c.c_size_t,c.c_void_p,c.c_size_t]
d.libdeflate_deflate_compress.restype=c.c_size_t
deflater=d.libdeflate_alloc_compressor(10)
class Deflate:
 def __init__(self):self.data=bytearray()
 def compress(self,x):self.data.extend(x);return b''
 def flush(self):
  out=c.create_string_buffer(len(self.data)*2+1024)
  n=d.libdeflate_deflate_compress(deflater,bytes(self.data),len(self.data),out,len(out));assert n
  return out.raw[:n]
original=zipfile._get_compressor
zipfile._get_compressor=lambda kind,level=None: Deflate() if kind==8 else original(kind,level)
# Optional local compression cache. Validate the exact input before reusing any block.
from pathlib import Path
import zlib
default_flush=Deflate.flush
def reuse(self):
 if len(self.data)>=50000:
  p=Path('zipcache',str(zlib.crc32(self.data)))
  if p.exists():
   raw=p.read_bytes()
   if zlib.decompress(raw,-15)==self.data:return raw
 return default_flush(self)
Deflate.flush=reuse
