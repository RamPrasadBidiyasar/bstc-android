"""Packs the BSTC questions into app/src/main/assets: bank.tsv and pics/*.png.

Reads, from the BSTC folder: Questions/{mental,rajasthan,teaching,hindi,english}.json (practice),
Questions/official_2026.json and Questions/past_papers.json (papers of earlier years, past_papers.json being written by
Tools/past_build.py there) and Mocks/mock_NN.json.

bank.tsv has one line per question, 17 tab-separated fields in this order:
id, set, paper, q_no, subject_code, topic, format, question, picture, statements, table, options, option_pictures,
answer_index, answer_text, explanation, pyq
Lists are joined with U+001F, table rows with U+001E (cells U+001F). Inside text, a tab becomes U+001D and a newline
becomes the two characters backslash-n. All text is NFC-normalised. A past-paper question that is not counted has the
answer index -1.

Pictures are drawn at twice their dp size. SVG pictures need Google Chrome; all of them need Pillow.
Run: <venv>/bin/python tools/pack_bank.py [--no-pics]
"""
import json
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import unicodedata

HERE = pathlib.Path(__file__).resolve().parent
SRC = pathlib.Path('/Users/B0296099/Documents/Learning/BSTC')
ASSETS = HERE.parent / 'app/src/main/assets'
CHROME = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
US, RS = '\u001f', '\u001e'

# subject code -> (practice file, part letter in targets.json)
SUBJECTS = {'mental': ('mental', 'A'), 'raj': ('rajasthan', 'B'), 'teach': ('teaching', 'C'),
            'eng': ('english', 'D1'), 'hindi': ('hindi', 'D2')}
# paper in the question files -> its number in the app, which is a key of saved progress: never renumber, only add
PAST_PAPERS = {'2026-s1': 201, '2026-s2': 202, '2025-s1': 203, '2025-s2': 204, '2024': 205, '2018': 206,
               '2021': 207, '2019': 208, '2020': 209, '2017': 210, '2016': 211}
# tags used only by the official papers -> practice topic
SAME_TOPIC = {'cs': 'co'}
# topics whose direct questions also become revision flashcards (question on the front, answer on the back)
CARD_TOPICS = {'hindi': {'ek', 'vl', 'mh', 'lk', 'sn', 'sm'}, 'eng': {'vo', 'ow'}}
NOT_A_CARD = re.compile(r'निम्न|इनमें|कथन|विकल्प|सही है|क्रम|सुमेल|युग्म|शुद्ध|उदाहरण|कौन-सा शब्द|नहीं|which of|choose|following|fill|word|\.{4}|__', re.I)

GROUP_NOTE = re.compile(r'\s*\(समूह \d+\)')      # only told similar picture questions apart while they were written
PIC = re.compile(r'\[\[pic:([^\]]+)\]\]')
ASKS = re.compile(r'(कौन|क्या|कितन|किस|कहाँ|कैसे|Choose|Which|What|Who|Why|When|How|Where|According|The passage|The word|The writer|In the passage).*[?-]\s*$')
NEGATIVE = re.compile(r'(कौन|किस)[^।]*(नहीं है|असत्य|ग़लत|गलत)[^।]*[?-]\s*$|\bNOT\b')


def nfc(s):
    return unicodedata.normalize('NFC', s)


def clean(s):
    s = nfc('' if s is None else str(s))
    return s.replace('\t', '\u001d').replace('\r', '').replace('\n', '\\n').replace(US, ' ').replace(RS, ' ')


def split_marks(line, marks):
    """'(अ) x (ब) y' -> ['(अ) x', '(ब) y'] for the given marks; [line] when it holds fewer than two of them."""
    parts = re.split(r'\s+(?=\((?:%s)\)\s)' % '|'.join(marks), line)
    return parts if len(parts) > 1 else [line]


def match_table(lines):
    """Rows of a two-column matching question with a header row, or None when the lines are not one."""
    head = re.search(r'\(([^()]+?) और ([^()]+)\)\s*[:-]?\s*$', lines[0])
    header = [head.group(1), head.group(2)] if head else ['स्तंभ-क', 'स्तंभ-ख']
    if len(lines) == 3:
        left = split_marks(lines[1], 'अबसद')
        right = split_marks(lines[2], '1234')
        if len(left) == len(right) == 4:
            return [header] + [list(r) for r in zip(left, right)]
    rows = [re.fullmatch(r'(\(\d\) .+?)\s+(\((?:[अबसद]|[ivx]+)\) .+)', x) for x in lines[1:]]
    if len(rows) > 2 and all(rows):
        return [header] + [[r.group(1), r.group(2)] for r in rows]
    return None


def layout(text, topic):
    """(question, statements, table): a multi-line question becomes its asking line plus the lines shown in a box."""
    lines = [x.strip() for x in text.split('\n') if x.strip()]
    if len(lines) == 1:
        return lines[0], [], []
    table = match_table(lines)
    if table:
        return re.sub(r'\s*-\s*स्तंभ-क.*$', ':', lines[0]), [], table
    if topic == 'rc' or ASKS.search(lines[-1]) and '__' not in lines[-1] and topic not in ('nr', 'te', 'ks'):
        question, rest = lines[-1], lines[:-1]
        rest[0] = re.sub(r'^Read the passage[^:]*:\s*', '', rest[0])
        if re.match(r'Read the (following |given )?passage', rest[0]):
            rest = rest[1:]
    elif all(x.startswith('कथन') for x in lines):
        question, rest = 'दोनों कथन पढ़कर सही विकल्प चुनिए:', lines
    else:
        question, rest = lines[0], lines[1:]
    statements = []
    for line in rest:
        for part in split_marks(line, ('I', 'II', 'III', 'IV')):
            statements += re.split(r'\s+(?=II{1,2}\.\s)', part)
    return question, statements, []


def format_of(q, code, question, statements, table, pictured):
    if pictured:
        return 'picture'
    if table:
        return 'match'
    if len(statements) > 1 and re.search(r'कथन|निष्कर्ष|धारणा|तर्क|कार्रवाई', question + statements[0]):
        return 'statements'
    if q.get('kind') == 'N' or ('kind' not in q and NEGATIVE.search(question)):
        return 'exception'
    if q.get('kind') == 'S' and code == 'teach':
        return 'situation'
    return 'single'


def row(q, code, topics, group, paper, number, answer, explanation, pyq):
    pics = PIC.findall(q['q'])
    if len(pics) > 1:
        raise ValueError(q['id'] + ': more than one picture in the question')
    question, statements, table = layout(GROUP_NOTE.sub('', PIC.sub('', q['q'])), q['topic'])
    option_pics = [m.group(1) if m else '' for m in (PIC.fullmatch(o) for o in q['o'])]
    if any(option_pics) and not all(option_pics):
        raise ValueError(q['id'] + ': some options are pictures and some are not')
    options = ['(चित्र)'] * 4 if option_pics[0] else q['o']
    fmt = format_of(q, code, question, statements, table, bool(pics or option_pics[0]))
    topic = topics[SAME_TOPIC.get(q['topic'], q['topic'])]
    return [q['id'], group, paper, number, code, topic, fmt, question, pics[0] if pics else '', statements, table,
            options, option_pics if option_pics[0] else [], answer, '', explanation, 1 if pyq else 0]


def is_card(q, code):
    wanted = CARD_TOPICS.get(code)
    if code != 'raj' and (wanted is None or q['topic'] not in wanted):
        return False
    return (q['kind'] == 'D' and '\n' not in q['q'] and '[[' not in q['q'] and len(q['q']) <= 120
            and re.search(r'[?-]\s*$', q['q']) and not NOT_A_CARD.search(q['q']))


def cards(practice, topics_of):
    """Flashcards, taking one from every topic in turn so that a day's cards are mixed."""
    piles = {}
    for code, qs in practice.items():
        for q in qs:
            if is_card(q, code):
                piles.setdefault((code, q['topic']), []).append(q)
    out, k = [], 0
    while any(len(p) > k for p in piles.values()):
        for (code, topic), pile in piles.items():
            if len(pile) > k:
                q = pile[k]
                out.append(['card-' + q['id'], 'cards', 0, 0, code, topics_of[code][topic], 'short_answer', q['q'],
                            '', [], [], [], [], -1, q['o'][q['a']], q['x'], 0])
        k += 1
    return out


def packed(fields):
    out = []
    for f in fields:
        if isinstance(f, list) and f and isinstance(f[0], list):
            out.append(RS.join(US.join(clean(c) for c in r) for r in f))
        elif isinstance(f, list):
            out.append(US.join(clean(x) for x in f))
        else:
            out.append(clean(f))
    return '\t'.join(out)


def problems(rows):
    """What would make the app show or mark a question wrongly."""
    out, seen = [], set()
    for r in rows:
        if r[0] in seen:
            out.append((r[0], 'repeated id'))
        seen.add(r[0])
        if r[6] == 'short_answer':
            continue
        if len(r[11]) != 4 or not all(o.strip() for o in r[11]):
            out.append((r[0], 'needs 4 filled options'))
        if r[13] not in (0, 1, 2, 3) and not (r[1] == 'past_paper' and r[13] == -1):
            out.append((r[0], 'no answer'))
        if not r[15]:
            out.append((r[0], 'no explanation'))
        if '\n' in r[7] or '[[' in ''.join([r[7]] + r[9] + r[11]):
            out.append((r[0], 'markup left in the text'))
    return out


def draw_svgs(files, folder):
    """Draws the SVG files at 2 px per dp with one Chrome page per 60 pictures, then cuts the page up."""
    from PIL import Image
    files = sorted(files.items())
    for start in range(0, len(files), 60):
        y, body, boxes = 0, [], []
        for name, path in files[start:start + 60]:
            svg = path.read_text(encoding='utf-8')
            w, h = (float(v) for v in re.search(r'viewBox="0 0 ([\d.]+) ([\d.]+)"', svg).groups())
            w, h = round(w), round(h)
            body.append(f'<img src="{path.as_uri()}" style="position:absolute;left:0;top:{y}px;width:{w}px;height:{h}px">')
            boxes.append((name, y, w, h))
            y += h
        with tempfile.TemporaryDirectory() as tmp:
            page, shot = pathlib.Path(tmp, 'p.html'), pathlib.Path(tmp, 'p.png')
            page.write_text('<html><body style="margin:0;background:#fff">' + ''.join(body), encoding='utf-8')
            subprocess.run([CHROME, '--headless', '--disable-gpu', '--hide-scrollbars', '--allow-file-access-from-files',
                            '--force-device-scale-factor=2', f'--window-size=800,{y}', f'--screenshot={shot}', page.as_uri()],
                           check=True, stderr=subprocess.DEVNULL)
            sheet = Image.open(shot).convert('RGB')
            if sheet.height < y * 2:
                raise RuntimeError(f'Chrome drew {sheet.height} px of {y * 2}')
            for name, top, w, h in boxes:
                save(sheet.crop((0, top * 2, w * 2, (top + h) * 2)), folder / (name + '.png'))


def save(image, path):
    image.quantize(32).save(path, optimize=True)


def draw_pictures(names):
    from PIL import Image
    folder = ASSETS / 'pics'
    if folder.exists():
        shutil.rmtree(folder)
    folder.mkdir(parents=True)
    svgs = {}
    for name in names:
        crops = [p for p in (SRC / 'Questions/official_pics' / (name + '.png'), SRC / 'Questions/past/pics' / (name + '.png'))
                 if p.exists()]
        if crops:
            crop = crops[0]
            image = Image.open(crop).convert('RGB')     # 5 px per point; the app shows 1.5 dp per point
            save(image.resize((round(image.width * .6), round(image.height * .6)), Image.LANCZOS), folder / (name + '.png'))
            continue
        found = [p for p in (SRC / 'Questions/mental/pics' / (name + '.svg'), SRC / 'Mocks/pics' / (name + '.svg')) if p.exists()]
        if not found:
            raise FileNotFoundError('picture ' + name)
        svgs[name] = found[0]
    draw_svgs(svgs, folder)
    print(len(names), 'pictures,', sum(p.stat().st_size for p in folder.iterdir()) // 1024, 'KB')


def main():
    targets = json.loads((SRC / 'Tools/targets.json').read_text(encoding='utf-8'))
    topics_of = {code: {k.split('.')[1]: nfc(v['name']) for k, v in targets.items() if k.split('.')[0] == part}
                 for code, (_, part) in SUBJECTS.items()}
    code_of = {part: code for code, (_, part) in SUBJECTS.items()}
    practice = {code: json.loads((SRC / f'Questions/{name}.json').read_text(encoding='utf-8'))
                for code, (name, _) in SUBJECTS.items()}
    rows = []
    for code, qs in practice.items():
        order = list(topics_of[code])
        qs.sort(key=lambda q: order.index(q['topic']))      # topics appear in the order of targets.json
        rows += [row(q, code, topics_of[code], 'practice', 0, 0, q['a'], q['x'], False) for q in qs]
    past = [q for name in ('official_2026', 'past_papers')
            for q in json.loads((SRC / f'Questions/{name}.json').read_text(encoding='utf-8'))]
    for q in past:
        code = q.get('subject') or part_of(q['n'])
        answer = 'ABCD'.index(q['answer']) if q['answer'] in 'ABCD' else -1     # -1: dropped, not counted
        rows.append(row(q, code, topics_of[code], 'past_paper', PAST_PAPERS[q['paper']], q['n'], answer, q.get('x', ''), True))
    for path in sorted((SRC / 'Mocks').glob('mock_*.json')):
        paper = int(path.stem[-2:])
        for q in json.loads(path.read_text(encoding='utf-8'))['questions']:
            code = code_of[q['part']]
            rows.append(row(q, code, topics_of[code], 'mock_paper', paper, q['n'], q['a'], q['x'], False))
    deck = cards(practice, topics_of)
    rows += deck
    bad = problems(rows)
    for i, why in bad[:20]:
        print(f'{i}: {why}')
    if bad:
        sys.exit(f'{len(bad)} problems; fix them before packing')
    ASSETS.mkdir(parents=True, exist_ok=True)
    out = ASSETS / 'bank.tsv'
    out.write_text('\n'.join(packed(r) for r in rows) + '\n', encoding='utf-8')
    print(f'{len(rows)} rows ({len(deck)} flashcards) -> {out} ({out.stat().st_size // 1024} KB)')
    if '--no-pics' not in sys.argv:
        draw_pictures(sorted({n for r in rows for n in [r[8]] + r[12] if n}))


def part_of(n):
    """Subject of question n in a complete paper: 50 + 50 + 50 + English 20 + Hindi 30."""
    return 'mental' if n <= 50 else 'raj' if n <= 100 else 'teach' if n <= 150 else 'eng' if n <= 170 else 'hindi'


if __name__ == '__main__':
    main()
