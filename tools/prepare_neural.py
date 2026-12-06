"""Repack the upstream, pinned MIT-licensed CNN weights without modifying them."""
import hashlib, json, math, pathlib, struct, urllib.request
REV="f85013127a75a5b1c49ade249caa46412309d03c"
URL="https://raw.githubusercontent.com/jeongukjae/korean-spacing-model/"+REV+"/"
FILES={
 "LICENSE":"dffe5fdd04c5e3c44b4effaa47f8796f556c876d",
 "docs/chars-4997":"f5bd67ddb96a5446dd9b0fee141abece789bcd2f",
 "docs/spacing-model-web/model.json":"6857ac5e9d014e2649ed04d1ef91c77dd0700adb",
 "docs/spacing-model-web/group1-shard1of1.bin":"a25f52f59f6e85394182b5518fc20f07ef00cfef"}
def load(path):
 with urllib.request.urlopen(URL+path,timeout=60) as response:
  b=response.read()
 assert hashlib.sha1(b"blob "+str(len(b)).encode()+b"\0"+b).hexdigest()==FILES[path],path
 return b
out=pathlib.Path("app/src/main/assets/neural")
out.mkdir(parents=True,exist_ok=True)
(out/"LICENSE.txt").write_bytes(load("LICENSE"))
(out/"vocab.txt").write_bytes(load("docs/chars-4997"))
model=json.loads(load("docs/spacing-model-web/model.json"))
raw=load("docs/spacing-model-web/group1-shard1of1.bin")
weights={};pos=0
for w in model["weightsManifest"][0]["weights"]:
 n=math.prod(w["shape"]);size=n*4
 assert w["dtype"] in ("int32","float32")
 weights[w["name"]]=(w["shape"],raw[pos:pos+size]);pos+=size
assert pos==len(raw)
prefix="StatefulPartitionedCall/spacing_model/"
def part(name,shape):
 actual,buf=weights[name];assert actual==shape,(name,actual,shape)
 return buf
with (out/"weights.bin").open("wb") as f:
 f.write(b"KNN1")
 f.write(part("unknown",[5000,48]))
 for i,k in enumerate(range(2,11)):
  filters=8 if i<3 else 16
  conv="conv1d"+("_"+str(i) if i else "")
  f.write(part(prefix+conv+"/conv1d/ExpandDims_1",[1,k,48,filters]))
  f.write(part("unknown_"+str(2*i+1),[filters]))
 f.write(part("unknown_18",[9,48]));f.write(part("unknown_19",[48]))
 f.write(part("unknown_20",[48,3]));f.write(part("unknown_21",[3]))
print("Verified and packed upstream CNN:",(out/"weights.bin").stat().st_size,"bytes")
