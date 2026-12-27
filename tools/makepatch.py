import sys,zlib,struct,hashlib
a=open(sys.argv[1],'rb').read(); b=open(sys.argv[2],'rb').read(); K=12
idx={}
for i in range(len(a)-K): idx.setdefault(a[i:i+K],i)
# segments: (offset into a, length); diff = b - a[offset..] (mostly zero)
segs=[]; off=0; start=0; j=0
def same(j,o,n=32):
    return sum(1 for t in range(j,min(j+n,len(b))) if 0<=t+o<len(a) and a[t+o]==b[t])
while j<len(b):
    if not(0<=j+off<len(a)) or a[j+off]!=b[j]:
        i=idx.get(b[j:j+K])
        if i is not None and i-j!=off and same(j,i-j)>same(j,off)+8:
            if j>start: segs.append((start,off,j-start))
            start=j; off=i-j
    j+=1
segs.append((start,off,j-start))
ctl=bytearray(); diff=bytearray()
for s,o,n in segs:
    ctl+=struct.pack('<ii',o,n)
    diff+=bytes((b[t]-(a[t+o] if 0<=t+o<len(a) else 0))&255 for t in range(s,s+n))
print("segments",len(segs),"nonzero",sum(1 for c in diff if c))
body=struct.pack('<i',len(segs))+bytes(ctl)+bytes(diff)
out=b'GKW1'+hashlib.sha256(a).digest()+hashlib.sha256(b).digest()+struct.pack('<i',len(b))+zlib.compress(body,9)
open(sys.argv[3],'wb').write(out); print("patch bytes",len(out))
