#!/usr/bin/env python3
"""
Converts the data of the CEC 2013 LSGO benchmark functions from the MATLAB files of the official
package (lsgo_2013_benchmarks.zip, folder matlab/datafiles) into the text files that the plugin
reads.

Every variable <name> of matlab/datafiles/fNN.mat becomes the file <output>/fNN/<name>.txt: one
line per row of the matrix, the values of a row separated by commas. A value is written as an
integer if it is one, otherwise in the shortest notation that reads back as the same double, so
the conversion is exact. The values are not changed, e.g. the permutation p keeps MATLAB's indices
starting at 1.

Needs Python 3 only (the MAT files are version 5, which the standard library can read).

Usage: convert-lsgo-data.py <lsgo_2013_benchmarks.zip> <output folder>
"""

import hashlib
import struct
import sys
import zipfile
import zlib
from pathlib import Path

# SHA-256 of the archive the committed data were converted from
EXPECTED_SHA256 = "d74adfce7524125ea582932b727c465d2309f449b9c512665255b858e2edfc52"

DATA_FOLDER = "lsgo_2013_benchmarks/matlab/datafiles/"

# MAT-file version 5 data types: struct format character and size in bytes
NUMERIC_TYPES = {
    1: ("b", 1),   # miINT8
    2: ("B", 1),   # miUINT8
    3: ("h", 2),   # miINT16
    4: ("H", 2),   # miUINT16
    5: ("i", 4),   # miINT32
    6: ("I", 4),   # miUINT32
    7: ("f", 4),   # miSINGLE
    9: ("d", 8),   # miDOUBLE
    12: ("q", 8),  # miINT64
    13: ("Q", 8),  # miUINT64
}
MI_MATRIX = 14
MI_COMPRESSED = 15

# array classes that hold numbers (mxDOUBLE_CLASS ... mxUINT64_CLASS)
NUMERIC_CLASSES = range(6, 16)


def elements(data, endian):
    """Yields (type, payload) of the data elements in data."""
    position = 0
    while position + 8 <= len(data):
        (first,) = struct.unpack_from(endian + "I", data, position)
        if first >> 16:
            # small data element: type and size in the first 4 bytes, the data in the next 4
            data_type, size = first & 0xFFFF, first >> 16
            yield data_type, data[position + 4:position + 4 + size]
            position += 8
        else:
            data_type, size = struct.unpack_from(endian + "II", data, position)
            yield data_type, data[position + 8:position + 8 + size]
            # elements are aligned to 8 bytes, compressed ones are not padded
            padding = 0 if data_type == MI_COMPRESSED else (-size) % 8
            position += 8 + size + padding


def numbers(data_type, payload, endian):
    code, size = NUMERIC_TYPES[data_type]
    return list(struct.unpack(endian + code * (len(payload) // size), payload))


def matrix(payload, endian):
    """Returns (name, rows) of a miMATRIX element."""
    parts = list(elements(payload, endian))
    flags = numbers(parts[0][0], parts[0][1], endian)
    array_class = flags[0] & 0xFF
    complex_flag = flags[0] & 0x800
    if array_class not in NUMERIC_CLASSES or complex_flag:
        raise ValueError(f"unsupported array class {array_class} (complex: {bool(complex_flag)})")

    dimensions = numbers(parts[1][0], parts[1][1], endian)
    if len(dimensions) != 2:
        raise ValueError(f"unsupported dimensions {dimensions}")
    name = parts[2][1].decode("ascii")
    values = numbers(parts[3][0], parts[3][1], endian)

    row_count, column_count = dimensions
    if len(values) != row_count * column_count:
        raise ValueError(f"{name}: {len(values)} values for dimensions {dimensions}")

    # MATLAB stores matrices column by column
    rows = [[values[column * row_count + row] for column in range(column_count)] for row in range(row_count)]
    return name, rows


def variables(content):
    """Returns the variables of a MAT file (version 5) as a dict name -> rows."""
    if len(content) < 128 or content[124:126] != b"\x00\x01" and content[124:126] != b"\x01\x00":
        raise ValueError("not a MAT file of version 5")
    endian = "<" if content[126:128] == b"IM" else ">"

    result = {}
    for data_type, payload in elements(content[128:], endian):
        if data_type == MI_COMPRESSED:
            data_type, payload = next(elements(zlib.decompress(payload), endian))
        if data_type != MI_MATRIX:
            raise ValueError(f"unsupported data element of type {data_type}")
        name, rows = matrix(payload, endian)
        result[name] = rows
    return result


def text(value):
    if float(value).is_integer() and abs(value) < 2 ** 53:
        return str(int(value))
    return repr(float(value))


def main(archive, output):
    content = Path(archive).read_bytes()
    digest = hashlib.sha256(content).hexdigest()
    if digest != EXPECTED_SHA256:
        sys.exit(f"{archive}: SHA-256 {digest}, expected {EXPECTED_SHA256}")

    with zipfile.ZipFile(archive) as zip_file:
        files = sorted(name for name in zip_file.namelist() if name.startswith(DATA_FOLDER) and name.endswith(".mat"))
        for name in files:
            function = Path(name).stem
            folder = Path(output) / function
            folder.mkdir(parents=True, exist_ok=True)
            for variable, rows in sorted(variables(zip_file.read(name)).items()):
                lines = [",".join(text(value) for value in row) for row in rows]
                (folder / f"{variable}.txt").write_text("\n".join(lines) + "\n", encoding="ascii")
                print(f"{function}/{variable}.txt: {len(rows)} x {len(rows[0]) if rows else 0}")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
