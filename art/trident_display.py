"""三叉戟物品模型：贴图保持我们的三层灰度，只把 display 的旋转/偏移换成原版三叉戟的。

原版：`trident_in_hand.json`（手部）与 `trident_throwing.json`（GUI/展示框/掉落）里
写着这三叉戟模型专用的 display 变换。这里原样搬进我们的物品模型，贴图不动。
"""

import json
import pathlib
import zipfile

ART = pathlib.Path(__file__).resolve().parent
RES = ART.parent / "src/main/resources/assets/futuretinker"
CLIENT_JAR = pathlib.Path(
    r"D:\programs\.gradle\caches\forge_gradle\mcp_repo\de\oceanlabs\mcp"
    r"\mcp_config\1.20.1-20230612.114412\joined\downloadClient\client.jar")

HAND = {"thirdperson_righthand", "thirdperson_lefthand",
        "firstperson_righthand", "firstperson_lefthand"}
OTHER = {"gui", "fixed", "ground"}


def read_json(path):
    with zipfile.ZipFile(CLIENT_JAR) as jar:
        return json.loads(jar.read(path))


def main():
    hand = read_json("assets/minecraft/models/item/trident_in_hand.json")["display"]
    other = read_json("assets/minecraft/models/item/trident_throwing.json")["display"]

    display = {}
    for key in ("thirdperson_righthand", "thirdperson_lefthand",
                "firstperson_righthand", "firstperson_lefthand"):
        display[key] = hand[key]
    for key in ("gui", "fixed", "ground"):
        display[key] = other[key]

    model = {
        "parent": "item/handheld",
        "textures": {
            "layer0": "futuretinker:item/trident_head_layer",
            "layer1": "futuretinker:item/trident_binding_layer",
            "layer2": "futuretinker:item/trident_shaft_layer",
        },
        "display": display,
    }
    path = RES / "models/item/trident.json"
    path.write_text(json.dumps(model, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print("wrote", path.name)
    for key, value in display.items():
        print(f"  {key}: rot={value['rotation']} trans={value['translation']} scale={value['scale']}")


if __name__ == "__main__":
    main()
