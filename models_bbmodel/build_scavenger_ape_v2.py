"""
Build a Rain World Scavenger-style Ape bbmodel using the user's exact monkey head.
Anatomy:
- Cranium + Snout + 4 Ears from MACACO CABEÇA (preserved exactly)
- Spine quills fanning from crown through nape
- Long powerful arms hanging to ground (knuckle walk)
- Crouched digitigrade legs
- Short hunched torso
- Sparse tail (vestigial)
- Tribal mask overlay plate at face front
"""

import json, uuid, zlib, struct, os

OUT = r"c:\Mods developer\aliendimensions-template-1.21.1\models_bbmodel"
TEX_DIR = r"c:\Mods developer\aliendimensions-template-1.21.1\src\main\resources\assets\aliendimensions\textures\entity\heads"

def uid(): return str(uuid.uuid4())

# ── PNG helpers ──────────────────────────────────────────────────────────────
def _chunk(tag, data):
    crc = zlib.crc32(tag + data) & 0xFFFFFFFF
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

def make_png(w, h, pixels):
    """pixels: flat list of (r,g,b,a) tuples, row-major top-left"""
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r,g,b,a = pixels[y*w+x]
            raw += bytes([r,g,b,a])
    comp = zlib.compress(bytes(raw))
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    return (b"\x89PNG\r\n\x1a\n"
            + _chunk(b"IHDR", ihdr)
            + _chunk(b"IDAT", comp)
            + _chunk(b"IEND", b""))

def solid(w, h, r, g, b, a=255):
    return [(r,g,b,a)] * (w*h)

def transparent(w, h):
    return [(0,0,0,0)] * (w*h)

def make_texture_pixels(w, h, regions):
    """
    regions: list of (x0,y0,x1,y1, r,g,b,a)
    Paint each region solid, rest transparent.
    """
    px = [(0,0,0,0)] * (w*h)
    for (x0,y0,x1,y1,r,g,b,a) in regions:
        for ry in range(y0, y1):
            for rx in range(x0, x1):
                if 0 <= rx < w and 0 <= ry < h:
                    px[ry*w+rx] = (r,g,b,a)
    return px

# ── Cube builder ─────────────────────────────────────────────────────────────
def cube(name, fr, to, uv, origin=None, rot=None, mirror=False, color=0):
    dx = to[0]-fr[0]; dy = to[1]-fr[1]; dz = to[2]-fr[2]
    if origin is None:
        origin = [fr[0]+dx/2, fr[1]+dy/2, fr[2]+dz/2]
    u,v = uv
    # box_uv face layout (east,west,up,down,north,south)
    if not mirror:
        faces = {
            "north": {"uv":[u+dz,       v+dz,       u+dz+dx,     v+dz+dy],     "texture":0},
            "east":  {"uv":[u,           v+dz,       u+dz,         v+dz+dy],     "texture":0},
            "south": {"uv":[u+2*dz+dx,  v+dz,       u+2*dz+2*dx, v+dz+dy],     "texture":0},
            "west":  {"uv":[u+dz+dx,    v+dz,       u+2*dz+dx,   v+dz+dy],     "texture":0},
            "up":    {"uv":[u+dz,       v,           u+dz+dx,     v+dz],         "texture":0},
            "down":  {"uv":[u+dz+dx,   v,           u+2*dz+dx,   v+dz],         "texture":0},
        }
    else:
        faces = {
            "north": {"uv":[u+dz+dx,   v+dz,       u+dz,         v+dz+dy],     "texture":0},
            "east":  {"uv":[u+2*dz+dx, v+dz,       u+dz+dx,     v+dz+dy],     "texture":0},
            "south": {"uv":[u+2*dz+2*dx,v+dz,      u+2*dz+dx,   v+dz+dy],     "texture":0},
            "west":  {"uv":[u+dz,       v+dz,       u,           v+dz+dy],     "texture":0},
            "up":    {"uv":[u+dz,       v+dz,       u+dz+dx,     v],           "texture":0},
            "down":  {"uv":[u+dz+dx,   v,           u+2*dz+dx,   v+dz],       "texture":0},
        }
    c = {
        "name": name, "box_uv": True, "locked": False, "export": True,
        "from": list(fr), "to": list(to), "origin": list(origin),
        "uv_offset": list(uv), "color": color, "type": "cube", "uuid": uid(),
        "faces": faces
    }
    if rot: c["rotation"] = list(rot)
    if mirror: c["mirror_uv"] = True
    return c

def group(name, origin, children, pivot=None, rot=None, visible=True):
    if pivot is None: pivot = origin
    g = {
        "name": name, "origin": list(origin), "children": children,
        "uuid": uid(), "export": True, "isOpen": True, "visibility": visible,
    }
    if rot: g["rotation"] = list(rot)
    return g

# ═══════════════════════════════════════════════════════════════════════════════
# MONKEY HEAD (preserved exactly from MACACO CABEÇA - Converted(1).bbmodel)
# Cranium: from=[-4,13,-5] to=[4,21,3]  origin=[-2,13,1]  uv=[0,48]  mirror=True
# Snout:   from=[-3,13,-7] to=[3,17,-5] origin=[-2,9,-6]  uv=[32,58]
# ear_r_upper: from=[4,16,-3]  to=[6,20,0]   origin=[0,13,1]  uv=[8,42]
# ear_r_lower: from=[4,14,-1]  to=[7,16,2]   origin=[0,13,1]  uv=[20,45]
# ear_l_upper: from=[-6,16,-3] to=[-4,20,0]  origin=[0,13,1]  uv=[8,36] mirror=True
# ear_l_lower: from=[-7,14,-1] to=[-4,16,2]  origin=[0,13,1]  uv=[20,39]
# ═══════════════════════════════════════════════════════════════════════════════

def macaco_head_group():
    cranium  = cube("cranium",      [-4,13,-5], [4,21,3],  [0,48],  origin=[-2,13,1],  mirror=True,  color=4)
    snout    = cube("snout",        [-3,13,-7], [3,17,-5], [32,58], origin=[-2,9,-6],                color=4)
    ear_r_up = cube("ear_r_upper",  [4,16,-3],  [6,20,0],  [8,42],  origin=[0,13,1],                color=4)
    ear_r_lo = cube("ear_r_lower",  [4,14,-1],  [7,16,2],  [20,45], origin=[0,13,1],                color=4)
    ear_l_up = cube("ear_l_upper",  [-6,16,-3], [-4,20,0], [8,36],  origin=[0,13,1],  mirror=True,  color=4)
    ear_l_lo = cube("ear_l_lower",  [-7,14,-1], [-4,16,2], [20,39], origin=[0,13,1],                color=4)
    return group("head", [0,13,0], [cranium, snout, ear_r_up, ear_r_lo, ear_l_up, ear_l_lo])

def spine_quills():
    """Fan of quills from crown through nape down to mid-back"""
    quills = []
    # 5 quills: each slightly longer toward back, fanned at different y angles
    # Mounted on the cranium top, at Y≈21, spill back
    # Quill = thin flat plane (height 5, depth 1) rotated progressively
    quill_data = [
        # name, from, to, uv, origin, rot
        ("quill_1", [-0.5,21,-2],  [0.5,26,-2],  [0,0],   [0,21,-2],  [0,0,0]),       # straight up from crown
        ("quill_2", [-0.5,20,-1],  [0.5,25,2],   [4,0],   [0,20,-1],  [0.3,0,0]),     # swept back slightly
        ("quill_3", [-0.5,19,1],   [0.5,24,4],   [8,0],   [0,19,1],   [0.5,0,0]),     # more swept back
        ("quill_4", [-0.5,18,3],   [0.5,23,6],   [12,0],  [0,18,3],   [0.65,0,0]),    # nape area
        ("quill_5", [-0.5,17,5],   [0.5,22,7],   [16,0],  [0,17,5],   [0.78,0,0]),    # very swept back
    ]
    for (n, fr, to, uv, orig, rot) in quill_data:
        quills.append(cube(n, fr, to, uv, origin=orig, rot=rot, color=1))
    return group("quills", [0,21,0], quills)

def neck_group():
    """Short neck connecting head to torso at ~Y=12"""
    neck_lo = cube("neck_lower", [-2,8,  -2], [2,12,2],  [20,0], origin=[0,8,0], color=5)
    neck_up = cube("neck_upper", [-1.5,12,-2],[1.5,14,2],[28,0], origin=[0,12,0], color=5)
    return group("neck", [0,8,0], [neck_lo, neck_up])

def torso_group():
    """Hunched chest + small abdomen"""
    chest   = cube("chest",   [-4,4,-3],  [4,10,3],  [0,8],  origin=[0,7,0], color=5)
    abdomen = cube("abdomen", [-3,0,-2],  [3,5,2.5], [24,8], origin=[0,2,0], color=5)
    return group("torso", [0,7,0], [chest, abdomen])

def arm_group(side):
    """Very long primate arm - reaches to ground. side='L' or 'R'"""
    sx = 1 if side == 'L' else -1
    # Upper arm from shoulder (Y=9) swings down to Y=4
    # Forearm continues to Y=0 (ground level for knuckle-walk)
    uv_base = 0 if side == 'L' else 16
    uv_fore = 0 if side == 'L' else 16
    shoulder = cube(f"upper_arm_{side}", [sx*2,4,-1.5], [sx*5,9,1.5], [uv_base,32], origin=[sx*3.5,9,0], color=3)
    forearm  = cube(f"forearm_{side}",   [sx*2,0,-1],   [sx*5,4,1],   [uv_fore,40], origin=[sx*3.5,4,0], color=3)
    knuckle  = cube(f"knuckle_{side}",   [sx*2,-1,-2],  [sx*5,0,2],   [uv_base,48], origin=[sx*3.5,0,0], color=2)
    # Fingers (3 simplified)
    f1 = cube(f"finger1_{side}", [sx*2,-3,-1.5],[sx*3,-1,0.5], [uv_base+8,48], origin=[sx*2.5,-1,0], color=2)
    f2 = cube(f"finger2_{side}", [sx*3,-3,-0.5],[sx*4,-1,1.5], [uv_base+12,48],origin=[sx*3.5,-1,0], color=2)
    f3 = cube(f"finger3_{side}", [sx*4,-3,-1],  [sx*5,-1,1],   [uv_base+16,48],origin=[sx*4.5,-1,0], color=2)
    return group(f"arm_{side}", [sx*3.5,9,0], [shoulder, forearm, knuckle, f1, f2, f3])

def leg_group(side):
    """Crouched digitigrade back legs - spring-loaded"""
    sx = 1 if side == 'L' else -1
    uv_base = 0 if side == 'L' else 20
    # Thigh: angled forward-down from hip (Y=5) to knee (Y=2)
    thigh = cube(f"thigh_{side}",  [sx*1,2,-1.5], [sx*4,6,1.5], [uv_base,56],   origin=[sx*2.5,5,0], rot=[-0.3,0,0], color=5)
    # Shin: angled back-down from knee to heel (Y=0)
    shin  = cube(f"shin_{side}",   [sx*1,0,-0.5], [sx*4,3,2.5], [uv_base+8,56], origin=[sx*2.5,2,0], rot=[0.4,0,0], color=5)
    # Foot: flat digitigrade pad
    foot  = cube(f"foot_{side}",   [sx*1,-0.5,-3],[sx*4,0,2],   [uv_base+16,56],origin=[sx*2.5,0,0], color=2)
    return group(f"leg_{side}", [sx*2.5,5,0], [thigh, shin, foot])

def mask_group():
    """Tribal vulture mask plate - flat overlay at face front Z=-7"""
    mask_plate = cube("mask_plate", [-3,13,-8], [3,19,-7], [40,0], origin=[0,16,-7.5], color=6)
    # Horn tufts left and right
    horn_l = cube("mask_horn_l", [2,18,-8], [4,21,-7], [52,0], origin=[3,19,-7.5], color=6)
    horn_r = cube("mask_horn_r", [-4,18,-8],[-2,21,-7],[58,0], origin=[-3,19,-7.5], color=6)
    # Beak bump on mask
    mask_beak = cube("mask_beak", [-1,14,-9],[1,16,-8],[40,8], origin=[0,15,-8.5], color=6)
    return group("mask", [0,16,-7.5], [mask_plate, horn_l, horn_r, mask_beak])

# ═══════════════════════════════════════════════════════════════════════════════
# ASSEMBLE MODEL
# ═══════════════════════════════════════════════════════════════════════════════

def build_scavenger_ape():
    head = macaco_head_group()
    quills = spine_quills()
    neck = neck_group()
    torso = torso_group()
    arm_l = arm_group('L')
    arm_r = arm_group('R')
    leg_l = leg_group('L')
    leg_r = leg_group('R')
    mask = mask_group()

    # Connect head + quills + mask to neck top
    neck_assembly = group("neck_assembly", [0,8,0], [neck, head, quills, mask])
    
    # Full creature from root
    root_children = [torso, neck_assembly, arm_l, arm_r, leg_l, leg_r]
    root = group("root", [0,7,0], root_children)

    # Collect all cube UUIDs
    def collect_uuids(node):
        ids = []
        if isinstance(node, dict):
            if node.get("type") == "cube":
                ids.append(node["uuid"])
            for child in node.get("children", []):
                ids.extend(collect_uuids(child))
        return ids

    all_uuids = collect_uuids(root)

    # Texture: 64x64 body atlas (brown-grey tones matching monkey)
    # Regions: (x0,y0,x1,y1, r,g,b,a)
    FUR_DARK  = (60, 50, 45, 255)   # dark brown fur
    FUR_MID   = (100, 85, 75, 255)  # mid brown
    FUR_LIGHT = (150,130,115, 255)  # highlight
    SKIN      = (80, 65, 55, 255)   # bare skin (face/palms)
    MASK_COL  = (40, 35, 30, 255)   # mask - dark bone
    MASK_ACC  = (200, 170, 50, 255) # mask accent gold

    px = make_texture_pixels(64, 64, [
        # Neck
        (0,0, 40,8,   *FUR_MID),
        # Torso/chest
        (0,8, 32,16,  *FUR_DARK),
        # Arms
        (0,32,32,56,  *FUR_MID),
        # Legs
        (0,56,40,64,  *FUR_DARK),
        # Quills
        (0,0, 24,4,   36,30,25,255),  # very dark
        # Mask plate
        (40,0,64,16,  *MASK_COL),
        (40,0,52,2,   *MASK_ACC),   # accent stripe top
        # Head - reference colors from macaco (from ref_macaco_cabeca.png: grey)
        (0,36,64,64,  *FUR_MID),
    ])
    tex_png = make_png(64, 64, px)
    
    # Emissive - cyan pupils
    em_px = make_texture_pixels(64, 64, [
        # Eye glow (small spots on cranium face area ~ uv [0,48] block)
        (3,52,6,55,   0,255,220,255),  # left eye glow
        (9,52,12,55,  0,255,220,255),  # right eye glow
    ])
    em_png = make_png(64, 64, em_px)

    tex_b64 = "data:image/png;base64," + __import__("base64").b64encode(tex_png).decode()
    em_b64  = "data:image/png;base64," + __import__("base64").b64encode(em_png).decode()

    model = {
        "meta": {"format_version":"4.10","model_format":"free","box_uv":True},
        "name": "scavenger_ape_rainworld",
        "resolution": {"width": 64, "height": 64},
        "elements": [],  # filled by outliner traversal
        "outliner": [root],
        "textures": [
            {"name":"scavenger_ape","id":"0","width":64,"height":64,
             "source": tex_b64, "particle":"0", "render_mode":"default",
             "render_sides":"auto","frame_time":1,"frame_interpolate":False,
             "visible":True,"internal":True,"saved":True,
             "uuid": uid()},
            {"name":"scavenger_ape_emissive","id":"1","width":64,"height":64,
             "source": em_b64, "particle":"1","render_mode":"emissive",
             "render_sides":"auto","frame_time":1,"frame_interpolate":False,
             "visible":True,"internal":True,"saved":True,
             "uuid": uid()},
        ],
        "animations": []
    }

    # Flatten cubes into elements list
    def collect_elements(node):
        elems = []
        if isinstance(node, dict):
            if node.get("type") == "cube":
                elems.append(node)
            for child in node.get("children", []):
                elems.extend(collect_elements(child))
        return elems

    # Store uuids in outliner, elements separately
    model["elements"] = collect_elements(root)

    out_path = os.path.join(OUT, "scavenger_ape_v2.bbmodel")
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(model, f, indent=2)
    print(f"Written: {out_path} ({len(model['elements'])} elements)")
    return out_path

build_scavenger_ape()
