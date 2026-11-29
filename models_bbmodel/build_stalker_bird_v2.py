"""
Build Miros-style Stalker Bird bbmodel.
Anatomy:
- Very tall stilt legs (digitigrade) - 2x body height
- S-curved neck with flat horizontal stalking head pose
- Huge scissor beak: upper mandible long curved, lower serrated
- Occipital plume fanning backward from head
- Tight folded wings, fan of tail display feathers
- Talons on feet
"""

import json, uuid, zlib, struct, os, base64

OUT = r"c:\Mods developer\aliendimensions-template-1.21.1\models_bbmodel"

def uid(): return str(uuid.uuid4())

def _chunk(tag, data):
    crc = zlib.crc32(tag + data) & 0xFFFFFFFF
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

def make_png(w, h, pixels):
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

def make_texture_pixels(w, h, regions):
    px = [(0,0,0,0)] * (w*h)
    for (x0,y0,x1,y1,r,g,b,a) in regions:
        for ry in range(y0, min(y1,h)):
            for rx in range(x0, min(x1,w)):
                px[ry*w+rx] = (r,g,b,a)
    return px

def cube(name, fr, to, uv, origin=None, rot=None, mirror=False, color=0):
    dx = to[0]-fr[0]; dy = to[1]-fr[1]; dz = to[2]-fr[2]
    if origin is None:
        origin = [fr[0]+dx/2, fr[1]+dy/2, fr[2]+dz/2]
    u,v = uv
    adx,ady,adz = abs(int(round(dx))),abs(int(round(dy))),abs(int(round(dz)))
    if not mirror:
        faces = {
            "north": {"uv":[u+adz,       v+adz,       u+adz+adx,     v+adz+ady], "texture":0},
            "east":  {"uv":[u,            v+adz,       u+adz,          v+adz+ady], "texture":0},
            "south": {"uv":[u+2*adz+adx, v+adz,       u+2*adz+2*adx, v+adz+ady], "texture":0},
            "west":  {"uv":[u+adz+adx,   v+adz,       u+2*adz+adx,   v+adz+ady], "texture":0},
            "up":    {"uv":[u+adz,        v,           u+adz+adx,     v+adz],      "texture":0},
            "down":  {"uv":[u+adz+adx,   v,           u+2*adz+adx,   v+adz],      "texture":0},
        }
    else:
        faces = {
            "north": {"uv":[u+adz+adx,   v+adz,       u+adz,         v+adz+ady], "texture":0},
            "east":  {"uv":[u+2*adz+adx, v+adz,       u+adz+adx,    v+adz+ady], "texture":0},
            "south": {"uv":[u+2*adz+2*adx,v+adz,      u+2*adz+adx,  v+adz+ady], "texture":0},
            "west":  {"uv":[u+adz,        v+adz,       u,            v+adz+ady], "texture":0},
            "up":    {"uv":[u+adz,        v+adz,       u+adz+adx,    v],         "texture":0},
            "down":  {"uv":[u+adz+adx,   v,            u+2*adz+adx,  v+adz],    "texture":0},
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

def group(name, origin, children, rot=None, visible=True):
    g = {
        "name": name, "origin": list(origin), "children": children,
        "uuid": uid(), "export": True, "isOpen": True, "visibility": visible,
    }
    if rot: g["rotation"] = list(rot)
    return g

# ═══ BIRD ANATOMY ═══════════════════════════════════════════════════════════

def bird_head():
    """Flat elliptical head, forward-facing for stalking posture"""
    head_main = cube("head",         [-2.5,0,-4],  [2.5,4,2],  [0,0],  origin=[0,2,-1], color=1)
    beak_upper= cube("beak_upper",   [-1,0.5,-8],  [1,2,-3.5], [0,8],  origin=[0,1,-4], rot=[-0.08,0,0], color=0)
    beak_hook = cube("beak_hook",    [-0.8,-0.5,-8.5],[0.8,0.5,-7],[10,8], origin=[0,0,-8], color=0)
    beak_lower= cube("beak_lower",   [-1,-1,-7],   [1,0.5,-3.5],[0,12], origin=[0,0,-4], rot=[0.12,0,0], color=0)
    # Plume from back of head
    plume1 = cube("plume_1",  [-0.5,2,0],  [0.5,6,3],  [20,0], origin=[0,2,0], rot=[-0.3,0,0], color=2)
    plume2 = cube("plume_2",  [-0.5,1.5,1],[0.5,5.5,4],[24,0], origin=[0,2,0], rot=[-0.5,0.1,0], color=2)
    plume3 = cube("plume_3",  [-0.5,1,2],  [0.5,5,5],  [28,0], origin=[0,2,0], rot=[-0.65,0,0], color=2)
    # Wattle/face frill
    wattle_l = cube("wattle_l",[-0.3,0,-2.5],[-0.1,2,-1],[16,8], origin=[-0.2,1,-2], color=3)
    wattle_r = cube("wattle_r",[0.1,0,-2.5], [0.3,2,-1], [16,12], origin=[0.2,1,-2], color=3)
    eye_l = cube("eye_l", [-2.5,0.5,-2.5],[-1.5,2,-1.5],[20,8], origin=[-2,1,-2], color=0)
    eye_r = cube("eye_r", [1.5,0.5,-2.5],  [2.5,2,-1.5],[24,8], origin=[2,1,-2],  color=0)
    return group("bird_head", [0,2,-1], [head_main, beak_upper, beak_hook, beak_lower,
                                         plume1, plume2, plume3, wattle_l, wattle_r, eye_l, eye_r])

def bird_neck():
    """S-shaped neck - bottom segment angled forward, upper back for balance"""
    neck_lo = cube("neck_lo", [-1.5,0,-1], [1.5,5,1],  [32,0],  origin=[0,0,0], rot=[-0.3,0,0], color=1)
    neck_hi = cube("neck_hi", [-1.5,0,-1], [1.5,5,1],  [40,0],  origin=[0,0,0], rot=[0.4,0,0],  color=1)
    return group("neck_assembly", [0,20,0], [
        group("neck_lower", [0,20,0], [neck_lo]),
        group("neck_upper", [0,25,-1.5], [neck_hi])
    ])

def bird_body():
    """Compact barrel body - wide chest, narrower rump"""
    body = cube("body",    [-3,0,-3],   [3,7,4],    [0,20],  origin=[0,3.5,0], color=1)
    rump = cube("rump",    [-2.5,0,2],  [2.5,5,5],  [20,20], origin=[0,2,2],   color=1)
    keel = cube("keel",    [-0.5,-1,-2],[0.5,0,3],  [32,20], origin=[0,0,0],   color=1)
    return group("bird_body", [0,13,0], [body, rump, keel])

def bird_wing(side):
    """Tight folded wing - secondary feathers visible"""
    sx = 1 if side == 'L' else -1
    uv_off = 0 if side == 'L' else 20
    shoulder = cube(f"wing_{side}_shldr", [sx*2.5,2,-1], [sx*5,5,2],  [uv_off,32],   origin=[sx*3.5,4,0], color=2)
    primary  = cube(f"wing_{side}_prim",  [sx*4.5,0,-0.5],[sx*7,3,1.5],[uv_off+8,32], origin=[sx*5,2,0],   rot=[0,0,sx*0.3], color=2)
    # Feather detail strips
    f1 = cube(f"wing_{side}_f1", [sx*2.5,1.5,-1],[sx*5.5,2,1.5],[uv_off,38],origin=[sx*4,2,0], color=2)
    f2 = cube(f"wing_{side}_f2", [sx*4.5,0.5,-0.5],[sx*7.5,1,1.5],[uv_off+10,38],origin=[sx*6,1,0], color=2)
    return group(f"wing_{side}", [sx*3,4,0], [shoulder, primary, f1, f2])

def bird_tail():
    """Display fan of tail feathers"""
    tail_base = cube("tail_base", [-2,0,3],  [2,3,5],   [40,20],  origin=[0,1.5,3], color=1)
    fan1  = cube("fan_1", [-2.5,0,4], [-0.5,5,4.5],  [0,44],  origin=[-1.5,0,4], rot=[-0.3,-0.2,0], color=2)
    fan2  = cube("fan_2", [-1,0,4],   [1,5.5,4.5],   [4,44],  origin=[0,0,4],    rot=[-0.4,0,0],     color=2)
    fan3  = cube("fan_3", [0.5,0,4],  [2.5,5,4.5],   [8,44],  origin=[1.5,0,4],  rot=[-0.3,0.2,0],  color=2)
    fan4  = cube("fan_4", [-3,0,3.5], [-1.5,4,4],    [12,44], origin=[-2.5,0,3.5],rot=[-0.2,-0.4,0],color=2)
    fan5  = cube("fan_5", [1.5,0,3.5],[3,4,4],       [16,44], origin=[2.5,0,3.5], rot=[-0.2,0.4,0],  color=2)
    return group("bird_tail", [0,13,5], [tail_base, fan1, fan2, fan3, fan4, fan5])

def bird_leg(side):
    """Stilt legs - very long, digitigrade"""
    sx = 1 if side == 'L' else -1
    uv = 0 if side == 'L' else 16
    # Femur: upper thigh (Y=12 down to Y=8)
    femur  = cube(f"femur_{side}",  [sx*0.5,8,-0.5], [sx*2,13,0.5],  [uv,52],    origin=[sx*1.5,12,0], rot=[0.2,0,0], color=1)
    # Tibia: long lower leg (Y=8 down to Y=2)
    tibia  = cube(f"tibia_{side}",  [sx*0.5,2,-0.5], [sx*2,8,0.5],   [uv+4,52],  origin=[sx*1.5,8,0],  rot=[-0.3,0,0], color=1)
    # Tarsus: inverted ankle (Y=2 down to Y=0)
    tarsus = cube(f"tarsus_{side}", [sx*0.5,0,0],    [sx*2,2,2],     [uv+8,52],  origin=[sx*1.5,2,0],  rot=[0.5,0,0], color=1)
    # Talons
    t1 = cube(f"talon1_{side}", [sx*0.5,-0.5,-2.5],[sx*1.5,0,0], [uv+12,52], origin=[sx*1,0,-1], color=0)
    t2 = cube(f"talon2_{side}", [sx*0.5,-0.5,-2],  [sx*1.5,0,0.5],[uv+16,52],origin=[sx*1,0,-1], color=0)
    t3 = cube(f"talon3_{side}", [sx*0.5,-0.5,-1.5],[sx*2,0,1.5], [uv,56],    origin=[sx*1.5,0,0], color=0)
    return group(f"leg_{side}", [sx*1.5,12,0], [femur, tibia, tarsus, t1, t2, t3])

def build_stalker_bird():
    head = bird_head()
    neck = bird_neck()
    body = bird_body()
    wing_l = bird_wing('L')
    wing_r = bird_wing('R')
    tail = bird_tail()
    leg_l = bird_leg('L')
    leg_r = bird_leg('R')

    root = group("root", [0,13,0], [body, neck, head, wing_l, wing_r, tail, leg_l, leg_r])

    # Texture - dark iridescent blue-black with white collar/tips
    FEATHER_DARK = (25,25,40, 255)   # near-black with blue tint
    FEATHER_MID  = (60,70,100, 255)  # dark blue
    FEATHER_LIGHT= (120,130,160,255) # blue highlight
    BEAK_COLOR   = (220,200,100,255) # ivory yellow beak
    EYE_YELLOW   = (255,200,0,255)
    WATTLE_RED   = (200,50,30,255)
    TALON_COLOR  = (40,35,30,255)

    px = make_texture_pixels(64, 64, [
        # Head (0,0 - 20,16)
        (0,0,20,8,    *FEATHER_DARK),
        # Beak
        (0,8,20,16,   *BEAK_COLOR),
        # Eyes
        (20,8,28,16,  *EYE_YELLOW),
        # Plumes (dark with highlight)
        (20,0,32,8,   *FEATHER_MID),
        # Wattle
        (16,8,20,16,  *WATTLE_RED),
        # Neck
        (32,0,48,16,  *FEATHER_DARK),
        # Body
        (0,20,40,36,  *FEATHER_DARK),
        # Rump
        (20,20,36,28, *FEATHER_MID),
        # Wings
        (0,32,40,44,  *FEATHER_DARK),
        (0,38,40,40,  *FEATHER_LIGHT), # white bar across wing
        # Tail fans
        (0,44,40,52,  *FEATHER_MID),
        (0,44,40,46,  *FEATHER_LIGHT), # white tips
        # Legs
        (0,52,32,64,  *FEATHER_DARK),
        (0,56,8,64,   *TALON_COLOR),
    ])
    tex_png = make_png(64, 64, px)
    
    # Emissive - yellow eye glow
    em_px = make_texture_pixels(64, 64, [
        (20,8, 28,16, 255,220,0,200),  # eyes glow
    ])
    em_png = make_png(64, 64, em_px)

    tex_b64 = "data:image/png;base64," + base64.b64encode(tex_png).decode()
    em_b64  = "data:image/png;base64," + base64.b64encode(em_png).decode()

    def collect_elements(node):
        elems = []
        if isinstance(node, dict):
            if node.get("type") == "cube":
                elems.append(node)
            for child in node.get("children", []):
                elems.extend(collect_elements(child))
        return elems

    model = {
        "meta": {"format_version":"4.10","model_format":"free","box_uv":True},
        "name": "stalker_bird_v2",
        "resolution": {"width": 64, "height": 64},
        "elements": collect_elements(root),
        "outliner": [root],
        "textures": [
            {"name":"stalker_bird","id":"0","width":64,"height":64,
             "source": tex_b64,"particle":"0","render_mode":"default",
             "render_sides":"auto","frame_time":1,"frame_interpolate":False,
             "visible":True,"internal":True,"saved":True,"uuid":uid()},
            {"name":"stalker_bird_emissive","id":"1","width":64,"height":64,
             "source": em_b64,"particle":"1","render_mode":"emissive",
             "render_sides":"auto","frame_time":1,"frame_interpolate":False,
             "visible":True,"internal":True,"saved":True,"uuid":uid()},
        ],
        "animations": []
    }

    out_path = os.path.join(OUT, "stalker_bird_v2.bbmodel")
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(model, f, indent=2)
    print(f"Written: {out_path} ({len(model['elements'])} elements)")
    return out_path

build_stalker_bird()
