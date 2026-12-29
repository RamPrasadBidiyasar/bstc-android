#!/usr/bin/env python3
"""Packs the BSTC notes into app/src/main/assets/notes/.

Input: the five book folders in <BSTC>/Notes-Source, each with its built book HTML (one <section class="chapter"> per
chapter, then the quick reference), book.json (chapter descriptions), diagrams and fonts. Output:
  index.tsv             subjectCode, key, chapterNo, title, type, topics, description (one row per chapter;
                        the quick reference is chapter 0 with type "quick")
  book.css              the books' stylesheet followed by tools/notes_screen.css (phone-screen overrides)
  fonts/*.woff2         Noto Serif / Sans Devanagari, as used by the PDFs
  <code>/theme.css      the subject's colour theme (:root variables)
  <code>/NN.html        one chapter, NFC
  <code>/quick.html     the quick reference (त्वरित पुनरावृत्ति)
  <code>/diagrams/*.svg the chapters' diagrams in the subject's colours, without their embedded fonts
Topics come from tools/notes_topics.tsv.

Run: python3 tools/pack_notes.py
"""
import json
import pathlib
import re
import shutil
import sys
import unicodedata

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE.parent / 'app/src/main/assets/notes'
BSTC = pathlib.Path('/Users/B0296099/Documents/Learning/BSTC')
# subject code -> (book folder, part letter in targets.json)
BOOKS = {'mental': ('03-Mansik-Yogyata', 'A'), 'raj': ('02-Rajasthan-GK', 'B'), 'teach': ('01-Shikshan-Abhikshamta', 'C'),
         'hindi': ('04-Hindi', 'D2'), 'eng': ('05-English', 'D1')}
STYLE_BOOK = 'raj'     # every book shares this stylesheet; the teaching book was built with an older, shorter copy

SECTION = re.compile(r'<section class="chapter"[^>]*>(.*?)</section>', re.S)
THEME = re.compile(r':root\{--primary:[^}]*\}')
FONT_FACE = re.compile(r'@font-face\{[^}]*\}')
FONT_URL = re.compile(r"url\('[^']*/([^/']+\.woff2)'\)")
IMAGE = re.compile(r'<img src="([^"/]+)/([^"/]+\.svg)"')


def nfc(s):
    return unicodedata.normalize('NFC', s)


def text_of(html):
    return nfc(re.sub(r'\s+', ' ', re.sub(r'<[^>]+>', '', html)).strip())


def topics_table():
    """(subject code, chapter number) -> topic names joined with ';'."""
    names = json.loads((BSTC / 'Tools/targets.json').read_text(encoding='utf-8'))
    out = {}
    for line in (HERE / 'notes_topics.tsv').read_text(encoding='utf-8').splitlines():
        if line.startswith('#') or not line.strip():
            continue
        code, no, codes = line.split('\t')
        out[(code, int(no))] = ';'.join(nfc(names[f'{BOOKS[code][1]}.{t}']['name']) for t in codes.split())
    return out


def chapter_html(section):
    """A chapter for the phone: diagrams in one folder, tables wrapped so a wide one scrolls inside the page."""
    section = IMAGE.sub(r'<img src="diagrams/\2"', section)
    section = re.sub(r'<table>', '<div class="tw"><table>', section)
    return nfc(re.sub(r'</table>', '</table></div>', section)).strip() + '\n'


def pack_book(code, topics):
    """Writes one subject's folder; returns (index rows, stylesheet without the theme)."""
    folder = BSTC / 'Notes-Source' / BOOKS[code][0]
    book = json.loads((folder / 'book.json').read_text(encoding='utf-8'))
    html = (folder / (book['output_name'] + '.html')).read_text(encoding='utf-8')
    style = re.search(r'<style[^>]*>(.*?)</style>', html, re.S).group(1)
    sections = SECTION.findall(html)
    if len(sections) != len(book['chapters']) + 1:
        sys.exit(f"{code}: {len(sections)} sections for {len(book['chapters'])} chapters and the quick reference")
    out = OUT / code
    (out / 'diagrams').mkdir(parents=True)
    (out / 'theme.css').write_text(THEME.findall(style)[-1] + '\n', encoding='utf-8')
    for source, name in IMAGE.findall(html):
        svg = (folder / source / name).read_text(encoding='utf-8')
        (out / 'diagrams' / name).write_text(FONT_FACE.sub('', svg), encoding='utf-8')
    rows = []
    for no, (section, description) in enumerate(zip(sections, book['chapters'].values()), 1):
        (out / f'{no:02d}.html').write_text(chapter_html(section), encoding='utf-8')
        title = text_of(re.search(r'<h1[^>]*>(.*?)</h1>', section, re.S).group(1))
        rows.append([code, f'{code}/{no:02d}', str(no), title, 'notes', topics[(code, no)], nfc(description)])
    (out / 'quick.html').write_text(chapter_html(sections[-1]), encoding='utf-8')
    rows.append([code, code + '/quick', '0', 'त्वरित पुनरावृत्ति', 'quick', '', 'एक पन्ने में सबसे ज़रूरी बातें'])
    return rows, THEME.sub('', style).strip()


def main():
    topics = topics_table()
    if OUT.exists():
        shutil.rmtree(OUT)
    (OUT / 'fonts').mkdir(parents=True)
    rows, styles = [], {}
    for code in BOOKS:
        book_rows, styles[code] = pack_book(code, topics)
        rows += book_rows
    css = styles[STYLE_BOOK]
    for name in sorted(set(FONT_URL.findall(css))):
        shutil.copyfile(BSTC / 'Notes-Source' / BOOKS[STYLE_BOOK][0] / 'fonts' / name, OUT / 'fonts' / name)
    screen = (HERE / 'notes_screen.css').read_text(encoding='utf-8')
    (OUT / 'book.css').write_text(FONT_URL.sub(r"url('fonts/\1')", css) + '\n\n' + screen, encoding='utf-8')
    (OUT / 'index.tsv').write_text(''.join('\t'.join(r) + '\n' for r in rows), encoding='utf-8')
    print(len(rows), 'chapters,', len(list(OUT.glob('*/diagrams/*.svg'))), 'diagrams')


if __name__ == '__main__':
    main()
