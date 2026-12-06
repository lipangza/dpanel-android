import math, struct, zlib

SIZE = 192
BG = (22, 119, 255, 255)      # Ant Design blue #1677FF
WHITE = (255, 255, 255, 255)
CLEAR = (0, 0, 0, 0)
RADIUS = 40

def in_rounded_rect(x, y):
    if x < RADIUS and y < RADIUS:
        return (x - RADIUS) ** 2 + (y - RADIUS) ** 2 <= RADIUS ** 2
    if x >= SIZE - RADIUS and y < RADIUS:
        return (x - (SIZE - RADIUS)) ** 2 + (y - RADIUS) ** 2 <= RADIUS ** 2
    if x < RADIUS and y >= SIZE - RADIUS:
        return (x - RADIUS) ** 2 + (y - (SIZE - RADIUS)) ** 2 <= RADIUS ** 2
    if x >= SIZE - RADIUS and y >= SIZE - RADIUS:
        return (x - (SIZE - RADIUS)) ** 2 + (y - (SIZE - RADIUS)) ** 2 <= RADIUS ** 2
    return True

def in_ellipse(x, y, cx, cy, rx, ry):
    return ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0

rows = []
for y in range(SIZE):
    row = bytearray()
    for x in range(SIZE):
        if not in_rounded_rect(x, y):
            px = CLEAR
        else:
            px = BG
            # lowercase d: ring + stem
            outer = in_ellipse(x, y, 78, 98, 40, 48)
            inner = in_ellipse(x, y, 78, 98, 20, 28)
            stem = 104 <= x <= 126 and 32 <= y <= 160
            if (outer and not inner) or stem:
                px = WHITE
        row.extend(px)
    rows.append(bytes(row))

raw = b''.join(b'\x00' + r for r in rows)

def chunk(tag, data):
    return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data) & 0xffffffff)

png = b'\x89PNG\r\n\x1a\n'
png += chunk(b'IHDR', struct.pack('>IIBBBBB', SIZE, SIZE, 8, 6, 0, 0, 0))
png += chunk(b'IDAT', zlib.compress(raw, 9))
png += chunk(b'IEND', b'')

path = r'C:\Users\28759\WorkBuddy\2026-12-06-14-29-55\DroidDocker\app\src\main\res\drawable\ic_launcher.png'
with open(path, 'wb') as f:
    f.write(png)
print(path, len(png))
