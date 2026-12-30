<div align="center">

# Mili Games

**昔ながらのゲーム66種類を、小さくて安心なAndroidアプリ1つに。ご年配の方のために作りました。**

トランプ（13） · ボードゲーム（15） · パズル（28） · 腕だめしゲーム（5） · おたのしみ（5）

🌐 [English](README.md) · [Português](README.pt-BR.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · **日本語** · [中文](README.zh-CN.md) · [العربية](README.ar.md)

[![CI](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml/badge.svg)](https://github.com/fershibli/game-mega-app/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fershibli/game-mega-app?include_prereleases&sort=semver)](https://github.com/fershibli/game-mega-app/releases)
![ライセンス：MIT](https://img.shields.io/badge/license-MIT-green)
![Android 7.0以上](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![APK 約4.5 MB](https://img.shields.io/badge/APK-~4.5%20MB-blue)
![権限なし](https://img.shields.io/badge/permissions-none-brightgreen)

<img src="docs/screenshots/readme/banner.png" alt="ホーム画面、カテゴリーごとに 1 枚">

</div>

> このアプリは、これらのゲームが大好きな私の母のために作りました。どなたでも、ずっと無料でお使いいただけます。
> 広告なし、アカウントなし、アプリ内課金なし、インターネット接続なし、データ収集なしです。

## 目次

1. [主な特長](#主な特長)
2. [ゲームの紹介](#ゲームの紹介)
3. [ご年配の方のための工夫](#ご年配の方のための工夫)
4. [インストール](#インストール)
5. [安心して使える理由](#安心して使える理由)
6. [説明書](#説明書)
7. [ソースコードからの組み立て](#ソースコードからの組み立て)
8. [AIの助けを借りて作りました](#aiの助けを借りて作りました)
9. [ライセンス](#ライセンス)

## 主な特長

<table>
<tr>
<td width="300" valign="top"><img src="docs/screenshots/readme/tour.webp" width="280" alt="カテゴリーを順に見て「ペットのおともだち」を開く短いツアー"></td>
<td valign="top">

- **66種類のゲーム**を5つのジャンルに分けています。ほとんどのゲームは **かんたん／ふつう／むずかしい** から選べます。
- **問題はその場で新しく作られます**（ナンプレ、麻雀ソリティア、パイプつなぎ、色つなぎ、クロスワードなど）。同じ問題がくり返されることはなく、作られた問題は**必ず解ける**ようになっています。
- 対戦するトランプやボードゲームは、**コンピューターと対戦**することも、**スマホを回して**ほかの人と遊ぶこともできます。
- **すべてのゲームで2本指の拡大**ができます。片手モードでは1本指でも拡大できます。
- **自動で保存**：うっかりアプリを閉じてしまっても、やめたところからそのまま続けられます（設定で「最後のゲームから始める」をオンにすると、アプリを開いてすぐにたずねます）。
- **10の言語**：英語、ポルトガル語（ブラジル）、スペイン語、フランス語、イタリア語、ドイツ語、ロシア語、日本語、中国語（簡体字）、アラビア語。画面の表示だけでなく、クロスワードの辞書もそれぞれの言語で用意しています。
- **小さくて軽い**：約 **4.5 MB**。Kotlin と Jetpack Compose で作ったネイティブアプリで、ゲームエンジンも画像ファイルも使っていません。絵はすべてプログラムでえがいています。

</td>
</tr>
</table>

## ゲームの紹介

### 🃏 トランプ · 13

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/solitaire.png" width="140" alt="ソリティア"><br><sub><b>ソリティア</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/buraco.png" width="140" alt="ブラコ（カナスタ）"><br><sub><b>ブラコ（カナスタ）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cacheta.png" width="140" alt="カシェタ（ラミー）"><br><sub><b>カシェタ（ラミー）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/truco.png" width="140" alt="トルーコ（ブラフ）"><br><sub><b>トルーコ（ブラフ）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/spider.png" width="140" alt="スパイダー"><br><sub><b>スパイダー</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/freecell.png" width="140" alt="フリーセル"><br><sub><b>フリーセル</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pyramid.png" width="140" alt="ピラミッド"><br><sub><b>ピラミッド</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sueca.png" width="140" alt="スエカ（切り札）"><br><sub><b>スエカ（切り札）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bisca.png" width="140" alt="ビスカ（ブリスコラ）"><br><sub><b>ビスカ（ブリスコラ）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/hearts.png" width="140" alt="ハーツ"><br><sub><b>ハーツ</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/escova.png" width="140" alt="エスコバ（スコパ）"><br><sub><b>エスコバ（スコパ）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tranca.png" width="140" alt="トランカ（カナスタ）"><br><sub><b>トランカ（カナスタ）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/canastra.png" width="140" alt="カナスタ"><br><sub><b>カナスタ</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### ♟️ ボードゲーム · 15

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/backgammon.png" width="140" alt="バックギャモン"><br><sub><b>バックギャモン</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/reversi.png" width="140" alt="リバーシ"><br><sub><b>リバーシ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/checkers.png" width="140" alt="チェッカー"><br><sub><b>チェッカー</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/chess.png" width="140" alt="チェス"><br><sub><b>チェス</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/xiangqi.png" width="140" alt="シャンチー（中国象棋）"><br><sub><b>シャンチー（中国象棋）</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/janggi.png" width="140" alt="チャンギ（朝鮮将棋）"><br><sub><b>チャンギ（朝鮮将棋）</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/shogi.png" width="140" alt="将棋"><br><sub><b>将棋</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/go.png" width="140" alt="囲碁"><br><sub><b>囲碁</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/gomoku.png" width="140" alt="五目並べ"><br><sub><b>五目並べ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/fourinrow.png" width="140" alt="四目並べ"><br><sub><b>四目並べ</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/ludo.png" width="140" alt="ルドー"><br><sub><b>ルドー</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/morris.png" width="140" alt="ナイン・メンズ・モリス"><br><sub><b>ナイン・メンズ・モリス</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mancala.png" width="140" alt="マンカラ"><br><sub><b>マンカラ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/battleship.png" width="140" alt="海戦ゲーム"><br><sub><b>海戦ゲーム</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/domino.png" width="140" alt="ドミノ"><br><sub><b>ドミノ</b></sub></td>
</tr>
</table>

### 🧩 パズル · 28

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sudoku.png" width="140" alt="ナンプレ"><br><sub><b>ナンプレ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/mahjong.png" width="140" alt="麻雀ソリティア"><br><sub><b>麻雀ソリティア</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossword.png" width="140" alt="クロスワード"><br><sub><b>クロスワード</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pipes.png" width="140" alt="パイプつなぎ"><br><sub><b>パイプつなぎ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/connect.png" width="140" alt="色つなぎ"><br><sub><b>色つなぎ</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dots.png" width="140" alt="ドットつなぎ"><br><sub><b>ドットつなぎ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cube.png" width="140" alt="キューブパズル"><br><sub><b>キューブパズル</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/blocks.png" width="140" alt="ブロックパズル"><br><sub><b>ブロックパズル</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pairs.png" width="140" alt="カラードロップ"><br><sub><b>カラードロップ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pegs.png" width="140" alt="ペグ・ソリテール"><br><sub><b>ペグ・ソリテール</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/memory.png" width="140" alt="神経衰弱"><br><sub><b>神経衰弱</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/sequence.png" width="140" alt="色をまねして"><br><sub><b>色をまねして</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/nonogram.png" width="140" alt="ノノグラム"><br><sub><b>ノノグラム</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/kakuro.png" width="140" alt="たし算クロス"><br><sub><b>たし算クロス</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/killer.png" width="140" alt="キラーナンプレ"><br><sub><b>キラーナンプレ</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/wordsearch.png" width="140" alt="ワードサーチ"><br><sub><b>ワードサーチ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/anagram.png" width="140" alt="アナグラム"><br><sub><b>アナグラム</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/dayword.png" width="140" alt="今日のことば"><br><sub><b>今日のことば</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/guessword.png" width="140" alt="言葉あて"><br><sub><b>言葉あて</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/cryptogram.png" width="140" alt="暗号パズル"><br><sub><b>暗号パズル</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/maze.png" width="140" alt="迷路"><br><sub><b>迷路</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/lights.png" width="140" alt="ライトを消そう"><br><sub><b>ライトを消そう</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/boxes.png" width="140" alt="箱押し"><br><sub><b>箱押し</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/merge.png" width="140" alt="数字あわせ"><br><sub><b>数字あわせ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/tangram.png" width="140" alt="タングラム"><br><sub><b>タングラム</b></sub></td>
</tr>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/parking.png" width="140" alt="駐車場"><br><sub><b>駐車場</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/bottles.png" width="140" alt="色のびん"><br><sub><b>色のびん</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/flags.png" width="140" alt="世界の国旗"><br><sub><b>世界の国旗</b></sub></td>
<td width="20%"></td>
<td width="20%"></td>
</tr>
</table>

### 🎯 腕だめしゲーム · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/snake.png" width="140" alt="ヘビ"><br><sub><b>ヘビ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pinball.png" width="140" alt="ピンボール"><br><sub><b>ピンボール</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/crossing.png" width="140" alt="道わたり"><br><sub><b>道わたり</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/waterrings.png" width="140" alt="水中わなげ"><br><sub><b>水中わなげ</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/platforms.png" width="140" alt="ぴょんぴょん子ねこ"><br><sub><b>ぴょんぴょん子ねこ</b></sub></td>
</tr>
</table>

### 🌻 おたのしみ · 5

<table>
<tr>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/pet.png" width="140" alt="ペットのおともだち"><br><sub><b>ペットのおともだち</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/farm.png" width="140" alt="農場"><br><sub><b>農場</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/trail.png" width="140" alt="人生の道"><br><sub><b>人生の道</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/journey.png" width="140" alt="たびの物語"><br><sub><b>たびの物語</b></sub></td>
<td align="center" width="20%"><img src="docs/screenshots/readme/games/aquarium.png" width="140" alt="水そう"><br><sub><b>水そう</b></sub></td>
</tr>
</table>

くわしいルールとコツ：**[使い方ガイド](docs/ja/user-guide.md)**

## ご年配の方のための工夫

- **とてもかんたんな操作**：ゲームを選ぶ（絵だけなので、文字を読まなくても大丈夫）→ そのゲームのページ。質問がぜんぶ1つの画面に並び（だれが遊ぶか、むずかしさなど）、前回の答えがはじめから選ばれています → **遊ぶ**。歯車（⚙）はいつも同じすみにあります。
- **ボタンは親指の届くところに**：ほとんどの操作ボタンは画面の下半分にあります。**左利きモード**では左右が入れかわります。
- **片手モード**：歯車が画面のはしにかくれる浮かぶボタンになり、**ダブルタップ**や**押して回す**で拡大できます。
- **文字の大きさと、駒やボタンの大きさを調整できます**（80 %〜160 %）。
- **3つの色モード、それぞれにダークモード付き**：ふつう（中くらいのコントラスト）、ハイコントラスト（太いふちどり）、色覚サポート（Okabe–Ito の配色、色のついた駒に形の目印、4色のトランプ）。
- 大きなタッチ範囲（56 dp）、大きな文字、ヒント、何度でも使える「一手戻す」。時間制限はどこにもありません。

くわしくは：**[使い方ガイドの「アクセシビリティ」](docs/ja/user-guide.md#アクセシビリティ)**

| ホーム（ダーク） | ハイコントラスト | 色覚サポート＋ダーク | 片手モード |
|---|---|---|---|
| <img src="docs/screenshots/home_dark.png" width="180"> | <img src="docs/screenshots/home_high_contrast.png" width="180"> | <img src="docs/screenshots/home_colorblind_dark.png" width="180"> | <img src="docs/screenshots/home_one_hand.png" width="180"> |

| むずかしさ | 設定 | 続きから遊ぶ？ | ブラコ（ポルトガル語） |
|---|---|---|---|
| <img src="docs/screenshots/start_mahjong.png" width="180"> | <img src="docs/screenshots/settings.png" width="180"> | <img src="docs/screenshots/resume_dialog.png" width="180"> | <img src="docs/screenshots/game_buraco_pt.png" width="180"> |

画面の例はすべて、実際のプログラムから自動で作られています（[Building（英語）](docs/en/building.md#screenshots)をご覧ください）。

## インストール

1. Android のスマホで **[Releases（公開ページ）](https://github.com/fershibli/game-mega-app/releases)** を開き、いちばん新しい `MiliGames-vX.Y.Z.apk` をダウンロードします。
2. ファイルを開きます。Android にたずねられたら、ブラウザやファイルアプリに「不明なアプリのインストール」を許可してください。
3. 必要なら：ファイルの SHA-256 を、同じページにある `SHA256SUMS.txt` とくらべてください。

Android 7.0 以降が必要です。絵つきの手順はこちら：[使い方ガイド → インストール](docs/ja/user-guide.md#インストール)

## 安心して使える理由

| お約束 | ご自分で確かめる方法 |
|---|---|
| インターネットを使わず、追跡もしない | マニフェストで**権限を1つも宣言していません**（[AndroidManifest.xml](app/src/main/AndroidManifest.xml)）。`INTERNET` の権限がないと、Android はすべての通信をさえぎります。 |
| かくれたプログラムはない | 100 % オープンソースです。使っているのは AndroidX と Kotlin の公式ライブラリだけです（[libs.versions.toml](gradle/libs.versions.toml)）。広告や分析のための部品は入っていません。 |
| CI が作ったものが、そのまま届く | 変更のたびに GitHub Actions で組み立て、テスト、チェックを行い、APK は SHA-256 のチェックサムといっしょに公開されます。Google の「依存関係情報」のデータは入れていないので、APK の中身はすべて確かめられます。 |
| きちんと動く | 組み立てのたびに 1,600 以上の自動テストを行います：ルール、問題作り（どの問題も解けること）、コンピューターの相手、翻訳、自動保存、画面の操作（2本指の拡大、片手での拡大、画面の移動）。Lint の警告もエラーとしてあつかいます。 |
| 組み立ての道具も安全 | Gradle wrapper のチェックサムを固定し、CI で確かめています。Dependabot が依存ライブラリを最新に保ちます。 |

くわしくは：**[信頼・プライバシー・セキュリティ](docs/ja/trust.md)** · [SECURITY.md](SECURITY.md)

## 説明書

| 言語 | 使い方ガイド | 信頼とプライバシー | 技術的な設計 | 組み立てと参加のしかた |
|---|---|---|---|---|
| English | [user-guide](docs/en/user-guide.md) | [trust](docs/en/trust.md) | [technical](docs/en/technical.md) | [building](docs/en/building.md) |
| Português | [guia](docs/pt-BR/user-guide.md) | [confiança](docs/pt-BR/trust.md) | [técnico](docs/pt-BR/technical.md) | [compilar](docs/pt-BR/building.md) |
| Español | [guía](docs/es/user-guide.md) | [confianza](docs/es/trust.md) | [técnico](docs/es/technical.md) | [compilar](docs/es/building.md) |
| Français | [guide](docs/fr/user-guide.md) | [confiance](docs/fr/trust.md) | [technique](docs/fr/technical.md) | [compiler](docs/fr/building.md) |
| Italiano | [guida](docs/it/user-guide.md) | [fiducia](docs/it/trust.md) | [tecnico](docs/it/technical.md) | [building（英語）](docs/en/building.md) |
| Deutsch | [Anleitung](docs/de/user-guide.md) | [Vertrauen](docs/de/trust.md) | [Technik](docs/de/technical.md) | [building（英語）](docs/en/building.md) |
| Русский | [руководство](docs/ru/user-guide.md) | [доверие](docs/ru/trust.md) | [техническое](docs/ru/technical.md) | [building（英語）](docs/en/building.md) |
| 日本語 | [使い方ガイド](docs/ja/user-guide.md) | [信頼とプライバシー](docs/ja/trust.md) | [技術設計](docs/ja/technical.md) | [building（英語）](docs/en/building.md) |
| 中文 | [用户指南](docs/zh-CN/user-guide.md) | [信任与隐私](docs/zh-CN/trust.md) | [技术设计](docs/zh-CN/technical.md) | [构建与贡献](docs/zh-CN/building.md) |
| العربية | [دليل الاستخدام](docs/ar/user-guide.md) | [الثقة والخصوصية](docs/ar/trust.md) | [التصميم التقني](docs/ar/technical.md) | [building (EN)](docs/en/building.md) |

すべての一覧：[docs/README.md](docs/README.md)

## ソースコードからの組み立て

```bash
git clone https://github.com/fershibli/game-mega-app.git
cd game-mega-app
./gradlew testDebugUnitTest lintDebug assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

JDK 17 以降と Android SDK（API 37）が必要です。[docs/en/building.md](docs/en/building.md)（英語）をご覧ください。

## AIの助けを借りて作りました

このリポジトリにあるものはすべて、つまりプログラム、絵（カード、牌、盤、アイコンはすべてプログラムでえがいています）、そして10の言語で書かれたこの説明書は、管理者の指示のもと、**Anthropic** 社の AI アシスタント **Claude** の助けを借りて作りました。設計の考え方は [docs/ja/technical.md](docs/ja/technical.md)で説明しています。また、プログラムをただ信じてもらうのではなく確かめてもらえるように、テストを用意しています。

## ライセンス

[MIT](LICENSE) — 自由に使い、コピーし、変更し、共有できます。
