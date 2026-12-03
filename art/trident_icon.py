"""复用原版三叉戟图标（art/refs_vanilla_trident.png）做我们的贴图。

用户的要求是「三叉戟要斜着画」——原版图标本来就是斜的：杆从左下到右上，
叉齿在右上角散开。做法和矛一样：把原版图标拆成三段连续的部分，各自去饱和成灰度，
游戏再按三个材料的颜色乘上去。

拆分按**颜色**来，因为原版图标里三段颜色本来就分得清：

    灰色（r≈g≈b）       -> 叉齿（head）
    青色、靠近叉齿的那段 -> 缠带（binding）
    青色、靠下的长段     -> 杆（shaft）

部件图标取叉齿那一块、原尺寸裁下来居中（注模要拿它挖型腔，见 `cast_art.py`），
部件台按钮是它的空心轮廓。

确定性的：重跑得到同一批文件。
"""

import pathlib

from PIL import Image

ART = pathlib.Path(__file__).resolve().parent
SRC = ART / "refs_vanilla_trident.png"
RES = ART.parent / "src/main/resources/assets/futuretinker/textures"

# 杆/缠带的分界：沿轴线（左下 -> 右上）的位置参数，超过它就算缠带
BINDING_FROM = 0.62

# 判定「灰色」的通道差上限：叉齿是灰的，杆是青的
NEUTRAL_SPREAD = 14


def luma(rgb):
    r, g, b = rgb
    return int(round(0.299 * r + 0.587 * g + 0.114 * b))


def load_pixels():
    source = Image.open(SRC).convert("RGBA")
    pixels = {}
    for y in range(source.height):
        for x in range(source.width):
            rgba = source.getpixel((x, y))
            if rgba[3] == 0:
                continue
            pixels[(x, y)] = rgba
    return pixels


def axis(pixels):
    xs = [x for x, _ in pixels]
    ys = [y for _, y in pixels]
    butt = (min(xs), max(ys))
    tip = (max(xs), min(ys))
    direction = (tip[0] - butt[0], tip[1] - butt[1])
    return butt, direction, direction[0] ** 2 + direction[1] ** 2


def t_of(pos, butt, direction, length_sq):
    return ((pos[0] - butt[0]) * direction[0] + (pos[1] - butt[1]) * direction[1]) / length_sq


def is_neutral(rgba):
    r, g, b = rgba[:3]
    return max(r, g, b) - min(r, g, b) <= NEUTRAL_SPREAD


def layer(pixels, keep):
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), rgba in pixels.items():
        if keep(x, y, rgba):
            grey = luma(rgba[:3])
            image.putpixel((x, y), (grey, grey, grey, 255))
    return image


def centred(image):
    bbox = image.getbbox()
    content = image.crop(bbox)
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    out.alpha_composite(content, ((16 - content.width) // 2, (16 - content.height) // 2))
    return out


def outline_of(image):
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    solid = [[image.getpixel((x, y))[3] > 0 for x in range(16)] for y in range(16)]

    def inside(x, y):
        return 0 <= x < 16 and 0 <= y < 16 and solid[y][x]

    for y in range(16):
        for x in range(16):
            if inside(x, y) and not (inside(x - 1, y) and inside(x + 1, y)
                                     and inside(x, y - 1) and inside(x, y + 1)):
                out.putpixel((x, y), (60, 60, 60, 255))
    return out


def main():
    pixels = load_pixels()
    butt, direction, length_sq = axis(pixels)
    t = {pos: t_of(pos, butt, direction, length_sq) for pos in pixels}

    head = layer(pixels, lambda x, y, rgba: is_neutral(rgba))
    shaft = layer(pixels, lambda x, y, rgba: not is_neutral(rgba) and t[(x, y)] < BINDING_FROM)
    binding = layer(pixels, lambda x, y, rgba: not is_neutral(rgba) and t[(x, y)] >= BINDING_FROM)

    (RES / "item").mkdir(parents=True, exist_ok=True)
    head.save(RES / "item/trident_head_layer.png")
    shaft.save(RES / "item/trident_shaft_layer.png")
    binding.save(RES / "item/trident_binding_layer.png")

    part = centred(head)
    if part.getbbox() is None:
        raise ValueError("叉齿那一层是空的：检查 refs_vanilla_trident.png")
    part.save(RES / "item/trident_head.png")
    outline_of(part).save(RES / "gui/tinker_pattern/trident_head.png")

    print("wrote 3 layers + part icon + pattern from the vanilla trident icon")


if __name__ == "__main__":
    main()
