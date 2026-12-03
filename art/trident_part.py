"""三叉戟头的部件图标（16x16，正面朝上）。

工具贴图是斜的（复用原版三叉戟图标，见 `trident_icon.py`），但**部件图标**按匠魂的
习惯画成正面：三根齿 + 横梁 + 一小截杆。注模（`cast_art.py`）拿它的轮廓挖型腔，
部件台按钮是它的空心轮廓。

确定性的：重跑得到同一份像素。
"""

import pathlib

from PIL import Image

ART = pathlib.Path(__file__).resolve().parent
RES = ART.parent / "src/main/resources/assets/futuretinker/textures"

OUTLINE = 60
HEAD = 215
BAR = 200
STUB = 170


def canvas():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(image, x, y, value):
    image.putpixel((x, y), (value, value, value, 255))


def draw():
    image = canvas()
    # 三根齿：中齿长、两侧齿短
    for x in (6, 7, 8):
        pass
    for y in range(1, 9):
        put(image, 7, y, HEAD)
        put(image, 8, y, HEAD)
    for y in range(2, 9):
        put(image, 4, y, HEAD)
        put(image, 5, y, HEAD)
        put(image, 10, y, HEAD)
        put(image, 11, y, HEAD)
    # 横梁
    for x in range(4, 12):
        put(image, x, 9, BAR)
        put(image, x, 10, BAR)
    # 杆的一小截
    put(image, 7, 11, STUB)
    put(image, 8, 11, STUB)
    put(image, 7, 12, STUB)
    put(image, 8, 12, STUB)
    return image


def outline(image):
    out = canvas()
    solid = [[image.getpixel((x, y))[3] > 0 for x in range(16)] for y in range(16)]

    def inside(x, y):
        return 0 <= x < 16 and 0 <= y < 16 and solid[y][x]

    for y in range(16):
        for x in range(16):
            if inside(x, y) and not (inside(x - 1, y) and inside(x + 1, y)
                                     and inside(x, y - 1) and inside(x, y + 1)):
                out.putpixel((x, y), (OUTLINE, OUTLINE, OUTLINE, 255))
    return out


def darken_edges(image):
    """实心边缘压一圈暗边，读起来更像金属件（和工具层一致）。"""
    out = image.copy()
    solid = {(x, y) for y in range(16) for x in range(16) if image.getpixel((x, y))[3] > 0}
    for (x, y) in solid:
        edge = any((x + dx, y + dy) not in solid for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge:
            out.putpixel((x, y), (OUTLINE, OUTLINE, OUTLINE, 255))
    return out


def main():
    part = darken_edges(draw())
    (RES / "item").mkdir(parents=True, exist_ok=True)
    part.save(RES / "item/trident_head.png")
    outline(part).save(RES / "gui/tinker_pattern/trident_head.png")
    print("wrote trident head part icon + pattern")


if __name__ == "__main__":
    main()
