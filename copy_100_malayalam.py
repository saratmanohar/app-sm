from pathlib import Path
import shutil, csv, re, difflib

src=Path(r'E:\Music\3_Malayalam\ALL_MAL_MIX')
dst=Path(r'E:\Music\3_Malayalam\100 MAL')
dst.mkdir(parents=True, exist_ok=True)

queries=[
'Kalippu Premam','Malare Premam','Ariyathe Ariyathe Ravanaprabhu','Marivillin Gopurangal Summer in Bethlehem','Oru Raajamalli Aniyathipraavu','Poomaaname Abraham Ozler','Muthuchippi Thattathin Marayathu','Swayamvara Chandrike Chronic Bachelor','Choolamadichu Karangi Nadakkum Summer in Bethlehem','Ethrayo Janmamayi Summer in Bethlehem','Onnuriyadan Kothiyayi','Tharapadham Muzic ID','Melle Melle Mukhapadam Oru Minnaaminunginte','Innale Njanoru Porinju Mariyam Jose','Mazha Paadum Sunday Holiday','Aalolam Love Action Drama','Ullasa Gaayike Adi Kapyare Koottamani','Chiriyo Chiri Action Hero Biju','Muthe Ponne Pinangalle Action Hero Biju','Jimikki Kammal Velipadinte Pusthakam','Pacha Paayal Super Sharanya','Vidhumukhiye Mandakini','Edukka Kaashayi Minnal Murali','Minni Minni June','Pavizha Mazha Athiran','Oru Nokku Kaanuvaan','Koode Minnaminni','Mounam Chorum Neram Ohm Shanthi Oshaana','Alare Member Rameshan','Ponnushasennum Meghamalhar','Uyiril Thodum Kumbalangi Nights','Kaatum Luca','Olu Maniyarayile Ashokan','Thaniye Mizhikal Guppy','Ishtamalle Ishtamalle Chocolate','Maniyarayile Ashokan Unnimaya','Sundariye Vaa','Kanaanazhulla Oozham','Therirangum Mukhile Mazhathullikkilukkam','Udicha Chandirante Punjabi House','JILLAM JILLALA Honeybee','Lajjavathiye','Enthanithu Engottithu Jaya Jaya','Kaatti Tharaam Jaya Jaya','Kandittum Kaanatha Dhamaka','Pandithu Pande Happy Sardar','Thudakam Mangalyam Bangalore Days','Minnalvala Narivetta','Ee Kaattu Adam Joan','Mazha Njaan','Thankathoni Mazhavil Kavadi','Rab Rab Rab Mallu Singh','Jeevamshamayi Theevandi','Farewell Kunjeldho','Parayuvaan Ishq','Mazhavilladum Malayude Mukalil','Aval Varum Kakshi Amminippilla','Akashamayavale Vellam','Njanennum Kinavu Aadya Rathri','Innale Njanoru','Aha Manoranjini','Maaya Kondu Chathur Mukham','Pattum Chutti Rajadhi Raja','La La Laletta','Pranayakadha Paadivannu','Raavin Nilakaayal','Santhami Rathri Johny Walker','Thazhathe Mallika Poo Malar Kavil','Unarumee Gaanam Moonnam Pakkam','Omana Komala Oru Indian Pranayakadha','Sreeraagamo Pavithram','Ponnaambal Harikrishnans','Manikuyile Valkannadi','Kukku Kukku Valkannadi','Mizhiyariyaathe','Manpaatha Mili','Ithramel Manamulla Mazha','Tharalitha Raavil Sooryamaanasam','Gange Thudiyil Vadakkumnathan','Pookkaalam Vannu Godfather','Niranaazhi Ponnil Valyettan','Kanda Kanda Valiyaperunnal','Mangalangalarulum','Oru Pattin Kattil Dubai','Ravereyaay Rock N Roll','Oru Dinam Big Brother','Megharagam Kakkakkuyil','Doore Mamarakombil Varnapakittu','Ennomal Nidhiyalle Kaaval','Aavani Ponnoonjal','Tharapadham Chethoharam Anaswaram','Sare Sare Sambare Thilakkam','Devadoothar Paadi Nna Thaan Case Kodu','Dingiri Dingiri Pattalam','Kilichundan Romeo','Varamanjalaadiya Pranayavarnangal','Niranaazhi Ponnil','Aalilayum','Etho Saayaana','Paalnilavinum Oru Nombaram'
]

files=[p for p in src.iterdir() if p.is_file() and p.suffix.lower()=='.mp3']

def norm(s):
    s=re.sub(r'[_\[\]()\-]',' ',s.lower())
    s=re.sub(r'[^a-z0-9\u0900-\u097f ]',' ',s)
    s=re.sub(r'\s+',' ',s).strip()
    return s

used=set(); copied=[]; missing=[]
for q in queries:
    nq=norm(q)
    candidates=[]
    for p in files:
        if p in used: continue
        np=norm(p.stem)
        score=difflib.SequenceMatcher(None,nq,np).ratio()
        for word in nq.split():
            if len(word)>=5 and word in np: score+=0.055
        candidates.append((score,p))
    if not candidates: missing.append(q); continue
    score,p=max(candidates,key=lambda x:x[0])
    if score < 0.26:
        missing.append(q); continue
    out=dst/p.name
    counter=1
    while out.exists() or out in used:
        out=dst/f'{p.stem}_{counter}{p.suffix}'
        counter+=1
    shutil.copy2(p,out)
    used.add(p); copied.append((q,out.name,round(score,3)))

print(f'copied={len(copied)} missing={len(missing)} destination={dst}')
print('missing queries:')
print('\n'.join(missing))
