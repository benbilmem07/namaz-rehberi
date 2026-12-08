#!/usr/bin/env python3
"""Tanzil Kur'an metni (Uthmani minimal) + Tanzil Diyanet Türkçe meali -> www/quran/NNN.js

Kullanım:
  python3 tools/build_quran.py <quran-uthmani-min.txt> <tr.diyanet.txt>

Girdi biçimi (Tanzil "text" biçimi): satır başına bir ayet, '#' ile başlayan satırlar lisans/başlık.
Tanzil bu biçimde her surenin ilk ayetinin başına besmeleyi ekler (Fâtiha 1:1 ve Tevbe hariç);
uygulama besmeleyi ayrı gösterdiği için bu önek yalnızca burada ayıklanır, metin başka hiçbir şekilde değiştirilmez.
"""
import json, re, sys, os

AYET_SAYILARI=[7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6]
assert len(AYET_SAYILARI)==114 and sum(AYET_SAYILARI)==6236

def oku(yol):
    ust=[];satir=[]
    with open(yol,encoding='utf-8') as f:
        for l in f:
            l=l.rstrip('\r\n')
            if l.startswith('#'): ust.append(l)
            elif l.strip(): satir.append(l.strip())
    return ust,satir

def main(ar_yol,tr_yol,cikis):
    ust_ar,ar=oku(ar_yol);ust_tr,tr=oku(tr_yol)
    if len(ar)!=6236 or len(tr)!=6236:
        sys.exit(f'Ayet sayısı hatalı: Arapça {len(ar)}, meal {len(tr)} (6236 olmalı)')
    besmele=ar[0]  # 1:1 besmelenin kendisi
    bes_tr=None
    i=0;os.makedirs(cikis,exist_ok=True)
    notice='\n'.join(ust_ar).strip()+'\n\n'+'\n'.join(ust_tr).strip()
    notice=notice.replace('*/','* /')
    ozet=[]
    for s,n in enumerate(AYET_SAYILARI,1):
        a=ar[i:i+n];t=tr[i:i+n];i+=n
        if s not in (1,9):
            if not a[0].startswith(besmele+' '): sys.exit(f'{s}. surede besmele öneki bulunamadı')
            a[0]=a[0][len(besmele)+1:]
        elif a[0].startswith(besmele+' ') and s==9:
            sys.exit('Tevbe için beklenmeyen besmele')
        # Diyanet meali bazı yerlerde birkaç ayeti tek cümlede veriyor; Tanzil aynı metni her ayet satırında tekrarlıyor.
        # Yinelenen metin yalnızca bloğun ilk ayetinde tutulur, diğerleri '' olur (arayüz ayetleri blok olarak gösterir).
        veri=[];onceki=None
        for x,y in zip(a,t):
            veri.append([x,'' if y==onceki else y]);onceki=y
        with open(os.path.join(cikis,f'{s:03d}.js'),'w',encoding='utf-8') as f:
            f.write('/*\n'+notice+'\n*/\n(window.QURAN=window.QURAN||{})['+str(s)+']='+json.dumps(veri,ensure_ascii=False,separators=(',',':'))+';\n')
        ozet.append((s,n))
    with open(os.path.join(cikis,'besmele.js'),'w',encoding='utf-8') as f:
        f.write('/* Besmele: Tanzil 1:1 */\nwindow.QURAN_BESMELE='+json.dumps(besmele,ensure_ascii=False)+';\n')
    print('Tamam:',len(ozet),'sure,',sum(n for _,n in ozet),'ayet ->',cikis)

if __name__=='__main__':
    if len(sys.argv)<3: sys.exit(__doc__)
    main(sys.argv[1],sys.argv[2],sys.argv[3] if len(sys.argv)>3 else os.path.join(os.path.dirname(__file__),'..','www','quran'))
