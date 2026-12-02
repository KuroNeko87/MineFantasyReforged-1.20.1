"""
Converts the geometry of a 1.12.2 ModelBase (ModelRenderer boxes, rotation points, angles, mirror flags and addChild
links) into 1.20.1 LayerDefinition code: a createBodyLayer() method and the statements that bind ModelPart fields from
the baked root. Animation code is ported by hand.

usage: python3 tools/convert_models.py <Model.java> [<texture width> <texture height>]
Prints the generated Java to stdout.
"""
import re
import sys

NUM = r"-?[\d.]+F?"


def num(text, variables):
    text = text.strip()
    if text in variables:
        return variables[text]
    text = text.rstrip("Ff").rstrip("Dd")
    try:
        return float(text)
    except ValueError:
        return 0.0


def fmt(value):
    if value == int(value):
        return f"{int(value)}F"
    return f"{value!r}F"


def parse(path):
    src = open(path, encoding="utf-8-sig").read()
    # constructor body: the constructor that creates ModelRenderers
    start = src.index("new ModelRenderer")
    start = src.rindex("{", 0, start)
    depth, i = 0, start
    while True:
        if src[i] == "{":
            depth += 1
        elif src[i] == "}":
            depth -= 1
            if depth == 0:
                break
        i += 1
    body = src[start:i]
    variables = {}
    for m in re.finditer(r"float (\w+) = (" + NUM + r");", body):
        variables[m.group(1)] = num(m.group(2), {})
    tw = th = None
    m = re.search(r"textureWidth = (\d+)", body)
    if m:
        tw = int(m.group(1))
    m = re.search(r"textureHeight = (\d+)", body)
    if m:
        th = int(m.group(1))
    parts = {}
    order = []
    children = {}
    parent = {}
    for line in body.split("\n"):
        line = line.strip()
        if line.startswith("//"):
            continue
        m = re.match(r"(?:this\.)?(\w+) = new ModelRenderer\(this(?:, (\d+), (\d+))?\);", line)
        if m:
            name = m.group(1)
            parts[name] = {"u": int(m.group(2) or 0), "v": int(m.group(3) or 0), "mirror": False, "boxes": [],
                           "pivot": (0.0, 0.0, 0.0), "rot": [0.0, 0.0, 0.0]}
            order.append(name)
            continue
        m = re.match(r"(?:this\.)?(\w+)\.setTextureOffset\((\d+), (\d+)\)", line)
        if m and m.group(1) in parts:
            parts[m.group(1)]["u"], parts[m.group(1)]["v"] = int(m.group(2)), int(m.group(3))
        m = re.match(r"(?:this\.)?(\w+)\.mirror = (true|false);", line)
        if m and m.group(1) in parts:
            parts[m.group(1)]["mirror"] = m.group(2) == "true"
            continue
        m = re.match(r"(?:this\.)?(\w+)\.setTextureOffset\((\d+), (\d+)\)\.addBox\(([^)]*)\);", line)
        if m and m.group(1) in parts:
            parts[m.group(1)]["u"], parts[m.group(1)]["v"] = int(m.group(2)), int(m.group(3))
            line = f"{m.group(1)}.addBox({m.group(4)});"
        m = re.match(r"(?:this\.)?(\w+)\.addBox\(([^)]*)\);", line)
        if m and m.group(1) in parts:
            p = parts[m.group(1)]
            args = [a.strip() for a in m.group(2).split(",")]
            box = [num(a, variables) for a in args[:6]]
            inflate = num(args[6], variables) if len(args) > 6 else 0.0
            p["boxes"].append((p["u"], p["v"], p["mirror"], box, inflate))
            continue
        m = re.match(r"(?:this\.)?(\w+)\.setRotationPoint\(([^)]*)\);", line)
        if m and m.group(1) in parts:
            parts[m.group(1)]["pivot"] = tuple(num(a, variables) for a in m.group(2).split(","))
            continue
        m = re.match(r"(?:this\.)?setRotat\w*\((?:this\.)?(\w+), ([^)]*)\);", line)
        if m and m.group(1) in parts:
            parts[m.group(1)]["rot"] = [num(a, variables) for a in m.group(2).split(",")]
            continue
        m = re.match(r"(?:this\.)?(\w+)\.rotateAngle([XYZ]) = (" + NUM + r");", line)
        if m and m.group(1) in parts:
            parts[m.group(1)]["rot"]["XYZ".index(m.group(2))] = num(m.group(3), variables)
            continue
        m = re.match(r"(?:this\.)?(\w+)\.addChild\((?:this\.)?(\w+)\);", line)
        if m:
            if m.group(2) not in children.setdefault(m.group(1), []):
                children[m.group(1)].append(m.group(2))
            parent[m.group(2)] = m.group(1)
    return parts, order, children, parent, tw, th


def generate(path, tw=None, th=None):
    parts, order, children, parent, ptw, pth = parse(path)
    tw = tw or ptw or 64
    th = th or pth or 32
    out = []
    out.append("\tpublic static LayerDefinition createBodyLayer()")
    out.append("\t{")
    out.append("\t\tMeshDefinition mesh = new MeshDefinition();")
    out.append("\t\tPartDefinition root = mesh.getRoot();")

    seen = {}

    def emit(name, holder):
        seen[name] = seen.get(name, 0) + 1
        p = parts[name]
        cubes = "CubeListBuilder.create()"
        for u, v, mirror, box, inflate in p["boxes"]:
            cubes += f".texOffs({u}, {v})" + (".mirror()" if mirror else ".mirror(false)")
            x, y, z, w, h, d = box
            if inflate:
                cubes += f".addBox({fmt(x)}, {fmt(y)}, {fmt(z)}, {fmt(w)}, {fmt(h)}, {fmt(d)}, new CubeDeformation({fmt(inflate)}))"
            else:
                cubes += f".addBox({fmt(x)}, {fmt(y)}, {fmt(z)}, {fmt(w)}, {fmt(h)}, {fmt(d)})"
        px, py, pz = p["pivot"]
        rx, ry, rz = p["rot"]
        pose = f"PartPose.offsetAndRotation({fmt(px)}, {fmt(py)}, {fmt(pz)}, {fmt(rx)}, {fmt(ry)}, {fmt(rz)})"
        var = "p_" + name + ("" if seen[name] == 1 else f"_{seen[name]}")
        kids = children.get(name, [])
        decl = f"PartDefinition {var} = " if kids else ""
        out.append(f"\t\t{decl}{holder}.addOrReplaceChild(\"{name.lower()}\", {cubes}, {pose});")
        for kid in kids:
            emit(kid, var)

    roots = [n for n in order if n not in parent]
    for r in roots:
        emit(r, "root")
    out.append(f"\t\treturn LayerDefinition.create(mesh, {tw}, {th});")
    out.append("\t}")
    out.append("")
    out.append("\t// bind fields (constructor):")
    out.append("\t// this.root = root;")

    bound = {}
    extra = []

    def bind(name, expr):
        bound[name] = bound.get(name, 0) + 1
        field = name if bound[name] == 1 else f"{name}_{bound[name]}"
        if bound[name] > 1:
            extra.append(field)
        out.append(f"\t\tthis.{field} = {expr};")
        for kid in children.get(name, []):
            bind(kid, f"this.{field}.getChild(\"{kid.lower()}\")")

    for r in roots:
        bind(r, f"root.getChild(\"{r.lower()}\")")
    out.append("")
    out.append("\t// fields:")
    for n in order + extra:
        out.append(f"\tpublic final ModelPart {n};")
    out.append("")
    out.append("\t// roots: " + ", ".join(roots))
    return "\n".join(out)


if __name__ == "__main__":
    args = sys.argv[1:]
    print(generate(args[0], int(args[1]) if len(args) > 1 else None, int(args[2]) if len(args) > 2 else None))
