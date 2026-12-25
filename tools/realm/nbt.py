import gzip,struct
def _s(b): b=b.encode(); return struct.pack('>H',len(b))+b
def _tag(v):
    """(type number, bytes) of a plain value, for the data of a chest or a mob"""
    if isinstance(v,dict): return 10,b''.join(bytes([_tag(q)[0]])+_s(k)+_tag(q)[1] for k,q in v.items())+b'\x00'
    if isinstance(v,str): return 8,_s(v)
    return (6,struct.pack('>d',v)) if isinstance(v,float) else (3,struct.pack('>i',v))
def structure(size,palette,blocks,data={},mobs=[]):
    """The vanilla structure format, gzipped. palette: [(name, {prop: value})], blocks: [(x,y,z,index)], data: {(x,y,z): what is in that chest}, mobs: [((x,y,z), mob)]"""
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
    for x,y,z,i in blocks: o+=P+struct.pack('>i3i',3,x,y,z)+T+struct.pack('>i',i)+(b'\x0a'+_s('nbt')+_tag(data[x,y,z])[1] if (x,y,z) in data else b'')+b'\x00'
    o+=b'\x09'+_s('entities')+(b'\x0a' if mobs else b'\x00')+struct.pack('>i',len(mobs))
    for (x,y,z),m in mobs: o+=b'\x09'+_s('pos')+b'\x06'+struct.pack('>i3d',3,x+.5,y,z+.5)+b'\x09'+_s('blockPos')+b'\x03'+struct.pack('>i3i',3,x,y,z)+b'\x0a'+_s('nbt')+_tag(m)[1]+b'\x00'
    o+=b'\x00'
    return gzip.compress(bytes(o),9,mtime=0)
