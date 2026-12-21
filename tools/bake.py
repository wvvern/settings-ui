"""bake.py [--icons | FOLDER]    writes icons.txt and (with FOLDER of Geist TTFs) uncompressed letters.bin.

With --icons, only icons.txt is written (pure Python, no external dependencies).
With FOLDER, both icons.txt and raw uncompressed letters.bin are written (needs fonttools);
the enclosing JAR's ZIP deflate compresses letters.bin natively."""

import functools
import math
import re
import struct
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "core/src/main/resources/dev/settingsui/internal/draw"
WEIGHTS = ("Regular", "Medium", "SemiBold")
TABULAR = 0xE000
LAST = 0x2FFF
END, LINE, CURVE = 0, 1, 2
NUM_RE = re.compile(r"[-+]?(?:\d*\.\d+|\d+\.?)(?:[eE][-+]?\d+)?")
SEP_RE = re.compile(r"[\s,]*")


def circle(x, y, r):
    return f"M{x - r} {y}a{r} {r} 0 1 0 {2 * r} 0a{r} {r} 0 1 0 {-2 * r} 0z"


def box(x, y, w, h, r):
    c = f"a{r} {r} 0 0 1 "
    return f"M{x + r} {y}h{w - 2 * r}{c}{r} {r}v{h - 2 * r}{c}{-r} {r}h{2 * r - w}{c}{-r} {-r}v{2 * r - h}{c}{r} {-r}z"


ICONS = {
    "ALERT": "M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0ZM12 9v4M12 17h.01",
    "BELL": "M10.3 21a2 2 0 0 0 3.4 0M3.3 15.3A1 1 0 0 0 4 17h16a1 1 0 0 0 .7-1.7C19.4 14 18 12.5 18 8A6 6 0 0 0 6 8c0 4.5-1.4 6-2.7 7.3",
    "BOX": "M21 8a2 2 0 0 0-1-1.7l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.7l7 4a2 2 0 0 0 2 0l7-4a2 2 0 0 0 1-1.7Z"
    "M3.3 7l8.7 5 8.7-5M12 22V12",
    "CHECK": "M20 6 9 17l-5-5",
    "CLOCK": circle(12, 12, 10) + "M12 6v6l4 2",
    "CLOUD": "M17.5 19H9a7 7 0 1 1 6.7-9h1.8a4.5 4.5 0 1 1 0 9Z",
    "COPY": box(8, 8, 14, 14, 2) + "M4 16a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2",
    "DOWN": "M6 9l6 6 6-6",
    "EYE": "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z" + circle(12, 12, 3),
    "EYE_OFF": "M10.7 5.1A10.7 10.7 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-2.2 3M6.6 6.6A16 16 0 0 0 2 12s3.5 7 10 7a10 10 0 0 0 5.4-1.6"
    "M9.9 9.9a3 3 0 0 0 4.2 4.2M2 2l20 20",
    "FILTER": "M22 3H2l8 9.5V19l4 2v-8.5Z",
    "FOLDER": "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.7-.9l-.8-1.2A2 2 0 0 0 7.9 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
    "GHOST": "M9 10h.01M15 10h.01M12 2a8 8 0 0 0-8 8v12l3-3 2.5 2.5L12 19l2.5 2.5L17 19l3 3V10a8 8 0 0 0-8-8z",
    "GLOBE": circle(12, 12, 10) + "M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20M2 12h20",
    "GRIP": "M9 5h.01M9 12h.01M9 19h.01M15 5h.01M15 12h.01M15 19h.01",
    "IMPORT": "M12 3v12M8 11l4 4 4-4M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2",
    "INFO": circle(12, 12, 10) + "M12 16v-4M12 8h.01",
    "KEYBOARD": box(2, 4, 20, 16, 2) + "M6 8h.01M10 8h.01M14 8h.01M18 8h.01M8 12h.01M12 12h.01M16 12h.01M7 16h10",
    "LEFT": "M15 18l-6-6 6-6",
    "LIST": "M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01",
    "LOCK": box(3, 11, 18, 11, 2) + "M7 11V7a5 5 0 0 1 10 0v4",
    "MOON": "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z",
    "MORE": "M5 12h.01M12 12h.01M19 12h.01",
    "MUSIC": "M9 18V5l12-2v13" + circle(6, 18, 3) + circle(18, 16, 3),
    "MUTE": "M11 5 6 9H2v6h4l5 4zM22 9l-6 6M16 9l6 6",
    "PALETTE": "M13.5 6.5h.01M17.5 10.5h.01M8.5 7.5h.01M6.5 12.5h.01"
    "M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125"
    "a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z",
    "PENCIL": "M21.2 6.8a2.8 2.8 0 0 0-4-4L3.8 16.2a2 2 0 0 0-.5.8L2 21.4a.5.5 0 0 0 .6.6L7 20.7a2 2 0 0 0 .8-.5ZM15 5l4 4",
    "PLAY": "M6 3l14 9-14 9z",
    "PLUS": "M12 5v14M5 12h14",
    "REFRESH": "M21 12a9 9 0 0 0-9-9 9.75 9.75 0 0 0-6.74 2.74L3 8M3 3v5h5M3 12a9 9 0 0 0 9 9 9.75 9.75 0 0 0 6.74-2.74L21 16M16 16h5v5",
    "RESET": "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8M3 3v5h5",
    "RIGHT": "M9 18l6-6-6-6",
    "SEARCH": circle(11, 11, 8) + "M21 21l-4.3-4.3",
    "SERVER": box(2, 2, 20, 8, 2) + box(2, 14, 20, 8, 2) + "M6 6h.01M6 18h.01",
    "SHARE": "M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8M16 6l-4-4-4 4M12 2v13",
    "SLIDERS": "M21 4h-7M10 4H3M21 12h-9M8 12H3M21 20h-5M12 20H3M14 2v4M8 10v4M16 18v4",
    "SPARKLES": "M12 3l-1.9 5.8a2 2 0 0 1-1.3 1.3L3 12l5.8 1.9a2 2 0 0 1 1.3 1.3L12 21l1.9-5.8a2 2 0 0 1 1.3-1.3L21 12l-5.8-1.9a2 2 0 0 1-1.3-1.3Z",
    "STOP": box(4, 4, 16, 16, 2),
    "SUN": circle(12, 12, 4) + "M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41",
    "SWORD": "M14.5 17.5 3 6V3h3l11.5 11.5M13 19l6-6M16 16l4 4M19 21l2-2",
    "TRASH": "M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M10 11v6M14 11v6",
    "TYPE": "M4 7V4h16v3M9 20h6M12 4v16",
    "UNDO": "M9 14 4 9l5-5M4 9h10.5a5.5 5.5 0 0 1 0 11H11",
    "UP": "M18 15l-6-6-6 6",
    "USER": circle(12, 8, 5) + "M20 21a8 8 0 0 0-16 0",
    "USERS": "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8" + circle(9, 7, 4),
    "VOLUME": "M11 5 6 9H2v6h4l5 4zM15.5 8.5a5 5 0 0 1 0 7M19 5a10 10 0 0 1 0 14",
    "X": "M18 6 6 18M6 6l12 12",
}


def _arc_to_cubics(x1, y1, rx, ry, rot_deg, large_arc, sweep, x2, y2):
    """Converts an SVG elliptical arc into one or more cubic Bezier segments."""
    if x1 == x2 and y1 == y2:
        return []
    rx, ry = abs(rx), abs(ry)
    if rx == 0 or ry == 0:
        return [("L", (x2, y2))]
    phi = math.radians(rot_deg)
    cp, sp = math.cos(phi), math.sin(phi)
    dx, dy = (x1 - x2) / 2, (y1 - y2) / 2
    x1p, y1p = cp * dx + sp * dy, -sp * dx + cp * dy
    lam = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry)
    if lam > 1:
        scale = math.sqrt(lam)
        rx *= scale
        ry *= scale
    num = max(0.0, rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p)
    den = rx * rx * y1p * y1p + ry * ry * x1p * x1p
    coef = math.sqrt(num / den) if den else 0.0
    if large_arc == sweep:
        coef = -coef
    cxp, cyp = coef * (rx * y1p / ry), -coef * (ry * x1p / rx)
    cx = cp * cxp - sp * cyp + (x1 + x2) / 2
    cy = sp * cxp + cp * cyp + (y1 + y2) / 2

    def angle(ux, uy, vx, vy):
        dot = ux * vx + uy * vy
        mag = math.hypot(ux, uy) * math.hypot(vx, vy)
        ang = math.acos(max(-1.0, min(1.0, dot / mag))) if mag else 0.0
        return -ang if ux * vy - uy * vx < 0 else ang

    ux, uy = (x1p - cxp) / rx, (y1p - cyp) / ry
    vx, vy = (-x1p - cxp) / rx, (-y1p - cyp) / ry
    theta1 = angle(1, 0, ux, uy)
    dtheta = angle(ux, uy, vx, vy)
    if not sweep and dtheta > 0:
        dtheta -= 2 * math.pi
    elif sweep and dtheta < 0:
        dtheta += 2 * math.pi
    segs = max(1, math.ceil(abs(dtheta) / (math.pi / 2)))
    delta = dtheta / segs
    alpha = 4 / 3 * math.tan(delta / 4)

    def pt(t):
        ct, st = math.cos(t), math.sin(t)
        return cx + cp * rx * ct - sp * ry * st, cy + sp * rx * ct + cp * ry * st

    def deriv(t):
        ct, st = math.cos(t), math.sin(t)
        return -cp * rx * st - sp * ry * ct, -sp * rx * st + cp * ry * ct

    out = []
    for k in range(segs):
        t0, t1 = theta1 + k * delta, theta1 + (k + 1) * delta
        p0, p3 = pt(t0), pt(t1)
        d0, d1 = deriv(t0), deriv(t1)
        c1 = (p0[0] + alpha * d0[0], p0[1] + alpha * d0[1])
        c2 = (p3[0] - alpha * d1[0], p3[1] - alpha * d1[1])
        out.append(("C", c1 + c2 + p3))
    return out


def _parse_svg_path(path):
    """Pure-Python SVG path parser returning absolute M/L/C commands."""
    pos, length, cmd = 0, len(path), ""
    x = y = sx = sy = 0.0
    last_ctrl = None
    out = []

    def skip():
        nonlocal pos
        pos = SEP_RE.match(path, pos).end()

    def num():
        nonlocal pos
        skip()
        m = NUM_RE.match(path, pos)
        if not m:
            raise ValueError(f"Expected number at {pos} in {path!r}")
        pos = m.end()
        return float(m.group(0))

    def flag():
        nonlocal pos
        skip()
        if pos >= length or path[pos] not in "01":
            raise ValueError(f"Expected arc flag at {pos} in {path!r}")
        val = int(path[pos])
        pos += 1
        return val

    while True:
        skip()
        if pos >= length:
            break
        if path[pos].isalpha():
            cmd = path[pos]
            pos += 1
        elif not cmd:
            raise ValueError(f"Expected command at {pos} in {path!r}")
        rel = cmd.islower()
        op = cmd.upper()
        if op == "M":
            nx, ny = num() + (x if rel else 0), num() + (y if rel else 0)
            x, y = sx, sy = nx, ny
            out.append(("M", (x, y)))
            last_ctrl = None
            cmd = "l" if rel else "L"
        elif op == "L":
            nx, ny = num() + (x if rel else 0), num() + (y if rel else 0)
            x, y = nx, ny
            out.append(("L", (x, y)))
            last_ctrl = None
        elif op == "H":
            x = num() + (x if rel else 0)
            out.append(("L", (x, y)))
            last_ctrl = None
        elif op == "V":
            y = num() + (y if rel else 0)
            out.append(("L", (x, y)))
            last_ctrl = None
        elif op == "C":
            bx, by = (x, y) if rel else (0, 0)
            c1x, c1y, c2x, c2y, nx, ny = num() + bx, num() + by, num() + bx, num() + by, num() + bx, num() + by
            out.append(("C", (c1x, c1y, c2x, c2y, nx, ny)))
            last_ctrl = (c2x, c2y)
            x, y = nx, ny
        elif op == "S":
            bx, by = (x, y) if rel else (0, 0)
            c1x, c1y = (2 * x - last_ctrl[0], 2 * y - last_ctrl[1]) if last_ctrl else (x, y)
            c2x, c2y, nx, ny = num() + bx, num() + by, num() + bx, num() + by
            out.append(("C", (c1x, c1y, c2x, c2y, nx, ny)))
            last_ctrl = (c2x, c2y)
            x, y = nx, ny
        elif op == "A":
            rx, ry, rot, large, sweep = num(), num(), num(), flag(), flag()
            nx, ny = num() + (x if rel else 0), num() + (y if rel else 0)
            out.extend(_arc_to_cubics(x, y, rx, ry, rot, large, sweep, nx, ny))
            x, y = nx, ny
            last_ctrl = None
        elif op == "Z":
            if math.hypot(x - sx, y - sy) > 1e-6:
                out.append(("L", (sx, sy)))
            x, y = sx, sy
            last_ctrl = None
            cmd = ""
        else:
            raise ValueError(f"Unsupported SVG command {cmd!r}")
    return out


def icons():
    """One line for each icon: its name, then M, L and C with absolute places in a box of 24."""
    for name, path in sorted(ICONS.items()):
        words = [name]
        for verb, coords in _parse_svg_path(path):
            words.append(verb)
            words.extend(f"{0.0 if abs(n) < 0.005 else n:.2f}".rstrip("0").rstrip(".") for n in coords)
        yield " ".join(words)


class Face:
    def __init__(self, font):
        self.font, self.glyphs = font, font.getGlyphSet()
        cmap = {code: name for code, name in font.getBestCmap().items() if 0x20 <= code <= LAST}
        single = self.feature("GSUB", "tnum")[0].mapping
        self.codes = cmap | {TABULAR + i: single.get(cmap[0x30 + i], cmap[0x30 + i]) for i in range(10)}
        self.kerns = self.feature("GPOS", "kern")
        self.subtables = functools.cache(self.subtables)

    def feature(self, table, tag):
        table = self.font[table].table
        lookups = next(f.Feature.LookupListIndex for f in table.FeatureList.FeatureRecord if f.FeatureTag == tag)
        tables = [sub for i in lookups for sub in table.LookupList.Lookup[i].SubTable]
        return [getattr(sub, "ExtSubTable", sub) for sub in tables]

    def subtables(self, left):
        return [(sub, sub.Coverage.glyphs.index(left)) for sub in self.kerns if left in sub.Coverage.glyphs]

    def kern(self, left, right):
        for sub, at in self.subtables(left):
            if sub.Format == 1:
                for pair in sub.PairSet[at].PairValueRecord:
                    if pair.SecondGlyph == right:
                        return pair.Value1.XAdvance if pair.Value1 else 0
            else:
                record = sub.Class1Record[sub.ClassDef1.classDefs.get(left, 0)].Class2Record[sub.ClassDef2.classDefs.get(right, 0)]
                return getattr(record.Value1, "XAdvance", 0) if record.Value1 else 0
        return 0

    def outline(self, name):
        from fontTools.pens.recordingPen import DecomposingRecordingPen

        pen = DecomposingRecordingPen(self.glyphs)
        self.glyphs[name].draw(pen)
        data = bytearray()
        for verb, points in pen.value:
            if verb == "moveTo":
                start = at = points[0]
                data += struct.pack(">Bhh", LINE | 4, *map(round, at))
            elif verb == "closePath":
                if at != start:
                    data += struct.pack(">Bhh", LINE, *map(round, start))
            elif verb == "lineTo":
                at = points[0]
                data += struct.pack(">Bhh", LINE, *map(round, at))
            else:
                for i, control in enumerate(points[:-1]):
                    last = i == len(points) - 2
                    at = points[-1] if last else tuple((a + b) / 2 for a, b in zip(control, points[i + 1], strict=True))
                    data += struct.pack(">Bhhhh", CURVE, *map(round, (*control, *at)))
        return bytes(data) + bytes([END])


def kerning(face):
    """Letters that behave the same share a row or a column: first the row and the column of each letter, then the table, in units of 1/1000."""
    codes = sorted(face.codes)
    rows = [tuple(face.kern(face.codes[a], face.codes[b]) for b in codes) for a in codes]
    lines = {row: i for i, row in enumerate(dict.fromkeys(rows))}
    columns = list(zip(*lines, strict=True))
    places = {column: i for i, column in enumerate(dict.fromkeys(columns))}
    table = zip(*places, strict=True)
    head = struct.pack(">HH", len(lines), len(places)) + bytes(lines[row] for row in rows) + bytes(places[column] for column in columns)
    return head + b"".join(struct.pack(">h", k) for row in table for k in row)


def letters(folder):
    from fontTools.ttLib import TTFont

    data = bytearray([len(WEIGHTS)])
    for weight in WEIGHTS:
        face = Face(TTFont(folder / f"Geist-{weight}.ttf"))
        data += struct.pack(">H", len(face.codes))
        for code, name in sorted(face.codes.items()):
            data += struct.pack(">HH", code, round(face.glyphs[name].width)) + face.outline(name)
        data += kerning(face)
    return bytes(data)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / "icons.txt").write_text("\n".join(icons()) + "\n")
    if len(sys.argv) > 1 and sys.argv[1] != "--icons":
        (OUT / "letters.bin").write_bytes(letters(Path(sys.argv[1])))


if __name__ == "__main__":
    main()
