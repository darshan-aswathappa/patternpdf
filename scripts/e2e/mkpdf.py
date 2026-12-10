"""Writes a small valid multi-page PDF: python3 mkpdf.py out.pdf pages label"""
import sys
out, pages, label = sys.argv[1], int(sys.argv[2]), sys.argv[3]
objs = []
kids = " ".join(f"{3 + 2 * i} 0 R" for i in range(pages))
objs.append("<< /Type /Catalog /Pages 2 0 R >>")
objs.append(f"<< /Type /Pages /Kids [{kids}] /Count {pages} >>")
font_id = 3 + 2 * pages
for i in range(pages):
    stream = f"BT /F1 24 Tf 72 700 Td ({label} page {i + 1}) Tj ET"
    objs.append(f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents {4 + 2 * i} 0 R "
                f"/Resources << /Font << /F1 {font_id} 0 R >> >> >>")
    objs.append(f"<< /Length {len(stream)} >>\nstream\n{stream}\nendstream")
objs.append("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
data = b"%PDF-1.7\n"
offsets = []
for n, body in enumerate(objs, start=1):
    offsets.append(len(data))
    data += f"{n} 0 obj\n{body}\nendobj\n".encode()
xref = len(data)
data += f"xref\n0 {len(objs) + 1}\n0000000000 65535 f \n".encode()
for off in offsets:
    data += f"{off:010d} 00000 n \n".encode()
data += f"trailer\n<< /Size {len(objs) + 1} /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
open(out, "wb").write(data)
