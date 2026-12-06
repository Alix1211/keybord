"""Build the R09 Korean Basic Dictionary derivative; no Kengdic fallback."""
import io, json, pathlib, re, sqlite3, tarfile, urllib.request
REV="01516acf2c5c9796e3ccfe2b89b1d75a7536b5a1"
URL="https://codeload.github.com/basickorean/basickorean-vocab/tar.gz/"+REV
OUT=pathlib.Path("app/src/main/assets/dictionary");OUT.mkdir(parents=True,exist_ok=True)
# Separate source-derived dictionary and original priority overrides.
pairs={}
def add(ko,en,rank):
 ko=ko.strip();en=en.strip().lower()
 if not re.fullmatch(r"[가-힣]+(?: [가-힣]+){0,5}",ko) or len(ko)>40:return
 if not re.fullmatch(r"[a-z][a-z0-9 '\-]*",en) or len(en)>65:return
 k=(ko,en);pairs[k]=min(pairs.get(k,1000000),rank)
with urllib.request.urlopen(URL,timeout=180) as r, tarfile.open(fileobj=r,mode="r|gz") as tar:
 for member in tar:
  if not member.isfile():continue
  path=member.name.split("/",1)[-1]
  if not path.startswith("shards/tr/en/") or not path.endswith(".json"):continue
  data=json.load(tar.extractfile(member))
  for ko,homographs in data.items():
   for hi,senses in enumerate(homographs):
    for si,sense in enumerate(senses):
     if not isinstance(sense,list) or not sense or not isinstance(sense[0],str):continue
     for ai,term in enumerate(re.split(r"[;,]\s*",sense[0])):
      add(ko,term,hi*100+si*10+ai)
assert len(pairs)>30000,("source pair count",len(pairs))
source_count=len(pairs)
# These are independently authored common/technical/colloquial defaults, not guesses from definitions.
preferred="""상품기획|product planning
제품개발|product development
시장조사|market research
냉장고|refrigerator
냉동고|freezer
전자담배|e-cigarette
전자 담배|e-cigarette
자지|penis
보지|pussy
외음부|vulva
질|vagina
보존|preservation
사과|apple
책|book
휴대폰|mobile phone
스마트폰|smartphone
노트북|laptop
컴퓨터|computer
마우스|mouse
키보드|keyboard
디자인|design
업데이트|update
브랜드|brand
완구|toy
유통|distribution
도매|wholesale
소매|retail
재고|inventory
납기|delivery date
거래처|business partner
매출|sales
원가|cost
견적|quotation
보고서|report
회의|meeting
마케팅|marketing
인공지능|artificial intelligence
오타|typo
번역|translation
배터리|battery
충전기|charger
에어컨|air conditioner
세탁기|washing machine
선풍기|fan
전자레인지|microwave
진공청소기|vacuum cleaner
식기세척기|dishwasher
정수기|water purifier
욕실|bathroom
화장실|restroom
개발|development
비밀번호|password
이메일|email
여권|passport
항공권|flight ticket
신용카드|credit card
법인카드|corporate credit card
영수증|receipt
예약|reservation
공항|airport
택시|taxi
숙소|accommodation
호텔|hotel
안녕하세요|hello
감사합니다|thank you
고맙습니다|thank you
죄송합니다|sorry
꺼져|get lost
씨발|fuck
개새끼|asshole
좆|dick
섹스|sex
콘돔|condom
임신|pregnancy
아기띠|baby carrier
유모차|stroller
카시트|car seat
기저귀|diaper
수면|sleep
통기성|breathability
신생아|newborn
도매가|wholesale price
소비자가|retail price
할인율|discount rate
인플루언서|influencer
온라인|online
오프라인|offline
웹사이트|website
앱|app
앱스토어|app store
깃허브|github
스크린샷|screenshot
해상도|resolution
투명도|opacity
배경|background
캐릭터|character
게임|game
개발자|developer
데이터베이스|database
프로그램|program
설정|settings
저장|save
삭제|delete
실행|run
수정|edit
복사|copy
붙여넣기|paste
되돌리기|undo"""
for line in preferred.splitlines():
 ko,en=line.split("|");add(ko,en,-100)
db=OUT/"words.db";db.unlink(missing_ok=True);c=sqlite3.connect(db)
c.execute("create table words(ko text not null,en text not null,rank integer not null,primary key(ko,en)) without rowid")
c.executemany("insert into words values(?,?,?)",[(ko,en,rank) for (ko,en),rank in pairs.items()])
c.execute("create index en_lookup on words(en collate nocase,rank)")
c.execute("create index ko_normalized on words(replace(ko,' ',''),rank)")
c.commit()
# Same ordering as Android lookup. No hand-added answers in independent source tests.
def lookup(word,reverse=False):
 if reverse:return c.execute("select ko from words where en=? collate nocase order by rank,length(ko),ko limit 1",(word,)).fetchone()
 return c.execute("select en from words where replace(ko,' ','')=? order by rank,case when ko=? then 0 else 1 end,en limit 1",(word.replace(" ",""),word)).fetchone()
# User-reported regressions and reverse examples.
regression={"상품기획":"product planning","냉장고":"refrigerator","냉동고":"freezer","전자담배":"e-cigarette","자지":"penis","보지":"pussy","보존":"preservation","이메일":"email"}
for ko,en in regression.items():
 got=lookup(ko);assert got==(en,),(ko,got,en);print("Regression:",ko,"=>",got[0])
# Independent source-only holdouts (not included in preferred overrides).
holdout={"코끼리":{"elephant"},"기차":{"train"},"학교":{"school"},"바나나":{"banana"},"도서관":{"library"},"수박":{"watermelon"},"연필":{"pencil"},"비행기":{"plane","airplane"},"자동차":{"car","automobile"},"우산":{"umbrella","parasol"},"병원":{"hospital","clinic"},"의자":{"chair","stool"}}
for ko,expected in holdout.items():
 assert all(rank>=0 for (k,e),rank in pairs.items() if k==ko),ko
 got=lookup(ko);assert got and got[0] in expected,(ko,got,expected);print("Independent:",ko,"=>",got[0])
for en,ko in {"refrigerator":"냉장고","freezer":"냉동고","penis":"자지","product planning":"상품기획"}.items():
 got=lookup(en,True);assert got==(ko,),(en,got,ko);print("Reverse:",en,"=>",got[0])
print("R09 dictionary:",source_count,"source pairs;",len(pairs),"total pairs;",len({k for k,e in pairs}),"Korean headwords;",db.stat().st_size,"bytes")
c.close()
(OUT/"SOURCE.txt").write_text("National Institute of Korean Language (국립국어원), Korean Basic Dictionary (한국어기초사전), https://krdict.korean.go.kr. Derived English gloss data via basickorean/basickorean-vocab: "+URL+"\nAdaptations: English gloss extraction, exact lookup indexing and separate original priority defaults. Distributed dictionary data under CC BY-SA 2.0 Korea. No Kengdic data in R09. Reproduction script: https://github.com/Alix1211/keybord/blob/main/tools/prepare_dictionary.py\n",encoding="utf-8")
(OUT/"LICENSE.txt").write_text("Creative Commons Attribution-ShareAlike 2.0 Korea (CC BY-SA 2.0 KR)\nhttps://creativecommons.org/licenses/by-sa/2.0/kr/legalcode\nhttps://creativecommons.org/licenses/by-sa/2.0/kr/deed.en\nSource attribution and changes: SOURCE.txt\n",encoding="utf-8")
