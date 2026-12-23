# 技术设计

🌐 [English](../en/technical.md) · [Português](../pt-BR/technical.md) · [Español](../es/technical.md) · [Français](../fr/technical.md) · [Italiano](../it/technical.md) · [Deutsch](../de/technical.md) · [Русский](../ru/technical.md) · [日本語](../ja/technical.md) · **中文** · [العربية](../ar/technical.md)

## 目录

1. [技术选型](#技术选型)
2. [架构](#架构)
3. [项目结构](#项目结构)
4. [导航、初始设置与设置项](#导航初始设置与设置项)
5. [保存：进行中的游戏与持久的世界](#保存进行中的游戏与持久的世界)
6. [等待时间、动画与振动](#等待时间动画与振动)
7. [缩放与单手手势](#缩放与单手手势)
8. [不用图片的美术](#不用图片的美术)
9. [玩法说明与课程](#玩法说明与课程)
10. [在同一部手机上轮流玩](#在同一部手机上轮流玩)
11. [题目生成器](#题目生成器)
12. [电脑对手](#电脑对手)
13. [国际化](#国际化)
14. [测试](#测试)

## 技术选型

需求是：“尽量用 React Native，但请选择在体积、内存和处理器占用上最轻的方案；只做安卓”。比较如下：

| | React Native（Hermes） | Flutter | **Kotlin + Jetpack Compose** |
|---|---|---|---|
| 本应用的正式版 APK | 约 15–25 MB（每个 ABI 的 JS 引擎 + RN 核心） | 约 8–12 MB（每个 ABI 的引擎） | **约 4.5 MB**，包含全部 57 款游戏（实测） |
| 内存中额外的运行时 | JS 引擎 + 桥接 | Dart 虚拟机 + Skia/Impeller | 无（直接运行在 ART 上） |
| 绘制棋盘 / 双指缩放 | 需要额外的库（Skia、gesture handler、reanimated） | 内置 | 内置（`Canvas`、触摸输入） |
| 安卓原生无障碍（TalkBack、字体大小） | 通过桥接 | 自己实现 | 直接支持 |

*React Native 和 Flutter 的体积是小型应用的典型数值；本项目只实测了 Compose 的体积。第一个版本有 11 款游戏，约 1.3 MB。*

**决定：** 原生 **Kotlin + Jetpack Compose**，单一 Activity，没有游戏引擎，没有图片资源。Compose 属于安卓平台库（AndroidX），经过 R8 精简后 APK 只包含真正用到的部分。

其他让应用保持小巧、易于审查的选择：

- 不用导航库：导航是一个小小的密封接口（`Screen`）。
- 不用 DataStore/Room：设置和记住的选择用 `SharedPreferences`；每局进行中的游戏和每个持久的世界都是一个以原子方式写入的 JSON 文件。
- 不用图标字体或图片：图标和所有游戏画面都用 `DrawScope` 绘制，像素画场景也不例外。
- 没有任何权限，也不联网：应用无法向任何地方发送任何东西。
- 最低支持 Android 7.0（API 24），照顾老年人常常从家人那里接手的旧手机。

## 架构

```
MainActivity
 └─ MegaGamesApp (state machine, see "Navigation")
     ├─ MegaGamesTheme ── palette (6 variants), language, text and piece size, settings as CompositionLocals
     ├─ SetupScreen (first run) / HomeScreen / SettingsScreen
     ├─ IntroScreen → VariantScreen → ModeScreen → DifficultyScreen → TableScreen
     ├─ HowToScreen (Learn to play page) / TutorialScreen (lesson on the game's own board)
     └─ GameScreen ── TopBar + gear, in-game settings, "continue?", restart and end-of-game dialogs
          └─ GameContent(game) ── one composable per game
               └─ LoadGame(host, serializer, create)   ← restores or generates the state, autosaves every change
                    └─ GameLayout(status, ZoomableBoard(board), controls)
```

每款游戏分为：

- **引擎**（`<Game>Engine.kt`）——纯 Kotlin，不依赖安卓，不可变的 `@Serializable` 状态，行为确定，全部有单元测试；
- **界面**（`<Game>Game.kt`）——Compose 界面，在 `Canvas` 上绘制状态，并把点击转换为对引擎的调用；
- 通常还有**美术**（`<Game>Art.kt`）——绘图代码，与界面分开存放。

电脑对手和耗时的生成器在 `Dispatchers.Default` 上运行，界面永远不会卡住，并且电脑会一步一步展示它的走法。

## 项目结构

```
app/src/main/java/io/github/fershibli/megagames/
├── MainActivity.kt
├── core/
│   ├── Model.kt          GameId (every game, its category, variants, tables, levels), Difficulty, PlaySetup
│   ├── Settings.kt       Settings, SettingsStore, ChoiceStore (remembered choices, home order), AppLanguage
│   ├── SaveStore.kt      SavedGame, SaveStore (one game in progress per game), GameHost
│   ├── WorldStore.kt     lasting state of the pastimes and the best scores
│   ├── Tutorial.kt       the lesson model;  HowTo.kt  the Learn to play pages
│   └── GameLanguages.kt  games that cannot be played in every language
├── ui/
│   ├── MegaGamesApp.kt   navigation
│   ├── theme/            Palette.kt (6 palettes), Theme.kt, Pacing.kt (waits and animations), Haptics.kt
│   ├── components/       buttons, top bar, gear, ZoomableBoard, zoom hint, GameLayout, Handoff, TutorialGuide, Markdown
│   ├── art/              cards, suits, mahjong tiles, 3D blocks, glossy discs, PixelArt.kt, home thumbnails
│   └── screens/          Setup, Home, Intro, Variant, Mode, Difficulty, Table, HowTo, Tutorial, Settings, Game
└── games/
    ├── GameContent.kt    GameId → screen;  Tutorials.kt  GameId → lesson
    ├── <game>/           one folder per game (57)
    └── cards/ tricks/ words/ numbers/ arcade/ eastern/   pieces shared by several games
app/src/main/assets/
├── crossword/   <lang>.txt for the 10 languages   (ANSWER|clue|level)
├── cryptogram/  <lang>.txt for the 8 languages with an alphabet
└── chess/       famous.pgn   (the famous games replayed in Chess)
app/src/main/res/values*/        strings in 10 languages
docs/<lang>/games/<game>.md       the Learn to play pages (copied into the app at build time)
app/src/test/                     unit, UI-flow, translation, screenshot and benchmark tests
```

共享部分：`cards/`（牌组、扑克牌绘制、牌桌周围的座位、接龙辅助函数）、`tricks/`（吃墩类游戏：苏埃卡、比斯卡、红心）、`words/`（`WordKit`：文字游戏的词库和键盘）、`numbers/`（数字键盘以及数和与杀手数独的求和逻辑）、`arcade/`（动作类游戏的开始与暂停，以及每个难度的最高分）和 `eastern/`（中国象棋、韩国象棋和日本将棋共用的一个引擎）。

## 导航、初始设置与设置项

- **导航** 是一个 `sealed interface Screen`。从菜单到游戏只有一个页面，`Start`（`StartScreen`）：玩法说明和这个游戏的所有问题（规则、和电脑一起玩或轮流玩、难度、几个人一起玩、比赛局数和时间限制），每个问题是一排大选项，上次的选择已经选好（`ChoiceStore`，它也保存每个游戏的难度），所以按 **开始玩** 就开始游戏。游戏只显示自己有的问题。手机的返回键回到游戏列表；在游戏中则打开/关闭游戏内设置，所以不会误离开一局游戏。
- **初始设置**：全新安装时，`SetupScreen` 会问几个问题，一屏一个（文字大小、用哪只手、游戏怎样排列、浅色还是深色、难度）。每个回答都会立即保存为一项设置。`skipSetupForExistingUser` 只运行一次：从没有初始设置的版本升级上来的人（手机上已经有保存的设置、进行中的游戏或世界）永远不会看到它。
- **设置** 是一个不可变的 `data class`，每次修改都写入 `SharedPreferences`，并通过 `CompositionLocal` 提供给整个界面。未知的值会回退到默认值，因此旧的设置文件仍能正常读取。
- **记住的选择**（`ChoiceStore`）不属于设置：每款游戏上次选的规则、玩法、座位、比赛局数和时间限制（预先选好，点一下就能开始游戏），在应用语言下不可用的游戏所选的语言，每个缩放提示已经显示过的次数，以及主屏幕的排列顺序（“最近玩的在前”，分组列表和单一列表各保存一份）。
- **比赛与计时**：`PlaySetup` 为与电脑对战的游戏携带 `bestOf`（1、3 或 5）以及目前为止的胜负，为单人玩、分难度的游戏携带 `minutes`（0、5、10、20 或 30）。`GameHost.ready` 表示游戏已经构建好并显示在屏幕上：计时只在这时才开始，因为构建一道大题目可能要花一点时间。
- Activity 自行处理配置变化（`android:configChanges`），所以旋转、折叠或切换深色模式都不会重建界面或丢失状态。

## 保存：进行中的游戏与持久的世界

- **每款游戏一局进行中的游戏**（`SaveStore`）：每款游戏保存在 `files/saves/<key>.json` 中，所以从数独换去玩纸牌接龙不会丢失任何东西。存档包含游戏键、难度、规则、`PlaySetup`、固定为某种语言的游戏所用的语言、计时剩余的秒数，以及游戏自身状态的 JSON。一个小小的 `last` 文件记录最后保存的是哪款游戏。
- **自动保存**：`LoadGame` 把游戏状态放进 `MutableState`，并用 `snapshotFlow` 观察；每个新状态都经过 `GameHost.save` 交给 `SaveStore`，后者在一个后台线程上写入，*以最新的一次为准*（仍在排队的旧写入会让位），先写临时文件再重命名，所以崩溃也不会留下写了一半的文件。`GameHost.finish()` 会删除存档，因此已结束的游戏不会再被提示继续；`GameHost.discard()` 会彻底删除存档，之后任何迟到的走子或计时跳动都无法让它恢复。
- **旧存档**：读取 JSON 时使用 `ignoreUnknownKeys`，新字段总有默认值，保存用的键（`GameId.key`、枚举名称、规则变体的键）永远不变。2.0 版之前，应用只保存一个 `current_game.json`；新版首次启动时，它会变成那款游戏的存档。无法解析的存档会被忽略，并生成新游戏。
- **“继续吗？”**：冷启动时，仅当设置 `openLastGame` 打开时（默认关闭），`MegaGamesApp` 才打开最后保存的那局游戏并弹出询问；否则打开主屏幕，每款有存档的游戏都带一个 ▶ 标记，点开时会问“继续游戏还是新游戏？”。
- **持久的世界**（`WorldStore`，`files/worlds/<key>.json`）：小宠物、农场和旅程把自己的世界与进行中的游戏分开保存，所以开一局新数独永远不会抹掉宠物；其他几款游戏（贪吃蛇、方块拼图、数字合并、翻牌配对……）也在这里保存每个难度的最高分。农场的世界带有 `version`，`FarmRules.migrate` 会把旧农场更新到最新格式。
- 一份存档只有几 KB 的文本（`SaveSizeTest`）。

## 等待时间、动画与振动

- **等待时间**（`Pace`：快 ×0.6、正常 ×1、慢 ×2）按比例调整每一次停顿：电脑的回合、下一位玩家的东西出现前的停顿、消息停留的时长。代码从不调用固定的 `delay`；它在组合中读取 `currentPace`，并在副作用中调用 `pace.wait(ms)`。
- **动画**（`Motion`：关闭、柔和、完整）按比例调整每一个动作：动画关闭时 `motion.spec(ms)` 给出瞬间完成的 `snap()`，柔和时给出更慢的补间动画；`motion.swing(x)` 会减小弹跳和抖动的幅度。
- **振动**（`Haptics`）分为三组，可以分别关闭（棋盘上的走子、按钮、游戏结束）。它使用视图自带的触感反馈，不需要任何权限，并遵循手机本身的“触摸时振动”设置。

## 缩放与单手手势

`ZoomableBoard` 包裹所有棋盘。它在触摸事件的 **Initial** 阶段监听，比游戏更早收到事件：

- 两根或更多手指（开启*双指缩放*时）→ 以手指中心为基准缩放和拖动，最大 4 倍；这些事件会被消费，游戏不会收到误触。
- 一根手指 → 原样传给游戏；由于棋盘用 `graphicsLayer` 变换，游戏使用普通的本地坐标即可（Compose 会自动换算触摸坐标）。
- 单手*双击*：双击的第二下会被消费；单纯双击 = 逐级缩放（1× → 2× → 3× → 1×），双击后拖动 = 移动画面。
- 单手*按住旋转*：长按时间到达后（伴随震动），手指围绕按下点转动的角度控制指数式缩放（顺时针 = 放大）。双击恢复，双击后拖动移动画面。
- **单指拖动**（`OneFingerPan`）：只靠点按来玩的游戏（数和、杀手数独、麻将连连看）允许用一根手指移动放大的棋盘；在拖动就是涂色的数织里，只有从游戏区域外开始的拖动才会移动棋盘。
- **一打开就是放大的**：当*棋子和按钮大小*超过 100% 时，这四款游戏一打开就是放大的，对着最适合开始的地方（`ZoomAnchor`）。每款游戏这样打开的前 3 次，`ZoomHint` 会让棋盘暗下来，一只小手演示移动棋盘的拖动方式。

拖动范围有限制，棋盘不会被拖出屏幕；放大时会出现恢复按钮。

## 不用图片的美术

所有画面都在运行时用 Compose 的 `DrawScope` 绘制，因此在任何缩放下都清晰，并且会随六种配色自动变色：

- **立体感**：`raisedBlock()` 由浅到深绘制几层侧面，再加一个渐变的正面（麻将牌、骰子）；`glossyDisc()` 绘制阴影、径向渐变、边棱和高光（西洋跳棋棋子、黑白棋子、圆点）；扑克牌带有多层柔和阴影。
- **扑克牌**：花色是矢量路径；点数在上方两个角都放得很大，即使牌叠在一起也能看清；人头牌带有皇冠；色盲友好配色使用四色牌；法语使用 R/D/V 表示 K/Q/J。
- **麻将**：筒子、条子（一条是传统的小鸟）、万子（汉字数字 + 萬）、风牌、箭牌、花牌和季节牌，角上另有西式索引。
- **像素画**（`ui/art/PixelArt.kt`）：农场、人生之路、停车场、旅程、小宠物和弹球台都是在代码里用一行行字符写成的小图，打包成按段（列、行、长度、颜色）存储的 `IntArray`，并按整像素绘制。一个 2:1 的等距网格用来摆放农场的地块，`PixelColors` 让共用的温馨色彩适应每一种配色。
- **主屏幕缩略图**：主屏幕上每款游戏的图片由 `Thumbnails.kt` 绘制，并带有供 TalkBack 朗读的名称。
- **配色**：普通、高对比度和色盲友好（Okabe–Ito），各有浅色和深色版本。在无障碍配色中，每个彩色棋子上还会画出形状（`drawSymbol`）。

## 玩法说明与课程

- **玩法说明** 显示文档中该游戏的页面：Gradle 任务 `HowToPages` 把 `docs/<lang>/games/<game>.md` 复制到应用的 assets 中，所以应用里的页面和 GitHub 上的页面是同一个文件。`HowTo.clean` 会去掉语言栏、图片和 HTML 包装，`Markdown.kt` 绘制这些页面用到的一小部分语法（标题、段落、列表、表格、粗体）。没有该页面的语言会回退到英语。
- **课程**（`Tutorial`）：一个为课程准备的局面加上几个步骤，每一步讲棋盘上某一个位置的一件事。步骤分为 `READ`（只是指出来）、`SHOW`（一只手演示走法）和 `TRY`（只有那个位置响应触摸）。游戏通过 `TutorialGuide` 告诉课程它的各个位置在哪里、怎么操作，所以课程就在游戏自己的界面上进行。有课程的游戏：纸牌接龙、数独、巴西拉米、麻将连连看和旅程（`games/Tutorials.kt`）；每款新游戏都会附带一个课程。

## 在同一部手机上轮流玩

- 带有 `takeTurns` 的游戏会在玩法界面上加上“在这部手机上轮流玩”；`tables` 列出可以玩的座位数（`TableSize`，带有队伍数，所以同样的 4 或 6 个座位可以两人一队、三人一队或各自为战）。
- `Handoff` 在回合之间遮住屏幕。只要它的阶段不是 `PLAYING`，游戏就会隐藏所有属于某位玩家的私密内容（手牌、舰船、字母架）。遮罩显示下一位是谁；点一下后画面变暗，切换到那位玩家在牌桌上的一侧，等待一会儿（遵循等待时间设置），然后才显示他们的东西。棋盘永远不会转动。
- 由人来玩的游戏以 `GameOutcome(shared = true)` 结束：没有人赢了手机，所以结束时显示“对局结束”以及谁赢了。

## 题目生成器

| 游戏 | 方法 | 保证（有测试） |
|---|---|---|
| 数独 | 用回溯随机生成完整盘面；按随机顺序移除数字，只有当解计数器（按最受约束格回溯，数到 2 即停）仍然只找到一个解时，才保留这次移除。 | 唯一解；各难度的提示数 |
| 杀手数独 | 随机生成一个完整的数独，再逐格生长出随机的笼子；一个像人一样推理的求解器（使用该难度的技巧）在卡住的地方把笼子拆开，然后重试。 | 只靠逻辑就能解开，因此恰好有一个解 |
| 数和 | 随机的对称布局，每段长度从 2 到该难度的最大值；用回溯随机填数，再从中读出和；只要逻辑还无法确定每一格，就改动一个尚未确定的数字。 | 只靠逻辑就能解开，因此恰好有一个解 |
| 数织 | 手工绘制的图案（或随机的对称图案），只有当每次只看一行总能找出下一个格子时才会采用。 | 图案唯一，永远不需要猜 |
| 麻将连连看 | 固定布局（塔形 48、城堡 96、竖放的乌龟 144）。通过*倒着模拟游戏*来分配牌面：反复取出当时可选的两个位置，给它们一对相同的牌。洗牌时对剩下的牌重复这个过程。 | 每次发牌和每次洗牌都可解 |
| 空当接龙 | 随机发牌，用最佳优先求解器检查：简单用两个空当就能赢，中等需要三个，困难需要全部四个。同一个求解器也用来给提示。 | 每一局都能赢 |
| 搬箱子 | 箱子从目标点出发，通过随机的反向移动被拉开；广度优先求解器找出最少的推动次数。 | 每个房间都能解开 |
| 停车场 | 在红车周围随机摆放车辆；在它们能到达的所有布局中，选一个最少出库步数落在该难度范围内的布局作为开局。 | 可解，且已知最少步数 |
| 彩色瓶子 | 把该难度的颜色打乱装进满瓶，再加两个空瓶；深度优先的求解器（会记住架子的状态）只保留能解开的架子，并排除一开始就是单色或长串同色的瓶子。提示也由同一个求解器给出。然后，一个不提前思考就倒的玩家用固定的种子把架子玩 16 局：简单保留他能赢 7 到 12 局的架子，中等 2 到 6 局，困难最多 1 局，因此难度越高越需要计划。更高的瓶子（中瓶子和最多12层的高试管）颜色更少，让搜索保持快速。 | 每个架子都有解 |
| 关灯 | 从全暗的棋盘随机点按；求解器把网格当作一个方程组（高斯消元）。 | 可解；提示沿着最短解进行 |
| 迷宫 | 用深度优先游走（递归回溯）挖出的完美迷宫。 | 每一格都能到达；到小房子只有一条路 |
| 接水管 | 从中央水源出发生长的随机生成树（随机 Prim 算法，避免四通管），然后把每节管子随机旋转。 | 连通、无回路、可解；开局绝不是已解状态 |
| 颜色连线 | 一条哈密顿路径（蛇形），经过数千次“backbite”变换随机化，再切成长度至少 3、两端不相邻的彩色段。 | 可以在填满整个棋盘的情况下解开 |
| 填字游戏 | 选适合该难度、且最近几局没用过的词（先随机放一个长词，其余基本按打乱的顺序），新词只能放在与已有字母交叉的位置，且不能从侧面贴着其他词；最多尝试 60 次取最佳；像印刷版一样编号。 | 字母不冲突；各难度的目标词数 |
| 点点消除 | 随机颜色；下落后补充新点；如果没有可走的步就重新打乱棋盘。 | 总有可走的步 |
| 纸牌游戏 | 一副或两副牌的公平洗牌（`kotlin.random`）。 | — |

## 电脑对手

按照需求，首先考虑了现成的引擎：

- **GNU Backgammon** 是权威的开源双陆棋引擎，但它用 C 语言编写、采用 GPL 许可，需要用 NDK 为每种处理器编译，会增加数 MB 体积，并迫使整个应用采用 GPL。
- **巴西拉米** 没有成熟的开源引擎（只有个人项目和论坛讨论）。

因此电脑对手是专门为本应用用纯 Kotlin 编写的。**电脑从不偷看隐藏的信息**：在纸牌游戏中，它只能看到自己的手牌和桌上打出的牌；需要猜测时，它会设想它没看到的那些牌可能的各种分布。

**黑白棋**——带 Alpha-Beta 剪枝的极大极小搜索。评估：位置权重表（角 +100，角旁边的格 −20/−50）、行动力，以及残局时的棋子数。简单：搜索 1 层，35% 的概率随机落子。中等：搜索 3 层（残局 8 层）。困难：搜索 6 层，并对最后 12 个空格进行完全搜索（完美残局）。

**双陆棋**——完整的走法生成（从中间栏进场、打子、按“大骰子规则”移出、必须“用满两个骰子 / 用大的那个”的规则），基于各自视角的棋盘表示。评估：点数（pip）差、按重要性加权的已占点、封锁长度、锚点、根据 36 种骰子结果中能打中单子的数量估算的暴露风险、中间栏上的棋子，以及脱离接触后单独的赛跑评估。简单：45% 的时间随机走。中等：选择自己走完后评估最好的走法。困难：取最好的 5 个候选，再多看一次掷骰，对对方 21 种可能骰子结果的最佳应对取平均（期望极大极小）。

**巴西拉米**——启发式玩家：判断是否拿弃牌堆（最上面的牌能否立即使用、整个弃牌堆的价值），优先放出天然顺子，往已有顺子里加牌，按难度使用百搭牌（困难模式会保持干净的卡纳斯塔不被弄脏），并弃掉“保留价值”最低的牌（手中相邻的牌、能否接到自己的顺子），再加上一项“危险”成本：能接到你的顺子上、或与你拿过的牌相配的牌，成本更高。

其他对手简述如下：

| 游戏 | 方法 |
|---|---|
| 国际象棋；中国象棋、韩国象棋、日本将棋（`eastern/`） | 在时间预算内进行迭代加深的 Alpha-Beta（negamax）搜索，优先考虑吃子（最有价值的被吃子、最低价值的攻击子），使用杀手走法，并对吃子进行静态搜索（quiescence search）。简单只向前看一步并加入随机扰动；中等看几步；困难在时间允许的范围内尽量深。 |
| 西洋跳棋、九子棋、播棋、四子棋 | 带 Alpha-Beta 和迭代加深的 negamax；四子棋使用位棋盘和置换表。 |
| 五子棋 | 对每一个五格窗口增量计分；四连总会被补成五连或被挡住；中等和困难在看起来最好的几个格子上用 Alpha-Beta 搜索，困难还会寻找连续冲四取胜的走法。 |
| 围棋 | 简单几乎随意落子，但会提掉只剩一口气的棋子；中等和困难在时间预算内运行轻量的蒙特卡洛树搜索（UCT）。任何难度都不会填自己的眼。 |
| 鲁多 | 每个难度都会走能获胜的一步；之后简单随机走，中等贪心地走，困难多看一次掷骰（期望极大极小）。 |
| 特鲁科 | 设想没看到的牌的许多种分布，用合理的策略把它们打完，统计自己的“胜率”；据此叫 truco、接受、加注，有时还会虚张声势。 |
| 苏埃卡、比斯卡、红心、埃斯科瓦、卡舍塔 | 手写的牌感（花小代价拿分、往搭档稳赢的那一墩里送分、留着王牌和 A）；困难的苏埃卡和比斯卡还会把每张牌放到设想的分布中试一试。 |
| 海战棋 | 简单只是碰巧打中舰船；中等随机搜索，打中后把那艘船击沉；困难还会瞄准剩下的舰船最容易停放的位置。 |

### 基准测试

电脑对电脑，由 `AiBenchmarkTest`（可选运行）生成：

| 游戏 | 困难 对 简单 | 中等 对 简单 | 困难 对 中等 |
|---|---|---|---|
| 巴西拉米（100 局） | 胜率 92%，平均 +903 分 | 92%，+925 分 | 52%，+77 分 |
| 双陆棋（60 局） | 98% | 100% | 48% |
| 黑白棋（20 局） | 100% | 95% | 95% |

在双陆棋和巴西拉米中，两台电脑对战时中等和困难很接近——两者都远强于简单。对真人来说，困难模式额外的知识（双陆棋多看一步、巴西拉米记住你拿过的牌并防守性弃牌）比对另一个程序更有作用。`EasternBenchmarkTest` 对中国象棋、韩国象棋和日本将棋做同样的测试。

## 国际化

- **10 种语言**：界面文字在 `res/values/strings.xml`（英语）以及 `values-pt`、`values-es`、`values-fr`、`values-it`、`values-de`、`values-ru`、`values-ja`、`values-zh` 和 `values-ar` 中。缺少翻译时 Lint 会报错，`TranslationsTest` 检查占位符。
- 应用内切换语言时，会用 `createConfigurationContext` 创建的上下文包裹整个 Compose 树，因此不依赖 AppCompat，在所有安卓版本上都可用。在 Android 13+ 上，这些语言也会出现在系统的“按应用设置语言”中（`locales_config.xml`）。
- 只打包这十种语言（`localeFilters`），并关闭了应用包（App Bundle）的按语言拆分，所以切换语言永远不需要下载。
- **阿拉伯语** 从右往左阅读：界面会镜像翻转，而游戏棋盘保持自己的布局。有物理左右之分的一排（弹球的挡板）被强制为从左到右。
- **只支持部分语言的游戏**：游戏会列出自己的 `languages`（密码谜题需要字母表，所以没有中文和日语版）。它仍然显示在主屏幕上；在其他语言下，`GameLanguages` 会询问用哪种语言玩，记住这个选择，并把保存的游戏固定为该语言。
- **文字游戏** 共用 `WordKit`：词库在 `assets/crossword/<lang>.txt`（`ANSWER|clue|level`，每种语言一千多个词，由 `scripts/check_dictionary.py` 和 `DictionarySizeTest` 检查），还有键盘（QWERTY、带 Ñ 的西班牙语键盘、AZERTY、QWERTZ、ЙЦУКЕН）。答案会被规范化（大写、去掉重音符号、保留西班牙语的 Ñ 和俄语的 Й、Œ → OE、德语 Ä Ö Ü ß → AE OE UE SS、俄语 Ё → Е；日语转为片假名，小写假名按正常大小书写）；阿拉伯语去掉元音符号（harakat），并把 أ إ آ 写成 ا，它的网格镜像显示，使横向的词从右往左读；中文和日语每个字占一格，字从字库中挑选。

## 测试

一千二百多个测试，分布在约 130 个测试类中，每个拉取请求都会用 `./gradlew lintDebug testDebugUnitTest` 运行（lint 把警告当作错误）。

| 测试 | 覆盖内容 |
|---|---|
| `<Game>Test`（每款游戏一个或多个：`SudokuEngineTest`、`ChessTest`、`FarmTest`、`PinballTest`……）和 `PuzzleGeneratorsTest` | 规则、生成器的保证（唯一解或一定可解）、AI 的速度和正确性、存档兼容性 |
| `<Game>UiTest`（Robolectric） | 每款游戏的界面：点按、回合、对话框、电脑的走法、轮流玩 |
| `AppFlowTest`、`SetupTest`、`OpenLastGameTest`、`DeleteSaveTest`、`MatchAndClockTest`、`ClockAndRestartUiTest` | 自动保存的保存与读取、损坏的存档、设置持久化、初始设置、“继续吗？”、比赛与计时 |
| `ZoomableBoardPanTest`、`OneFingerPanUiTest`、`ZoomOpeningUiTest` | 双指缩放、单手缩放、单指拖动，以及一打开就是放大的棋盘 |
| `TutorialTest`、`HowToTest` | 每个课程都能走到最后；每个玩法说明页面在 10 种语言中都存在 |
| `TranslationsTest`、`DictionarySizeTest`、`GameLanguagesTest`、`LanguageFallbackTest` | 每个键都已翻译、占位符一致、词库大小、只支持部分语言的游戏 |
| `SaveSizeTest`、`PixelArtTest`、`CatalogTest` | 存档大小、像素图、游戏列表 |
| `ScreenshotTest`（可选：`./gradlew screenshots`） | 把所有界面和游戏渲染到 `docs/screenshots` |
| `AiBenchmarkTest`、`EasternBenchmarkTest`（可选） | 上面的基准测试表格 |
| `PlayAssetsTest`（可选） | Google Play 的图片素材 |
