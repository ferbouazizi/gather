"""Builds the silent demonstration video (French captions) and docs/VIDEO-SCRIPT.md from segments.py.
   pip install imageio-ffmpeg pygments pillow
   python build.py CLIPS_FOLDER OUTPUT.mp4 [segment ids to build again]
The clips are real recordings of the emulator; the code is read from the project files."""
import os, re, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import imageio_ffmpeg
from PIL import Image, ImageDraw, ImageFont
from pygments.lexers import JavaLexer, PhpLexer, SqlLexer, XmlLexer
from pygments.token import Token
from segments import SEGMENTS, seconds

ROOT = Path(__file__).resolve().parents[2]
FF = imageio_ffmpeg.get_ffmpeg_exe()
W, H = 1920, 1080
BLUE, INK, MUTED, PALE = '#3457F4', '#101328', '#5B6079', '#EEF1FE'
TESTS = dict(php=135, unit=13, emu=17)
COLORS = [(Token.Comment, '#5F6B7A'), (Token.Keyword, '#8A2BB8'), (Token.Literal.String, '#0A6B3B'), (Token.Literal.Number, '#B3470B'),
          (Token.Name.Function, '#1F4FD8'), (Token.Name.Tag, '#1F4FD8'), (Token.Name.Attribute, '#8A2BB8'), (Token.Name.Variable, '#A3371F')]


def font(size, bold=False):
    return ImageFont.truetype('C:/Windows/Fonts/' + ('segoeuib.ttf' if bold else 'segoeui.ttf'), size)


def mono(size):
    return ImageFont.truetype('C:/Windows/Fonts/consola.ttf', size)


def wrap(text, f, width):
    lines, line = [], ''
    for word in text.split():
        if f.getlength((line + ' ' + word).strip()) > width:
            lines.append(line)
            line = word
        else:
            line = (line + ' ' + word).strip()
    return lines + [line]


def excerpt(file, pattern, count):
    lines = (ROOT / file).read_text(encoding='utf-8').splitlines()
    first = next((i for i, l in enumerate(lines) if pattern in l), None)
    if first is None:
        raise SystemExit(f'{pattern!r} is not in {file}')
    return first + 1, lines[first:first + count]


def page(s, number):
    im = Image.new('RGB', (W, H), 'white')
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 14, H), fill=BLUE)
    d.text((70, 40), s['title'], font=font(50, True), fill=INK)
    d.text((1270 if 'clip' in s else W - 70, 58), f'GATHER   {number}/{len(SEGMENTS)}', font=font(26), fill=MUTED, anchor='ra')
    return im, d


def caption(im, text):
    d = ImageDraw.Draw(im)
    f = font(33)
    lines = wrap(text, f, 1060 if im.info.get('clip') else 1700)
    h = len(lines) * 44 + 32
    x2 = 1220 if im.info.get('clip') else W - 70
    d.rounded_rectangle((70, H - 40 - h, x2, H - 40), 16, fill=INK)
    for i, l in enumerate(lines):
        d.text((102, H - 40 - h + 14 + i * 44), l, font=f, fill='white')


def split_xml(line):
    pad = ' ' * (len(line) - len(line.lstrip()) + 8)
    rows, row = [], ''
    for part in re.split(r' (?=\S+=")', line):
        if row.strip() and len(row) + len(part) > 100:
            rows.append(row)
            row = pad + part
        else:
            row = row + ' ' + part if row else part
    return rows + [row]


def code_page(s, number, item):
    file, pattern, count, marks = item
    im, d = page(s, number)
    first, lines = excerpt(file, pattern, count)
    missing = [m for m in marks if not any(m in l for l in lines)]
    if missing:
        raise SystemExit(f'{file}: not in the excerpt: {missing}')
    indent = min(len(l) - len(l.lstrip()) for l in lines if l.strip())
    numbers, shown_lines = [], []
    for i, l in enumerate(lines):
        # XML lines are long: one is shown on several rows, cut between two attributes.
        rows = [l[indent:]] if len(l) < 110 else split_xml(l[indent:])
        numbers += [str(first + i)] + [''] * (len(rows) - 1)
        shown_lines += rows
    lines = shown_lines
    size = 34
    while size > 17 and (max(mono(size).getlength(l) for l in lines) > W - 270 or len(lines) * size * 1.42 > 680):
        size -= 1
    f, step = mono(size), int(size * 1.42)
    shown = file.replace('android/app/src/main/java/com/gather/app/', 'com/gather/app/').replace('android/app/src/main/', '')
    d.text((70, 118), f'{shown}   (ligne {first})', font=font(28, True), fill=BLUE)
    top = 175
    d.rounded_rectangle((70, top, W - 70, top + len(lines) * step + 36), 14, fill='#F7F8FC', outline='#DDE1EE', width=2)
    ext = Path(file).suffix
    lexer = {'.java': JavaLexer, '.xml': XmlLexer, '.sql': SqlLexer, '.php': PhpLexer}[ext](**({'startinline': True} if ext == '.php' else {}))
    y = top + 18
    for i, l in enumerate(lines):
        if any(m in l for m in marks):
            d.rectangle((74, y - 2, W - 74, y + step - 3), fill='#FFF0B8')
        d.text((140, y), numbers[i], font=f, fill='#8A90A6', anchor='ra')
        y += step
    x, y = 165, top + 18
    for token, text in lexer.get_tokens('\n'.join(lines)):
        color = next((c for t, c in COLORS if token in t), INK)
        for k, part in enumerate(text.split('\n')):
            if k:
                x, y = 165, y + step
            if y < top + 18 + len(lines) * step:
                d.text((x, y), part, font=f, fill=color)
                x += f.getlength(part)
    return im


def card_page(s):
    im = Image.new('RGB', (W, H), BLUE)
    d = ImageDraw.Draw(im)
    y = 190
    for i, l in enumerate(s['card']):
        l = l.format(**TESTS)
        f = font(84 if i == 0 else 40, i == 0)
        d.text((W // 2, y), l, font=f, fill='white', anchor='ma')
        y += 130 if i == 0 else 62 if l else 34
    return im


def sentences(s):
    return [x.strip() for x in re.split(r'(?<=[.!?])\s+', s['narration'].strip()) if x.strip()]


def ffmpeg(*args):
    r = subprocess.run([FF, '-y', '-hide_banner', '-loglevel', 'error', *map(str, args)], capture_output=True, text=True)
    if r.returncode:
        raise SystemExit(r.stderr)


def clip_seconds(file):
    t = subprocess.run([FF, '-hide_banner', '-i', file], capture_output=True, text=True).stderr
    h, m, sec = re.search(r'Duration: (\d+):(\d+):([\d.]+)', t).groups()
    return int(h) * 3600 + int(m) * 60 + float(sec)


ENCODE = ['-r', 30, '-c:v', 'libx264', '-preset', 'veryfast', '-crf', 22, '-pix_fmt', 'yuv420p', '-threads', 4]


def build(i, s, clips, work, really):
    length = seconds(s)
    out = work / f"{s['id']}.mp4"
    texts = sentences(s)
    weights = [len(t.split()) + 2 for t in texts]
    times = [length * w / sum(weights) for w in weights]
    if 'clip' in s:
        if len(s['cues']) != len(texts):
            raise SystemExit(f"{s['id']}: {len(texts)} sentences but {len(s['cues'])} cues")
        # A long action (typing in a form) is accelerated, at most 2.2 times. A short one waits on its last picture.
        times = [max(n, (b - a) / 2.2) for n, (a, b) in zip(times, s['cues'])]
        length = sum(times)
    steps, t = [], 0.0
    for text, n in zip(texts, times):
        steps.append((t, text))
        t += n
    if not really:
        return out, length
    if 'code' in s:
        bases = [code_page(s, i + 1, c) for c in s['code']]
    elif 'card' in s:
        bases = [card_page(s)]
    else:
        im, d = page(s, i + 1)
        y = 180
        for p in s['points']:
            d.ellipse((76, y + 17, 92, y + 33), fill=BLUE)
            for l in wrap(p, font(40), 1060):
                d.text((118, y), l, font=font(40), fill=INK)
                y += 56
            y += 22
        d.rounded_rectangle((1316, 34, 1316 + 468, 34 + 1012), 30, fill=INK)
        bases = [im]
        im.info['clip'] = True
    # One picture per sentence. The excerpts follow each other while the narration advances.
    listing = []
    for k, (start, text) in enumerate(steps):
        base = bases[min(len(bases) - 1, int(k * len(bases) / len(steps)))]
        im = base.copy()
        im.info.update(base.info)
        caption(im, text)
        png = work / f"{s['id']}-{k}.png"
        im.save(png)
        end = steps[k + 1][0] if k + 1 < len(steps) else length
        listing.append(f"file '{png.as_posix()}'\nduration {end - start:.3f}")
    listing.append(f"file '{png.as_posix()}'")
    txt = work / f"{s['id']}.txt"
    txt.write_text('\n'.join(listing), encoding='utf-8')
    still = ['-f', 'concat', '-safe', 0, '-i', txt]
    if 'clip' in s:
        parts, n = [], len(times)
        for k, ((a, b), wanted) in enumerate(zip(s['cues'], times)):
            speed = max(1.0, (b - a) / wanted)
            parts.append(f'[c{k}]trim={a}:{b},setpts=(PTS-STARTPTS)/{speed:.4f},fps=30,tpad=stop_mode=clone:stop_duration=60,'
                         f'trim=duration={wanted:.4f},setpts=PTS-STARTPTS[k{k}]')
        ffmpeg(*still, '-i', clips / (s['clip'] + '.mp4'), '-filter_complex',
               f"[0:v]fps=30[b];[1:v]fps=30,scale=450:1000,split={n}{''.join(f'[c{k}]' for k in range(n))};" + ';'.join(parts)
               + f";{''.join(f'[k{k}]' for k in range(n))}concat=n={n}:v=1[p];[b][p]overlay=1325:40",
               '-t', f'{length:.3f}', *ENCODE, out)
    else:
        ffmpeg(*still, '-vf', 'fps=30', '-t', f'{length:.3f}', *ENCODE, out)
    return out, length


def clock(t):
    return f'{int(t) // 60:02d}:{int(t) % 60:02d}'


def script(lengths):
    total = sum(lengths)
    rows, body, t = [], [], 0
    for i, (s, n) in enumerate(zip(SEGMENTS, lengths)):
        screen = ('Application : enregistrement « ' + s['clip'] + ' »' if 'clip' in s else 'Diapositive' if 'card' in s else 'Code source')
        rows.append(f"| {i + 1} | {clock(t)} | {clock(t + n)} | {s['title']} | {screen} |")
        body.append(f"## {i + 1}. {s['title']}  ({clock(t)} – {clock(t + n)})\n")
        for file, pattern, count, marks in s.get('code', []):
            first, lines = excerpt(file, pattern, count)
            body.append(f"À l'écran : `{file}`, lignes {first} à {first + len(lines) - 1}.\n")
        body.append('\n\n'.join(l.strip() for l in s['narration'].strip().splitlines()) + '\n')
        t += n
    text = f"""# Script de la vidéo : GATHER

Démonstration et explication du code. Durée : **{clock(total)}** (maximum autorisé : 15:00).
Les temps correspondent à `submission/video/GATHER-demo-sans-narration.mp4`. Cette vidéo est **muette** : la voix doit être ajoutée (voir [le guide](VIDEO-RECORDING-GUIDE.md)).
Ce fichier est produit par `scripts/video/build.py` : pour changer un texte, modifier `scripts/video/segments.py`.

## Plan minuté

| # | Début | Fin | Sujet | À l'écran |
|---|---|---|---|---|
""" + '\n'.join(rows) + '\n\n# Narration\n\n' + '\n'.join(body)
    (ROOT / 'docs' / 'VIDEO-SCRIPT.md').write_text(text, encoding='utf-8', newline='\n')


if __name__ == '__main__':
    clips, target, only = Path(sys.argv[1]).resolve(), Path(sys.argv[2]).resolve(), sys.argv[3:]
    work = clips / 'parts'
    work.mkdir(exist_ok=True)
    target.parent.mkdir(parents=True, exist_ok=True)
    with ThreadPoolExecutor(3) as pool:
        done = list(pool.map(lambda x: build(x[0], x[1], clips, work, not only or x[1]['id'] in only), enumerate(SEGMENTS)))
    script([n for _, n in done])
    parts = work / 'all.txt'
    parts.write_text('\n'.join(f"file '{o.as_posix()}'" for o, _ in done), encoding='utf-8')
    ffmpeg('-f', 'concat', '-safe', 0, '-i', parts, '-c', 'copy', '-movflags', '+faststart', target)
    print('Video:', clock(clip_seconds(target)), f'{target.stat().st_size / 1e6:.0f} MB')
