"""Distribution metadata shared by the Fabric and NeoForge packages."""
from pathlib import Path
import csv

VERSION = '0.2.1-dev.8'
LICENSE = 'All Rights Reserved (modpack exception, see LICENSE)'
NOTICES = ('FIELD-AUDIO.md', 'field-sources.json', 'FIRE-AUDIO.md', 'LICENSE', 'INSECT-CREDITS.txt', 'AUDIO-CREDITS.csv')

def verify_credits():
    effects = {f'{stem}{i}.ogg' for stem in ('wick','snap') for i in range(3)}
    effects.update(f'{stem}0.ogg' for stem in ('still','wind','embers','rain','patter','pondrain','stream','leaves'))
    effects.update(f'{stem}{i}.ogg' for stem in ('canopy','brook') for i in range(8))
    effects.update('creak0.ogg creak1.ogg rustle0.ogg rustle1.ogg drop0.ogg splash0.ogg'.split())
    sounds = {p.name for p in Path('assets/ambience/sounds').glob('*.ogg')}
    with open('AUDIO-CREDITS.csv',encoding='utf-8',newline='') as f:
        rows = list(csv.DictReader(f))
    names = {r['file'] for r in rows}
    if len(rows) != len(names) or names & effects or names | effects != sounds:
        raise ValueError('Missing, duplicate or unknown recording in AUDIO-CREDITS.csv')
    detail = Path('INSECT-CREDITS.txt').read_text(encoding='utf-8')
    for r in rows:
        if not all(r[k].strip() for k in ('credit','license','edits','source')):
            raise ValueError(r['file'])
        if not r['source'].startswith('https://') or r['source'] not in detail:
            raise ValueError(r['source'])
        if r['license'].startswith('CC') and not (
                r['license_url'].startswith('https://creativecommons.org/') and r['license_url'] in detail):
            raise ValueError(r['file'])
