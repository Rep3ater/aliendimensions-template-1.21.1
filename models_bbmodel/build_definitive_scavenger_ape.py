import json
import uuid
import base64
import os
import zlib
import struct

OUTPUT_DIR = r"c:\Mods developer\aliendimensions-template-1.21.1\models_bbmodel"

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

def paint_box_color(canvas, w, h, u0, v0, box_w, box_h, box_d, c_top, c_front, c_side, c_bot=None):
    c_bot = c_bot if c_bot is not None else c_top
    def fill_rect(rx, ry, rw, rh, color):
        r, g, b = color
        for y in range(ry, ry + rh):
            for x in range(rx, rx + rw):
                if 0 <= x < w and 0 <= y < h:
                    noise = ((x * 17 + y * 23) % 7) - 3
                    nr = max(15, min(245, r + noise * 4))
                    ng = max(15, min(245, g + noise * 4))
                    nb = max(15, min(245, b + noise * 4))
                    idx = (y * w + x) * 4
                    canvas[idx] = nr
                    canvas[idx+1] = ng
                    canvas[idx+2] = nb
                    canvas[idx+3] = 255

    fill_rect(u0 + box_d, v0, box_w, box_d, c_top)
    fill_rect(u0 + box_d + box_w, v0, box_w, box_d, c_bot)
    fill_rect(u0, v0 + box_d, box_d, box_h, c_side)
    fill_rect(u0 + box_d, v0 + box_d, box_w, box_h, c_front)
    fill_rect(u0 + box_d + box_w, v0 + box_d, box_d, box_h, c_side)
    fill_rect(u0 + 2 * box_d + box_w, v0 + box_d, box_w, box_h, c_side)

def build():
    # 64x64 Texture Canvas
    canvas = bytearray(64 * 64 * 4)

    # Scavenger Fur Palette:
    FUR_DARK   = (34, 32, 36)    # Dark charcoal fur
    FUR_MID    = (58, 52, 48)    # Ash-brown scavenger fur
    FUR_LIGHT  = (82, 74, 66)    # Muzzle & ear rim highlights
    FUR_BELLY  = (98, 88, 78)    # Warm chest underfur
    FACE_PLATE = (22, 20, 24)    # Deep obsidian face
    BONE_IVORY = (225, 218, 204) # Bone mask
    MASK_RED   = (190, 40, 45)   # Tribal warpaint
    EYE_CYAN   = (0, 240, 255)   # Scavenger cyan eye
    CLAW_DARK  = (18, 16, 20)    # Claws / knuckles

    # 1. USER MONKEY HEAD (MACACO CABEÇA exact UVs):
    # Cranium [0, 48] (8x8x8)
    paint_box_color(canvas, 64, 64, 0, 48, 8, 8, 8, FUR_MID, FACE_PLATE, FUR_DARK, FUR_DARK)
    # Eyes on Cranium front face [8..16, 56..64]
    for (ex, ey) in [(10, 59), (14, 59)]:
        idx = (ey * 64 + ex) * 4
        canvas[idx:idx+4] = bytes([EYE_CYAN[0], EYE_CYAN[1], EYE_CYAN[2], 255])
        idx2 = (ey * 64 + (ex - 1 if ex == 10 else ex + 1)) * 4
        canvas[idx2:idx2+4] = bytes([255, 255, 255, 255])

    # Snout [32, 58] (6x4x2)
    paint_box_color(canvas, 64, 64, 32, 58, 6, 4, 2, FUR_DARK, FACE_PLATE, FUR_DARK, FUR_DARK)
    for nx in [35, 38]:
        idx = (62 * 64 + nx) * 4
        canvas[idx:idx+4] = bytes([12, 12, 14, 255])

    # Ears:
    paint_box_color(canvas, 64, 64, 8, 42, 3, 5, 1, FUR_MID, FUR_LIGHT, FUR_DARK)
    paint_box_color(canvas, 64, 64, 20, 45, 2, 2, 1, FUR_DARK, FUR_MID, FUR_DARK)
    paint_box_color(canvas, 64, 64, 8, 36, 3, 5, 1, FUR_MID, FUR_LIGHT, FUR_DARK)
    paint_box_color(canvas, 64, 64, 20, 39, 2, 2, 1, FUR_DARK, FUR_MID, FUR_DARK)

    # 2. BODY TEXTURES:
    # Chest [0, 0] (7x7x7)
    paint_box_color(canvas, 64, 64, 0, 0, 7, 7, 7, FUR_MID, FUR_BELLY, FUR_DARK, FUR_BELLY)
    # Abdomen [28, 0] (6x6x6)
    paint_box_color(canvas, 64, 64, 28, 0, 6, 6, 6, FUR_DARK, FUR_BELLY, FUR_DARK, FUR_DARK)
    # Neck [48, 0] (3x3x3)
    paint_box_color(canvas, 64, 64, 48, 0, 3, 3, 3, FUR_MID, FUR_LIGHT, FUR_DARK)

    # Arms Upper [0, 14] (3x7x3)
    paint_box_color(canvas, 64, 64, 0, 14, 3, 7, 3, FUR_MID, FUR_LIGHT, FUR_DARK)
    # Forearm [12, 14] (2x7x2)
    paint_box_color(canvas, 64, 64, 12, 14, 2, 7, 2, FUR_LIGHT, FUR_MID, FUR_DARK)
    # Knuckle Fist [20, 14] (3x2x3)
    paint_box_color(canvas, 64, 64, 20, 14, 3, 2, 3, CLAW_DARK, CLAW_DARK, CLAW_DARK)

    # Thigh [28, 14] (3x5x3)
    paint_box_color(canvas, 64, 64, 28, 14, 3, 5, 3, FUR_MID, FUR_DARK, FUR_LIGHT)
    # Shin [40, 14] (2x6x2)
    paint_box_color(canvas, 64, 64, 40, 14, 2, 6, 2, FUR_LIGHT, FUR_MID, FUR_DARK)
    # Foot [48, 14] (3x2x4)
    paint_box_color(canvas, 64, 64, 48, 14, 3, 2, 4, CLAW_DARK, CLAW_DARK, CLAW_DARK)

    # Tail [0, 24] (2x2x6)
    paint_box_color(canvas, 64, 64, 0, 24, 2, 2, 6, FUR_DARK, FUR_MID, FUR_DARK)
    # Tail Tuft [16, 24] (2x3x4)
    paint_box_color(canvas, 64, 64, 16, 24, 2, 3, 4, FUR_LIGHT, FUR_BELLY, FUR_MID)

    # Spine Quills [28, 24] (1x6x2)
    paint_box_color(canvas, 64, 64, 28, 24, 1, 6, 2, BONE_IVORY, FUR_LIGHT, FUR_DARK)

    # Scavenger Tribal Mask [36, 24] (8x7x1) - Weathered bone with red chevron/dots warpaint
    paint_box_color(canvas, 64, 64, 36, 24, 8, 7, 1, BONE_IVORY, BONE_IVORY, BONE_IVORY)
    # Add red tribal markings on mask face
    # Front is at [37..45, 25..32]
    for mx in range(38, 44):
        # Top chevron
        canvas[(26 * 64 + mx) * 4 : (26 * 64 + mx) * 4 + 4] = bytes([MASK_RED[0], MASK_RED[1], MASK_RED[2], 255])
    for my in [28, 30]:
        canvas[(my * 64 + 40) * 4 : (my * 64 + 40) * 4 + 4] = bytes([MASK_RED[0], MASK_RED[1], MASK_RED[2], 255])
        canvas[(my * 64 + 41) * 4 : (my * 64 + 41) * 4 + 4] = bytes([MASK_RED[0], MASK_RED[1], MASK_RED[2], 255])
    # Eye slits on mask (dark cutouts)
    for ey in [28, 29]:
        canvas[(ey * 64 + 38) * 4 : (ey * 64 + 38) * 4 + 4] = bytes([15, 15, 18, 255])
        canvas[(ey * 64 + 43) * 4 : (ey * 64 + 43) * 4 + 4] = bytes([15, 15, 18, 255])

    out_png_bytes = make_png(64, 64, bytes(canvas))

    # --- GEOMETRY SETUP ---
    # 1. Exact user monkey head cubes
    cranium = create_cube("cranium", [-4, 13, -5], [4, 21, 3], [0, 48], origin=[0, 17, -1])
    snout = create_cube("snout", [-3, 13, -7], [3, 17, -5], [32, 58], origin=[0, 15, -6])
    ear_r_up = create_cube("ear_r_upper", [4, 15, -2], [7, 20, -1], [8, 42], origin=[4, 17.5, -1.5])
    ear_r_low = create_cube("ear_r_lower", [4, 13, -2], [6, 15, -1], [20, 45], origin=[4, 14, -1.5])
    ear_l_up = create_cube("ear_l_upper", [-7, 15, -2], [-4, 20, -1], [8, 36], origin=[-4, 17.5, -1.5])
    ear_l_low = create_cube("ear_l_lower", [-6, 13, -2], [-4, 15, -1], [20, 39], origin=[-4, 14, -1.5])

    user_head_cubes = [cranium, snout, ear_r_up, ear_r_low, ear_l_up, ear_l_low]

    # 2. Rain World Scavenger Quills on Head
    quill_crown = create_cube("quill_crown", [-0.5, 20, 1], [0.5, 26, 3], [28, 24], origin=[0, 20, 2], rotation=[-35, 0, 0])
    quill_nape_l = create_cube("quill_nape_left", [3, 18, 1], [4, 24, 3], [28, 24], origin=[3.5, 18, 2], rotation=[-30, 15, 15])
    quill_nape_r = create_cube("quill_nape_right", [-4, 18, 1], [-3, 24, 3], [28, 24], origin=[-3.5, 18, 2], rotation=[-30, -15, -15], mirror=True)
    
    # Authentic Rain World Scavenger Mask (strapped to face, bone mask with eye holes)
    tribal_mask = create_cube("tribal_mask", [-4, 13.5, -7.5], [4, 20.5, -6.5], [36, 24], origin=[0, 17, -7.0])
    mask_horn_l = create_cube("mask_horn_left", [3.5, 19.5, -7.5], [5.5, 23.5, -6.5], [28, 24], origin=[4, 20, -7.0], rotation=[-10, 0, 25])
    mask_horn_r = create_cube("mask_horn_right", [-5.5, 19.5, -7.5], [-3.5, 23.5, -6.5], [28, 24], origin=[-4, 20, -7.0], rotation=[-10, 0, -25], mirror=True)

    head_adornments = [quill_crown, quill_nape_l, quill_nape_r, tribal_mask, mask_horn_l, mask_horn_r]

    # 3. Torso & Spine Quills
    neck = create_cube("neck", [-1.5, 11, -2], [1.5, 14, 1], [48, 0], origin=[0, 12.5, -0.5])
    chest = create_cube("chest", [-3.5, 8, -2], [3.5, 15, 5], [0, 0], origin=[0, 11.5, 1.5])
    abdomen = create_cube("abdomen", [-3, 8.5, 5], [3, 14.5, 11], [28, 0], origin=[0, 11.5, 8])

    quill_spine_1 = create_cube("quill_spine_1", [-0.5, 14.5, 2], [0.5, 20.5, 4], [28, 24], origin=[0, 14.5, 3], rotation=[-32, 0, 0])
    quill_spine_2 = create_cube("quill_spine_2", [-0.5, 14, 5], [0.5, 19.5, 7], [28, 24], origin=[0, 14, 6], rotation=[-40, 0, 0])
    quill_spine_3 = create_cube("quill_spine_3", [-0.5, 13, 8], [0.5, 18.5, 10], [28, 24], origin=[0, 13, 9], rotation=[-48, 0, 0])

    torso_cubes = [neck, chest, abdomen, quill_spine_1, quill_spine_2, quill_spine_3]

    # 4. Long Knuckle-Walking Arms (shoulders wide, arms reaching firmly down to Y=0)
    arm_l_up = create_cube("arm_l_upper", [3.5, 6, -1], [6.5, 13, 2], [0, 14], origin=[5, 12, 0.5])
    arm_l_low = create_cube("arm_l_forearm", [4, 1.5, -2.5], [6, 7.5, -0.5], [12, 14], origin=[5, 6, -1.5])
    hand_l = create_cube("hand_l_knuckles", [3.8, 0, -4.5], [6.8, 2, -1.5], [20, 14], origin=[5.3, 1, -2.5])

    arm_r_up = create_cube("arm_r_upper", [-6.5, 6, -1], [-3.5, 13, 2], [0, 14], origin=[-5, 12, 0.5], mirror=True)
    arm_r_low = create_cube("arm_r_forearm", [-6, 1.5, -2.5], [-4, 7.5, -0.5], [12, 14], origin=[-5, 6, -1.5], mirror=True)
    hand_r = create_cube("hand_r_knuckles", [-6.8, 0, -4.5], [-3.8, 2, -1.5], [20, 14], origin=[-5.3, 1, -2.5], mirror=True)

    arm_cubes = [arm_l_up, arm_l_low, hand_l, arm_r_up, arm_r_low, hand_r]

    # 5. Springy Crouched Hind Legs (digitigrade posture grounded at Y=0)
    thigh_l = create_cube("thigh_left", [2.5, 6, 6], [5, 11, 9], [28, 14], origin=[3.7, 9.5, 7.5])
    shin_l = create_cube("shin_left", [2.7, 1.5, 6.5], [4.7, 7, 8.5], [40, 14], origin=[3.7, 6, 7.5])
    foot_l = create_cube("foot_left", [2.4, 0, 5], [5.0, 1.8, 9], [48, 14], origin=[3.7, 0.9, 7])

    thigh_r = create_cube("thigh_right", [-5, 6, 6], [-2.5, 11, 9], [28, 14], origin=[-3.7, 9.5, 7.5], mirror=True)
    shin_r = create_cube("shin_right", [-4.7, 1.5, 6.5], [-2.7, 7, 8.5], [40, 14], origin=[-3.7, 6, 7.5], mirror=True)
    foot_r = create_cube("foot_right", [-5.0, 0, 5], [-2.4, 1.8, 9], [48, 14], origin=[-3.7, 0.9, 7], mirror=True)

    leg_cubes = [thigh_l, shin_l, foot_l, thigh_r, shin_r, foot_r]

    # 6. Scavenger Tail
    tail_base = create_cube("tail_base", [-1, 9, 10.5], [1, 11, 16.5], [0, 24], origin=[0, 10, 11])
    tail_mid = create_cube("tail_mid", [-0.8, 8.5, 16], [0.8, 10.5, 21], [0, 24], origin=[0, 9.5, 16.5])
    tail_tuft = create_cube("tail_tuft", [-1, 8, 20.5], [1, 11, 24.5], [16, 24], origin=[0, 9.5, 21])

    tail_cubes = [tail_base, tail_mid, tail_tuft]

    all_cubes = user_head_cubes + head_adornments + torso_cubes + arm_cubes + leg_cubes + tail_cubes

    # Hierarchical Groups
    g_head = create_group("head", [0, 17, -1], [c["uuid"] for c in user_head_cubes + head_adornments])
    g_neck = create_group("neck", [0, 12.5, -0.5], [neck["uuid"], g_head["uuid"]])
    
    g_arm_l = create_group("arm_left", [5, 12, 0.5], [arm_l_up["uuid"], arm_l_low["uuid"], hand_l["uuid"]])
    g_arm_r = create_group("arm_right", [-5, 12, 0.5], [arm_r_up["uuid"], arm_r_low["uuid"], hand_r["uuid"]])
    
    g_chest = create_group("chest", [0, 11.5, 1.5], [chest["uuid"], quill_spine_1["uuid"], g_neck["uuid"], g_arm_l["uuid"], g_arm_r["uuid"]])
    
    g_leg_l = create_group("leg_left", [3.7, 9.5, 7.5], [thigh_l["uuid"], shin_l["uuid"], foot_l["uuid"]])
    g_leg_r = create_group("leg_right", [-3.7, 9.5, 7.5], [thigh_r["uuid"], shin_r["uuid"], foot_r["uuid"]])
    g_tail = create_group("tail", [0, 10, 11], [c["uuid"] for c in tail_cubes])
    
    g_abdomen = create_group("abdomen", [0, 11.5, 8], [abdomen["uuid"], quill_spine_2["uuid"], quill_spine_3["uuid"], g_leg_l["uuid"], g_leg_r["uuid"], g_tail["uuid"]])
    
    g_root = create_group("scavenger_ape", [0, 11, 3], [g_chest["uuid"], g_abdomen["uuid"]])

    all_groups = [
        g_root, g_chest, g_abdomen, g_neck, g_head,
        g_arm_l, g_arm_r, g_leg_l, g_leg_r, g_tail
    ]

    tex = {
        "name": "scavenger_ape_tex",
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
        "name": "Rain World Scavenger Ape",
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
    print(f"Generated {filepath} successfully!")

    # Save PNG texture for entity asset
    tex_path = os.path.join(r"c:\Mods developer\aliendimensions-template-1.21.1\src\main\resources\assets\aliendimensions\textures\entity", "scavenger_ape.png")
    with open(tex_path, 'wb') as f:
        f.write(out_png_bytes)
    print(f"Saved texture to {tex_path}")

if __name__ == "__main__":
    build()
