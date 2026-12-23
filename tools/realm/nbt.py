import gzip,struct
def _s(b): b=b.encode(); return struct.pack('>H',len(b))+b
def structure(size,palette,blocks):
    """The vanilla structure format, gzipped. palette: [(name, {prop: value})], blocks: [(x,y,z,index)]"""
    o=bytearray(b'\x0a\x00\x00'); o+=b'\x03'+_s('DataVersion')+struct.pack('>i',4440)
    o+=b'\x09'+_s('size')+b'\x03'+struct.pack('>i3i',3,*size)
    o+=b'\x09'+_s('palette')+b'\x0a'+struct.pack('>i',len(palette))
    for n,p in palette:
        o+=b'\x08'+_s('Name')+_s(n)
        if p:
            o+=b'\x0a'+_s('Properties')
            for k,v in sorted(p.items()): o+=b'\x08'+_s(k)+_s(v)
            o+=b'\x00'
        o+=b'\x00'
    o+=b'\x09'+_s('blocks')+b'\x0a'+struct.pack('>i',len(blocks)); P=b'\x09'+_s('pos')+b'\x03'; T=b'\x03'+_s('state')
    for x,y,z,i in blocks: o+=P+struct.pack('>i3i',3,x,y,z)+T+struct.pack('>i',i)+b'\x00'
    o+=b'\x09'+_s('entities')+b'\x00'+struct.pack('>i',0)+b'\x00'
    return gzip.compress(bytes(o),9,mtime=0)
