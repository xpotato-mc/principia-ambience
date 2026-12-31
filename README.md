# Principia: Ambience

### [0.2.2-dev.1（開発版）](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.2.2-dev.1)

Weather 連携時は風速 0.5 m/s 以下で葉擦れが止まります。そよ風では小さく、強い風が吹くと枝のきしみも聞こえます。雨が葉に当たる音は独立しています。

### [0.2.1（正式版）](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.2.1)

風速3 m/s以下では、通常の風音と雨域接近時の風音が止まります。「設定 → Ambience → 音響」で風音の音量を10%刻みで調整できます。初期値は50%です。屋外で常に聞こえる環境音も小さくしました。

### 0.2.1-dev.6（開発版）

水辺のホタルは自ら光り、[Vesper Shaders 0.3.6](https://github.com/xpotato-mc/vesper-shaders/releases/tag/v0.3.6) の水面に映ります。水面描画を有効にしてください。光は描画専用で、ブロックの明るさやモブの湧きには影響しません。

雨の持続音、草木に当たる音、水面を打つ音をステレオの実録音から作り直しました。木陰や水中での切り替えは dev.5 と同じです。狼煙は上空や遠くからも見やすいように濃くしました。

焚き火は近い順に最大8か所から同時に鳴ります。雨が焚き火に当たると、黒い粒の代わりに小さな水しぶきが出ます。

[雨音](FIELD-AUDIO.md)は地面・樹冠・水面までの距離に応じて変化します。上空では雨粒の打音が消え、カメラが水中に入ると雨音が止まります。水面には池に降る雨の録音を使います。狼煙と通常の煙は風下にまとまって流れます。

[葉擦れと流水](FIELD-AUDIO.md)は両耳に届く背景音、最大8方向の連続音、枝のきしみや水しぶきの単発音を重ねます。木材の側面に火が付くと、その面に沿って立体炎が立ち上がります。

「設定 → Ambience」で立体炎・通常の煙・狼煙・火の粉を個別に切り替えられます。焚き火の[実録音](FIRE-AUDIO.md)は低音を抑えました。以前の音は「音響 → 低音を抑える」をオフにすると選べます。[描画・音響の詳細](FIRE.md)と[開発版の配布ページ](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.2.1-dev.6)を参照してください。下記は安定版の案内です。

### NeoForge 0.2.1

[NeoForge 版](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.2.1) はクライアント専用。気象連携には両側に Weather 0.1.6、Core 0.1.13、Material Lib 0.2.0 を入れる。鎖とランタンの描画には Iris と Vesper 0.3.6 を併用する。Fabric 版にはこの連携は含まれない。


[![License](https://img.shields.io/badge/License-All_Rights_Reserved-555)](LICENSE)
[![Minecraft Java 1.21.1](https://img.shields.io/badge/Minecraft_Java-1.21.1-477442)](#導入方法)
[![Fabric | NeoForge](https://img.shields.io/badge/Fabric_%7C_NeoForge-Java_21-45576b)](#導入方法)
[![0.2.1](https://img.shields.io/badge/0.2.1-Release-946217)](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.2.1)

明け方の桜の林ではメジロがさえずり、日が暮れると水辺でカエルが鳴きます。焚き火のそばでは、熾火の音に時折、薪の爆ぜる音が重なります。

Ambience は Minecraft Java 版の環境音と、松明や焚き火の炎・火の粉・煙の動きを変える MOD です。鳥や虫など49種の実録音を、バイオームや時刻、雨雪に合わせて再生します。

**[配布ファイルとリリースノート](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.2.1)** · [野鳥4種を試聴する（MP3・48秒）](https://github.com/xpotato-mc/principia-ambience/releases/download/v0.1.0-rc.2/Ambience-RC1-Birds.mp3)

[0.2.1 の描画距離、立体的な炎と煙、音量設定](FIRE.md)

開発版ではタイトル画面やポーズメニューの **設定 → Ambience** から描画距離を変更できます。Fabric では Mod Menu の歯車からも開けます。

## 焚き火と松明

| 焚き火のそばで | 森の小道で |
|---|---|
| ![薪の上に立つ炎と、木の枝まで上がる煙](docs/images/campfire.jpg) | ![トウヒの林で柵の上に灯る松明の炎](docs/images/torch.jpg) |
| 炎の上に火の粉と煙が立ちのぼります。熾火の音に、ときどき[薪の爆ぜる音](assets/ambience/sounds/snap0.ogg)が重なります。 | 松明の先で小さな炎が揺れます。近づくと、[芯が燃える音](assets/ambience/sounds/wick0.ogg)が聞こえます。 |

## 導入方法

Minecraft Java 1.21.1 と Java 21 を使用します。プレイする環境に合わせて **JAR を1本だけ** 選んでください。

| ローダー | ダウンロード | 必要なもの |
|---|---|---|
| Fabric | [Fabric 版 JAR](https://github.com/xpotato-mc/principia-ambience/releases/download/v0.2.1/principia-ambience-fabric-1.21.1-0.2.1.jar) | Fabric Loader 0.16.0 以上と Fabric API（または `fabric-resource-loader-v0`） |
| NeoForge | [NeoForge 版 JAR](https://github.com/xpotato-mc/principia-ambience/releases/download/v0.2.1/principia-ambience-neoforge-1.21.1-0.2.1.jar) | NeoForge 1.21.1 用。21.1.268 でワールドへの参加を確認 |

1. ゲームを終了し、使用するインスタンスの `mods` フォルダーから旧版の Ambience を外します。
2. 選んだ JAR をそのまま `mods` に置き、対応するローダーで起動します。
3. ワールドで焚き火を置き、火の粉と燃える音を確認します。近づいたり離れたりすると音量が変わります。

基本の環境音は Ambience 単体で使えます。鳥や虫を聞くときは、晴れた日の屋外で少し待ってみてください。短い鳴き声は、同じ音源が連続しないように再生します。

## 野鳥の声と、聞こえる景色

[野鳥4種を続けて聴く（MP3・48秒）](https://github.com/xpotato-mc/principia-ambience/releases/download/v0.1.0-rc.2/Ambience-RC1-Birds.mp3) の順に、ゲーム内でそれぞれの声を聞ける場所と時間帯を紹介します。秒数は試聴音源の再生位置です。写真の下の鳥名からは、個別の音源（OGG）を開けます。

| 明け方の川沿い | 朝のシラカバ林 |
|---|---|
| ![朝の光が差し始めた森の間を流れる川](docs/images/river.jpg) | ![シラカバの白い幹に囲まれた花の咲く林床](docs/images/birch-forest.jpg) |
| **0秒〜　[オオルリ](assets/ambience/sounds/oruri0.ogg)** | **12秒〜　[キビタキ](assets/ambience/sounds/kibitaki0.ogg)** |
| **昼の石だらけの海岸** | **午後のヒマワリ平原** |
| ![岩場の先に海が広がる石の海岸](docs/images/stony-shore.jpg) | ![木の柵に沿ってヒマワリが咲く草原](docs/images/sunflower-plains.jpg) |
| **24秒〜　[イソヒヨドリ](assets/ambience/sounds/isohiyo0.ogg)** | **36秒〜　[モズ](assets/ambience/sounds/mozu0.ogg)** |

川沿いでは流れる水に近づくと水音が重なり、海岸ではウミネコの声も聞こえます。雪のタイガではセミは鳴かず、夜にはオオカミの遠吠えが聞こえることがあります。

## 湿地の桟橋で聞き比べる

| 晴れた夜 | 雨の昼 |
|---|---|
| ![月明かりの下、ランタンの間から見た湿地の水面](docs/images/swamp.jpg) | ![同じ桟橋から見た雨の降り注ぐ湿地](docs/images/rain.jpg) |
| [スズムシの声](assets/ambience/sounds/bell0.ogg)やカエルの声が聞こえます。条件がそろうと、水辺にホタルのような光が浮かびます。 | 屋根のない桟橋では、鳥や虫の声が控えめになり、[雨音](assets/ambience/sounds/rain0.ogg)が前に出ます。 |

> 写真は Minecraft Java 1.21.1 と Ambience 0.1.0-rc.2（Fabric）で撮影しました。撮影用ワールドで地形、バイオーム、時刻、天候を設定し、シェーダーは使用していません。

短い鳴き声は同じ種の録音をひと巡りさせてから順番を変えます。近くにオオカミやキツネがいるときは、その種の環境音を休ませます。鳴き声やホタルの光で新しい Mob は出現しません。

## 音量と連携

ゲームのサウンド設定で、鳥・虫・葉擦れは「環境音」、火と流水は「ブロック」、雨と風は「天候」を調整します。種類ごとの停止方法は[再生と設定](GUIDE.md#再生と設定)にまとめています。

- **Principia Weather** を NeoForge で併用すると、季節・気温・湿度が鳴き声に反映されます。北風なら北から風音が聞こえ、煙や火の粉は南へ流れます。Weather がない場合はバニラの時刻と天候、地形を使います。
- **Strata** の対応バイオームにも鳴き声を割り当てています。登録された生き物が近くにいると、その種の環境音を抑えます。
- **Vesper** で陽炎を表示するには、[開発版の連携手順](FIRE.md) に従ってください。Vesper 本体は別途入手してください。

## ライセンスとMODパックへの同梱

本体は [All Rights Reserved（MODパック同梱の例外あり）](LICENSE) です。公式版の利用と、自分で使うためのビルド・改変ができます。

他のMODと組み合わせて遊ぶパックには、未改変の公式JARを同梱できます。マニフェスト方式にも対応します。元のファイル名と音源クレジットを含むすべての権利表示を保ち、パックの説明欄か同梱クレジットに次の表記とリンクを載せてください。

> [Principia: Ambience by Xpotato1024](https://github.com/xpotato-mc/principia-ambience)

単体の転載、ミラー、改変版の配布、転載を主目的にしたパック、Ambience単体への課金は許可していません。出所を隠したり、作者がパックを公認しているように表示したりしないでください。

**録音には素材ごとの条件が適用されます。** [生物音142本の索引](AUDIO-CREDITS.csv)で、ファイル名から録音者、出典、ライセンスの版、加工内容を確認できます。CC BY・CC BY-SA の加工音には元の録音と同じ版の条件を適用し、CC0・パブリックドメインの表示も維持しています。本体の配布制限で録音の利用条件を狭めることはありません。

[生息地・連携・ビルド手順](GUIDE.md) · [検証記録](TESTS.md) · [録音の作者・加工内容・ライセンス](INSECT-CREDITS.txt)

## 配布用JARの検査

[命名規則と公開前の検査手順](JAR-NAMING.md)を参照してください。
