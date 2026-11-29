import json

with open(r'c:\Users\gusta\Downloads\MACACO CABEÇA - Converted(1).bbmodel', 'r', encoding='utf-8') as f:
    d = json.load(f)

print("Resolution:", d.get("resolution"))
print("Texture 0 size:", d["textures"][0]["width"], "x", d["textures"][0]["height"])
print("Elements count:", len(d.get("elements", [])))
for i, el in enumerate(d.get("elements", [])):
    print(f"Cube {i}: name={el.get('name')} from={el.get('from')} to={el.get('to')} origin={el.get('origin')} uv_offset={el.get('uv_offset')} mirror={el.get('mirror_uv')}")
