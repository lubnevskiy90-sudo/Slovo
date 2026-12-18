import os
import urllib.request as u, urllib.parse as p, json, re, html, time, pathlib, subprocess, tempfile
root=pathlib.Path(__file__).resolve().parents[1]/'src/main/assets/photos'; root.mkdir(parents=True,exist_ok=True)
headers={'User-Agent':'SlovoBelarusLandscapeBuilder/2.3 (https://github.com/lubnevskiy90-sudo/Slovo)'}
def get(url):
 for i in range(2):
  try:
   with u.urlopen(u.Request(url,headers=headers),timeout=12) as r: return r.read()
  except Exception:
   if i==1: raise
   time.sleep(3*(i+1))
def api(**kw): return json.loads(get('https://commons.wikimedia.org/w/api.php?'+p.urlencode(dict(action='query',format='json',formatversion=2,**kw))))
def clean(s): return html.unescape(re.sub('<[^>]+>','',s)).strip()
credits=[]; used=set()
for season in ('Winter','Spring','Summer','Autumn'):
 n=0
 # Restrict to seasonal Belarus categories and nature-related filenames/descriptions.
 for query in [f'incategory:"{season} in Belarus"', f'"Belarus" "{season}" landscape', f'"Беларусь" "{dict(Winter="зима",Spring="весна",Summer="лето",Autumn="осень")[season]}" пейзаж']:
  try:
   data=api(generator='search',gsrsearch=query,gsrnamespace=6,gsrlimit=50,prop='imageinfo',iiprop='url|size|mime|extmetadata',iiurlwidth=960)
  except Exception as e:
   print(f'{season}: search unavailable: {e}',flush=True); continue
  for page in data.get('query',{}).get('pages',[]):
   title=page['title']; info=page.get('imageinfo',[{}])[0]; m=info.get('extmetadata',{})
   val=lambda k: clean(m.get(k,{}).get('value',''))
   desc=(title+' '+val('ImageDescription')).lower()
   if title in used or info.get('mime')!='image/jpeg' or info.get('width',0)<700 or info.get('width',0)<info.get('height',0): continue
   if not re.search(r'landscape|forest|river|lake|field|nature|countryside|snow|пейзаж|лес|рек[аиу]|озер|озёр|поле|снег|краявід|возера|рака|пушча|pushcha|сад|ручей|неман|дрыса',desc): continue
   if re.search(r'church|monument|festival|portrait|railway|церковь|памятник|фестиваль|вокзал|станция|портрет',desc): continue
   lic=val('LicenseShortName'); author=val('Artist'); link=val('LicenseUrl')
   if not re.fullmatch(r'CC BY(?:-SA)? [234]\.0',lic) or not author or not link: continue
   if val('Restrictions').lower() not in ('','none','no','false','no restrictions'): continue
   try:
    with tempfile.TemporaryDirectory() as d:
     src=pathlib.Path(d)/'source.jpg'; src.write_bytes(get(info.get('thumburl') or info['url']))
     dest=root/f'{season.lower()}_{n:02}.webp'
     subprocess.run(['convert',str(src),'-auto-orient','-resize','960x960>','-strip','-quality','78',str(dest)],check=True)
   except Exception as e: print(title,e); continue
   used.add(title); n+=1; credits.append(f'{dest.name}: {title}\n{author} — {lic}\n{info["descriptionurl"]}\n{link}\nПамер зменшаны / WebP; магчымыя абразанне і зацямненне.'); print(season,n,title,flush=True)
   time.sleep(1)
   if n==5: break
  if n==5: break
 if n<5: print(f'WARNING: {season}: {n}/5 photographs; illustrations used if none',flush=True)
(root/'credits.txt').write_text('\n\n'.join(credits) or 'Фотаздымкі недаступныя. Выкарыстоўваюцца ілюстрацыі.',encoding='utf-8')
