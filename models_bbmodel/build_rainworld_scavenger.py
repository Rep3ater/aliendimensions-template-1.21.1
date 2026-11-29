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
                    noise = ((x * 19 + y * 29) % 7) - 3
                    nr = max(10, min(245, r + noise * 4))
                    ng = max(10, min(245, g + noise * 4))
                    nb = max(10, min(245, b + noise * 4))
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
    canvas = bytearray(64 * 64 * 4)

    # Scavenger Palette:
    SCAV_FUR_DARK   = (26, 24, 28)    # Charcoal slate
    SCAV_FUR_MID    = (46, 42, 44)    # Earthy scavenger pelt
    SCAV_FUR_LIGHT  = (72, 65, 62)    # Ash highlights
    SCAV_SKIN_DARK  = (18, 16, 20)    # Face, palms & pads
    SCAV_BONE       = (226, 218, 204) # Ivory bone mask & horns
    SCAV_HORN_DARK  = (130, 120, 108) # Weathered horn base
    SCAV_WARPAINT   = (198, 42, 48)   # Crimson tribal warpaint
    SCAV_EYE_CYAN   = (0, 245, 255)   # Piercing cyan glowing eye
    SPEAR_WOOD      = (56, 40, 30)    # Spear shaft
    SPEAR_FLINT     = (215, 210, 200) # Spear tip
    SPEAR_WRAP      = (180, 38, 42)   # Red cord wrap

    # UV Mappings (64x64):
    # Head & Face [0, 0] (6x6x6)
    paint_box_color(canvas, 64, 64, 0, 0, 6, 6, 6, SCAV_FUR_MID, SCAV_SKIN_DARK, SCAV_FUR_DARK, SCAV_SKIN_DARK)
    # Side eyes (cyan glow + white pupil)
    for (ex, ey) in [(14, 8), (2, 8)]:
        idx = (ey * 64 + ex) * 4
        canvas[idx:idx+4] = bytes([SCAV_EYE_CYAN[0], SCAV_EYE_CYAN[1], SCAV_EYE_CYAN[2], 255])
        idx2 = (ey * 64 + ex + 1) * 4
        canvas[idx2:idx2+4] = bytes([255, 255, 255, 255])

    # Snout [24, 0] (4x3x3)
    paint_box_color(canvas, 64, 64, 24, 0, 4, 3, 3, SCAV_FUR_MID, SCAV_SKIN_DARK, SCAV_FUR_DARK)
    
    # Ears [38, 0] (4x1x5) - Long pointed sideways ears
    paint_box_color(canvas, 64, 64, 38, 0, 4, 1, 5, SCAV_FUR_MID, SCAV_FUR_LIGHT, SCAV_FUR_DARK)

    # Horn Main [0, 12] (2x5x2)
    paint_box_color(canvas, 64, 64, 0, 12, 2, 5, 2, SCAV_BONE, SCAV_BONE, SCAV_HORN_DARK)
    # Horn Tip [8, 12] (1x5x1)
    paint_box_color(canvas, 64, 64, 8, 12, 1, 5, 1, SCAV_BONE, SCAV_BONE, SCAV_BONE)
    # Horn Branch [12, 12] (1x3x1)
    paint_box_color(canvas, 64, 64, 12, 12, 1, 3, 1, SCAV_BONE, SCAV_BONE, SCAV_BONE)

    # Skull Mask [16, 12] (7x6x2)
    paint_box_color(canvas, 64, 64, 16, 12, 7, 6, 2, SCAV_BONE, SCAV_BONE, SCAV_BONE)
    # Paint eye sockets & crimson warpaint on mask front face [18..25, 14..20]
    for mx in range(19, 24):
        canvas[(15 * 64 + mx) * 4 : (15 * 64 + mx) * 4 + 4] = bytes([SCAV_WARPAINT[0], SCAV_WARPAINT[1], SCAV_WARPAINT[2], 255])
    for ey in [17, 18]:
        for ex in [19, 20]:
            canvas[(ey * 64 + ex) * 4 : (ey * 64 + ex) * 4 + 4] = bytes([10, 8, 12, 255])
        for ex in [22, 23]:
            canvas[(ey * 64 + ex) * 4 : (ey * 64 + ex) * 4 + 4] = bytes([10, 8, 12, 255])

    # Mask Cheek Flares [34, 12] (2x3x1)
    paint_box_color(canvas, 64, 64, 34, 12, 2, 3, 1, SCAV_BONE, SCAV_WARPAINT, SCAV_BONE)

    # Torso Chest [0, 20] (6x8x5) - Slender hunched biped torso
    paint_box_color(canvas, 64, 64, 0, 20, 6, 8, 5, SCAV_FUR_MID, SCAV_FUR_LIGHT, SCAV_FUR_DARK, SCAV_FUR_MID)
    # Torso Abdomen [22, 20] (5x6x4) - Tapered waist
    paint_box_color(canvas, 64, 64, 22, 20, 5, 6, 4, SCAV_FUR_DARK, SCAV_FUR_MID, SCAV_FUR_DARK, SCAV_FUR_DARK)

    # Spine Quills [40, 20] (1x6x2)
    paint_box_color(canvas, 64, 64, 40, 20, 1, 6, 2, SCAV_BONE, SCAV_FUR_LIGHT, SCAV_FUR_DARK)

    # Arms:
    # Upper Arm [0, 33] (2x7x2)
    paint_box_color(canvas, 64, 64, 0, 33, 2, 7, 2, SCAV_FUR_MID, SCAV_FUR_LIGHT, SCAV_FUR_DARK)
    # Forearm [8, 33] (2x8x2)
    paint_box_color(canvas, 64, 64, 8, 33, 2, 8, 2, SCAV_FUR_LIGHT, SCAV_FUR_MID, SCAV_FUR_DARK)
    # Hand [16, 33] (2x3x2) - Long manipulative fingers
    paint_box_color(canvas, 64, 64, 16, 33, 2, 3, 2, SCAV_SKIN_DARK, SCAV_SKIN_DARK, SCAV_SKIN_DARK)

    # Legs:
    # Thigh [24, 33] (3x8x3)
    paint_box_color(canvas, 64, 64, 24, 33, 3, 8, 3, SCAV_FUR_MID, SCAV_FUR_DARK, SCAV_FUR_MID)
    # Shin [36, 33] (2x8x2)
    paint_box_color(canvas, 64, 64, 36, 33, 2, 8, 2, SCAV_FUR_LIGHT, SCAV_FUR_MID, SCAV_FUR_DARK)
    # Digitigrade Foot [44, 33] (3x2x5) - Splayed grasping toes
    paint_box_color(canvas, 64, 64, 44, 33, 3, 2, 5, SCAV_SKIN_DARK, SCAV_SKIN_DARK, SCAV_SKIN_DARK)

    # Scavenger Spear [0, 48] (1x20x1 shaft) + [4, 48] (1x6x1 flint point)
    paint_box_color(canvas, 64, 64, 0, 48, 1, 20, 1, SPEAR_WOOD, SPEAR_WOOD, SPEAR_WOOD)
    paint_box_color(canvas, 64, 64, 4, 48, 1, 6, 1, SPEAR_FLINT, SPEAR_FLINT, SPEAR_FLINT)
    # Cord wrap around spear
    for wy in range(54, 57):
        canvas[(wy * 64 + 1) * 4 : (wy * 64 + 1) * 4 + 4] = bytes([SPEAR_WRAP[0], SPEAR_WRAP[1], SPEAR_WRAP[2], 255])

    # Neck [10, 48] (3x3x3)
    paint_box_color(canvas, 64, 64, 10, 48, 3, 3, 3, SCAV_FUR_MID, SCAV_FUR_LIGHT, SCAV_FUR_DARK)
    # Tail [16, 48] (2x2x5)
    paint_box_color(canvas, 64, 64, 16, 48, 2, 2, 5, SCAV_FUR_DARK, SCAV_FUR_MID, SCAV_FUR_DARK)

    out_png_bytes = make_png(64, 64, bytes(canvas))

    # --- BIPEDAL SCAVENGER ANATOMY & GEOMETRY ---
    # 1. HEAD & FEATURES
    cranium = create_cube("cranium", [-3, 23, -4], [3, 29, 2], [0, 0], origin=[0, 25, -1])
    snout = create_cube("snout", [-2, 23, -7], [2, 26, -4], [24, 0], origin=[0, 24.5, -5.5])
    
    # Pointed sideways ears
    ear_l = create_cube("ear_left", [3, 26, -2], [7, 27, 3], [38, 0], origin=[3, 26.5, 0], rotation=[-15, 25, 20])
    ear_r = create_cube("ear_right", [-7, 26, -2], [-3, 27, 3], [38, 0], origin=[-3, 26.5, 0], rotation=[-15, -25, -20], mirror=True)

    # Branching Antlers / Horns (seamlessly connected)
    horn_l_base = create_cube("horn_l_base", [1.5, 28.5, -1.5], [3.5, 33.5, 0.5], [0, 12], origin=[2.5, 29, -0.5], rotation=[-12, 0, 18])
    horn_l_tip = create_cube("horn_l_tip", [2.5, 33.0, -1.0], [3.5, 38.0, 0.0], [8, 12], origin=[2.5, 29, -0.5], rotation=[-12, 0, 22])
    horn_l_branch = create_cube("horn_l_branch", [1.2, 31.0, -2.5], [2.2, 34.0, -1.5], [12, 12], origin=[2.5, 29, -0.5], rotation=[8, -12, 10])

    horn_r_base = create_cube("horn_r_base", [-3.5, 28.5, -1.5], [-1.5, 33.5, 0.5], [0, 12], origin=[-2.5, 29, -0.5], rotation=[-12, 0, -18], mirror=True)
    horn_r_tip = create_cube("horn_r_tip", [-3.5, 33.0, -1.0], [-2.5, 38.0, 0.0], [8, 12], origin=[-2.5, 29, -0.5], rotation=[-12, 0, -22], mirror=True)
    horn_r_branch = create_cube("horn_r_branch", [-2.2, 31.0, -2.5], [-1.2, 34.0, -1.5], [12, 12], origin=[-2.5, 29, -0.5], rotation=[8, 12, -10], mirror=True)

    # Skull Mask with cheek flares
    mask_plate = create_cube("mask_skull", [-3.5, 22.5, -7.3], [3.5, 28.5, -5.3], [16, 12], origin=[0, 25.5, -6.3])
    mask_cheek_l = create_cube("mask_cheek_l", [3.2, 23.5, -7.0], [5.0, 26.5, -6.0], [34, 12], origin=[3.5, 25, -6.5], rotation=[0, 25, 0])
    mask_cheek_r = create_cube("mask_cheek_r", [-5.0, 23.5, -7.0], [-3.2, 26.5, -6.0], [34, 12], origin=[-3.5, 25, -6.5], rotation=[0, -25, 0], mirror=True)

    head_cubes = [cranium, snout, ear_l, ear_r, horn_l_base, horn_l_tip, horn_l_branch, horn_r_base, horn_r_tip, horn_r_branch, mask_plate, mask_cheek_l, mask_cheek_r]

    # 2. NECK & TORSO (Slender hunched biped)
    neck = create_cube("neck", [-1.5, 21, -2.5], [1.5, 24, 0.5], [10, 48], origin=[0, 22.5, -1])
    chest = create_cube("chest", [-3, 14, -2.5], [3, 22, 2.5], [0, 20], origin=[0, 18, 0], rotation=[10, 0, 0])
    abdomen = create_cube("abdomen", [-2.5, 9, -2], [2.5, 15, 2], [22, 20], origin=[0, 12, 0], rotation=[5, 0, 0])

    # Spine Quills
    quill_nape = create_cube("quill_nape", [-0.5, 22, 1], [0.5, 28, 3], [40, 20], origin=[0, 22, 2], rotation=[-35, 0, 0])
    quill_mid = create_cube("quill_spine_mid", [-0.5, 17, 2.2], [0.5, 23, 4.2], [40, 20], origin=[0, 17, 3], rotation=[-42, 0, 0])
    quill_low = create_cube("quill_spine_low", [-0.5, 12, 1.8], [0.5, 18, 3.8], [40, 20], origin=[0, 12, 2.5], rotation=[-50, 0, 0])

    torso_cubes = [neck, chest, abdomen, quill_nape, quill_mid, quill_low]

    # 3. ARMS & SPEAR (Left arm hangs forward naturally, right arm actively grips spear upright)
    arm_l_up = create_cube("arm_l_upper", [3, 15, -1], [5, 22, 1], [0, 33], origin=[4, 21, 0], rotation=[12, 0, -6])
    arm_l_low = create_cube("arm_l_forearm", [3.2, 8, -2], [5.2, 16, 0], [8, 33], origin=[4.2, 15, -1], rotation=[-15, 0, 4])
    hand_l = create_cube("hand_l", [3.2, 5, -2], [5.2, 8, 0], [16, 33], origin=[4.2, 8, -1])

    arm_r_up = create_cube("arm_r_upper", [-5, 15, -1], [-3, 22, 1], [0, 33], origin=[-4, 21, 0], rotation=[-18, 0, 6], mirror=True)
    arm_r_low = create_cube("arm_r_forearm", [-5.2, 8, -3], [-3.2, 16, -1], [8, 33], origin=[-4.2, 15, -2], rotation=[32, 0, -4], mirror=True)
    hand_r = create_cube("hand_r", [-5.2, 6, -3], [-3.2, 9, -1], [16, 33], origin=[-4.2, 8, -2], mirror=True)
    
    # Spear firmly gripped in right hand!
    spear_shaft = create_cube("spear_shaft", [-4.7, 0, -5], [-3.7, 20, -4], [0, 48], origin=[-4.2, 8, -4.5], rotation=[-24, 0, 5])
    spear_tip = create_cube("spear_tip", [-4.7, 20, -5], [-3.7, 26, -4], [4, 48], origin=[-4.2, 8, -4.5], rotation=[-24, 0, 5])

    arm_cubes = [arm_l_up, arm_l_low, hand_l, arm_r_up, arm_r_low, hand_r, spear_shaft, spear_tip]

    # 4. BIPEDAL DIGITIGRADE HIND LEGS
    thigh_l = create_cube("thigh_left", [1.2, 5, -1.5], [3.8, 12, 1.5], [24, 33], origin=[2.5, 11, 0], rotation=[-14, 0, 0])
    shin_l = create_cube("shin_left", [1.5, 1, -1.8], [3.5, 7, 0.2], [36, 33], origin=[2.5, 6, -0.8], rotation=[22, 0, 0])
    foot_l = create_cube("foot_left", [1.2, 0, -3.5], [3.8, 1.8, 1.5], [44, 33], origin=[2.5, 0.9, -1])

    thigh_r = create_cube("thigh_right", [-3.8, 5, -1.5], [-1.2, 12, 1.5], [24, 33], origin=[-2.5, 11, 0], rotation=[-14, 0, 0], mirror=True)
    shin_r = create_cube("shin_right", [-3.5, 1, -1.8], [-1.5, 7, 0.2], [36, 33], origin=[-2.5, 6, -0.8], rotation=[22, 0, 0], mirror=True)
    foot_r = create_cube("foot_right", [-3.8, 0, -3.5], [-1.2, 1.8, 1.5], [44, 33], origin=[-2.5, 0.9, -1], mirror=True)

    leg_cubes = [thigh_l, shin_l, foot_l, thigh_r, shin_r, foot_r]

    # 5. TAIL
    tail = create_cube("tail", [-1, 7, 1.5], [1, 9, 6.5], [16, 48], origin=[0, 8, 2], rotation=[-18, 0, 0])

    all_cubes = head_cubes + torso_cubes + arm_cubes + leg_cubes + [tail]

    # Clean hierarchy for animation:
    g_head = create_group("head", [0, 25, -1], [c["uuid"] for c in head_cubes])
    g_neck = create_group("neck", [0, 22.5, -1], [neck["uuid"], g_head["uuid"]])
    
    g_arm_l = create_group("arm_left", [4, 21, 0], [arm_l_up["uuid"], arm_l_low["uuid"], hand_l["uuid"]])
    g_arm_r = create_group("arm_right", [-4, 21, 0], [arm_r_up["uuid"], arm_r_low["uuid"], hand_r["uuid"], spear_shaft["uuid"], spear_tip["uuid"]])
    
    g_chest = create_group("chest", [0, 18, 0], [chest["uuid"], quill_nape["uuid"], quill_mid["uuid"], g_neck["uuid"], g_arm_l["uuid"], g_arm_r["uuid"]])
    
    g_leg_l = create_group("leg_left", [2.5, 11, 0], [thigh_l["uuid"], shin_l["uuid"], foot_l["uuid"]])
    g_leg_r = create_group("leg_right", [-2.5, 11, 0], [thigh_r["uuid"], shin_r["uuid"], foot_r["uuid"]])
    g_tail = create_group("tail", [0, 8, 2], [tail["uuid"]])
    
    g_abdomen = create_group("abdomen", [0, 12, 0], [abdomen["uuid"], quill_low["uuid"], g_leg_l["uuid"], g_leg_r["uuid"], g_tail["uuid"]])
    
    g_root = create_group("scavenger", [0, 14, 0], [g_chest["uuid"], g_abdomen["uuid"]])

    all_groups = [
        g_root, g_chest, g_abdomen, g_neck, g_head,
        g_arm_l, g_arm_r, g_leg_l, g_leg_r, g_tail
    ]

    tex = {
        "name": "scavenger_rainworld_tex",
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
        "name": "Rain World Scavenger",
        "model_identifier": "rainworld_scavenger",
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
    print(f"Generated {filepath} successfully with authentic bipedal Rain World Scavenger anatomy and held spear!")

    tex_path = os.path.join(r"c:\Mods developer\aliendimensions-template-1.21.1\src\main\resources\assets\aliendimensions\textures\entity", "scavenger_ape.png")
    with open(tex_path, 'wb') as f:
        f.write(out_png_bytes)
    print(f"Saved texture to {tex_path}")

if __name__ == "__main__":
    build()
