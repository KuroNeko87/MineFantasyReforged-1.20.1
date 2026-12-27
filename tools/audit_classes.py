#!/usr/bin/env python3
"""
Bytecode boundary check (Athenaeum V13, adapted): reads the compiled classes, not the source, so lambdas, method
references and descriptors count too.

  B1  classes of optional mods are referenced only inside minefantasy/mfr/compat/<that mod>/
  B2  client-only Minecraft classes (net/minecraft/client/, com/mojang/blaze3d/) are referenced from common code only
      in methods marked @OnlyIn(Dist.CLIENT), or in places reviewed and listed in tools/client_refs_allowlist.txt
      (each line: "<class>#<method>  <reason>"). Client code = packages minefantasy/mfr/client/ and compat/jei/.
  B3  every allowlist line still matches something (stale entries are reported)

Usage: python tools/audit_classes.py <classes folder or jar>
The device verification script runs it on the release jar's classes (deobfuscated build/classes/java/main).
"""
import os
import struct
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ALLOWLIST = os.path.join(ROOT, "tools", "client_refs_allowlist.txt")
OWN = "minefantasy/mfr/"
FOREIGN = {
    "mezz/jei/": "jei",
    "vectorwing/farmersdelight/": "farmersdelight",
    "sfiomn/legendarysurvivaloverhaul/": "lso",
    "net/bettercombat/": "bettercombat",
    "net/createmod/ponder/": "ponder",
    "net/createmod/catnip/": "ponder",
    "dev/engine_room/flywheel/": "ponder",
    "com/simibubi/create/": "create",
    "yesman/epicfight/": "epicfight",
}
CLIENT_PREFIXES = ("net/minecraft/client/", "com/mojang/blaze3d/")
CLIENT_CODE = (OWN + "client/", OWN + "compat/jei/", OWN + "compat/ponder/")
ONLY_IN = "Lnet/minecraftforge/api/distmarker/OnlyIn;"

# operand sizes of the JVM opcodes (-1 = variable: tableswitch, lookupswitch, wide)
OPLEN = [0] * 256
for op in list(range(0x00, 0x10)) + list(range(0x1a, 0x36)) + list(range(0x3b, 0x84)) + list(range(0x85, 0x99)) \
        + list(range(0xac, 0xb2)) + [0xbe, 0xbf, 0xc2, 0xc3]:
    OPLEN[op] = 0
for op in [0x10, 0x12] + list(range(0x15, 0x1a)) + list(range(0x36, 0x3b)) + [0xa9, 0xbc]:
    OPLEN[op] = 1
for op in [0x11, 0x13, 0x14, 0x84] + list(range(0x99, 0xa9)) + list(range(0xb2, 0xb9)) + [0xbb, 0xbd, 0xc0, 0xc1, 0xc6, 0xc7]:
    OPLEN[op] = 2
OPLEN[0xc5] = 3
OPLEN[0xb9] = OPLEN[0xba] = 4
OPLEN[0xc8] = OPLEN[0xc9] = 4
OPLEN[0xaa] = OPLEN[0xab] = OPLEN[0xc4] = -1
CP_OPS = {0x12: 1, 0x13: 2, 0x14: 2, 0xb2: 2, 0xb3: 2, 0xb4: 2, 0xb5: 2, 0xb6: 2, 0xb7: 2, 0xb8: 2, 0xb9: 2, 0xba: 2,
          0xbb: 2, 0xbd: 2, 0xc0: 2, 0xc1: 2, 0xc5: 2}


class ClassFile:
    def __init__(self, data):
        self.d, self.p = data, 0
        if self.u4() != 0xCAFEBABE:
            raise ValueError("not a class file")
        self.p += 4
        n = self.u2()
        self.cp = [None] * n
        i = 1
        while i < n:
            tag = self.u1()
            if tag == 1:
                ln = self.u2(); self.cp[i] = ("utf8", self.d[self.p:self.p + ln].decode("utf-8", "replace")); self.p += ln
            elif tag in (3, 4):
                self.p += 4
            elif tag in (5, 6):
                self.p += 8; i += 1
            elif tag in (7, 8, 16, 19, 20):
                self.cp[i] = (tag, self.u2())
            elif tag in (9, 10, 11, 12, 17, 18):
                self.cp[i] = (tag, self.u2(), self.u2())
            elif tag == 15:
                self.p += 1; self.cp[i] = (tag, self.u2())
            else:
                raise ValueError(f"constant pool tag {tag}")
            i += 1
        self.p += 2
        self.name = self.class_name(self.u2())
        self.p += 2
        n_interfaces = self.u2()
        self.p += 2 * n_interfaces  # (augmented assignment would read p before u2() advances it)
        self.fields = [self.member() for _ in range(self.u2())]
        self.methods = [self.member() for _ in range(self.u2())]
        self.class_attrs = [self.attr() for _ in range(self.u2())]

    def u1(self):
        v = self.d[self.p]; self.p += 1; return v

    def u2(self):
        v = struct.unpack_from(">H", self.d, self.p)[0]; self.p += 2; return v

    def u4(self):
        v = struct.unpack_from(">I", self.d, self.p)[0]; self.p += 4; return v

    def utf(self, i):
        e = self.cp[i]
        return e[1] if e and e[0] == "utf8" else ""

    def class_name(self, i):
        e = self.cp[i]
        return self.utf(e[1]) if e and e[0] == 7 else ""

    def attr(self):
        name = self.utf(self.u2()); ln = self.u4(); body = self.d[self.p:self.p + ln]; self.p += ln
        return name, body

    def member(self):
        self.p += 2
        name, desc = self.utf(self.u2()), self.utf(self.u2())
        attrs = [self.attr() for _ in range(self.u2())]
        return name, desc, attrs

    def refs_of_index(self, i, seen=None):
        """all strings (class names, descriptors) reachable from a constant pool entry"""
        seen = seen if seen is not None else set()
        if i in seen or not (0 < i < len(self.cp)) or self.cp[i] is None:
            return []
        seen.add(i)
        e = self.cp[i]
        if e[0] == "utf8":
            return [e[1]]
        out = []
        for sub in e[1:]:
            out += self.refs_of_index(sub, seen)
        return out

    def code_refs(self, code_attr):
        body = code_attr
        code_len = struct.unpack_from(">I", body, 4)[0]
        code = body[8:8 + code_len]
        out, pc = [], 0
        while pc < len(code):
            op = code[pc]
            if op in CP_OPS:
                idx = code[pc + 1] if CP_OPS[op] == 1 else struct.unpack_from(">H", code, pc + 1)[0]
                out += self.refs_of_index(idx)
            n = OPLEN[op]
            if n >= 0:
                pc += 1 + n
            elif op == 0xc4:  # wide
                pc += 6 if code[pc + 1] == 0x84 else 4
            else:
                pad = (4 - (pc + 1) % 4) % 4
                base = pc + 1 + pad
                if op == 0xaa:
                    lo, hi = struct.unpack_from(">ii", code, base + 4)
                    pc = base + 12 + 4 * (hi - lo + 1)
                else:
                    npairs = struct.unpack_from(">i", code, base + 4)[0]
                    pc = base + 8 + 8 * npairs
        # exception handler types
        p = 8 + code_len
        n_exc = struct.unpack_from(">H", body, p)[0]
        for k in range(n_exc):
            ct = struct.unpack_from(">H", body, p + 2 + 8 * k + 6)[0]
            if ct:
                out += self.refs_of_index(ct)
        return out


def has_only_in_client(attrs):
    for name, body in attrs:
        if name in ("RuntimeVisibleAnnotations", "RuntimeInvisibleAnnotations") and ONLY_IN.encode() in body \
                and b"CLIENT" in body:
            return True
    return False


def mentions(strings, prefixes):
    found = set()
    for s in strings:
        for pref in prefixes:
            if pref in s:
                # cut the class name out of a descriptor or signature
                start = s.find(pref)
                end = start
                while end < len(s) and s[end] not in ";<>()[ ":
                    end += 1
                found.add(s[start:end])
    return found


def load(target):
    if os.path.isdir(target):
        for dirpath, _, files in os.walk(target):
            for f in files:
                if f.endswith(".class"):
                    with open(os.path.join(dirpath, f), "rb") as fh:
                        yield fh.read()
    else:
        with zipfile.ZipFile(target) as z:
            for n in z.namelist():
                if n.endswith(".class"):
                    yield z.read(n)


def main():
    if len(sys.argv) != 2:
        print(__doc__); sys.exit(2)
    allow = {}
    if os.path.exists(ALLOWLIST):
        for line in open(ALLOWLIST, encoding="utf-8"):
            line = line.strip()
            if line and not line.startswith("#"):
                key = line.split()[0]
                allow[key] = False
    problems, n_classes, client_methods = [], 0, 0
    for data in load(sys.argv[1]):
        cf = ClassFile(data)
        if not cf.name.startswith(OWN):
            continue
        n_classes += 1
        # B1: every string in the class (constant pool) - covers code, descriptors, signatures, annotations
        all_strings = [e[1] for e in cf.cp if e and e[0] == "utf8"]
        for pref, mod in FOREIGN.items():
            if mentions(all_strings, [pref]) and not cf.name.startswith(f"{OWN}compat/{mod}/"):
                problems.append(f"[B1] {cf.name} references {mod} ({pref}) outside compat/{mod}/")
        # B2: client classes from common code
        if cf.name.startswith(CLIENT_CODE) or has_only_in_client(cf.class_attrs):
            continue
        for fname, fdesc, fattrs in cf.fields:
            if mentions([fdesc] + [b.decode("latin-1") for n, b in fattrs if n == "Signature"], CLIENT_PREFIXES) \
                    and not has_only_in_client(fattrs):
                key = f"{cf.name}#{fname}"
                if key in allow:
                    allow[key] = True
                else:
                    problems.append(f"[B2] field {key} has a client type in a common class")
        for mname, mdesc, mattrs in cf.methods:
            refs = [mdesc]
            for an, body in mattrs:
                if an == "Code":
                    refs += cf.code_refs(body)
            hits = mentions(refs, CLIENT_PREFIXES)
            if not hits:
                continue
            client_methods += 1
            if has_only_in_client(mattrs):
                continue
            key = f"{cf.name}#{mname}"
            if key in allow:
                allow[key] = True
            else:
                problems.append(f"[B2] {key} uses client classes in a common class: {', '.join(sorted(hits)[:3])}")
    for key, used in allow.items():
        if not used:
            problems.append(f"[B3] allowlist entry no longer matches: {key}")
    print(f"audit_classes: {n_classes} classes, {client_methods} common methods touching client classes, "
          f"{len(allow)} allowlisted")
    if problems:
        print("\n".join(problems))
        print(f"audit_classes: {len(problems)} problem(s)")
        sys.exit(1)
    print("audit_classes: OK")


if __name__ == "__main__":
    main()
