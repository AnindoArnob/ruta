"""montage.py OUT.png COLS GAP file1 file2 ... -> contact sheet (scaled to 50%)"""
import sys
from PIL import Image
out, cols, gap = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
files = sys.argv[4:]
ims = [Image.open(f).convert('RGB') for f in files]
ims = [i.resize((i.width // 2, i.height // 2), Image.LANCZOS) for i in ims]
w, h = ims[0].size
rows = (len(ims) + cols - 1) // cols
sheet = Image.new('RGB', (cols * w + (cols + 1) * gap, rows * h + (rows + 1) * gap), (60, 60, 60))
for k, im in enumerate(ims):
    r, c = divmod(k, cols)
    sheet.paste(im, (gap + c * (w + gap), gap + r * (h + gap)))
sheet.save(out)
print(out, sheet.size)
