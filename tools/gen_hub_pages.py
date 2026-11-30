#!/usr/bin/env python3
"""Generate ZeroOne Hub's feature pages from the preference XMLs of the DerpFest-based ZeroOne's
settings (ZeroOneCustomizations), checked against the framework ZeroOne OS builds.

usage: gen_hub_pages.py CUSTOMIZATIONS_DIR SETTINGS_JAVA LINEAGE_SETTINGS_JAVA HUB_DIR

Writes HUB_DIR/assets/feature_pages.json and HUB_DIR/res/values*/feature_strings.xml.
A setting is kept only when its key is defined in Settings.{System,Secure,Global} or
LineageSettings.{System,Secure,Global} (or is a system property), so the Hub never shows a switch
for a feature the build does not have. Its namespace is taken from where the key is defined.
"""
import glob
import json
import os
import re
import sys
import xml.etree.ElementTree as ET

CZ, SETTINGS, LINEAGE, HUB = sys.argv[1:5]
A = '{http://schemas.android.com/apk/res/android}'
S = '{http://schemas.android.com/apk/res/com.android.settings}'

# Pages: xml -> (page id, icon); the Hub has its own pages for the rest
PAGES = {
    'qs.xml': ('qs', 'GridView'),
    'qs_layout_settings.xml': ('qs_layout', 'ViewModule'),
    'qs_classic_layout_settings.xml': ('qs_classic_layout', 'ViewQuilt'),
    'lockscreen.xml': ('lockscreen', 'Lock'),
    'notifications.xml': ('notifications', 'Notifications'),
    'heads_up_settings.xml': ('heads_up', 'NotificationsActive'),
    'edge_light_settings.xml': ('edge_light', 'AutoAwesome'),
    'pulse_settings.xml': ('pulse', 'GraphicEq'),
    'media_art.xml': ('media_art', 'Album'),
    'misc.xml': ('misc', 'Tune'),
    'buttons.xml': ('buttons', 'SmartButton'),
    'gradient_settings.xml': ('gradients', 'Gradient'),
    'live_status.xml': ('live_status', 'RadioButtonChecked'),
    'dynamic_bar.xml': ('dynamic_bar', 'Crop169'),
    'dynamic_island_settings.xml': ('dynamic_island', 'Crop75'),
    'monet_settings.xml': ('monet', 'Palette'),
}


def constants(path):
    """{key: namespace} from a Settings-like Java file, by the inner class each constant is in."""
    src = open(path, encoding='utf-8', errors='replace').read()
    marks = []
    for cls in ('System', 'Secure', 'Global'):
        for m in re.finditer(r'public static final class %s\b' % cls, src):
            marks.append((m.start(), cls.lower()))
    marks.sort()
    out = {}
    for m in re.finditer(r'public static final String\s+([A-Z0-9_]+)\s*=\s*"([^"]+)"\s*;', src):
        ns = None
        for pos, cls in marks:
            if pos < m.start():
                ns = cls
        if ns:
            out.setdefault(m.group(2), ns)
    return out


framework = constants(SETTINGS)
lineage = {k: 'lineage_' + v for k, v in constants(LINEAGE).items()}


# Keys SystemUI reads by literal, not through a Settings constant
LITERAL_NS = {'ax_dynamic_bar_': 'secure'}


def resolve(key, hint):
    """Namespace of a key: the class hint when it is defined there, else wherever it is defined."""
    for prefix, ns in LITERAL_NS.items():
        if key.startswith(prefix):
            return ns
    if hint == 'prop':
        return 'prop'
    if hint and hint.startswith('lineage') and key in lineage:
        return lineage[key]
    if key in framework:
        return framework[key]
    if key in lineage:
        return lineage[key]
    return None


# Strings and arrays of the customizations, every locale
strings = {}   # qualifier -> {name: text}
arrays = {}    # name -> [items]  (default locale)
locarrays = {}  # qualifier -> {name: [items]}
for d in sorted(glob.glob(os.path.join(CZ, 'res', 'values*'))):
    q = os.path.basename(d)
    for f in glob.glob(os.path.join(d, '*.xml')):
        try:
            root = ET.parse(f).getroot()
        except ET.ParseError:
            continue
        for el in root:
            name = el.get('name')
            if el.tag == 'string' and name:
                strings.setdefault(q, {})[name] = ''.join(el.itertext())
            elif el.tag in ('string-array', 'array', 'integer-array') and name:
                items = [''.join(i.itertext()) for i in el.findall('item')]
                locarrays.setdefault(q, {})[name] = items
                if q == 'values':
                    arrays[name] = items

used = set()


def text(ref):
    """'@string/x' -> 'f_x' (recorded for the strings files), literal text -> itself."""
    if not ref:
        return None
    if ref.startswith('@string/'):
        name = ref[len('@string/'):]
        if name in strings.get('values', {}):
            used.add(name)
            return '@f_' + name
        return None
    return ref


def array(ref):
    if not ref or not ref.startswith('@array/'):
        return None
    return ref[len('@array/'):]


def hint_of(tag):
    t = tag.split('.')[-1]
    if t.startswith('SystemProperty'):
        return 'prop'
    if t.startswith('LineageSecure'):
        return 'lineage_secure'
    if t.startswith('LineageSystem'):
        return 'lineage_system'
    if t.startswith('Secure'):
        return 'secure'
    if t.startswith('Global'):
        return 'global'
    if t.startswith('System'):
        return 'system'
    return None


def num(v, default=None):
    if v is None:
        return default
    v = v.strip()
    if v.startswith('@'):
        return default
    try:
        return int(v)
    except ValueError:
        try:
            return float(v)
        except ValueError:
            return default


dropped = []
pages = []
for xml, (pid, icon) in PAGES.items():
    path = os.path.join(CZ, 'res', 'xml', xml)
    if not os.path.exists(path):
        continue
    root = ET.parse(path).getroot()
    page = {'id': pid, 'icon': icon, 'title': text(root.get(A + 'title')), 'sections': []}

    def walk(node, section):
        for el in node:
            tag = el.tag
            short = tag.split('.')[-1]
            if short == 'PreferenceCategory':
                sec = {'title': text(el.get(A + 'title')), 'items': []}
                page['sections'].append(sec)
                walk(el, sec)
                continue
            key = el.get(A + 'key')
            title = text(el.get(A + 'title'))
            summary = el.get(A + 'summary')
            summary = None if summary in (None, '%s') else text(summary)
            item = None
            if 'Switch' in short:
                kind = 'switch'
            elif 'SeekBar' in short:
                kind = 'slider'
            elif 'ListPreference' in short:
                kind = 'list'
            elif 'ColorPicker' in short:
                kind = 'color'
            else:
                kind = None
            if kind == 'switch' and pid == 'dynamic_bar' and key and key.startswith('event_') and title:
                # Dynamic Bar events: a JSON array of the disabled ones in Secure ax_dynamic_bar_events
                item = {'type': 'flag', 'ns': 'secure', 'key': 'ax_dynamic_bar_events', 'flag': key[len('event_'):],
                        'title': title, 'default': True}
                if summary:
                    item['summary'] = summary
                kind = None
            if kind and key and title:
                ns = resolve(key, hint_of(tag))
                if ns is None:
                    dropped.append('%s:%s' % (pid, key))
                    continue
                item = {'type': kind, 'ns': ns, 'key': key, 'title': title}
                if summary:
                    item['summary'] = summary
                dv = el.get(A + 'defaultValue')
                if kind == 'switch':
                    item['default'] = (dv or 'false').strip().lower() in ('true', '1')
                elif kind == 'slider':
                    item['min'] = num(el.get(S + 'min'), 0)
                    item['max'] = num(el.get(A + 'max'), 100)
                    item['step'] = num(el.get(S + 'interval'), 1)
                    item['default'] = num(dv, item['min'])
                    units = el.get(S + 'units')
                    if units:
                        item['unit'] = text(units) or units
                elif kind == 'list':
                    entries, values = array(el.get(A + 'entries')), array(el.get(A + 'entryValues'))
                    if not entries or not values or entries not in arrays or values not in arrays:
                        dropped.append('%s:%s (arrays)' % (pid, key))
                        continue
                    item['entries'] = '@fa_' + entries
                    item['values'] = arrays[values]
                    item['default'] = (dv or arrays[values][0]).strip()
                    used.add('@array/' + entries)
                elif kind == 'color':
                    item['default'] = dv
                dep = el.get(A + 'dependency')
                if dep:
                    item['dependency'] = dep
            elif short == 'Preference' and title and (el.get(A + 'fragment') or el.find('intent') is not None):
                frag = el.get(A + 'fragment') or ''
                target = None
                for x, (p2, _) in PAGES.items():
                    stem = ''.join(w.capitalize() for w in x[:-4].split('_'))
                    if frag.endswith('.' + stem) or frag.endswith('.' + stem + 'Settings'):
                        target = p2
                if target:
                    item = {'type': 'page', 'page': target, 'title': title}
                    if summary:
                        item['summary'] = summary
            if item:
                if section is None:
                    section = {'title': None, 'items': []}
                    page['sections'].append(section)
                section['items'].append(item)
            # nested screens
            if short == 'PreferenceScreen':
                walk(el, section)

    walk(root, None)
    page['sections'] = [s for s in page['sections'] if s['items']]
    if page['sections']:
        pages.append(page)

# Drop links to pages that ended up empty
ids = {p['id'] for p in pages}
for p in pages:
    for s in p['sections']:
        s['items'] = [i for i in s['items'] if i['type'] != 'page' or i['page'] in ids]
    p['sections'] = [s for s in p['sections'] if s['items']]

os.makedirs(os.path.join(HUB, 'assets'), exist_ok=True)
json.dump({'pages': pages}, open(os.path.join(HUB, 'assets', 'feature_pages.json'), 'w'), indent=1, ensure_ascii=False)


def esc(t):
    t = t.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    if not t.startswith('"'):
        # The source text keeps its own escapes: only escape an apostrophe that has none
        t = re.sub(r"(?<!\\)'", "\\\\'", t)
    return t


for q, table in strings.items():
    names = sorted(n for n in used if not n.startswith('@array/') and n in table)
    arrs = sorted(n[len('@array/'):] for n in used if n.startswith('@array/'))
    arrs = [a for a in arrs if a in locarrays.get(q, {})]
    if not names and not arrs:
        continue
    d = os.path.join(HUB, 'res', q)
    os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, 'feature_strings.xml'), 'w', encoding='utf-8') as fh:
        fh.write('<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by gen_hub_pages.py from the '
                 'DerpFest-based ZeroOne settings: texts of the feature pages. -->\n<resources>\n')
        for n in names:
            fh.write('    <string name="f_%s">%s</string>\n' % (n, esc(table[n])))
        for a in arrs:
            fh.write('    <string-array name="fa_%s">\n' % a)
            for it in locarrays[q][a]:
                if it.startswith('@string/'):
                    ref = it[len('@string/'):]
                    it = table.get(ref) or strings.get('values', {}).get(ref, ref)
                fh.write('        <item>%s</item>\n' % esc(it))
            fh.write('    </string-array>\n')
        fh.write('</resources>\n')

n_items = sum(len(s['items']) for p in pages for s in p['sections'])
print('pages=%d items=%d dropped=%d' % (len(pages), n_items, len(dropped)))
for d in dropped:
    print('  dropped', d)
