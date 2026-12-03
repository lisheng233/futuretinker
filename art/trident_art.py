"""三叉戟的第一版贴图（32x32 工具层 / 16x16 部件 / 铸模 / pattern）。

工具层是**灰度遮罩**：游戏里按材料颜色乘上去，所以这里只画明暗，不画颜色。
第一版先保证形状对（三叉头 + 杆 + 缠带），M7.5 再用 mc-art 精修。
"""

import pathlib

from PIL import Image

OUT = pathlib.Path("src/main/resources/assets/futuretinker/textures")
P = "item"

# 灰度：数值越大越亮（乘材料色后越亮）
HEAD = 210
HEAD_DARK = 150
SHAFT = 160
SHAFT_DARK = 110
BIND = 120


def canvas(w=32, h=32):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def px(img, x, y, v, a=255):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), (v, v, v, a))


def rect(img, x0, y0, x1, y1, v, a=255):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(img, x, y, v, a)


def trident_head(img, scale=1, ox=0, oy=0):
    """三叉戟头：中刺 + 两侧弯刺 + 横梁。坐标按 32x32 画布设计。"""
    def r(x0, y0, x1, y1, v):
        rect(img, ox + x0 * scale, oy + y0 * scale, ox + x1 * scale + scale - 1,
             oy + y1 * scale + scale - 1, v)

    # 中刺
    r(15, 2, 16, 9, HEAD)
    r(15, 2, 15, 9, HEAD_DARK)  # 左侧暗一点，给点体积
    # 侧刺（向左上、右上弯）
    r(10, 4, 11, 9, HEAD)
    r(20, 4, 21, 9, HEAD)
    r(11, 2, 11, 3, HEAD)
    r(20, 2, 20, 3, HEAD)
    # 横梁
    r(11, 10, 20, 11, HEAD_DARK)
    # 与杆的连接
    r(15, 11, 16, 13, HEAD_DARK)


def shaft(img):
    rect(img, 15, 12, 16, 29, SHAFT)
    rect(img, 15, 12, 15, 29, SHAFT_DARK)
    # 底端
    rect(img, 15, 30, 16, 31, SHAFT_DARK)


def binding(img):
    rect(img, 14, 12, 17, 13, BIND)
    rect(img, 14, 15, 17, 15, BIND)


def part_icon():
    img = canvas(16, 16)
    # 16x16 的三叉戟头：中刺 + 侧刺 + 横梁
    rect(img, 7, 1, 8, 6, HEAD)
    rect(img, 4, 3, 5, 6, HEAD)
    rect(img, 10, 3, 11, 6, HEAD)
    rect(img, 5, 7, 10, 8, HEAD_DARK)
    rect(img, 7, 8, 8, 10, HEAD_DARK)
    return img


def pattern_icon():
    """部件台 pattern：空心轮廓（黑边透明心）。"""
    img = part_icon()
    out = canvas(16, 16)
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y))[3] == 0:
                continue
            # 只保留边缘
            edge = False
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < 16 and 0 <= ny < 16) or img.getpixel((nx, ny))[3] == 0:
                    edge = True
                    break
            if edge:
                out.putpixel((x, y), (60, 60, 60, 255))
    return out


def cast_icon(kind):
    """铸模：金色外壳 + 透明型腔；沙/红沙是整块沙里挖出的型腔。"""
    img = part_icon()
    out = canvas(16, 16)
    border = (214, 178, 74, 255) if kind == "gold" else (233, 218, 176, 255) if kind == "sand" else (196, 108, 74, 255)
    fill = (0, 0, 0, 0) if kind == "gold" else (border[0] - 20, border[1] - 20, border[2] - 20, 255)
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y))[3]:
                out.putpixel((x, y), fill)
            else:
                # 型腔外围 1px 的外壳
                near = False
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and img.getpixel((nx, ny))[3]:
                        near = True
                        break
                if near:
                    out.putpixel((x, y), border)
    return out


def save(path, img):
    target = OUT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    img.save(target)
    print(path, img.size)


def main():
    head = canvas()
    trident_head(head)
    save(f"{P}/trident_head_layer.png", head)
    line = canvas()
    shaft(line)
    save(f"{P}/trident_shaft_layer.png", line)
    wrap = canvas()
    binding(wrap)
    save(f"{P}/trident_binding_layer.png", wrap)

    icon = part_icon()
    save(f"{P}/trident_head.png", icon)
    save("gui/tinker_pattern/trident_head.png", pattern_icon())
    save(f"{P}/cast/trident_head.png", cast_icon("gold"))
    save(f"{P}/sand_cast/trident_head.png", cast_icon("sand"))
    save(f"{P}/red_sand_cast/trident_head.png", cast_icon("red_sand"))


if __name__ == "__main__":
    main()
