"""Read-only sample of trunk bases in a vanilla zlib MCA file."""
import collections,struct,io,zlib,sys
def read(n): return source.read(n)
def num(n): return int.from_bytes(read(n),'big',signed=True)
def string(): return read(num(2)).decode(errors='replace')
def tag(k):
    if k<=4:return num(1<<(k-1))
    if k in (5,6):return read(4 if k==5 else 8)
    if k in (7,11,12):return read(num(4)*{7:1,11:4,12:8}[k])
    if k==8:return string()
    if k==9:
        item=num(1)
        return [tag(item) for _ in range(num(4))]
    if k==10:
        obj={}
        while sub:=num(1):
            name=string()
            obj[name]=tag(sub)
        return obj
    raise ValueError(k)
def section_blocks(section):
    states=section.get("block_states",{})
    palette=[a['Name'] for a in states.get("palette",[])]
    if not palette:return ['minecraft:air']*4096
    if len(palette)==1:return palette*4096
    bits=max(4,(len(palette)-1).bit_length())
    return [palette[(word>>shift)&((1<<bits)-1)] for (word,) in struct.iter_unpack('>Q',states['data']) for shift in range(0,65-bits,bits)][:4096]
counts=collections.Counter()
world={}
roots=[]
with open(sys.argv[1],'rb') as region:
    locations=region.read(4096)
    for i in range(0,len(locations),4):
        offset=int.from_bytes(locations[i:i+3],'big')
        if not offset: continue
        region.seek(offset*4096)
        size=int.from_bytes(region.read(4),'big')
        if region.read(1)!=b'\x02':continue
        source=io.BytesIO(zlib.decompress(region.read(size-1)))
        assert num(1)==10
        string()
        chunk=tag(10)
        sections={s['Y']:s for s in chunk['sections']}
        for y,s in sections.items():
            if not any(p['Name'].endswith('_branch') for p in s.get('block_states',{}).get('palette',[])): continue
            blocks=section_blocks(s)
            lower=section_blocks(sections.get(y-1,{}))
            for j,b in enumerate(blocks):
                pos=(chunk['xPos']*16+j%16,16*y+j//256,chunk['zPos']*16+(j//16)%16)
                if b.endswith(('_branch','_foliage','_log')):world[pos]=b
                if not b.startswith('terraintool:') or not b.endswith('_branch'):continue
                under=blocks[j-256] if j>=256 else lower[j-256]
                if under.endswith(('_layer',':dirt',':grass_block',':podzol')):roots.append(pos)
                if not under.endswith(('_branch','_foliage','_log','air')): counts[under]+=1
print(counts.most_common(20))
if len(sys.argv)>2:
    import json,zipfile,random
    jar=zipfile.ZipFile(sys.argv[2])
    shapes=collections.defaultdict(list)
    for name in jar.namelist():
        if not name.startswith('tree_library/') or not name.endswith('.json'):continue
        for v in json.loads(jar.read(name))['variants']:
            a=v['blocks']
            pts={(x,y,z):v['palette'][i].split('[')[0] for x,y,z,i in zip(*[a[j::4] for j in range(4)])}
            if (0,0,0) not in pts:continue
            shape=sorted(pts.items(),key=lambda p:(p[1].endswith('_foliage'),-p[0][1]))
            shapes[pts[0,0,0]].append((name,shape))
    def score(p):
        x,y,z=p
        best=0
        for name,shape in shapes[world[p]]:
            for dy in (0,1):
                for i in range(8):
                    hits=0
                    for j,((u,v,w),b) in enumerate(shape):
                        if i&1:u=-u
                        if i&2:w=-w
                        if i&4:u,w=w,u
                        if world.get((x+u,y+v+dy,z+w))==b:hits+=1
                        if j+1-hits>min(12,len(shape)*.11):break
                    best=max(best,hits/len(shape))
                    if best>=.9:return True
        return False
    sample=random.Random(1).sample(roots,min(100,len(roots)))
    print('Template overlap above 89%',sum(map(score,sample)),'of',len(sample))
