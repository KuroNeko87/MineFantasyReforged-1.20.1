#!/usr/bin/env python3
"""Forge API floor (D-R4-04, R1-04): the oldest Forge 47 build that provides every Forge class, method and field
MineFantasy's compiled code references.

    python3 tools/forge_floor.py <classes dir> <forge jars dir> <version> [<version> ...]

<classes dir> is MineFantasy's compiled main classes (build/classes/java/main). <forge jars dir> holds, per Forge
version V, the four jars that carry the Forge API: forge-1.20.1-V-universal.jar, fmlcore-1.20.1-V.jar,
javafmllanguage-1.20.1-V.jar and fmlloader-1.20.1-V.jar, as published on maven.minecraftforge.net. The first version
given is the reference (the one MineFantasy is built against): a reference that it cannot resolve either is a
Minecraft member reached through a Forge subclass and is left out. Every other version is checked against the rest.
For each version the script prints what is missing, if anything.
Standard library only.
"""
import os
import struct
import sys
import zipfile

FORGE = ("net/minecraftforge/",)
JARS = ("forge-1.20.1-{v}-universal.jar", "fmlcore-1.20.1-{v}.jar", "javafmllanguage-1.20.1-{v}.jar",
        "fmlloader-1.20.1-{v}.jar")


def parse(data):
    """class file -> (name, super, interfaces, {(name, desc)} members, refs) with refs a set of (kind, owner, name, desc)"""
    pos = 10
    count = struct.unpack(">H", data[8:10])[0]
    cp = [None] * count
    i = 1
    while i < count:
        tag = data[pos]
        if tag == 1:
            n = struct.unpack(">H", data[pos + 1:pos + 3])[0]
            cp[i] = ("utf8", data[pos + 3:pos + 3 + n].decode("utf-8", "replace"))
            pos += 3 + n
        elif tag in (3, 4):
            pos += 5
        elif tag in (5, 6):
            pos += 9
            i += 1
        elif tag == 7:
            cp[i] = ("class", struct.unpack(">H", data[pos + 1:pos + 3])[0])
            pos += 3
        elif tag in (8, 16, 19, 20):
            pos += 3
        elif tag in (9, 10, 11):
            cp[i] = ({9: "field", 10: "method", 11: "method"}[tag],) + struct.unpack(">HH", data[pos + 1:pos + 5])
            pos += 5
        elif tag == 12:
            cp[i] = ("nat",) + struct.unpack(">HH", data[pos + 1:pos + 5])
            pos += 5
        elif tag == 15:
            pos += 4
        elif tag in (17, 18):
            pos += 5
        else:
            raise ValueError(f"constant pool tag {tag}")
        i += 1

    def utf(k):
        return cp[k][1]

    def cls(k):
        return utf(cp[k][1])

    this_cls, super_cls, n_if = struct.unpack(">HHH", data[pos + 2:pos + 8])
    pos += 8
    interfaces = [cls(struct.unpack(">H", data[pos + 2 * j:pos + 2 * j + 2])[0]) for j in range(n_if)]
    pos += 2 * n_if
    members = set()
    for _ in range(2):  # fields, then methods
        n = struct.unpack(">H", data[pos:pos + 2])[0]
        pos += 2
        for _ in range(n):
            _, name, desc, n_attr = struct.unpack(">HHHH", data[pos:pos + 8])
            members.add((utf(name), utf(desc)))
            pos += 8
            for _ in range(n_attr):
                length = struct.unpack(">I", data[pos + 2:pos + 6])[0]
                pos += 6 + length
    refs = set()
    for entry in cp:
        if not entry:
            continue
        if entry[0] == "class":
            name = utf(entry[1])
            if name.startswith(FORGE):
                refs.add(("class", name, "", ""))
        elif entry[0] in ("field", "method"):
            owner = cls(entry[1])
            if owner.startswith(FORGE):
                nat = cp[entry[2]]
                refs.add((entry[0], owner, utf(nat[1]), utf(nat[2])))
    return cls(this_cls), (cls(super_cls) if super_cls else None), interfaces, members, refs


def mfr_refs(classes_dir):
    refs = set()
    for root, _, files in os.walk(classes_dir):
        for f in files:
            if f.endswith(".class"):
                refs |= parse(open(os.path.join(root, f), "rb").read())[4]
    return refs


def forge_index(jars_dir, version):
    """class name -> (super, interfaces, members) over the version's four jars"""
    index = {}
    for pattern in JARS:
        path = os.path.join(jars_dir, pattern.format(v=version))
        if not os.path.exists(path):
            raise FileNotFoundError(path)
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.endswith(".class") and n.startswith(FORGE):
                    name, sup, ifs, members, _ = parse(z.read(n))
                    index[name] = (sup, ifs, members)
    return index


def resolves(index, ref):
    kind, owner, name, desc = ref
    if kind == "class":
        return owner in index
    todo, seen = [owner], set()
    while todo:
        c = todo.pop()
        if c in seen or c not in index:
            continue
        seen.add(c)
        sup, ifs, members = index[c]
        if (name, desc) in members:
            return True
        todo += ([sup] if sup else []) + ifs
    return False


def main():
    if len(sys.argv) < 4:
        print(__doc__)
        return 2
    classes_dir, jars_dir, versions = sys.argv[1], sys.argv[2], sys.argv[3:]
    refs = mfr_refs(classes_dir)
    reference = forge_index(jars_dir, versions[0])
    checked = sorted(r for r in refs if resolves(reference, r))
    left_out = len(refs) - len(checked)
    print(f"{len(refs)} Forge references; {len(checked)} checked ({left_out} not in {versions[0]}'s Forge classes: "
          f"Minecraft members reached through Forge subclasses)")
    for v in versions[1:]:
        index = forge_index(jars_dir, v)
        missing = [r for r in checked if not resolves(index, r)]
        print(f"{v}: {'OK' if not missing else f'{len(missing)} missing'}")
        for kind, owner, name, desc in missing:
            print(f"    {kind} {owner}{'.' + name + desc if name else ''}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
