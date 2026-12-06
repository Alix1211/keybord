import csv, hashlib, io, pathlib, re, sqlite3, urllib.request
REV="793de2369c9a98b944154eb4695d26854d2de59b"
URL="https://raw.githubusercontent.com/garfieldnate/kengdic/"+REV+"/kengdic.tsv"
with urllib.request.urlopen(URL,timeout=90) as r: raw=r.read()
assert hashlib.sha1(b"blob "+str(len(raw)).encode()+b"\0"+raw).hexdigest()=="6e8d3efac212305bb39f998e80d25f2acac803f3"
out=pathlib.Path("app/src/main/assets/dictionary");out.mkdir(parents=True,exist_ok=True)
(out/"SOURCE.txt").write_text("Kengdic, Joe Speigle and contributors. LGPL 2.0 or later per upstream README. Source: "+URL+"\nOriginal project: https://github.com/garfieldnate/kengdic\nLicense: https://www.gnu.org/licenses/old-licenses/lgpl-2.0.html\nModified format: filtered glosses, bidirectional SQLite index. Build script: tools/prepare_dictionary.py in KANE Keyboard repository.\n",encoding="utf-8")
with urllib.request.urlopen("https://raw.githubusercontent.com/spdx/license-list-data/main/text/LGPL-2.0-only.txt",timeout=60) as r: (out/"LICENSE.txt").write_bytes(r.read())
db=out/"words.db";db.unlink(missing_ok=True);c=sqlite3.connect(db)
c.execute("create table words(ko text not null,en text not null,rank integer not null,primary key(ko,en)) without rowid")
reader=csv.reader(io.StringIO(raw.decode("utf-8-sig")),delimiter="\t")
rows=[]
for row in reader:
 if len(row)<5:continue
 ko=row[1].strip();gloss=row[3].strip();level=row[4].strip()
 if not re.fullmatch(r"[가-힣]+(?: [가-힣]+){0,3}",ko) or len(ko)>28:continue
 for en in re.split(r"[;,]\s*",gloss):
  en=en.strip()
  if len(en)>55 or not re.fullmatch(r"[A-Za-z][A-Za-z '\-]*",en) or len(en)<2:continue
  rank={"A":0,"B":1,"C":2,"D":3}.get(level,4)
  rows.append((ko,en,rank))
# Explicit common and professional terms; independent additions.
extra=[("상품기획","product planning"),("상품기획","merchandising"),("제품개발","product development"),("디자인","design"),("안녕하세요","hello"),("사과","apple"),("감사합니다","thank you"),("시장조사","market research"),("브랜드","brand"),("유통","distribution"),("보고서","report"),("견적","quotation"),("회의","meeting"),("개발","development"),("완구","toy"),("수정","revision"),("거래처","business partner"),("납기","delivery date"),("매출","sales"),("원가","cost"),("도매","wholesale"),("재고","inventory"),("홍보","promotion"),("마케팅","marketing"),("키보드","keyboard"),("오타","typo"),("번역","translation")]
c.executemany("insert or replace into words values(?,?,?)",rows)
c.executemany("insert or replace into words values(?,?,?)",[(a,b,-1) for a,b in extra])
c.execute("create index en_lookup on words(en collate nocase,rank)")
c.commit()
n=c.execute("select count(*) from words").fetchone()[0];assert n>20000,n
assert c.execute("select 1 from words where ko='사과' and en='apple'").fetchone()
assert c.execute("select 1 from words where en='apple' collate nocase and ko='사과'").fetchone()
print("Bilingual dictionary:",n,"unique pairs,",db.stat().st_size,"bytes")
c.close()
