import json
import uuid
import base64
import os
import zlib
import struct

OUTPUT_DIR = r"c:\Mods developer\aliendimensions-template-1.21.1\models_bbmodel"
HEADS_RES_DIR = r"c:\Mods developer\aliendimensions-template-1.21.1\src\main\resources\assets\aliendimensions\textures\entity\heads"
ORIGINAL_BBMODEL = r"c:\Users\gusta\Downloads\MACACO CABEÇA - Converted(1).bbmodel"

def make_uuid():
    return str(uuid.uuid4())

def make_png(width, height, rgba_bytes):
    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter None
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

def create_texture(name, width, height, image_bytes):
    tex_uuid = make_uuid()
    b64_data = "data:image/png;base64," + base64.b64encode(image_bytes).decode('ascii')
    return {
        "name": name,
        "path": "",
        "folder": "entity",
        "namespace": "aliendimensions",
        "id": "0",
        "group": "",
        "scope": 0,
        "width": width,
        "height": height,
        "uv_width": width,
        "uv_height": height,
        "particle": False,
        "use_as_default": False,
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
        "uuid": tex_uuid,
        "source": b64_data
    }

def save_bbmodel(filename, model_name, identifier, elements, groups, outliner, textures, width=64, height=64):
    model = {
        "meta": {
            "format_version": "5.0",
            "model_format": "modded_entity",
            "box_uv": True
        },
        "name": model_name,
        "model_identifier": identifier,
        "modded_entity_entity_class": "",
        "modded_entity_version": "1.21.1",
        "modded_entity_flip_y": True,
        "visible_box": [2, 2, 0],
        "resolution": {"width": width, "height": height},
        "elements": elements,
        "groups": groups,
        "outliner": outliner,
        "textures": textures
    }
    filepath = os.path.join(OUTPUT_DIR, filename)
    with open(filepath, 'w', encoding='utf-8') as f:
        json.dump(model, f, indent=2)
    print(f"Generated {filepath}")

# 1. Scavenger Ape Head
def generate_scavenger_ape():
    with open(ORIGINAL_BBMODEL, 'r', encoding='utf-8') as f:
        orig = json.load(f)
    tex_b64 = orig["textures"][0]["source"].split(",", 1)[1]
    tex_bytes = base64.b64decode(tex_b64)
    
    # Monkey base cubes from original model
    elements = []
    cranium = create_cube("cranium", [-4, 13, -5], [4, 21, 3], [0, 48], origin=[0, 17, -1], mirror=True)
    snout = create_cube("snout", [-3, 13, -7], [3, 17, -5], [32, 58], origin=[0, 15, -6])
    ear_ru = create_cube("ear_r_upper", [4, 15, -2], [7, 20, -1], [8, 42], origin=[4, 17, -1], mirror=True)
    ear_rl = create_cube("ear_r_lower", [4, 13, -2], [6, 15, -1], [20, 45], origin=[4, 14, -1])
    ear_lu = create_cube("ear_l_upper", [-7, 15, -2], [-4, 20, -1], [8, 36], origin=[-4, 17, -1], mirror=True)
    ear_ll = create_cube("ear_l_lower", [-6, 13, -2], [-4, 15, -1], [20, 39], origin=[-4, 14, -1])
    crest = create_cube("scavenger_quill_crest", [-1.5, 17, 2], [1.5, 23, 5], [0, 0], origin=[0, 18, 2], rotation=[-25, 0, 0])
    
    elements = [cranium, snout, ear_ru, ear_rl, ear_lu, ear_ll, crest]
    
    group_id = make_uuid()
    group = {
        "name": "head_scavenger_ape",
        "uuid": group_id,
        "export": True,
        "isOpen": True,
        "origin": [0, 17, -1],
        "children": [c["uuid"] for c in elements]
    }
    
    tex = create_texture("scavenger_ape_tex", 64, 64, tex_bytes)
    save_bbmodel("scavenger_ape_head.bbmodel", "Scavenger Ape Head", "scavenger_ape_head", elements, [group], [group], [tex])

# 2. Stalker Avian Head
def generate_stalker_avian():
    w, h = 64, 64
    raw = bytearray(w * h * 4)
    for y in range(h):
        for x in range(w):
            idx = (y * w + x) * 4
            if y < 24: # skull
                raw[idx] = 40 + (x*3)%15
                raw[idx+1] = 50 + (y*5)%15
                raw[idx+2] = 45 + ((x+y)*2)%10
                raw[idx+3] = 255
            elif y < 44: # scissor beak
                raw[idx] = 190 + (x*2)%20
                raw[idx+1] = 180 + (y*3)%15
                raw[idx+2] = 140
                raw[idx+3] = 255
            else:
                raw[idx] = 50 + (x%10)
                raw[idx+1] = 60 + (y%12)
                raw[idx+2] = 52
                raw[idx+3] = 255
            # Eye
            if 10 <= x <= 13 and 12 <= y <= 15:
                raw[idx] = 245; raw[idx+1] = 215; raw[idx+2] = 40; raw[idx+3] = 255
            if x == 11 and y == 13:
                raw[idx] = 20; raw[idx+1] = 20; raw[idx+2] = 20; raw[idx+3] = 255
                
    png_bytes = make_png(w, h, bytes(raw))
    
    elements = []
    skull = create_cube("skull", [-2.5, 14, -3], [2.5, 19, 3], [0, 0], origin=[0, 16, 0])
    beak_upper = create_cube("scissor_beak_upper", [-1.5, 15, -10], [1.5, 18, -3], [0, 20], origin=[0, 16, -3], rotation=[4, 0, 0])
    beak_lower = create_cube("scissor_beak_lower", [-1, 13.5, -9.5], [1, 15.5, -3], [24, 20], origin=[0, 14, -3], rotation=[-3, 0, 0])
    brow = create_cube("ocular_brow", [-2.8, 17.5, -3.5], [2.8, 19.5, 0.5], [0, 40], origin=[0, 18, -1.5])
    plume = create_cube("quill_plume", [-1, 17, 2], [1, 23, 6], [24, 40], origin=[0, 18, 3], rotation=[-35, 0, 0])
    
    elements = [skull, beak_upper, beak_lower, brow, plume]
    group_id = make_uuid()
    group = {
        "name": "head_stalker_avian",
        "uuid": group_id,
        "export": True,
        "isOpen": True,
        "origin": [0, 16, 0],
        "children": [c["uuid"] for c in elements]
    }
    tex = create_texture("stalker_avian_tex", 64, 64, png_bytes)
    save_bbmodel("stalker_avian_head.bbmodel", "Stalker Avian Head", "stalker_avian_head", elements, [group], [group], [tex])

# 3. Croc Raptor Head
def generate_croc_raptor():
    w, h = 64, 64
    raw = bytearray(w * h * 4)
    for y in range(h):
        for x in range(w):
            idx = (y * w + x) * 4
            if y < 30:
                raw[idx] = 65 + (x*5)%25; raw[idx+1] = 100 + (y*4)%30; raw[idx+2] = 50 + (x%15); raw[idx+3] = 255
            elif y < 50:
                if x < 20 and y > 42:
                    raw[idx] = 245; raw[idx+1] = 245; raw[idx+2] = 225; raw[idx+3] = 255
                else:
                    raw[idx] = 55 + (x*4)%20; raw[idx+1] = 85 + (y*3)%20; raw[idx+2] = 45; raw[idx+3] = 255
            else:
                raw[idx] = 120; raw[idx+1] = 45; raw[idx+2] = 40; raw[idx+3] = 255
            # Eye
            if 12 <= x <= 15 and 8 <= y <= 11:
                raw[idx] = 255; raw[idx+1] = 130; raw[idx+2] = 30; raw[idx+3] = 255
            if (x == 13 or x == 14) and 8 <= y <= 11:
                raw[idx] = 15; raw[idx+1] = 15; raw[idx+2] = 15; raw[idx+3] = 255
                
    png_bytes = make_png(w, h, bytes(raw))
    
    elements = []
    skull = create_cube("cranium_wedge", [-3, 14, -3], [3, 19, 3], [0, 0], origin=[0, 16, 0])
    snout = create_cube("shearing_snout", [-2.5, 15, -10], [2.5, 18, -3], [24, 0], origin=[0, 16, -3])
    jaw = create_cube("lower_snapping_jaw", [-2.5, 13, -10], [2.5, 15, -3], [0, 22], origin=[0, 14, -3])
    crest = create_cube("dorsal_crest", [-0.5, 18, -2], [0.5, 24, 4], [0, 44], origin=[0, 19, 0], rotation=[-18, 0, 0])
    fang_l = create_cube("fang_left", [2.1, 12, -8], [2.6, 15, -6.5], [44, 22], origin=[2.3, 13.5, -7])
    fang_r = create_cube("fang_right", [-2.6, 12, -8], [-2.1, 15, -6.5], [44, 22], origin=[-2.3, 13.5, -7], mirror=True)
    
    elements = [skull, snout, jaw, crest, fang_l, fang_r]
    group_id = make_uuid()
    group = {
        "name": "head_croc_raptor",
        "uuid": group_id,
        "export": True,
        "isOpen": True,
        "origin": [0, 16, 0],
        "children": [c["uuid"] for c in elements]
    }
    tex = create_texture("croc_raptor_tex", 64, 64, png_bytes)
    save_bbmodel("croc_raptor_head.bbmodel", "Croc Raptor Head", "croc_raptor_head", elements, [group], [group], [tex])

# 4. Insect Scythe Head
def generate_insect_scythe():
    w, h = 64, 64
    raw = bytearray(w * h * 4)
    for y in range(h):
        for x in range(w):
            idx = (y * w + x) * 4
            if y < 24:
                raw[idx] = 95 + (x*4)%20; raw[idx+1] = 125 + (y*5)%25; raw[idx+2] = 45; raw[idx+3] = 255
            elif y < 45:
                raw[idx] = 145 + (x*6)%30; raw[idx+1] = 85 + (y*4)%20; raw[idx+2] = 35; raw[idx+3] = 255
            else:
                raw[idx] = 45; raw[idx+1] = 155; raw[idx+2] = 185; raw[idx+3] = 255
            # Eyes
            if ((8 <= x <= 12) or (20 <= x <= 24)) and 6 <= y <= 12:
                raw[idx] = 40; raw[idx+1] = 225; raw[idx+2] = 205; raw[idx+3] = 255
                
    png_bytes = make_png(w, h, bytes(raw))
    
    elements = []
    capsule = create_cube("chitin_capsule", [-3, 14, -3], [3, 19, 2], [0, 0], origin=[0, 16, 0])
    mand_l = create_cube("mandible_left", [1.5, 12.5, -7], [3, 15, -2], [0, 24], origin=[2.2, 14, -2], rotation=[0, -18, 0])
    mand_r = create_cube("mandible_right", [-3, 12.5, -7], [-1.5, 15, -2], [0, 24], origin=[-2.2, 14, -2], rotation=[0, 18, 0], mirror=True)
    ant_l = create_cube("antenna_left", [1.5, 18.5, -2.5], [2.5, 25, 1.5], [24, 24], origin=[2, 19, -2], rotation=[22, 0, 20])
    ant_r = create_cube("antenna_right", [-2.5, 18.5, -2.5], [-1.5, 25, 1.5], [24, 24], origin=[-2, 19, -2], rotation=[22, 0, -20])
    siphon = create_cube("siphon_snout", [-1, 13, -5.5], [1, 15.5, -2.5], [0, 44], origin=[0, 14, -3])
    
    elements = [capsule, mand_l, mand_r, ant_l, ant_r, siphon]
    group_id = make_uuid()
    group = {
        "name": "head_insect_scythe",
        "uuid": group_id,
        "export": True,
        "isOpen": True,
        "origin": [0, 16, 0],
        "children": [c["uuid"] for c in elements]
    }
    tex = create_texture("insect_scythe_tex", 64, 64, png_bytes)
    save_bbmodel("insect_scythe_head.bbmodel", "Insect Scythe Head", "insect_scythe_head", elements, [group], [group], [tex])

# 5. Full Articulated Procedural Rig
def generate_creature_rig():
    w, h = 128, 64
    raw = bytearray(w * h * 4)
    for y in range(h):
        for x in range(w):
            idx = (y * w + x) * 4
            raw[idx] = 90 + (x*3)%30
            raw[idx+1] = 90 + (y*4)%30
            raw[idx+2] = 100 + ((x+y)*2)%20
            raw[idx+3] = 255
    png_bytes = make_png(w, h, bytes(raw))
    
    elements = []
    chest = create_cube("chest", [-4.2, 10, -6], [4.2, 17.2, 1.2], [0, 0], origin=[0, 14, 0])
    abdomen = create_cube("abdomen", [-3.4, 11, 1.2], [3.4, 17, 7.6], [32, 0], origin=[0, 14, 4])
    neck = create_cube("neck", [-2, 12.5, -10], [2, 16.5, -6], [102, 0], origin=[0, 14, -6], rotation=[-15, 0, 0])
    
    arm_l1 = create_cube("arm_fl_thigh", [4.2, 9, -5], [6.2, 15, -3], [0, 32], origin=[4.2, 14, -4])
    arm_l2 = create_cube("arm_fl_forearm", [4.5, 3, -6.5], [6.0, 9, -4], [12, 32], origin=[5.2, 9, -4.5])
    arm_r1 = create_cube("arm_fr_thigh", [-6.2, 9, -5], [-4.2, 15, -3], [0, 32], origin=[-4.2, 14, -4], mirror=True)
    arm_r2 = create_cube("arm_fr_forearm", [-6.0, 3, -6.5], [-4.5, 9, -4], [12, 32], origin=[-5.2, 9, -4.5], mirror=True)
    
    leg_bl1 = create_cube("leg_bl_thigh", [3.4, 8, 3], [5.6, 14, 5.5], [0, 32], origin=[3.4, 13, 4])
    leg_bl2 = create_cube("leg_bl_shin", [3.6, 1, 3.5], [5.2, 8, 5.5], [12, 32], origin=[4.4, 8, 4.5])
    leg_br1 = create_cube("leg_br_thigh", [-5.6, 8, 3], [-3.4, 14, 5.5], [0, 32], origin=[-3.4, 13, 4], mirror=True)
    leg_br2 = create_cube("leg_br_shin", [-5.2, 1, 3.5], [-3.6, 8, 5.5], [12, 32], origin=[-4.4, 8, 4.5], mirror=True)
    
    tail1 = create_cube("tail_seg1", [-2, 12.5, 7.6], [2, 16.5, 12.6], [86, 32], origin=[0, 14, 8])
    tail2 = create_cube("tail_seg2", [-1.5, 13, 12.6], [1.5, 16, 17.6], [64, 49], origin=[0, 14, 13])
    
    elements = [chest, abdomen, neck, arm_l1, arm_l2, arm_r1, arm_r2, leg_bl1, leg_bl2, leg_br1, leg_br2, tail1, tail2]
    
    root_group_id = make_uuid()
    root_group = {
        "name": "body",
        "uuid": root_group_id,
        "export": True,
        "isOpen": True,
        "origin": [0, 14, 0],
        "children": [c["uuid"] for c in elements]
    }
    
    tex = create_texture("creature_rig_tex", 128, 64, png_bytes)
    save_bbmodel("modular_alien_creature_rig.bbmodel", "Modular Alien Creature Rig", "alien_creature_rig", elements, [root_group], [root_group], [tex], width=128, height=64)

if __name__ == "__main__":
    generate_scavenger_ape()
    generate_stalker_avian()
    generate_croc_raptor()
    generate_insect_scythe()
    generate_creature_rig()
    print("All models generated successfully!")
