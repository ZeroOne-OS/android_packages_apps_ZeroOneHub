#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 ZeroOne OS
# SPDX-License-Identifier: Apache-2.0
"""Translation helper for ZeroOne Hub. See TRANSLATING.md.

usage: tools/translations.py status   [LOCALE...]
       tools/translations.py template [LOCALE...]   (no locale: every existing one)
       tools/translations.py merge    LOCALE... [--keep-identical]
       tools/translations.py check    [LOCALE...]

LOCALE is a resource qualifier without "values-": de, pt-rBR, b+sr+Latn, in, ...

template writes translations/values-LOCALE/{strings,feature_strings}.xml with every text the
locale is missing, in English, for a translator to replace. merge moves the translated texts into
res/values-LOCALE/; texts still equal to English are left out unless --keep-identical. check looks
for broken placeholders, apostrophes, array lengths and names English no longer has.

Only the standard library is used. Texts are copied as written (escapes kept), never re-encoded.
"""
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, 'res')
OUT = os.path.join(ROOT, 'translations')
FILES = ('strings.xml', 'feature_strings.xml')

# <string name="x" ...>raw</string>, <string-array name="x">...</string-array> (raw source kept)
ELEMENT = re.compile(
    r'(?P<lead>[ \t]*)<(?P<tag>string|string-array)\s+name="(?P<name>[^"]+)"(?P<attrs>[^>]*)>'
    r'(?P<body>.*?)</(?P=tag)>',
    re.S)
ITEM = re.compile(r'<item>(.*?)</item>', re.S)
PLACEHOLDER = re.compile(r'%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[sdfxXc%]')
UNESCAPED_APOS = re.compile(r"(?<!\\)'")


class Entry:
    def __init__(self, m):
        self.tag = m.group('tag')
        self.name = m.group('name')
        self.attrs = m.group('attrs')
        self.body = m.group('body')
        self.source = m.group(0).strip()

    @property
    def translatable(self):
        return 'translatable="false"' not in self.attrs

    @property
    def items(self):
        return ITEM.findall(self.body) if self.tag == 'string-array' else [self.body]


def read(path):
    """name -> Entry, in file order; {} when the file does not exist."""
    if not os.path.exists(path):
        return {}
    src = open(path, encoding='utf-8').read()
    return {e.name: e for e in (Entry(m) for m in ELEMENT.finditer(src))}


def locales():
    out = []
    for d in sorted(os.listdir(RES)):
        if d.startswith('values-') and any(os.path.exists(os.path.join(RES, d, f)) for f in FILES):
            q = d[len('values-'):]
            # Only language folders, not values-night, values-v31, ...
            if re.fullmatch(r'[a-z]{2,3}(-r[A-Z]{2})?|b\+[A-Za-z+]+', q):
                out.append(q)
    return out


def english(f):
    return {n: e for n, e in read(os.path.join(RES, 'values', f)).items() if e.translatable}


def missing(q, f):
    have = read(os.path.join(RES, 'values-' + q, f))
    return [e for n, e in english(f).items() if n not in have]


def cmd_status(qs):
    totals = {f: len(english(f)) for f in FILES}
    print('%-10s %18s %22s %7s' % ('locale', 'strings.xml', 'feature_strings.xml', 'done'))
    for q in qs:
        done = {f: totals[f] - len(missing(q, f)) for f in FILES}
        pct = 100.0 * sum(done.values()) / max(1, sum(totals.values()))
        print('%-10s %11d / %4d %15d / %4d %6.1f%%' % (
            q, done['strings.xml'], totals['strings.xml'],
            done['feature_strings.xml'], totals['feature_strings.xml'], pct))


HEADER = '''<?xml version="1.0" encoding="utf-8"?>
<!--
    ZeroOne Hub translation template: %(file)s for values-%(q)s (%(n)d texts still in English).
    Replace the English text of each entry; keep the names, %%1$s / %%d placeholders and \\' escapes.
    Delete an entry you do not want to translate. Then run:  tools/translations.py merge %(q)s
    See TRANSLATING.md.
-->
<resources>
'''


def cmd_template(qs):
    for q in qs:
        written = 0
        for f in FILES:
            todo = missing(q, f)
            path = os.path.join(OUT, 'values-' + q, f)
            if not todo:
                if os.path.exists(path):
                    os.remove(path)
                continue
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, 'w', encoding='utf-8') as fh:
                fh.write(HEADER % {'file': f, 'q': q, 'n': len(todo)})
                for e in todo:
                    fh.write('    %s\n' % e.source)
                fh.write('</resources>\n')
            written += len(todo)
        d = os.path.join(OUT, 'values-' + q)
        if os.path.isdir(d) and not os.listdir(d):
            os.rmdir(d)
        print('values-%-10s %4d texts to translate' % (q, written))


NEW_FILE = '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n'


def cmd_merge(qs, keep_identical):
    for q in qs:
        for f in FILES:
            src = os.path.join(OUT, 'values-' + q, f)
            if not os.path.exists(src):
                continue
            eng = english(f)
            dst = os.path.join(RES, 'values-' + q, f)
            have = read(dst)
            add, same, unknown = [], 0, 0
            for n, e in read(src).items():
                if n not in eng:
                    unknown += 1
                elif n in have:
                    continue
                elif e.body.strip() == eng[n].body.strip() and not keep_identical:
                    same += 1
                else:
                    add.append(e)
            if add:
                text = open(dst, encoding='utf-8').read() if os.path.exists(dst) else NEW_FILE
                end = text.rindex('</resources>')
                block = ''.join('    %s\n' % e.source for e in add)
                text = text[:end].rstrip('\n') + '\n' + block + text[end:]
                os.makedirs(os.path.dirname(dst), exist_ok=True)
                open(dst, 'w', encoding='utf-8').write(text)
            print('values-%s/%s: %d merged, %d still English (skipped), %d unknown names' % (
                q, f, len(add), same, unknown))
    print('Run tools/translations.py check, then tools/translations.py template to refresh the templates.')


def problems(q, f):
    path = os.path.join(RES, 'values-' + q, f)
    if not os.path.exists(path):
        return []
    out = []
    try:
        ET.parse(path)
    except ET.ParseError as err:
        return ['%s: not valid XML: %s' % (path, err)]
    every = read(os.path.join(RES, 'values', f))
    for n, e in read(path).items():
        where = 'values-%s/%s %s' % (q, f, n)
        base = every.get(n)
        if base is None:
            out.append('%s: English no longer has this name' % where)
            continue
        if not base.translatable:
            out.append('%s: marked translatable="false" in English' % where)
        if e.tag != base.tag:
            out.append('%s: is a %s, English has a %s' % (where, e.tag, base.tag))
            continue
        if len(e.items) != len(base.items):
            out.append('%s: %d items, English has %d' % (where, len(e.items), len(base.items)))
            continue
        for t, b in zip(e.items, base.items):
            if sorted(PLACEHOLDER.findall(t)) != sorted(PLACEHOLDER.findall(b)):
                out.append('%s: placeholders %s, English has %s' % (
                    where, PLACEHOLDER.findall(t) or '[]', PLACEHOLDER.findall(b) or '[]'))
            plain = t.strip()
            if not (plain.startswith('"') and plain.endswith('"')) and UNESCAPED_APOS.search(t):
                out.append("%s: apostrophe must be written \\'" % where)
            if plain[:1] in ('@', '?') and not plain.startswith(('@string/', '@android:')):
                out.append('%s: a text starting with %s must be written \\%s' % (where, plain[0], plain[0]))
    return out


def cmd_check(qs):
    found = [p for q in qs for f in FILES for p in problems(q, f)]
    for p in found:
        print(p)
    print('%d problem(s) in %d locale(s)' % (len(found), len(qs)))
    return 1 if found else 0


def main(argv):
    if not argv or argv[0] not in ('status', 'template', 'merge', 'check'):
        print(__doc__.strip())
        return 2
    cmd, rest = argv[0], argv[1:]
    keep = '--keep-identical' in rest
    qs = [a[len('values-'):] if a.startswith('values-') else a for a in rest if not a.startswith('--')]
    if cmd == 'merge':
        if not qs:
            print('merge: name the locale(s), e.g. tools/translations.py merge de')
            return 2
        cmd_merge(qs, keep)
        return 0
    qs = qs or locales()
    if cmd == 'status':
        cmd_status(qs)
    elif cmd == 'template':
        cmd_template(qs)
    else:
        return cmd_check(qs)
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
