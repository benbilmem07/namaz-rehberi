#!/usr/bin/env python3
"""tools/meal_kfc.json içindeki Türkçe meali www/quran/NNN.js dosyalarına ekler.

Kaynak: "Kur'ân-ı Kerîm ve Türkçe Açıklamalı Meâli", Kral Fehd Mushaf-ı Şerif Basım Kurumu (Medine).
Basımda "Ücretsiz dağıtılır" notu vardır. Kitaptaki açıklama notları (parantez içi ayrı paragraflar) alınmamıştır.
Metin taranmış PDF'ten OCR ile okunmuştur; ayrıntı için docs/privacy.html ve uygulamadaki Kaynaklar bölümüne bakın.

Biçim: her ayet [arapça, meal, grup]  grup=0 normal; negatif (-N) = bu meal N. ayete kadar ortak;
pozitif (P) = bu ayetin meali P. ayetteki ortak mealdedir.
Kullanım: python3 tools/add_meal.py [tools/meal_kfc.json] [www/quran]
"""
import json,re,sys,os,glob
here=os.path.dirname(os.path.abspath(__file__))
mp=sys.argv[1] if len(sys.argv)>1 else os.path.join(here,'meal_kfc.json')
qd=sys.argv[2] if len(sys.argv)>2 else os.path.join(here,'..','www','quran')
M=json.load(open(mp,encoding='utf-8'))
n=0
for s in range(1,115):
    f=os.path.join(qd,f'{s:03d}.js');t=open(f,encoding='utf-8').read()
    m=re.search(r'^(.*?\(window\.QURAN=window\.QURAN\|\|\{\}\)\['+str(s)+r'\]=)(\[.*\]);\s*$',t,re.S)
    if not m: sys.exit(f'{f}: biçim tanınmadı')
    arr=json.loads(m.group(2));mm=M[str(s)]
    if len(arr)!=len(mm): sys.exit(f'{s}: ayet sayısı uyuşmuyor {len(arr)} != {len(mm)}')
    out=[[a[0],mm[i][0],mm[i][1]] for i,a in enumerate(arr)]
    n+=len(out)
    open(f,'w',encoding='utf-8').write(m.group(1)+json.dumps(out,ensure_ascii=False,separators=(',',':'))+';\n')
print('Tamam',n,'ayet')
