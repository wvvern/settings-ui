"""bake.py FOLDER: generate icons.txt and letters.bin from Geist-{Regular,Medium,SemiBold}.ttf in FOLDER.

Requires fonttools."""

import functools
import gzip
import struct
import sys
from pathlib import Path

from fontTools.pens.recordingPen import DecomposingRecordingPen, RecordingPen
from fontTools.svgLib.path import parse_path
from fontTools.ttLib import TTFont

OUT = Path(__file__).resolve().parent.parent / "core/src/main/resources/dev/settingsui/internal/draw"
WEIGHTS = ("Regular", "Medium", "SemiBold")
TABULAR = 0xE000
LAST = 0x2FFF
END, LINE, CURVE = 0, 1, 2


def circle(x, y, r):
    return f"M{x - r} {y}a{r} {r} 0 1 0 {2 * r} 0a{r} {r} 0 1 0 {-2 * r} 0z"


def box(x, y, w, h, r):
    c = f"a{r} {r} 0 0 1 "
    return f"M{x + r} {y}h{w - 2 * r}{c}{r} {r}v{h - 2 * r}{c}{-r} {r}h{2 * r - w}{c}{-r} {-r}v{2 * r - h}{c}{r} {-r}z"


ICONS = {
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
    "FOLDER": "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.7-.9l-.8-1.2A2 2 0 0 0 7.9 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
    "GHOST": "M9 10h.01M15 10h.01M12 2a8 8 0 0 0-8 8v12l3-3 2.5 2.5L12 19l2.5 2.5L17 19l3 3V10a8 8 0 0 0-8-8z",
    "GLOBE": circle(12, 12, 10) + "M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20M2 12h20",
    "GRIP": "M9 5h.01M9 12h.01M9 19h.01M15 5h.01M15 12h.01M15 19h.01",
    "IMPORT": "M12 3v12M8 11l4 4 4-4M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2",
    "KEYBOARD": box(2, 4, 20, 16, 2) + "M6 8h.01M10 8h.01M14 8h.01M18 8h.01M8 12h.01M12 12h.01M16 12h.01M7 16h10",
    "LEFT": "M15 18l-6-6 6-6",
    "LIST": "M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01",
    "MORE": "M5 12h.01M12 12h.01M19 12h.01",
    "MUSIC": "M9 18V5l12-2v13" + circle(6, 18, 3) + circle(18, 16, 3),
    "MUTE": "M11 5 6 9H2v6h4l5 4zM22 9l-6 6M16 9l6 6",
    "PALETTE": "M13.5 6.5h.01M17.5 10.5h.01M8.5 7.5h.01M6.5 12.5h.01"
    "M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125"
    "a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z",
    "PENCIL": "M21.2 6.8a2.8 2.8 0 0 0-4-4L3.8 16.2a2 2 0 0 0-.5.8L2 21.4a.5.5 0 0 0 .6.6L7 20.7a2 2 0 0 0 .8-.5ZM15 5l4 4",
    "PLAY": "M6 3l14 9-14 9z",
    "PLUS": "M12 5v14M5 12h14",
    "RESET": "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8M3 3v5h5",
    "RIGHT": "M9 18l6-6-6-6",
    "SEARCH": circle(11, 11, 8) + "M21 21l-4.3-4.3",
    "SERVER": box(2, 2, 20, 8, 2) + box(2, 14, 20, 8, 2) + "M6 6h.01M6 18h.01",
    "SHARE": "M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8M16 6l-4-4-4 4M12 2v13",
    "SLIDERS": "M21 4h-7M10 4H3M21 12h-9M8 12H3M21 20h-5M12 20H3M14 2v4M8 10v4M16 18v4",
    "SPARKLES": "M12 3l-1.9 5.8a2 2 0 0 1-1.3 1.3L3 12l5.8 1.9a2 2 0 0 1 1.3 1.3L12 21l1.9-5.8a2 2 0 0 1 1.3-1.3L21 12l-5.8-1.9a2 2 0 0 1-1.3-1.3Z",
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


def icons():
    """Emit one line per icon: name followed by M/L/C commands in a 24x24 viewBox."""
    for name, path in sorted(ICONS.items()):
        pen = RecordingPen()
        parse_path(path, pen)
        words, start = [name], None
        for verb, points in pen.value:
            if verb == "moveTo":
                start = points
            if verb == "closePath":
                verb, points = "lineTo", start
            if verb != "endPath":
                words += [verb[0].upper(), *(f"{n:.2f}".rstrip("0").rstrip(".") for point in points for n in point)]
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
    """Deduplicate identical kerning rows/columns and pack indices + table in 1/1000 em units."""
    codes = sorted(face.codes)
    rows = [tuple(face.kern(face.codes[a], face.codes[b]) for b in codes) for a in codes]
    lines = {row: i for i, row in enumerate(dict.fromkeys(rows))}
    columns = list(zip(*lines, strict=True))
    places = {column: i for i, column in enumerate(dict.fromkeys(columns))}
    table = zip(*places, strict=True)
    head = struct.pack(">HH", len(lines), len(places)) + bytes(lines[row] for row in rows) + bytes(places[column] for column in columns)
    return head + b"".join(struct.pack(">h", k) for row in table for k in row)


def letters(folder):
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
    (OUT / "letters.bin").write_bytes(gzip.compress(letters(Path(sys.argv[1])), mtime=0))


if __name__ == "__main__":
    main()
