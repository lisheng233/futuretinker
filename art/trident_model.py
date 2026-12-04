"""三叉戟的 3D 物品模型：照抄原版 `TridentModel` 的盒子，贴图去饱和成灰度。

原版三叉戟在手里是 3D 的（`TridentModel`：一根杆 + 横梁 + 三根齿），而我们的
模型原本是一张 16×16 平面图，第三人称看起来就是一张纸。这里把原版模型的
五个盒子原样搬进物品模型 JSON，UV 也按原版 `ModelPart.Cube` 的展开方式算。

- 贴图：原版 `textures/entity/trident.png`（32×32）去饱和成灰度，游戏再按三个
  材料的颜色乘上去（tintindex 0 齿 / 1 横梁 / 2 杆）；
- 变换：手部用原版 `trident_in_hand.json` 的 display，GUI/展示框用
  `trident_throwing.json` 的 display（那本来就是给 3D 模型调的一组）。

确定性的：重跑得到同一份 JSON 和贴图。
"""

import json
import pathlib
import zipfile

from PIL import Image

ART = pathlib.Path(__file__).resolve().parent
RES = ART.parent / "src/main/resources/assets/futuretinker"
CLIENT_JAR = pathlib.Path(
    r"D:\programs\.gradle\caches\forge_gradle\mcp_repo\de\oceanlabs\mcp"
    r"\mcp_config\1.20.1-20230612.114412\joined\downloadClient\client.jar")

TEX = 32  # 原版三叉戟实体贴图是 32x32

# (名字, texOffs u, v, addBox 的 x,y,z, w,h,d, tintindex, 是否镜像)
BOXES = [
    ("pole", 0, 6, -0.5, 2.0, -0.5, 1.0, 25.0, 1.0, 2, False),
    ("base", 4, 0, -1.5, 0.0, -0.5, 3.0, 2.0, 1.0, 1, False),
    ("left_spike", 4, 3, -2.5, -3.0, -0.5, 1.0, 4.0, 1.0, 0, False),
    ("middle_spike", 0, 0, -0.5, -4.0, -0.5, 1.0, 4.0, 1.0, 0, False),
    ("right_spike", 4, 3, 1.5, -3.0, -0.5, 1.0, 4.0, 1.0, 0, True),
]

HAND_DISPLAY = {"thirdperson_righthand", "thirdperson_lefthand",
                "firstperson_righthand", "firstperson_lefthand"}
OTHER_DISPLAY = {"gui", "fixed", "ground"}


def read_vanilla(path):
    with zipfile.ZipFile(CLIENT_JAR) as jar:
        return jar.read(path)


def face_uv(u, v, w, h, d):
    """按 ModelPart.Cube 的展开方式给出六个面的 (x0,y0,x1,y1)（texel 坐标）。"""
    f4 = u
    f5 = u + d
    f6 = u + d + w
    f7 = u + d + w + w
    f8 = u + d + w + d
    f9 = u + d + w + d + w
    f10 = v
    f11 = v + d
    f12 = v + d + h
    return {
        "down": (f5, f10, f6, f11),
        "up": (f6, f11, f7, f10),
        "west": (f4, f11, f5, f12),
        "north": (f5, f11, f6, f12),
        "east": (f6, f11, f8, f12),
        "south": (f8, f11, f9, f12),
    }


def uv_rect(rect, mirror):
    """JSON 模型里的 uv 是 0..16（16 = 整张图），所以 32px 贴图要除以 2。"""
    x0, y0, x1, y1 = rect
    a, b = (x0 / TEX * 16.0, y0 / TEX * 16.0)
    c, d = (x1 / TEX * 16.0, y1 / TEX * 16.0)
    lo = (min(a, c), min(b, d))
    hi = (max(a, c), max(b, d))
    if mirror:
        return [hi[0], lo[1], lo[0], hi[1]]
    return [lo[0], lo[1], hi[0], hi[1]]


def build_elements():
    elements = []
    for name, u, v, x, y, z, w, h, d, tint, mirror in BOXES:
        uvs = face_uv(u, v, w, h, d)
        faces = {}
        for face, rect in uvs.items():
            faces[face] = {"uv": uv_rect(rect, mirror), "texture": "#0", "tintindex": tint}
        elements.append({
            "name": name,
            "from": [x, y, z],
            "to": [x + w, y + h, z + d],
            "faces": faces,
        })
    return elements


def main():
    # ---- 贴图：去饱和 ----
    raw = read_vanilla("assets/minecraft/textures/entity/trident.png")
    import io
    image = Image.open(io.BytesIO(raw)).convert("RGBA")
    if image.size != (TEX, TEX):
        raise ValueError(f"原版三叉戟贴图是 {image.size}，预期 {TEX}x{TEX}")
    grey = image.copy()
    px = grey.load()
    for y in range(grey.height):
        for x in range(grey.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            value = int(round(0.299 * r + 0.587 * g + 0.114 * b))
            px[x, y] = (value, value, value, a)
    tex_path = RES / "textures/item/trident_3d.png"
    tex_path.parent.mkdir(parents=True, exist_ok=True)
    grey.save(tex_path)
    print("wrote", tex_path.name, grey.size)

    # ---- display：手部取 trident_in_hand，其余取 trident_throwing ----
    hand = json.loads(read_vanilla("assets/minecraft/models/item/trident_in_hand.json"))["display"]
    other = json.loads(read_vanilla("assets/minecraft/models/item/trident_throwing.json"))["display"]
    display = {}
    for key in HAND_DISPLAY:
        display[key] = hand[key]
    for key in OTHER_DISPLAY:
        display[key] = other[key]

    model = {
        "gui_light": "front",
        "textures": {
            "0": "futuretinker:item/trident_3d",
            "particle": "futuretinker:item/trident_3d",
        },
        "display": display,
        "elements": build_elements(),
    }
    model_path = RES / "models/item/trident.json"
    model_path.write_text(json.dumps(model, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print("wrote", model_path.name, len(model["elements"]), "elements")

    # ---- 顺带出一份给 mc-art block 预览用的 spec ----
    out = ART / "out"
    out.mkdir(parents=True, exist_ok=True)
    spec = {
        "name": "futuretinker_trident",
        "namespace": "futuretinker",
        "textures": {"tex": str(tex_path)},
        "elements": [
            {"id": e["name"], "from": e["from"], "to": e["to"],
             "faces": {k: {"texture": "tex", "uv": [round(x * 2.0, 2) for x in v["uv"]]} for k, v in e["faces"].items()}}
            for e in model["elements"]
        ],
    }
    (out / "trident_block_spec.json").write_text(
        json.dumps(spec, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print("wrote trident_block_spec.json")


if __name__ == "__main__":
    main()
