from pathlib import Path
from mutagen import File
import csv, re

root = Path(r'E:\Music\3_Malayalam\ALL_MAL_MIX')
out = root.parent / 'ALL_MAL_MIX_inventory.csv'
feel_re = re.compile(r'mood|booster|feel|happy|celebr|energy|dance|fun|hits?|super|mix|party|romantic|love|melody|evergreen', re.I)
sleep_re = re.compile(r'devot|bhajan|prayer|soph|slow|sad|classical|v[a]?l?d|sleep|lullaby|spiritu|nadan.*pattu', re.I)

rows=[]
for p in sorted(root.rglob('*')):
    if p.suffix.lower() not in {'.mp3','.m4a','.wav','.flac','.aac','.ogg','.wma'}:
        continue
    title=artist=album=''
    duration=''
    try:
        m=File(p,easy=True)
        if m:
            duration=round(m.info.length/60,2)
            if m.tags:
                title=(m.tags.get('title',[title])[0] or '')
                artist=(m.tags.get('artist',[artist])[0] or '')
                album=(m.tags.get('album',[album])[0] or '')
    except Exception:
        pass
    text=' '.join([p.name,title,artist,album])
    rows.append({'path':str(p),'filename':p.name,'title':title,'artist':artist,'album':album,'duration_min':duration,'feel_score':len(feel_re.findall(text)), 'sleep_score':len(sleep_re.findall(text))})

with out.open('w',newline='',encoding='utf-8-sig') as f:
    w=csv.DictWriter(f,fieldnames=rows[0].keys()); w.writeheader(); w.writerows(rows)
print(f'catalog={len(rows)} output={out}')
print('duration_min_sec? script sees',sum(1 for r in rows if r['duration_min']))
