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
    # Box UV layout for standard Minecraft/Blockbench:
    # Top face:    [u0 + box_d, v0] size: [box_w, box_d]
    # Bottom face: [u0 + box_d + box_w, v0] size: [box_w, box_d]
    # Right face:  [u0, v0 + box_d] size: [box_d, box_h]
    # Front face:  [u0 + box_d, v0 + box_d] size: [box_w, box_h]
    # Left face:   [u0 + box_d + box_w, v0 + box_d] size: [box_d, box_h]
    # Back face:   [u0 + 2*box_d + box_w, v0 + box_d] size: [box_w, box_h]
    
    bot_col = bot_col or top_col
    total_u = 2 * box_d + 2 * box_w
    total_v = box_d + box_h
    
    def fill_rect(rx, ry, rw, rh, base_rgb):
        for y in range(ry, ry + rh):
            for x in range(rx, rx + rw):
                if 0 <= x < w and 0 <= y < h:
                    # Subtle organic noise / dither
                    noise = ((x * 13 + y * 17) % 7) - 3
                    r = max(0, min(255, base_rgb[0] + noise * 3))
                    g = max(0, min(255, base_rgb[1] + noise * 3))
                    b = max(0, min(255, base_rgb[2] + noise * 3))
                    idx = (y * w + x) * 4
                    canvas[idx] = r
                    canvas[idx+1] = g
                    canvas[idx+2] = b
                    canvas[idx+3] = 255

    # Top
    fill_rect(u0 + box_d, v0, box_w, box_d, top_col)
    # Bottom
    fill_rect(u0 + box_d + box_w, v0, box_w, box_d, bot_col)
    # Right
    fill_rect(u0, v0 + box_d, box_d, box_h, side_col)
    # Front
    fill_rect(u0 + box_d, v0 + box_d, box_w, box_h, front_col)
    # Left
    fill_rect(u0 + box_d + box_w, v0 + box_d, box_d, box_h, side_col)
    # Back
    fill_rect(u0 + 2 * box_d + box_w, v0 + box_d, box_w, box_h, side_col)

def build_scavenger_model():
    W, H = 128, 128
    canvas = bytearray(W * H * 4)
    
    # Palette definition:
    SLATE_DARK = (42, 39, 45)
    SLATE_MID = (61, 56, 66)
    SLATE_LIGHT = (82, 76, 88)
    SLATE_ACCENT = (107, 99, 115)
    
    BELLY_LIGHT = (196, 183, 166)
    BELLY_MID = (168, 155, 141)
    BELLY_DARK = (138, 126, 114)
    
    BONE_LIGHT = (232, 223, 208)
    BONE_MID = (213, 200, 180)
    BONE_DARK = (188, 172, 148)
    RITUAL_RED = (180, 50, 40)
    
    CYAN_GLOW = (61, 240, 224)
    CYAN_BRIGHT = (150, 255, 245)
    DARK_SOCKET = (18, 16, 20)
    
    CLAW_DARK = (28, 25, 30)

    # 1. Chest (8x9x8) at [0, 0]
    paint_box(canvas, W, H, 0, 0, 8, 9, 8, SLATE_MID, BELLY_MID, SLATE_DARK, BELLY_LIGHT)
    
    # 2. Abdomen (7x7x7) at [32, 0]
    paint_box(canvas, W, H, 32, 0, 7, 7, 7, SLATE_DARK, BELLY_MID, SLATE_DARK, BELLY_LIGHT)
    
    # 3. Neck (5x4x5) at [60, 0]
    paint_box(canvas, W, H, 60, 0, 5, 4, 5, SLATE_MID, SLATE_LIGHT, SLATE_DARK)
    
    # 4. Cranium (8x8x8) at [0, 18]
    paint_box(canvas, W, H, 0, 18, 8, 8, 8, SLATE_ACCENT, SLATE_MID, SLATE_DARK)
    # Paint face markings on front of cranium: [0 + 8, 18 + 8] = [8, 26] size 8x8
    for fy in range(26, 34):
        for fx in range(8, 16):
            idx = (fy * W + fx) * 4
            canvas[idx] = DARK_SOCKET[0]
            canvas[idx+1] = DARK_SOCKET[1]
            canvas[idx+2] = DARK_SOCKET[2]
    # Luminous Cyan Eyes on front face: (9, 29) and (14, 29)
    for ey, ex in [(29, 9), (29, 10), (29, 13), (29, 14)]:
        idx = (ey * W + ex) * 4
        canvas[idx] = CYAN_GLOW[0]; canvas[idx+1] = CYAN_GLOW[1]; canvas[idx+2] = CYAN_GLOW[2]
    for ey, ex in [(29, 10), (29, 13)]:
        idx = (ey * W + ex) * 4
        canvas[idx] = CYAN_BRIGHT[0]; canvas[idx+1] = CYAN_BRIGHT[1]; canvas[idx+2] = CYAN_BRIGHT[2]

    # 5. Snout (6x4x3) at [32, 18]
    paint_box(canvas, W, H, 32, 18, 6, 4, 3, SLATE_LIGHT, BELLY_LIGHT, SLATE_MID)
    # Nostrils on snout front: [32 + 3, 18 + 3] = [35, 21]
    for ny, nx in [(22, 36), (22, 39)]:
        idx = (ny * W + nx) * 4
        canvas[idx] = 15; canvas[idx+1] = 15; canvas[idx+2] = 18

    # 6. Jaw (5x2x3) at [50, 18]
    paint_box(canvas, W, H, 50, 18, 5, 2, 3, BELLY_MID, BELLY_LIGHT, SLATE_MID)

    # 7. Brow (8x2x2) at [32, 26]
    paint_box(canvas, W, H, 32, 26, 8, 2, 2, SLATE_ACCENT, SLATE_MID, SLATE_DARK)

    # 8. Ears (1x4x2) at [52, 24] & [58, 24]
    paint_box(canvas, W, H, 52, 24, 1, 4, 2, SLATE_MID, BELLY_MID, SLATE_DARK)
    paint_box(canvas, W, H, 58, 24, 1, 4, 2, SLATE_MID, BELLY_MID, SLATE_DARK)

    # 9. Forelimbs: Arm L Upper (3x8x3) at [0, 36], Lower (3x9x3) at [12, 36], Hand (3x2x3) at [24, 36]
    paint_box(canvas, W, H, 0, 36, 3, 8, 3, SLATE_MID, SLATE_LIGHT, SLATE_DARK)
    paint_box(canvas, W, H, 12, 36, 3, 9, 3, SLATE_LIGHT, SLATE_MID, SLATE_DARK)
    paint_box(canvas, W, H, 24, 36, 3, 2, 3, CLAW_DARK, CLAW_DARK, CLAW_DARK)

    # 10. Forelimbs: Arm R Upper at [36, 36], Lower at [48, 36], Hand at [60, 36]
    paint_box(canvas, W, H, 36, 36, 3, 8, 3, SLATE_MID, SLATE_LIGHT, SLATE_DARK)
    paint_box(canvas, W, H, 48, 36, 3, 9, 3, SLATE_LIGHT, SLATE_MID, SLATE_DARK)
    paint_box(canvas, W, H, 60, 36, 3, 2, 3, CLAW_DARK, CLAW_DARK, CLAW_DARK)

    # 11. Hind Limbs: Thigh L (3x6x4) at [0, 50], Shin L (3x7x3) at [14, 50], Foot L (3x2x4) at [26, 50]
    paint_box(canvas, W, H, 0, 50, 3, 6, 4, SLATE_MID, SLATE_DARK, SLATE_LIGHT)
    paint_box(canvas, W, H, 14, 50, 3, 7, 3, SLATE_LIGHT, SLATE_MID, SLATE_DARK)
    paint_box(canvas, W, H, 26, 50, 3, 2, 4, CLAW_DARK, CLAW_DARK, CLAW_DARK)

    # 12. Hind Limbs: Thigh R at [40, 50], Shin R at [54, 50], Foot R at [66, 50]
    paint_box(canvas, W, H, 40, 50, 3, 6, 4, SLATE_MID, SLATE_DARK, SLATE_LIGHT)
    paint_box(canvas, W, H, 54, 50, 3, 7, 3, SLATE_LIGHT, SLATE_MID, SLATE_DARK)
    paint_box(canvas, W, H, 66, 50, 3, 2, 4, CLAW_DARK, CLAW_DARK, CLAW_DARK)

    # 13. Tail: Tail 1 at [0, 62], Tail 2 at [16, 62], Tail Tuft at [32, 62]
    paint_box(canvas, W, H, 0, 62, 2, 2, 6, SLATE_DARK, SLATE_MID, SLATE_DARK)
    paint_box(canvas, W, H, 16, 62, 2, 2, 6, SLATE_MID, SLATE_LIGHT, SLATE_DARK)
    paint_box(canvas, W, H, 32, 62, 2, 3, 4, SLATE_ACCENT, SLATE_LIGHT, SLATE_MID)

    # 14. Spine Quills at [44, 62], [52, 62], [60, 62], [68, 62]
    for qu, qh in [(44, 4), (52, 5), (60, 6), (68, 5)]:
        paint_box(canvas, W, H, qu, 62, 1, qh, 3, BONE_LIGHT, BONE_MID, SLATE_DARK)

    # 15. Tribal Bone Mask:
    # Face (8x8x1) at [82, 0]
    paint_box(canvas, W, H, 82, 0, 8, 8, 1, BONE_LIGHT, BONE_MID, BONE_DARK)
    # Ritual Warpaint stripes on front of mask: [82 + 1, 0 + 1] = [83, 1] size 8x8
    for my in range(2, 6):
        for mx in [84, 85, 88, 89]:
            idx = (my * W + mx) * 4
            canvas[idx] = RITUAL_RED[0]; canvas[idx+1] = RITUAL_RED[1]; canvas[idx+2] = RITUAL_RED[2]
    # Eye slits on mask
    for ey, ex in [(5, 85), (5, 88)]:
        idx = (ey * W + ex) * 4
        canvas[idx] = DARK_SOCKET[0]; canvas[idx+1] = DARK_SOCKET[1]; canvas[idx+2] = DARK_SOCKET[2]

    # Mask Brow (9x2x2) at [82, 10]
    paint_box(canvas, W, H, 82, 10, 9, 2, 2, BONE_LIGHT, BONE_MID, BONE_DARK)

    # Horn L & R (1x6x1) at [82, 16] & [86, 16]
    paint_box(canvas, W, H, 82, 16, 1, 6, 1, BONE_LIGHT, BONE_MID, BONE_DARK)
    paint_box(canvas, W, H, 86, 16, 1, 6, 1, BONE_LIGHT, BONE_MID, BONE_DARK)

    # Snout Plate (5x4x1) at [90, 16]
    paint_box(canvas, W, H, 90, 16, 5, 4, 1, BONE_MID, BONE_LIGHT, BONE_DARK)

    # Mask Straps (8x1x6) at [82, 24]
    paint_box(canvas, W, H, 82, 24, 8, 1, 6, (60, 45, 35), (75, 55, 45), (50, 38, 30))

    png_bytes = make_png(W, H, bytes(canvas))

    # --- 3D Cubes Construction ---
    elements = []
    
    # Body Root
    chest = create_cube("chest", [-4, 9, -5], [4, 18, 3], [0, 0], origin=[0, 13, -1], rotation=[18, 0, 0])
    abdomen = create_cube("abdomen", [-3.5, 9, 2], [3.5, 16, 9], [32, 0], origin=[0, 12, 5], rotation=[-8, 0, 0])
    neck = create_cube("neck", [-2.5, 14, -8], [2.5, 18, -3], [60, 0], origin=[0, 16, -5], rotation=[10, 0, 0])

    # Head
    cranium = create_cube("cranium", [-4, 15, -13], [4, 23, -5], [0, 18], origin=[0, 19, -9])
    snout = create_cube("snout", [-3, 15, -16], [3, 19, -13], [32, 18], origin=[0, 17, -14])
    jaw = create_cube("jaw", [-2.5, 13.5, -15.5], [2.5, 15.5, -12.5], [50, 18], origin=[0, 14.5, -13], rotation=[6, 0, 0])
    brow = create_cube("brow_overhang", [-4.2, 18.5, -13.5], [4.2, 20.5, -11.5], [32, 26], origin=[0, 19.5, -12.5])
    ear_l = create_cube("ear_left", [4, 17, -9], [5, 21, -7], [52, 24], origin=[4, 19, -8], rotation=[0, 20, 15])
    ear_r = create_cube("ear_right", [-5, 17, -9], [-4, 21, -7], [58, 24], origin=[-4, 19, -8], rotation=[0, -20, -15], mirror=True)

    # Spine Quills (Angled back aggressively)
    quill_neck = create_cube("quill_neck", [-0.5, 18, -4], [0.5, 22, -1], [44, 62], origin=[0, 19, -2.5], rotation=[-30, 0, 0])
    quill_chest1 = create_cube("quill_chest_upper", [-0.5, 16.5, 0], [0.5, 21.5, 3], [52, 62], origin=[0, 18, 1.5], rotation=[-35, 0, 0])
    quill_chest2 = create_cube("quill_chest_mid", [-0.5, 14.5, 4], [0.5, 20.5, 7], [60, 62], origin=[0, 16.5, 5.5], rotation=[-40, 0, 0])
    quill_back = create_cube("quill_back_lower", [-0.5, 13.5, 7], [0.5, 18.5, 10], [68, 62], origin=[0, 15, 8.5], rotation=[-45, 0, 0])

    # Elongated Knuckle-Walking Arms (Resting on ground Y=0)
    # Left Arm
    arm_l_up = create_cube("arm_l_upper", [4, 10, -5], [7, 18, -2], [0, 36], origin=[5.5, 16, -3.5], rotation=[-22, 0, -8])
    arm_l_low = create_cube("arm_l_forearm", [4.5, 2, -9], [7.5, 11, -6], [12, 36], origin=[6, 10, -7.5], rotation=[28, 0, 4])
    hand_l = create_cube("hand_l_knuckles", [4.5, 0, -10.5], [7.5, 2, -7.5], [24, 36], origin=[6, 1, -9])

    # Right Arm
    arm_r_up = create_cube("arm_r_upper", [-7, 10, -5], [-4, 18, -2], [36, 36], origin=[-5.5, 16, -3.5], rotation=[-22, 0, 8], mirror=True)
    arm_r_low = create_cube("arm_r_forearm", [-7.5, 2, -9], [-4.5, 11, -6], [48, 36], origin=[-6, 10, -7.5], rotation=[28, 0, -4], mirror=True)
    hand_r = create_cube("hand_r_knuckles", [-7.5, 0, -10.5], [-4.5, 2, -7.5], [60, 36], origin=[-6, 1, -9], mirror=True)

    # Crouched Hindlegs
    # Left Leg
    thigh_l = create_cube("thigh_left", [3.5, 8, 4], [6.5, 14, 8], [0, 50], origin=[5, 12, 6], rotation=[25, 0, 6])
    shin_l = create_cube("shin_left", [3.8, 1, 3], [6.8, 8, 6], [14, 50], origin=[5.3, 7, 4.5], rotation=[-35, 0, 0])
    foot_l = create_cube("foot_left", [3.8, 0, 1], [6.8, 2, 5], [26, 50], origin=[5.3, 1, 3])

    # Right Leg
    thigh_r = create_cube("thigh_right", [-6.5, 8, 4], [-3.5, 14, 8], [40, 50], origin=[-5, 12, 6], rotation=[25, 0, -6], mirror=True)
    shin_r = create_cube("shin_right", [-6.8, 1, 3], [-3.8, 8, 6], [54, 50], origin=[-5.3, 7, 4.5], rotation=[-35, 0, 0], mirror=True)
    foot_r = create_cube("foot_right", [-6.8, 0, 1], [-3.8, 2, 5], [66, 50], origin=[-5.3, 1, 3], mirror=True)

    # Tail
    tail_1 = create_cube("tail_base", [-1, 10, 8.5], [1, 12, 14.5], [0, 62], origin=[0, 11, 9], rotation=[-12, 0, 0])
    tail_2 = create_cube("tail_mid", [-1, 9, 14], [1, 11, 20], [16, 62], origin=[0, 10, 14.5], rotation=[10, 0, 0])
    tail_tuft = create_cube("tail_quill_tuft", [-1, 8.5, 19.5], [1, 11.5, 23.5], [32, 62], origin=[0, 10, 20], rotation=[15, 0, 0])

    # Tribal Bone Mask Group (Strapped over the head!)
    mask_face = create_cube("mask_faceplate", [-4.1, 15, -13.5], [4.1, 23, -12.5], [82, 0], origin=[0, 19, -13])
    mask_brow = create_cube("mask_brow_ridge", [-4.6, 20.5, -14], [4.6, 22.5, -12], [82, 10], origin=[0, 21.5, -13])
    horn_l = create_cube("mask_horn_left", [3.5, 22, -13.5], [4.5, 28, -12.5], [82, 16], origin=[4, 22, -13], rotation=[12, 0, 28])
    horn_r = create_cube("mask_horn_right", [-4.5, 22, -13.5], [-3.5, 28, -12.5], [86, 16], origin=[-4, 22, -13], rotation=[12, 0, -28], mirror=True)
    mask_snout = create_cube("mask_nasal_guard", [-2.6, 16, -16.5], [2.6, 20, -15.5], [90, 16], origin=[0, 18, -16])
    mask_straps = create_cube("mask_leather_straps", [-4.2, 18, -13], [4.2, 19, -7], [82, 24], origin=[0, 18.5, -10])

    elements = [
        chest, abdomen, neck,
        cranium, snout, jaw, brow, ear_l, ear_r,
        quill_neck, quill_chest1, quill_chest2, quill_back,
        arm_l_up, arm_l_low, hand_l,
        arm_r_up, arm_r_low, hand_r,
        thigh_l, shin_l, foot_l,
        thigh_r, shin_r, foot_r,
        tail_1, tail_2, tail_tuft,
        mask_face, mask_brow, horn_l, horn_r, mask_snout, mask_straps
    ]

    # Build hierarchical groups
    g_mask = create_group("tribal_bone_mask", [0, 19, -13], [
        mask_face["uuid"], mask_brow["uuid"], horn_l["uuid"], horn_r["uuid"], mask_snout["uuid"], mask_straps["uuid"]
    ])
    
    g_head = create_group("head", [0, 19, -9], [
        cranium["uuid"], snout["uuid"], jaw["uuid"], brow["uuid"], ear_l["uuid"], ear_r["uuid"], g_mask["uuid"]
    ])
    
    g_neck = create_group("neck_joint", [0, 16, -5], [neck["uuid"], quill_neck["uuid"], g_head["uuid"]])
    
    g_arm_l = create_group("arm_left", [5.5, 16, -3.5], [arm_l_up["uuid"], arm_l_low["uuid"], hand_l["uuid"]])
    g_arm_r = create_group("arm_right", [-5.5, 16, -3.5], [arm_r_up["uuid"], arm_r_low["uuid"], hand_r["uuid"]])
    
    g_leg_l = create_group("leg_left", [5, 12, 6], [thigh_l["uuid"], shin_l["uuid"], foot_l["uuid"]])
    g_leg_r = create_group("leg_right", [-5, 12, 6], [thigh_r["uuid"], shin_r["uuid"], foot_r["uuid"]])
    
    g_tail = create_group("tail", [0, 11, 9], [tail_1["uuid"], tail_2["uuid"], tail_tuft["uuid"]])
    
    g_chest = create_group("chest_group", [0, 13, -1], [
        chest["uuid"], quill_chest1["uuid"], quill_chest2["uuid"], g_neck["uuid"], g_arm_l["uuid"], g_arm_r["uuid"]
    ])
    
    g_abdomen = create_group("abdomen_group", [0, 12, 5], [
        abdomen["uuid"], quill_back["uuid"], g_leg_l["uuid"], g_leg_r["uuid"], g_tail["uuid"]
    ])
    
    g_body = create_group("body", [0, 13, 0], [g_chest["uuid"], g_abdomen["uuid"]])

    all_groups = [g_body, g_chest, g_abdomen, g_neck, g_head, g_mask, g_arm_l, g_arm_r, g_leg_l, g_leg_r, g_tail]

    tex = {
        "name": "scavenger_ape_tex",
        "path": "",
        "folder": "entity",
        "namespace": "aliendimensions",
        "id": "0",
        "group": "",
        "scope": 0,
        "width": W,
        "height": H,
        "uv_width": W,
        "uv_height": H,
        "particle": False,
        "use_as_default": True,
        "layers_enabled": False,
        "sync_to_project": "",
        "file_format": "png",
        "render_mode": "default",
        "render_sides": "auto",
        "wrap_mode": "limited",
        "pbr_channel": "color",
        "visible": True,
        "internal": True,
        "saved": True,
        "uuid": make_uuid(),
        "source": "data:image/png;base64," + base64.b64encode(png_bytes).decode('ascii')
    }

    model = {
        "meta": {
            "format_version": "5.0",
            "model_format": "modded_entity",
            "box_uv": True
        },
        "name": "Scavenger Ape Full Model",
        "model_identifier": "scavenger_ape_complete",
        "modded_entity_entity_class": "AlienCreatureEntity",
        "modded_entity_version": "1.21.1",
        "modded_entity_flip_y": True,
        "visible_box": [3, 3, 3],
        "resolution": {"width": W, "height": H},
        "elements": elements,
        "groups": all_groups,
        "outliner": [g_body],
        "textures": [tex]
    }
    
    filepath = os.path.join(OUTPUT_DIR, "scavenger_ape_complete.bbmodel")
    with open(filepath, 'w', encoding='utf-8') as f:
        json.dump(model, f, indent=2)
    print(f"Generated {filepath} successfully!")

if __name__ == "__main__":
    build_scavenger_model()
