#!/usr/bin/env python3
# Build an installable APK payload: resources.arsc must be STORED and
# 4-byte aligned for apps targeting Android 11+.
import os
import struct
import sys
import zipfile

src_unsigned, classes_dex, meta_dir, out = sys.argv[1:5]

with zipfile.ZipFile(src_unsigned) as z:
    base_entries = [(i.filename, z.read(i.filename)) for i in z.infolist()]

extra = [('classes.dex', open(classes_dex, 'rb').read())]
for n in ('META-INF/xposed/java_init.list',
          'META-INF/xposed/module.prop',
          'META-INF/xposed/scope.list'):
    extra.append((n, open(os.path.join(meta_dir, n), 'rb').read()))

order = {'AndroidManifest.xml': 0, 'resources.arsc': 1, 'classes.dex': 2}
entries = sorted(base_entries + extra, key=lambda kv: order.get(kv[0], 3))

with open(out, 'wb') as fp:
    with zipfile.ZipFile(fp, 'w', zipfile.ZIP_DEFLATED, allowZip64=False) as z:
        for name, data in entries:
            zi = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            zi.compress_type = (zipfile.ZIP_STORED
                                if name == 'resources.arsc'
                                else zipfile.ZIP_DEFLATED)
            if zi.compress_type == zipfile.ZIP_STORED:
                base = fp.tell() + 30 + len(name.encode('utf-8'))
                need = (-base) % 4
                if need:
                    # Valid ZIP extra field: 4-byte TLV header + payload.
                    payload_len = need
                    zi.extra = struct.pack('<HH', 0xD935, payload_len) + b'\0' * payload_len
            z.writestr(zi, data)
print(out)
