import json
import uuid
import base64
import os
import zlib
import struct

OUTPUT_DIR = r"c:\Mods developer\aliendimensions-template-1.21.1\models_bbmodel"
MACACO_PATH = r"c:\Users\gusta\Downloads\MACACO CABEÇA - Converted(1).bbmodel"
REF_PNG = r"c:\Mods developer\aliendimensions-template-1.21.1\src\main\resources\assets\aliendimensions\textures\entity\heads\ref_macaco_cabeca.png"

def make_uuid():
    return str(uuid.uuid4())

def make_png(width, height, rgba_bytes):
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        raw.extend(rgba_bytes[y * width * 4 : (y + 1) * width * 4])
    compressed = zlib.compress(bytes(raw))
    
    def chunk(tag, data):
        crc = zlib.crc32(tag + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)
    
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", compressed) + chunk(b"IEND", b"")

def make_faces(u, v, w, h, d, mirror=False):
    if not mirror:
        return {
            "north": {"uv": [u + d, v + d, u + d + w, v + d + h], "texture": 0},
            "east":  {"uv": [u, v + d, u + d, v + d + h], "texture": 0},
            "south": {"uv": [u + 2*d + w, v + d, u + 2*d + 2*w, v + d + h], "texture": 0},
            "west":  {"uv": [u + d + w, v + d, u + 2*d + w, v + d + h], "texture": 0},
            "up":    {"uv": [u + d + w, v + d, u + d, v], "texture": 0},
            "down":  {"uv": [u + d + 2*w, v, u + d + w, v + d], "texture": 0}
        }
    else:
        return {
            "north": {"uv": [u + d + w, v + d, u + d, v + d + h], "texture": 0},
            "east":  {"uv": [u + 2*d + w, v + d, u + d + w, v + d + h], "texture": 0},
            "south": {"uv": [u + 2*d + 2*w, v + d, u + 2*d + w, v + d + h], "texture": 0},
            "west":  {"uv": [u + d, v + d, u, v + d + h], "texture": 0},
            "up":    {"uv": [u + d, v + d, u + d + w, v], "texture": 0},
            "down":  {"uv": [u + d + w, v, u + d + 2*w, v + d], "texture": 0}
        }

def create_cube(name, from_pt, to_pt, uv_offset, origin=None, rotation=None, mirror=False):
    dx = to_pt[0] - from_pt[0]
    dy = to_pt[1] - from_pt[1]
    dz = to_pt[2] - from_pt[2]
    
    if origin is None:
        origin = [from_pt[0] + dx/2, from_pt[1] + dy/2, from_pt[2] + dz/2]
    
    cube_id = make_uuid()
    cube = {
        "name": name,
        "box_uv": True,
        "render_order": "default",
        "locked": False,
        "export": True,
        "scope": 0,
        "allow_mirror_modeling": True,
        "from": from_pt,
        "to": to_pt,
        "autouv": 0,
        "color": 0,
        "origin": origin,
        "uv_offset": uv_offset,
        "type": "cube",
        "uuid": cube_id,
        "faces": make_faces(uv_offset[0], uv_offset[1], int(round(dx)), int(round(dy)), int(round(dz)), mirror)
    }
    if rotation:
        cube["rotation"] = rotation
    if mirror:
        cube["mirror_uv"] = True
    return cube

def create_group(name, origin, children_ids=None, rotation=None, visibility=True):
    g_id = make_uuid()
    group = {
        "name": name,
        "uuid": g_id,
        "export": True,
        "isOpen": True,
        "visibility": visibility,
        "origin": origin,
        "children": children_ids or []
    }
    if rotation:
        group["rotation"] = rotation
    return group

def paint_box(canvas, w, h, u0, v0, box_w, box_h, box_d, luma_top, luma_front, luma_side, luma_bot=None):
    luma_bot = luma_bot if luma_bot is not None else luma_top
    def fill_rect(rx, ry, rw, rh, base_luma):
        for y in range(ry, ry + rh):
            for x in range(rx, rx + rw):
                if 0 <= x < w and 0 <= y < h:
                    noise = ((x * 13 + y * 17) % 5) - 2
                    val = max(35, min(230, base_luma + noise * 4))
                    idx = (y * w + x) * 4
                    canvas[idx] = val
                    canvas[idx+1] = val
                    canvas[idx+2] = val
                    canvas[idx+3] = 255

    fill_rect(u0 + box_d, v0, box_w, box_d, luma_top)
    fill_rect(u0 + box_d + box_w, v0, box_w, box_d, luma_bot)
    fill_rect(u0, v0 + box_d, box_d, box_h, luma_side)
    fill_rect(u0 + box_d, v0 + box_d, box_w, box_h, luma_front)
    fill_rect(u0 + box_d + box_w, v0 + box_d, box_d, box_h, luma_side)
    fill_rect(u0 + 2 * box_d + box_w, v0 + box_d, box_w, box_h, luma_side)

def build():
    # Load user's original bbmodel
    with open(MACACO_PATH, 'r', encoding='utf-8') as f:
        orig = json.load(f)

    # 1. EXACT USER MONKEY HEAD CUBES
    # Cube 0: snout, Cube 1: cranium, Cube 2..5: ears
    orig_elements = orig["elements"]
    user_cubes = []
    names = ["snout", "cranium", "ear_r_upper", "ear_r_lower", "ear_l_upper", "ear_l_lower"]
    for i, el in enumerate(orig_elements):
        c = dict(el)
        c["name"] = names[i]
        user_cubes.append(c)

    # Decompress texture
    with open(REF_PNG, 'rb') as f:
        png_data = f.read()

    idat = bytearray()
    pos = 8
    while pos < len(png_data):
        length = struct.unpack('>I', png_data[pos:pos+4])[0]
        tag = png_data[pos+4:pos+8]
        if tag == b'IDAT':
            idat.extend(png_data[pos+8:pos+8+length])
        pos += 12 + length

    decomp = zlib.decompress(bytes(idat))
    canvas = bytearray(64 * 64 * 4)
    for y in range(64):
        line = decomp[y*257 + 1 : (y+1)*257]
        for x in range(64):
            canvas[(y * 64 + x) * 4 : (y * 64 + x) * 4 + 4] = line[x*4 : (x+1)*4]

    L_DARK = 55
    L_MID = 115
    L_LIGHT = 150
    L_BELLY = 195

    # Chest [0, 0] (6x6x6)
    paint_box(canvas, 64, 64, 0, 0, 6, 6, 6, L_MID, L_BELLY, L_DARK, L_BELLY)
    # Abdomen [24, 0] (5x5x5)
    paint_box(canvas, 64, 64, 24, 0, 5, 5, 5, L_DARK, L_BELLY, L_DARK, L_BELLY)
    # Neck [44, 0] (3x3x3)
    paint_box(canvas, 64, 64, 44, 0, 3, 3, 3, L_MID, L_LIGHT, L_DARK)

    # Arm Upper [0, 12] (2x7x2)
    paint_box(canvas, 64, 64, 0, 12, 2, 7, 2, L_MID, L_LIGHT, L_DARK)
    # Forearm [8, 12] (2x8x2)
    paint_box(canvas, 64, 64, 8, 12, 2, 8, 2, L_LIGHT, L_MID, L_DARK)
    # Hand [16, 12] (2x2x2)
    paint_box(canvas, 64, 64, 16, 12, 2, 2, 2, L_DARK, L_DARK, L_DARK)

    # Thigh [24, 12] (3x5x3)
    paint_box(canvas, 64, 64, 24, 12, 3, 5, 3, L_MID, L_DARK, L_LIGHT)
    # Shin [36, 12] (2x6x2)
    paint_box(canvas, 64, 64, 36, 12, 2, 6, 2, L_LIGHT, L_MID, L_DARK)
    # Foot [44, 12] (3x1x4)
    paint_box(canvas, 64, 64, 44, 12, 3, 1, 4, L_DARK, L_DARK, L_DARK)

    # Tail [0, 22] (2x2x6)
    paint_box(canvas, 64, 64, 0, 22, 2, 2, 6, L_DARK, L_MID, L_DARK)
    # Tail Tuft [16, 22] (2x3x4)
    paint_box(canvas, 64, 64, 16, 22, 2, 3, 4, L_LIGHT, L_BELLY, L_MID)

    # Quills [28, 22] (1x5x2)
    paint_box(canvas, 64, 64, 28, 22, 1, 5, 2, L_BELLY, L_LIGHT, L_DARK)

    out_png_bytes = make_png(64, 64, bytes(canvas))

    # --- PROCEDURAL RAIN WORLD BODY ELEMENTS ---
    # Neck directly under user cranium [-4, 13, -5] to [4, 21, 3]
    neck = create_cube("neck", [-1.5, 10, -2], [1.5, 13, 1], [44, 0], origin=[0, 11, -0.5])
    
    # Slender hunched chest
    chest = create_cube("chest", [-3, 7, -1], [3, 13, 5], [0, 0], origin=[0, 10, 2])
    
    # Slender abdomen
    abdomen = create_cube("abdomen", [-2.5, 7.5, 5], [2.5, 12.5, 10], [24, 0], origin=[0, 10, 7.5])

    # Rain World Spine Quills (porcupine-like fanning backwards)
    quill_crown = create_cube("quill_crown", [-0.5, 20, 2], [0.5, 25, 4], [28, 22], origin=[0, 20, 2], rotation=[-35, 0, 0])
    quill_nape_l = create_cube("quill_nape_left", [3.5, 18, 1], [4.5, 23, 3], [28, 22], origin=[4, 18, 1], rotation=[-30, 18, 15])
    quill_nape_r = create_cube("quill_nape_right", [-4.5, 18, 1], [-3.5, 23, 3], [28, 22], origin=[-4, 18, 1], rotation=[-30, -18, -15], mirror=True)
    quill_spine_up = create_cube("quill_spine_upper", [-0.5, 12.5, 3], [0.5, 17.5, 5], [28, 22], origin=[0, 12.5, 3], rotation=[-35, 0, 0])
    quill_spine_low = create_cube("quill_spine_lower", [-0.5, 11.5, 7], [0.5, 16.5, 9], [28, 22], origin=[0, 11.5, 7], rotation=[-42, 0, 0])

    quill_cubes = [quill_crown, quill_nape_l, quill_nape_r, quill_spine_up, quill_spine_low]

    # Spindly knuckle-walking arms (planted firmly on Y=0)
    arm_l_up = create_cube("arm_l_upper", [3, 6, -1], [5, 12, 1], [0, 12], origin=[4, 11, 0], rotation=[16, 0, -6])
    arm_l_low = create_cube("arm_l_forearm", [3.2, 1, -4], [5.2, 8, -2], [8, 12], origin=[4.2, 7, -3], rotation=[-24, 0, 6])
    hand_l = create_cube("hand_l_knuckles", [3.2, 0, -5.5], [5.2, 1.5, -3.5], [16, 12], origin=[4.2, 0.8, -4.5])

    arm_r_up = create_cube("arm_r_upper", [-5, 6, -1], [-3, 12, 1], [0, 12], origin=[-4, 11, 0], rotation=[16, 0, 6], mirror=True)
    arm_r_low = create_cube("arm_r_forearm", [-5.2, 1, -4], [-3.2, 8, -2], [8, 12], origin=[-4.2, 7, -3], rotation=[-24, 0, -6], mirror=True)
    hand_r = create_cube("hand_r_knuckles", [-5.2, 0, -5.5], [-3.2, 1.5, -3.5], [16, 12], origin=[-4.2, 0.8, -4.5], mirror=True)

    # Crouched springy hind legs
    thigh_l = create_cube("thigh_left", [2.5, 5.5, 6], [5, 10.5, 9], [24, 12], origin=[3.7, 9, 7.5], rotation=[-22, 0, 0])
    shin_l = create_cube("shin_left", [2.8, 1, 5], [4.8, 6.5, 7], [36, 12], origin=[3.8, 5.5, 6], rotation=[32, 0, 0])
    foot_l = create_cube("foot_left", [2.3, 0, 3], [5.3, 1, 7], [44, 12], origin=[3.8, 0.5, 5])

    thigh_r = create_cube("thigh_right", [-5, 5.5, 6], [-2.5, 10.5, 9], [24, 12], origin=[-3.7, 9, 7.5], rotation=[-22, 0, 0], mirror=True)
    shin_r = create_cube("shin_right", [-4.8, 1, 5], [-2.8, 6.5, 7], [36, 12], origin=[-3.8, 5.5, 6], rotation=[32, 0, 0], mirror=True)
    foot_r = create_cube("foot_right", [-5.3, 0, 3], [-2.3, 1, 7], [44, 12], origin=[-3.8, 0.5, 5], mirror=True)

    # Balancing tail
    tail_1 = create_cube("tail_base", [-1, 8.5, 9.5], [1, 10.5, 15.5], [0, 22], origin=[0, 9.5, 10], rotation=[-6, 0, 0])
    tail_2 = create_cube("tail_mid", [-0.8, 8, 15], [0.8, 10, 21], [0, 22], origin=[0, 9, 15.5], rotation=[12, 0, 0])
    tail_tuft = create_cube("tail_tuft", [-1, 7.5, 20.5], [1, 10.5, 24.5], [16, 22], origin=[0, 9, 21], rotation=[16, 0, 0])

    body_cubes = [
        neck, chest, abdomen,
        arm_l_up, arm_l_low, hand_l, arm_r_up, arm_r_low, hand_r,
        thigh_l, shin_l, foot_l, thigh_r, shin_r, foot_r,
        tail_1, tail_2, tail_tuft
    ]

    all_cubes = user_cubes + quill_cubes + body_cubes

    # Clean Modular Groups in Blockbench Outliner
    g_head_custom = create_group("[USER_MACACO_HEAD]", [0, 13, -1], [c["uuid"] for c in user_cubes])
    g_quills_head = create_group("[PROCEDURAL_HEAD_QUILLS]", [0, 20, 2], [quill_crown["uuid"], quill_nape_l["uuid"], quill_nape_r["uuid"]])
    g_quills_body = create_group("[PROCEDURAL_SPINE_QUILLS]", [0, 12, 5], [quill_spine_up["uuid"], quill_spine_low["uuid"]])

    g_arm_l = create_group("arm_left", [4, 11, 0], [arm_l_up["uuid"], arm_l_low["uuid"], hand_l["uuid"]])
    g_arm_r = create_group("arm_right", [-4, 11, 0], [arm_r_up["uuid"], arm_r_low["uuid"], hand_r["uuid"]])

    g_leg_l = create_group("leg_left", [3.7, 9, 7.5], [thigh_l["uuid"], shin_l["uuid"], foot_l["uuid"]])
    g_leg_r = create_group("leg_right", [-3.7, 9, 7.5], [thigh_r["uuid"], shin_r["uuid"], foot_r["uuid"]])

    g_tail = create_group("tail", [0, 9.5, 10], [tail_1["uuid"], tail_2["uuid"], tail_tuft["uuid"]])

    g_neck = create_group("neck", [0, 11, -0.5], [neck["uuid"], g_head_custom["uuid"], g_quills_head["uuid"]])
    g_chest = create_group("chest", [0, 10, 2], [chest["uuid"], g_neck["uuid"], g_arm_l["uuid"], g_arm_r["uuid"]])
    g_abdomen = create_group("abdomen", [0, 10, 7.5], [abdomen["uuid"], g_quills_body["uuid"], g_leg_l["uuid"], g_leg_r["uuid"], g_tail["uuid"]])

    g_root = create_group("[RAIN_WORLD_SCAVENGER_APE]", [0, 10, 0], [g_chest["uuid"], g_abdomen["uuid"]])

    all_groups = [
        g_root, g_chest, g_abdomen, g_neck, g_head_custom,
        g_quills_head, g_quills_body,
        g_arm_l, g_arm_r, g_leg_l, g_leg_r, g_tail
    ]

    tex = {
        "name": "macaco_scavenger_tex",
        "path": "",
        "folder": "entity",
        "namespace": "aliendimensions",
        "id": "0",
        "width": 64,
        "height": 64,
        "uv_width": 64,
        "uv_height": 64,
        "visible": True,
        "internal": True,
        "saved": True,
        "uuid": make_uuid(),
        "source": "data:image/png;base64," + base64.b64encode(out_png_bytes).decode('ascii')
    }

    model = {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": "Rain World Scavenger Ape (Custom Monkey Head)",
        "model_identifier": "scavenger_ape_rainworld",
        "modded_entity_version": "1.21.1",
        "modded_entity_flip_y": True,
        "visible_box": [3, 3, 3],
        "resolution": {"width": 64, "height": 64},
        "elements": all_cubes,
        "groups": all_groups,
        "outliner": [g_root],
        "textures": [tex]
    }

    filepath = os.path.join(OUTPUT_DIR, "scavenger_ape_rainworld.bbmodel")
    with open(filepath, 'w', encoding='utf-8') as f:
        json.dump(model, f, indent=2)
    print(f"Generated {filepath} successfully with exact user monkey head!")

if __name__ == "__main__":
    build()
