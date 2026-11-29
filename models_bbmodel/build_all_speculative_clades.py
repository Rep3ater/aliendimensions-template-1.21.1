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
        "uuid": cube_id
    }
    if rotation:
        cube["rotation"] = rotation
    if mirror:
        cube["mirror_uv"] = True
    return cube

def create_group(name, origin, children_ids=None, rotation=None):
    g_id = make_uuid()
    group = {
        "name": name,
        "uuid": g_id,
        "export": True,
        "isOpen": True,
        "origin": origin,
        "children": children_ids or []
    }
    if rotation:
        group["rotation"] = rotation
    return group

def paint_box(canvas, w, h, u0, v0, box_w, box_h, box_d, top_col, front_col, side_col, bot_col=None):
    bot_col = bot_col or top_col
    def fill_rect(rx, ry, rw, rh, base_rgb):
        for y in range(ry, ry + rh):
            for x in range(rx, rx + rw):
                if 0 <= x < w and 0 <= y < h:
                    noise = ((x * 13 + y * 17) % 7) - 3
                    r = max(0, min(255, base_rgb[0] + noise * 3))
                    g = max(0, min(255, base_rgb[1] + noise * 3))
                    b = max(0, min(255, base_rgb[2] + noise * 3))
                    idx = (y * w + x) * 4
                    canvas[idx] = r
                    canvas[idx+1] = g
                    canvas[idx+2] = b
                    canvas[idx+3] = 255

    fill_rect(u0 + box_d, v0, box_w, box_d, top_col)
    fill_rect(u0 + box_d + box_w, v0, box_w, box_d, bot_col)
    fill_rect(u0, v0 + box_d, box_d, box_h, side_col)
    fill_rect(u0 + box_d, v0 + box_d, box_w, box_h, front_col)
    fill_rect(u0 + box_d + box_w, v0 + box_d, box_d, box_h, side_col)
    fill_rect(u0 + 2 * box_d + box_w, v0 + box_d, box_w, box_h, side_col)

# -------------------------------------------------------------
# 1. Speculative Stalker Avian (Miros / Terror Stilt-Bird)
# -------------------------------------------------------------
def build_stalker_avian():
    W, H = 128, 128
    canvas = bytearray(W * H * 4)
    
    FEATHER_DARK = (32, 38, 36)
    FEATHER_MID = (48, 58, 54)
    FEATHER_LIGHT = (70, 84, 78)
    
    BONE_BEAK = (210, 198, 160)
    BONE_BEAK_DARK = (165, 150, 115)
    
    LEG_DARK = (30, 32, 28)
    EYE_GOLD = (245, 210, 35)

    # Torso (6x7x10) at [0, 0]
    paint_box(canvas, W, H, 0, 0, 6, 7, 10, FEATHER_MID, FEATHER_DARK, FEATHER_MID, FEATHER_LIGHT)
    
    # Neck Base (3x6x3) at [34, 0] & Neck Upper (2x6x3) at [48, 0]
    paint_box(canvas, W, H, 34, 0, 3, 6, 3, FEATHER_MID, FEATHER_LIGHT, FEATHER_DARK)
    paint_box(canvas, W, H, 48, 0, 2, 6, 3, FEATHER_LIGHT, FEATHER_MID, FEATHER_DARK)
    
    # Skull (4x4x6) at [0, 20]
    paint_box(canvas, W, H, 0, 20, 4, 4, 6, FEATHER_DARK, FEATHER_LIGHT, FEATHER_MID)
    # Glowing predatory gold eye at skull side
    for ey in [27, 28]:
        for ex in [1, 2, 11, 12]:
            idx = (ey * W + ex) * 4
            canvas[idx] = EYE_GOLD[0]; canvas[idx+1] = EYE_GOLD[1]; canvas[idx+2] = EYE_GOLD[2]

    # Upper Scissor Beak (2x3x9) at [22, 20]
    paint_box(canvas, W, H, 22, 20, 2, 3, 9, BONE_BEAK, BONE_BEAK_DARK, BONE_BEAK)
    # Lower Scissor Beak (2x2x8) at [46, 20]
    paint_box(canvas, W, H, 46, 20, 2, 2, 8, BONE_BEAK_DARK, BONE_BEAK, BONE_BEAK_DARK)
    
    # Occipital Quill Plume (1x4x6) at [0, 35]
    paint_box(canvas, W, H, 0, 35, 1, 4, 6, (180, 50, 45), (150, 35, 30), FEATHER_LIGHT)

    # Wings (folded 1x6x9) L at [16, 35] & R at [38, 35]
    paint_box(canvas, W, H, 16, 35, 1, 6, 9, FEATHER_DARK, FEATHER_MID, FEATHER_LIGHT)
    paint_box(canvas, W, H, 38, 35, 1, 6, 9, FEATHER_DARK, FEATHER_MID, FEATHER_LIGHT)

    # Stilt Legs: Thigh L (2x6x3) at [0, 55], Shin L (1.5->2x11x2) at [12, 55], Foot L (3x1x5) at [22, 55]
    paint_box(canvas, W, H, 0, 55, 2, 6, 3, FEATHER_MID, FEATHER_DARK, FEATHER_LIGHT)
    paint_box(canvas, W, H, 12, 55, 2, 11, 2, LEG_DARK, LEG_DARK, LEG_DARK)
    paint_box(canvas, W, H, 22, 55, 3, 1, 5, LEG_DARK, LEG_DARK, LEG_DARK)

    # Stilt Legs R: Thigh at [40, 55], Shin at [52, 55], Foot at [62, 55]
    paint_box(canvas, W, H, 40, 55, 2, 6, 3, FEATHER_MID, FEATHER_DARK, FEATHER_LIGHT)
    paint_box(canvas, W, H, 52, 55, 2, 11, 2, LEG_DARK, LEG_DARK, LEG_DARK)
    paint_box(canvas, W, H, 62, 55, 3, 1, 5, LEG_DARK, LEG_DARK, LEG_DARK)

    # Tail Fan (6x1x8) at [0, 75]
    paint_box(canvas, W, H, 0, 75, 6, 1, 8, FEATHER_DARK, (160, 40, 40), FEATHER_LIGHT)

    png_bytes = make_png(W, H, bytes(canvas))

    # Cubes
    chest = create_cube("torso", [-3, 12, -4], [3, 19, 6], [0, 0], origin=[0, 15, 1], rotation=[-12, 0, 0])
    
    # S-Neck
    neck1 = create_cube("neck_lower", [-1.5, 15, -7], [1.5, 21, -4], [34, 0], origin=[0, 16, -5], rotation=[28, 0, 0])
    neck2 = create_cube("neck_upper", [-1, 19, -9], [1, 25, -6], [48, 0], origin=[0, 20, -7], rotation=[-18, 0, 0])
    
    # Head
    skull = create_cube("skull", [-2, 23, -12], [2, 27, -6], [0, 20], origin=[0, 25, -9], rotation=[4, 0, 0])
    beak_up = create_cube("scissor_beak_upper", [-1, 24, -21], [1, 27, -12], [22, 20], origin=[0, 25.5, -12], rotation=[2, 0, 0])
    beak_low = create_cube("scissor_beak_lower", [-0.8, 22.2, -19.5], [0.8, 24.2, -11.5], [46, 20], origin=[0, 23.2, -12], rotation=[-5, 0, 0])
    plume = create_cube("occipital_plume", [-0.5, 26, -7], [0.5, 30, -1], [0, 35], origin=[0, 27, -6], rotation=[-35, 0, 0])
    
    # Wings
    wing_l = create_cube("wing_left", [3, 12, -3], [4, 18, 6], [16, 35], origin=[3.5, 16, 1], rotation=[0, 0, -8])
    wing_r = create_cube("wing_right", [-4, 12, -3], [-3, 18, 6], [38, 35], origin=[-3.5, 16, 1], rotation=[0, 0, 8], mirror=True)

    # Stilt Legs (Elongated tall wading bird legs)
    thigh_l = create_cube("thigh_l", [2, 10, 2], [4, 16, 5], [0, 55], origin=[3, 14, 3.5], rotation=[20, 0, 0])
    shin_l = create_cube("shin_l", [2.2, 0.5, 0.5], [4.2, 11.5, 2.5], [12, 55], origin=[3.2, 11, 2], rotation=[-15, 0, 0])
    foot_l = create_cube("foot_l", [1.7, 0, -2.5], [4.7, 1, 2.5], [22, 55], origin=[3.2, 0.5, 0])

    thigh_r = create_cube("thigh_r", [-4, 10, 2], [-2, 16, 5], [40, 55], origin=[-3, 14, 3.5], rotation=[20, 0, 0], mirror=True)
    shin_r = create_cube("shin_r", [-4.2, 0.5, 0.5], [-2.2, 11.5, 2.5], [52, 55], origin=[-3.2, 11, 2], rotation=[-15, 0, 0], mirror=True)
    foot_r = create_cube("foot_r", [-4.7, 0, -2.5], [-1.7, 1, 2.5], [62, 55], origin=[-3.2, 0.5, 0], mirror=True)

    # Tail Fan
    tail_fan = create_cube("tail_fan", [-3, 17, 5.5], [3, 18, 13.5], [0, 75], origin=[0, 17.5, 6], rotation=[-20, 0, 0])

    elements = [
        chest, neck1, neck2, skull, beak_up, beak_low, plume,
        wing_l, wing_r,
        thigh_l, shin_l, foot_l,
        thigh_r, shin_r, foot_r,
        tail_fan
    ]

    g_head = create_group("head", [0, 25, -9], [skull["uuid"], beak_up["uuid"], beak_low["uuid"], plume["uuid"]])
    g_neck2 = create_group("neck_upper", [0, 20, -7], [neck2["uuid"], g_head["uuid"]])
    g_neck1 = create_group("neck_lower", [0, 16, -5], [neck1["uuid"], g_neck2["uuid"]])
    
    g_leg_l = create_group("leg_left", [3, 14, 3.5], [thigh_l["uuid"], shin_l["uuid"], foot_l["uuid"]])
    g_leg_r = create_group("leg_right", [-3, 14, 3.5], [thigh_r["uuid"], shin_r["uuid"], foot_r["uuid"]])
    
    g_body = create_group("body", [0, 15, 1], [
        chest["uuid"], wing_l["uuid"], wing_r["uuid"], tail_fan["uuid"],
        g_neck1["uuid"], g_leg_l["uuid"], g_leg_r["uuid"]
    ])

    all_groups = [g_body, g_neck1, g_neck2, g_head, g_leg_l, g_leg_r]

    tex = {
        "name": "stalker_avian_tex",
        "path": "",
        "folder": "entity",
        "namespace": "aliendimensions",
        "id": "0",
        "width": W,
        "height": H,
        "uv_width": W,
        "uv_height": H,
        "visible": True,
        "internal": True,
        "saved": True,
        "uuid": make_uuid(),
        "source": "data:image/png;base64," + base64.b64encode(png_bytes).decode('ascii')
    }

    model = {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": "Speculative Stalker Avian Full Model",
        "model_identifier": "stalker_avian_complete",
        "modded_entity_version": "1.21.1",
        "modded_entity_flip_y": True,
        "visible_box": [3, 3, 3],
        "resolution": {"width": W, "height": H},
        "elements": elements,
        "groups": all_groups,
        "outliner": [g_body],
        "textures": [tex]
    }
    filepath = os.path.join(OUTPUT_DIR, "stalker_avian_complete.bbmodel")
    with open(filepath, 'w', encoding='utf-8') as f:
        json.dump(model, f, indent=2)
    print(f"Generated {filepath} successfully!")

# -------------------------------------------------------------
# 2. Croc Raptor (Triangle Predator)
# -------------------------------------------------------------
def build_croc_raptor():
    W, H = 128, 128
    canvas = bytearray(W * H * 4)
    
    SCALE_DARK = (45, 80, 40)
    SCALE_MID = (65, 115, 55)
    SCALE_LIGHT = (90, 145, 75)
    BELLY_YELLOW = (195, 185, 90)
    CREST_RED = (180, 45, 35)
    FANG_WHITE = (245, 245, 230)
    EYE_ORANGE = (255, 130, 25)

    # Torso (7x7x12) at [0, 0]
    paint_box(canvas, W, H, 0, 0, 7, 7, 12, SCALE_MID, SCALE_LIGHT, SCALE_DARK, BELLY_YELLOW)
    
    # Neck (4x5x5) at [40, 0]
    paint_box(canvas, W, H, 40, 0, 4, 5, 5, SCALE_MID, SCALE_LIGHT, SCALE_DARK)
    
    # Cranium (6x5x6) at [0, 22]
    paint_box(canvas, W, H, 0, 22, 6, 5, 6, SCALE_DARK, SCALE_MID, SCALE_LIGHT)
    # Slit eyes on cranium sides
    for ey in [29, 30]:
        for ex in [1, 2, 13, 14]:
            idx = (ey * W + ex) * 4
            canvas[idx] = EYE_ORANGE[0]; canvas[idx+1] = EYE_ORANGE[1]; canvas[idx+2] = EYE_ORANGE[2]

    # Upper Snout (5x3x9) at [26, 22]
    paint_box(canvas, W, H, 26, 22, 5, 3, 9, SCALE_MID, SCALE_LIGHT, SCALE_DARK)
    # Lower Jaw (4x2x9) at [56, 22]
    paint_box(canvas, W, H, 56, 22, 4, 2, 9, BELLY_YELLOW, BELLY_YELLOW, SCALE_DARK)

    # Dorsal Crest (1x5x12) at [0, 40]
    paint_box(canvas, W, H, 0, 40, 1, 5, 12, CREST_RED, (140, 30, 25), CREST_RED)

    # Fangs L & R (1x2x1) at [28, 40] & [32, 40]
    paint_box(canvas, W, H, 28, 40, 1, 2, 1, FANG_WHITE, FANG_WHITE, FANG_WHITE)
    paint_box(canvas, W, H, 32, 40, 1, 2, 1, FANG_WHITE, FANG_WHITE, FANG_WHITE)

    # Forearm Arms (2x6x2) at [0, 60] & [10, 60]
    paint_box(canvas, W, H, 0, 60, 2, 6, 2, SCALE_MID, SCALE_DARK, SCALE_LIGHT)
    paint_box(canvas, W, H, 10, 60, 2, 6, 2, SCALE_MID, SCALE_DARK, SCALE_LIGHT)

    # Hind Legs: Thigh (4x7x5) at [22, 60], Shin (3x8x3) at [42, 60], Foot (3x1x6) at [56, 60]
    paint_box(canvas, W, H, 22, 60, 4, 7, 5, SCALE_MID, SCALE_LIGHT, SCALE_DARK)
    paint_box(canvas, W, H, 42, 60, 3, 8, 3, SCALE_DARK, SCALE_MID, SCALE_DARK)
    paint_box(canvas, W, H, 56, 60, 3, 1, 6, (35, 35, 35), (35, 35, 35), (35, 35, 35))

    # Hind Legs R at [76, 60], [96, 60], [110, 60]
    paint_box(canvas, W, H, 76, 60, 4, 7, 5, SCALE_MID, SCALE_LIGHT, SCALE_DARK)
    paint_box(canvas, W, H, 96, 60, 3, 8, 3, SCALE_DARK, SCALE_MID, SCALE_DARK)
    paint_box(canvas, W, H, 110, 60, 3, 1, 6, (35, 35, 35), (35, 35, 35), (35, 35, 35))

    # Tail: Tail 1 (4x4x8) at [0, 80], Tail 2 (3x3x8) at [26, 80], Tail 3 (2x2x8) at [50, 80]
    paint_box(canvas, W, H, 0, 80, 4, 4, 8, SCALE_MID, SCALE_DARK, SCALE_LIGHT)
    paint_box(canvas, W, H, 26, 80, 3, 3, 8, SCALE_DARK, SCALE_MID, SCALE_LIGHT)
    paint_box(canvas, W, H, 50, 80, 2, 2, 8, SCALE_DARK, SCALE_DARK, SCALE_MID)

    png_bytes = make_png(W, H, bytes(canvas))

    # 3D Cubes
    torso = create_cube("torso", [-3.5, 9, -5], [3.5, 16, 7], [0, 0], origin=[0, 12, 1], rotation=[6, 0, 0])
    crest = create_cube("dorsal_crest", [-0.5, 16, -5], [0.5, 21, 7], [0, 40], origin=[0, 17, 1])
    
    neck = create_cube("neck", [-2, 12, -9], [2, 17, -4], [40, 0], origin=[0, 14, -6], rotation=[-8, 0, 0])
    
    # Head (Sharp Triangle Silhouette)
    skull = create_cube("skull_wedge", [-3, 13, -15], [3, 18, -9], [0, 22], origin=[0, 15, -11])
    snout = create_cube("shearing_snout", [-2.5, 14, -24], [2.5, 17, -15], [26, 22], origin=[0, 15.5, -15])
    jaw = create_cube("lower_jaw", [-2, 12, -23.5], [2, 14, -15], [56, 22], origin=[0, 13, -15], rotation=[5, 0, 0])
    
    fang_l = create_cube("fang_left", [2.1, 12, -22], [2.6, 15, -20.5], [28, 40], origin=[2.3, 13.5, -21])
    fang_r = create_cube("fang_right", [-2.6, 12, -22], [-2.1, 15, -20.5], [32, 40], origin=[-2.3, 13.5, -21], mirror=True)

    # Raptorial Forelimbs
    arm_l = create_cube("arm_left", [3.5, 7, -4], [5.5, 13, -2], [0, 60], origin=[4.5, 12, -3], rotation=[-25, 0, 0])
    arm_r = create_cube("arm_right", [-5.5, 7, -4], [-3.5, 13, -2], [10, 60], origin=[-4.5, 12, -3], rotation=[-25, 0, 0], mirror=True)

    # Digitigrade Powerful Raptor Legs
    thigh_l = create_cube("thigh_left", [3.5, 8, 2], [7.5, 15, 7], [22, 60], origin=[5.5, 13, 4.5], rotation=[22, 0, 0])
    shin_l = create_cube("shin_left", [4, 1, 3.5], [7, 9, 6.5], [42, 60], origin=[5.5, 8, 5], rotation=[-35, 0, 0])
    foot_l = create_cube("foot_left", [3.5, 0, 0], [7.5, 1, 6], [56, 60], origin=[5.5, 0.5, 3])

    thigh_r = create_cube("thigh_right", [-7.5, 8, 2], [-3.5, 15, 7], [76, 60], origin=[-5.5, 13, 4.5], rotation=[22, 0, 0], mirror=True)
    shin_r = create_cube("shin_right", [-7, 1, 3.5], [-4, 9, 6.5], [96, 60], origin=[-5.5, 8, 5], rotation=[-35, 0, 0], mirror=True)
    foot_r = create_cube("foot_right", [-7.5, 0, 0], [-3.5, 1, 6], [110, 60], origin=[-5.5, 0.5, 3], mirror=True)

    # Muscular Whipping Tail
    tail_1 = create_cube("tail_base", [-2, 11, 7], [2, 15, 15], [0, 80], origin=[0, 13, 8], rotation=[-6, 0, 0])
    tail_2 = create_cube("tail_mid", [-1.5, 11.5, 15], [1.5, 14.5, 23], [26, 80], origin=[0, 13, 16], rotation=[8, 0, 0])
    tail_3 = create_cube("tail_tip", [-1, 12.5, 23], [1, 14.5, 31], [50, 80], origin=[0, 13.5, 24], rotation=[12, 0, 0])

    elements = [
        torso, crest, neck, skull, snout, jaw, fang_l, fang_r,
        arm_l, arm_r,
        thigh_l, shin_l, foot_l,
        thigh_r, shin_r, foot_r,
        tail_1, tail_2, tail_3
    ]

    g_head = create_group("head", [0, 15, -11], [skull["uuid"], snout["uuid"], jaw["uuid"], fang_l["uuid"], fang_r["uuid"]])
    g_neck = create_group("neck", [0, 14, -6], [neck["uuid"], g_head["uuid"]])
    
    g_leg_l = create_group("leg_left", [5.5, 13, 4.5], [thigh_l["uuid"], shin_l["uuid"], foot_l["uuid"]])
    g_leg_r = create_group("leg_right", [-5.5, 13, 4.5], [thigh_r["uuid"], shin_r["uuid"], foot_r["uuid"]])
    
    g_tail = create_group("tail", [0, 13, 8], [tail_1["uuid"], tail_2["uuid"], tail_3["uuid"]])

    g_body = create_group("body", [0, 12, 1], [
        torso["uuid"], crest["uuid"], arm_l["uuid"], arm_r["uuid"],
        g_neck["uuid"], g_leg_l["uuid"], g_leg_r["uuid"], g_tail["uuid"]
    ])

    all_groups = [g_body, g_neck, g_head, g_leg_l, g_leg_r, g_tail]

    tex = {
        "name": "croc_raptor_tex",
        "path": "",
        "folder": "entity",
        "namespace": "aliendimensions",
        "id": "0",
        "width": W,
        "height": H,
        "uv_width": W,
        "uv_height": H,
        "visible": True,
        "internal": True,
        "saved": True,
        "uuid": make_uuid(),
        "source": "data:image/png;base64," + base64.b64encode(png_bytes).decode('ascii')
    }

    model = {
        "meta": {"format_version": "5.0", "model_format": "modded_entity", "box_uv": True},
        "name": "Croc Raptor Full Predator Model",
        "model_identifier": "croc_raptor_complete",
        "modded_entity_version": "1.21.1",
        "modded_entity_flip_y": True,
        "visible_box": [3, 3, 3],
        "resolution": {"width": W, "height": H},
        "elements": elements,
        "groups": all_groups,
        "outliner": [g_body],
        "textures": [tex]
    }
    filepath = os.path.join(OUTPUT_DIR, "croc_raptor_complete.bbmodel")
    with open(filepath, 'w', encoding='utf-8') as f:
        json.dump(model, f, indent=2)
    print(f"Generated {filepath} successfully!")

if __name__ == "__main__":
    build_stalker_avian()
    build_croc_raptor()
