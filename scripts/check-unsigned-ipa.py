#!/usr/bin/env python3
"""Check that the iOS 16 arm64 IPA leaves main executable signing to the installer."""
import plistlib
import struct
import sys
import zipfile


def check(path):
    with zipfile.ZipFile(path) as ipa:
        if ipa.testzip() is not None:
            raise ValueError("IPA integrity check failed")
        plist_path, = (n for n in ipa.namelist()
                       if n.startswith('Payload/') and n.count('/') == 2
                       and n.endswith('.app/Info.plist'))
        info = plistlib.loads(ipa.read(plist_path))
        app = plist_path.rsplit('/', 1)[0]
        with ipa.open(app + '/' + info['CFBundleExecutable']) as executable:
            magic, cpu, _, _, count, size, _, _ = struct.unpack('<8I', executable.read(32))
            if (magic, cpu) != (0xfeedfacf, 0x0100000c) or size > 4 * 1024 * 1024:
                raise ValueError('Expected a thin arm64 Mach-O')
            commands = executable.read(size)
        offset = 0
        for _ in range(count):
            command, length = struct.unpack_from('<II', commands, offset)
            if length < 8 or length % 8 or offset + length > len(commands):
                raise ValueError('Malformed Mach-O load command')
            if command == 0x1d:
                raise ValueError('Main executable already has LC_CODE_SIGNATURE')
            offset += length
        if offset != size:
            raise ValueError('Malformed Mach-O load command table')
        print(f"{info['CFBundleIdentifier']} build {info['CFBundleVersion']}: main executable unsigned")


if __name__ == '__main__':
    check(sys.argv[1])
