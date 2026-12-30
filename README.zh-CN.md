<div align="center">

# Mili Games

**66 款经典游戏，装在一个小巧、注重隐私的安卓应用里——专为老年人设计。**

纸牌（13） · 棋类（15） · 益智（28） · 技巧游戏（5） · 休闲（5）

🌐 [English](README.md) · [Português](README.pt-BR.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [日本語](README.ja.md) · **中文** · [العربية](README.ar.md)

[![CI](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml/badge.svg)](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fershibli/game-mega-app?include_prereleases&sort=semver)](https://github.com/fershibli/game-mega-app/releases)
![许可证：MIT](https://img.shields.io/badge/license-MIT-green)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![APK 约 4.5 MB](https://img.shields.io/badge/APK-~4.5%20MB-blue)
![无任何权限](https://img.shields.io/badge/permissions-none-brightgreen)

<img src="docs/screenshots/readme/banner.png" alt="主界面，每个类别一张">

</div>

> 这个应用是为我母亲做的，她很喜欢这些游戏。它对所有人永久免费：
> 没有广告，不用注册，没有内购，不联网，也不收集任何数据。

## 目录

1. [亮点](#亮点)
2. [游戏介绍](#游戏介绍)
3. [为老年人设计](#为老年人设计)
4. [安装](#安装)
5. [为什么可以信任它](#为什么可以信任它)
6. [文档](#文档)
7. [从源代码构建](#从源代码构建)
8. [在 AI 帮助下完成](#在-ai-帮助下完成)
9. [许可证](#许可证)

## 亮点

<table>
<tr>
<td width="300" valign="top"><img src="docs/screenshots/readme/tour.webp" width="280" alt="快速浏览各个类别，并打开“小宠物”"></td>
<td valign="top">

- **66 款游戏**，分为五类，大多数都有 **简单 / 中等 / 困难** 三个难度。
- **题目即时生成**（数独、麻将、接水管、颜色连线、填字游戏……），永远不会重复——而且每一道生成的题目都**保证有解**。
- 有对手的牌类和棋类游戏都可以**和电脑对战**，也可以**轮流用同一部手机**和其他人一起玩。
- **所有游戏都支持双指缩放**，单手模式下还能用一根手指缩放。
- **自动保存**：应用意外关闭后，再次打开会询问是否从中断的地方继续（在设置里打开“打开时进入上次的游戏”，启动后就会立刻询问）。
- **10 种语言**：英语、巴西葡萄牙语、西班牙语、法语、意大利语、德语、俄语、日语、简体中文和阿拉伯语——界面和填字游戏的词库都已翻译。
- **小巧轻便**：约 **4.5 MB**，原生 Kotlin + Jetpack Compose，没有游戏引擎，也没有图片——所有画面都由代码绘制。

</td>
</tr>
</table>

## 游戏介绍

### 🃏 纸牌 · 13

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/solitaire.png" width="140" alt="纸牌接龙"><br><sub><b>纸牌接龙</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/buraco.png" width="140" alt="巴西拉米（Buraco）"><br><sub><b>巴西拉米（Buraco）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cacheta.png" width="140" alt="卡舍塔（拉米）"><br><sub><b>卡舍塔（拉米）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/truco.png" width="140" alt="特鲁科（诈唬）"><br><sub><b>特鲁科（诈唬）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/spider.png" width="140" alt="蜘蛛纸牌"><br><sub><b>蜘蛛纸牌</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/freecell.png" width="140" alt="空当接龙"><br><sub><b>空当接龙</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pyramid.png" width="140" alt="金字塔纸牌"><br><sub><b>金字塔纸牌</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sueca.png" width="140" alt="苏埃卡（将牌）"><br><sub><b>苏埃卡（将牌）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bisca.png" width="140" alt="比斯卡（吃墩）"><br><sub><b>比斯卡（吃墩）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/hearts.png" width="140" alt="红心大战"><br><sub><b>红心大战</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/escova.png" width="140" alt="埃斯科瓦（凑十五）"><br><sub><b>埃斯科瓦（凑十五）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tranca.png" width="140" alt="特兰卡（卡纳斯塔）"><br><sub><b>特兰卡（卡纳斯塔）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/canastra.png" width="140" alt="卡纳斯塔"><br><sub><b>卡纳斯塔</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### ♟️ 棋类 · 15

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/backgammon.png" width="140" alt="双陆棋"><br><sub><b>双陆棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/reversi.png" width="140" alt="黑白棋"><br><sub><b>黑白棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/checkers.png" width="140" alt="西洋跳棋"><br><sub><b>西洋跳棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/chess.png" width="140" alt="国际象棋"><br><sub><b>国际象棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/xiangqi.png" width="140" alt="中国象棋"><br><sub><b>中国象棋</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/janggi.png" width="140" alt="韩国象棋"><br><sub><b>韩国象棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/shogi.png" width="140" alt="日本将棋"><br><sub><b>日本将棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/go.png" width="140" alt="围棋"><br><sub><b>围棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/gomoku.png" width="140" alt="五子棋"><br><sub><b>五子棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/fourinrow.png" width="140" alt="四子棋"><br><sub><b>四子棋</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/ludo.png" width="140" alt="鲁多"><br><sub><b>鲁多</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/morris.png" width="140" alt="九子棋"><br><sub><b>九子棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mancala.png" width="140" alt="播棋"><br><sub><b>播棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/battleship.png" width="140" alt="海战棋"><br><sub><b>海战棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/domino.png" width="140" alt="多米诺骨牌"><br><sub><b>多米诺骨牌</b></sub></td>
</tr>
</table>

### 🧩 益智 · 28

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sudoku.png" width="140" alt="数独"><br><sub><b>数独</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mahjong.png" width="140" alt="麻将连连看"><br><sub><b>麻将连连看</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossword.png" width="140" alt="填字游戏"><br><sub><b>填字游戏</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pipes.png" width="140" alt="接水管"><br><sub><b>接水管</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/connect.png" width="140" alt="颜色连线"><br><sub><b>颜色连线</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dots.png" width="140" alt="点点消除"><br><sub><b>点点消除</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cube.png" width="140" alt="魔方"><br><sub><b>魔方</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/blocks.png" width="140" alt="方块拼图"><br><sub><b>方块拼图</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pairs.png" width="140" alt="彩色水滴"><br><sub><b>彩色水滴</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pegs.png" width="140" alt="孔明棋"><br><sub><b>孔明棋</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/memory.png" width="140" alt="翻牌配对"><br><sub><b>翻牌配对</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sequence.png" width="140" alt="跟着颜色"><br><sub><b>跟着颜色</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/nonogram.png" width="140" alt="数织"><br><sub><b>数织</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/kakuro.png" width="140" alt="数和"><br><sub><b>数和</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/killer.png" width="140" alt="杀手数独"><br><sub><b>杀手数独</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/wordsearch.png" width="140" alt="找词游戏"><br><sub><b>找词游戏</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/anagram.png" width="140" alt="词语重组"><br><sub><b>词语重组</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dayword.png" width="140" alt="每日一词"><br><sub><b>每日一词</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/guessword.png" width="140" alt="猜词"><br><sub><b>猜词</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cryptogram.png" width="140" alt="密码谜题"><br><sub><b>密码谜题</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/maze.png" width="140" alt="迷宫"><br><sub><b>迷宫</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/lights.png" width="140" alt="关灯"><br><sub><b>关灯</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/boxes.png" width="140" alt="推箱子"><br><sub><b>推箱子</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/merge.png" width="140" alt="数字合并"><br><sub><b>数字合并</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tangram.png" width="140" alt="七巧板"><br><sub><b>七巧板</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/parking.png" width="140" alt="停车场"><br><sub><b>停车场</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bottles.png" width="140" alt="彩色瓶子"><br><sub><b>彩色瓶子</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/flags.png" width="140" alt="世界国旗"><br><sub><b>世界国旗</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### 🎯 技巧游戏 · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/snake.png" width="140" alt="贪吃蛇"><br><sub><b>贪吃蛇</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pinball.png" width="140" alt="弹球"><br><sub><b>弹球</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossing.png" width="140" alt="过马路"><br><sub><b>过马路</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/waterrings.png" width="140" alt="水中套圈"><br><sub><b>水中套圈</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/platforms.png" width="140" alt="小猫跳跳"><br><sub><b>小猫跳跳</b></sub></td>
</tr>
</table>

### 🌻 休闲 · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pet.png" width="140" alt="小宠物"><br><sub><b>小宠物</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/farm.png" width="140" alt="农场"><br><sub><b>农场</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/trail.png" width="140" alt="人生之路"><br><sub><b>人生之路</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/journey.png" width="140" alt="旅程"><br><sub><b>旅程</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/aquarium.png" width="140" alt="水族箱"><br><sub><b>水族箱</b></sub></td>
</tr>
</table>

完整规则和技巧：**[用户指南](docs/zh-CN/user-guide.md)**。

## 为老年人设计

- **操作非常简单**：选游戏（只看图片，不用读字）→ 进入这个游戏的页面，所有问题都在同一页（谁来玩、难度……），上次的选择已经选好 → **开始玩**。齿轮（⚙）永远在同一个角落。
- **按钮在拇指够得着的地方**：几乎所有操作按钮都在屏幕下半部分。**左手模式**会把它们左右对调。
- **单手模式**：齿轮变成悬浮小球，会缩到屏幕边缘；缩放可以用**双击**或**按住旋转**。
- **文字大小和棋子/按钮大小可调**（80% 到 160%）。
- **三种颜色模式，每种都有自己的深色版本**：普通（中等对比度）、高对比度（粗轮廓）、色盲友好（Okabe–Ito 配色、彩色棋子上画有形状、四色扑克牌）。
- 触控区域大（56 dp），字体大，有提示和无限撤销，没有任何计时器。

更多内容：**[用户指南中的无障碍部分](docs/zh-CN/user-guide.md#无障碍)**。

| 主界面（深色） | 高对比度 | 色盲友好 + 深色 | 单手模式 |
|---|---|---|---|
| <img src="docs/screenshots/home_dark.png" width="180"> | <img src="docs/screenshots/home_high_contrast.png" width="180"> | <img src="docs/screenshots/home_colorblind_dark.png" width="180"> | <img src="docs/screenshots/home_one_hand.png" width="180"> |

| 选择难度 | 设置 | 继续吗？ | 中文填字游戏 |
|---|---|---|---|
| <img src="docs/screenshots/start_mahjong.png" width="180"> | <img src="docs/screenshots/settings.png" width="180"> | <img src="docs/screenshots/resume_dialog.png" width="180"> | <img src="docs/screenshots/game_crossword_zh.png" width="180"> |

所有截图都由真实代码自动生成（见[构建文档](docs/zh-CN/building.md#截图)）。

## 安装

1. 在安卓手机上打开 **[Releases](https://github.com/fershibli/game-mega-app/releases)**，下载最新的 `MiliGames-vX.Y.Z.apk`。
2. 打开这个文件。如果系统提示，请允许浏览器或文件管理器“安装未知应用”。
3. 可选：把文件的 SHA-256 与同一版本中的 `SHA256SUMS.txt` 对比。

需要 Android 7.0 或更高版本。详细步骤：[用户指南 → 安装](docs/zh-CN/user-guide.md#安装)。

## 为什么可以信任它

| 说法 | 你自己如何验证 |
|---|---|
| 不联网，不追踪 | 清单文件**没有声明任何权限**（[AndroidManifest.xml](app/src/main/AndroidManifest.xml)）；没有 `INTERNET` 权限，安卓会阻止一切网络连接。 |
| 没有隐藏代码 | 100% 开源；只使用官方的 AndroidX/Kotlin 库（[libs.versions.toml](gradle/libs.versions.toml)）。没有任何广告或统计 SDK。 |
| CI 构建的就是你安装的 | 每次推送都会在 GitHub Actions 上构建、测试和检查；APK 附带 SHA-256 校验和发布。已关闭 Google 的“依赖信息”区块，APK 的全部内容都可检查。 |
| 运行可靠 | 每次构建运行 1,600 多个自动化测试：游戏规则、题目生成（每道题都有解）、AI、翻译、自动保存以及界面流程（缩放、单手模式、导航）。Lint 把警告当作错误处理。 |
| 构建工具安全 | Gradle wrapper 的校验和已固定，并在 CI 中验证；Dependabot 负责保持依赖更新。 |

详情：**[信任、隐私与安全](docs/zh-CN/trust.md)** · [SECURITY.md](SECURITY.md)

## 文档

| 语言 | 用户指南 | 信任与隐私 | 技术设计 | 构建与贡献 |
|---|---|---|---|---|
| English | [user-guide](docs/en/user-guide.md) | [trust](docs/en/trust.md) | [technical](docs/en/technical.md) | [building](docs/en/building.md) |
| Português | [guia](docs/pt-BR/user-guide.md) | [confiança](docs/pt-BR/trust.md) | [técnico](docs/pt-BR/technical.md) | [compilar](docs/pt-BR/building.md) |
| Español | [guía](docs/es/user-guide.md) | [confianza](docs/es/trust.md) | [técnico](docs/es/technical.md) | [compilar](docs/es/building.md) |
| Français | [guide](docs/fr/user-guide.md) | [confiance](docs/fr/trust.md) | [technique](docs/fr/technical.md) | [compiler](docs/fr/building.md) |
| Italiano | [guida](docs/it/user-guide.md) | [fiducia](docs/it/trust.md) | [tecnico](docs/it/technical.md) | [building (EN)](docs/en/building.md) |
| Deutsch | [Anleitung](docs/de/user-guide.md) | [Vertrauen](docs/de/trust.md) | [Technik](docs/de/technical.md) | [building (EN)](docs/en/building.md) |
| Русский | [руководство](docs/ru/user-guide.md) | [доверие](docs/ru/trust.md) | [техническое](docs/ru/technical.md) | [building (EN)](docs/en/building.md) |
| 日本語 | [使い方](docs/ja/user-guide.md) | [信頼](docs/ja/trust.md) | [技術設計](docs/ja/technical.md) | [building (EN)](docs/en/building.md) |
| 中文 | [用户指南](docs/zh-CN/user-guide.md) | [信任与隐私](docs/zh-CN/trust.md) | [技术设计](docs/zh-CN/technical.md) | [构建与贡献](docs/zh-CN/building.md) |
| العربية | [دليل الاستخدام](docs/ar/user-guide.md) | [الثقة والخصوصية](docs/ar/trust.md) | [التصميم التقني](docs/ar/technical.md) | [building (EN)](docs/en/building.md) |

完整索引：[docs/README.md](docs/README.md)。

## 从源代码构建

```bash
git clone https://github.com/fershibli/game-mega-app.git
cd game-mega-app
./gradlew testDebugUnitTest lintDebug assembleDebug
# APK：app/build/outputs/apk/debug/app-debug.apk
```

需要 JDK 17+ 和 Android SDK（API 37）。见 [docs/zh-CN/building.md](docs/zh-CN/building.md)。

## 在 AI 帮助下完成

本仓库中的一切——代码、美术（每张牌、每块麻将、每个棋盘和图标都由代码绘制）以及这十种语言的文档——都是在 **Anthropic** 公司的 AI 助手 **Claude** 的帮助下，在维护者的指导下完成的。设计决策写在 [docs/zh-CN/technical.md](docs/zh-CN/technical.md) 中；完整的测试套件让任何人都不必盲目相信这些代码。

## 许可证

[MIT](LICENSE)——可以自由使用、复制、修改和分享。
