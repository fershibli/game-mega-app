#!/usr/bin/env python3
"""Builds the pictures of the README from the screenshots rendered by the tests:

- docs/screenshots/readme/banner[_pt].png: the home screen five times, side by side, with each category at the top.
- docs/screenshots/readme/tour[_pt].webp: the home screen scrolling slowly through the categories, then Pet friend
  being opened (start page, then the room).
- docs/screenshots/readme/games/<key>.png: one small picture per game, for the grid of games.

First render the screenshots (see docs/en/building.md#screenshots):

    ./gradlew :app:testDebugUnitTest -Pscreenshots=true --tests '*ScreenshotTest*' --tests '*ReadmeTourTest*'
    python3 scripts/readme_images.py

Needs Pillow. The tour frames are read from app/build/readme-tour/ and the game pictures from
docs/screenshots/ (either the full renders or the shrunk ones).
"""
import glob
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
TOUR = os.path.join(ROOT, "app", "build", "readme-tour")
SHOTS = os.path.join(ROOT, "docs", "screenshots")
OUT = os.path.join(SHOTS, "readme")

# Every game in the order of the home screen, with the screenshot that shows it best (English, light theme).
GAMES = {
    "cards": [
        ("solitaire", "game_solitaire"), ("buraco", "game_buraco"), ("cacheta", "game_cacheta"), ("truco", "game_truco"),
        ("spider", "game_spider"), ("freecell", "game_freecell"), ("pyramid", "game_pyramid"), ("sueca", "game_sueca"),
        ("bisca", "game_bisca"), ("hearts", "game_hearts"), ("escova", "game_escova"), ("tranca", "game_tranca"),
        ("canastra", "game_canastra"),
    ],
    "board": [
        ("backgammon", "game_backgammon"), ("reversi", "game_reversi"), ("checkers", "game_checkers"), ("chess", "game_chess"),
        ("xiangqi", "game_xiangqi"), ("janggi", "game_janggi"), ("shogi", "game_shogi"), ("go", "game_go"),
        ("gomoku", "game_gomoku"), ("fourinrow", "game_fourinrow"), ("ludo", "game_ludo"), ("morris", "game_morris"),
        ("mancala", "game_mancala_plain"), ("battleship", "game_battleship"), ("domino", "game_domino"),
    ],
    "puzzles": [
        ("sudoku", "game_sudoku"), ("mahjong", "game_mahjong_easy"), ("crossword", "game_crossword_easy"), ("pipes", "game_pipes"),
        ("connect", "game_connect"), ("dots", "game_dots"), ("cube", "game_cube"), ("blocks", "game_blocks_new_pieces"),
        ("pairs", "game_pairs"), ("pegs", "game_pegs"), ("memory", "game_memory_fruits"), ("sequence", "game_sequence"),
        ("nonogram", "game_nonogram"), ("kakuro", "game_kakuro"), ("killer", "game_killer"), ("wordsearch", "game_wordsearch"),
        ("anagram", "game_anagram"), ("dayword", "game_dayword"), ("guessword", "game_guessword"), ("cryptogram", "game_cryptogram"),
        ("maze", "game_maze"), ("lights", "game_lights"), ("boxes", "game_boxes"), ("merge", "game_merge"),
        ("tangram", "game_tangram"), ("parking", "game_parking"), ("bottles", "game_bottles"), ("flags", "game_flags"),
    ],
    "dexterity": [
        ("snake", "game_snake"), ("pinball", "game_pinball"), ("crossing", "game_crossing"), ("waterrings", "game_waterrings"),
        ("platforms", "game_platforms"),
    ],
    "pastimes": [
        ("pet", "game_pet"), ("farm", "game_farm"), ("trail", "game_trail"), ("journey", "game_journey"), ("aquarium", "game_aquarium"),
    ],
}

PHONE_W = 800  # width of a full render (400 dp at xhdpi)
OUTLINE = (0, 0, 0, 40)


def rounded(image, radius, outline=True):
    """The picture with round corners (transparent outside) and a faint outline, so it sits well on light and dark pages."""
    image = image.convert("RGBA")
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius, fill=255)
    image.putalpha(mask)
    if outline:
        ImageDraw.Draw(image).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius, outline=OUTLINE, width=2)
    return image


def with_shadow(image, pad):
    """The picture on a transparent canvas [pad] wider on each side, with a soft shadow under it."""
    canvas = Image.new("RGBA", (image.width + 2 * pad, image.height + 2 * pad), (0, 0, 0, 0))
    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    alpha = image.getchannel("A").point(lambda a: a * 70 // 255)
    shadow.paste((0, 0, 0, 255), (pad, pad + pad // 3), alpha)
    shadow = shadow.filter(ImageFilter.GaussianBlur(pad / 3))
    # The faintest edge of the shadow would turn into a grey haze once the colors are reduced: cut it off.
    shadow.putalpha(shadow.getchannel("A").point(lambda a: 0 if a < 16 else a))
    canvas = Image.alpha_composite(canvas, shadow)
    canvas.alpha_composite(image, (pad, pad))
    return canvas


def save_png(image, path, colors=256):
    """Saves with a palette, so the file stays small, keeping the fully transparent pixels exactly transparent."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image = image.convert("RGBA")
    quantized = image.quantize(colors=colors - 1, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
    palette = quantized.getpalette(rawmode="RGBA")
    clear = len(palette) // 4  # one more entry, fully transparent
    quantized.paste(clear, mask=image.getchannel("A").point(lambda a: 255 if a == 0 else 0))
    quantized.putpalette(palette + [0, 0, 0, 0], rawmode="RGBA")
    quantized.save(path, optimize=True)


def read_tour(lang):
    """Frame number -> (headings [(top, label)], Pet friend card box or None), from the text file the test writes."""
    frames = {}
    with open(os.path.join(TOUR, f"home_{lang}.txt"), encoding="utf-8") as f:
        for line in f:
            parts = line.rstrip("\n").split("|")
            headings = [(int(h.split(":", 1)[0]), h.split(":", 1)[1]) for h in parts[1].split(";") if h]
            pet = tuple(int(v) for v in parts[2][4:].split(",")) if len(parts) > 2 else None
            frames[int(parts[0])] = (headings, pet)
    return frames


def pauses(frames):
    """For each category, the frame where its heading is closest to where the first one starts (one per category)."""
    target = frames[0][0][0][0]
    order, best = [], {}
    for n in sorted(frames):
        for top, label in frames[n][0]:
            if label not in order:
                order.append(label)
            if 0 < top and (label not in best or abs(top - target) < abs(best[label][1] - target)):
                best[label] = (n, top)
    return [best[label][0] for label in order[:5]]


def frame(lang, n):
    return Image.open(os.path.join(TOUR, f"home_{lang}_{n:03d}.png")).convert("RGB")


def banner(lang):
    """The five pause frames side by side, each cut from just above its heading to the end of two rows of games."""
    frames = read_tour(lang)
    width, cut, gap, pad = 280, 880, 28, 22  # cut: height taken from each screen, in pixels of the full render
    height = cut * width // PHONE_W
    screens = []
    for n in pauses(frames):
        top = min(t for t, _ in frames[n][0] if t > 0) - 18
        image = frame(lang, n).crop((0, top, PHONE_W, top + cut)).resize((width, height), Image.LANCZOS)
        screens.append(with_shadow(rounded(image, 22), pad))
    sheet = Image.new("RGBA", (len(screens) * (width + gap) - gap + 2 * pad, height + 2 * pad), (0, 0, 0, 0))
    for i, screen in enumerate(screens):
        sheet.alpha_composite(screen, (i * (width + gap), 0))
    name = "banner.png" if lang == "en" else f"banner_{lang}.png"
    save_png(sheet, os.path.join(OUT, name))
    return name


def tap(image, center, progress):
    """A soft ring where a finger touches the screen; [progress] goes from 0 to 1."""
    overlay = Image.new("RGBA", image.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)
    r = 40 + 70 * progress
    alpha = int(150 * (1 - progress * 0.6))
    x, y = center
    draw.ellipse((x - r, y - r, x + r, y + r), fill=(255, 255, 255, alpha // 2), outline=(40, 90, 140, alpha), width=8)
    return Image.alpha_composite(image.convert("RGBA"), overlay).convert("RGB")


def fade(a, b, steps):
    return [Image.blend(a, b, (i + 1) / (steps + 1)) for i in range(steps)]


def tour(lang, scale=0.35, every=4):
    """The slow tour as an animated WebP (a GIF would be several times bigger): scroll, a pause on each category, then Pet friend opened from its card and Play."""
    frames = read_tour(lang)
    stops = pauses(frames)
    shown = []  # (image, milliseconds)
    for i, stop in enumerate(stops):
        start = 0 if i == 0 else stops[i - 1]
        for n in range(start + every, stop, every) if i else []:
            shown.append((frame(lang, n), 80))
        shown.append((frame(lang, stop), 1700))
    last = frame(lang, stops[-1])
    left, top, right, bottom = frames[stops[-1]][1]
    pet_center = ((left + right) // 2, (top + bottom) // 2)
    for k in range(4):
        shown.append((tap(last, pet_center, k / 3), 90))
    start_page = Image.open(os.path.join(TOUR, f"start_pet_{lang}.png")).convert("RGB")
    shown += [(image, 70) for image in fade(last, start_page, 4)]
    shown.append((start_page, 1500))
    play = (590, 1632)  # the Play button, bottom right
    for k in range(4):
        shown.append((tap(start_page, play, k / 3), 90))
    room = Image.open(os.path.join(TOUR, f"game_pet_{lang}.png")).convert("RGB")
    shown += [(image, 70) for image in fade(start_page, room, 4)]
    shown.append((room, 2600))
    shown += [(image, 70) for image in fade(room, frame(lang, 0), 4)]

    size = (int(PHONE_W * scale), int(last.height * scale))
    name = "tour.webp" if lang == "en" else f"tour_{lang}.webp"
    images = [image.resize(size, Image.LANCZOS) for image, _ in shown]
    os.makedirs(OUT, exist_ok=True)
    images[0].save(os.path.join(OUT, name), save_all=True, append_images=images[1:], duration=[ms for _, ms in shown],
                   loop=0, quality=72, method=6)
    return name


# Pictures rendered without the title bar; every other one has it, and it is cut off (the name is under the picture).
NO_TITLE = {"trail", "battleship"}
TITLE_BAR = 136 / 1720  # height of the title bar, as a share of the screen


def games(width=216):
    """One small picture per game, all the same size, without the title bar, with round corners."""
    made = []
    for category in GAMES.values():
        for key, shot in category:
            image = Image.open(os.path.join(SHOTS, shot + ".png")).convert("RGB")
            bar = round(image.height * TITLE_BAR)
            top = bar // 2 if key in NO_TITLE else bar
            image = image.crop((0, top, image.width, top + image.height - bar))
            image = image.resize((width, image.height * width // image.width), Image.LANCZOS)
            save_png(rounded(image, 16), os.path.join(OUT, "games", key + ".png"), colors=128)
            made.append(key)
    return made


def main():
    if not glob.glob(os.path.join(TOUR, "home_en_*.png")):
        sys.exit("No tour frames in app/build/readme-tour: run ReadmeTourTest first (see the top of this file).")
    names = [banner(lang) for lang in ("en", "pt")] + [tour(lang) for lang in ("en", "pt")]
    names += [f"games/{key}.png" for key in games()]
    total = sum(os.path.getsize(os.path.join(OUT, n)) for n in names)
    print(f"{len(names)} pictures, {total // 1024} KB")


if __name__ == "__main__":
    main()
