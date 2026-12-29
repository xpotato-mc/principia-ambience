# Principia: Ambience

[![License](https://img.shields.io/badge/License-All_Rights_Reserved-555)](LICENSE)
[![Minecraft Java 1.21.1](https://img.shields.io/badge/Minecraft_Java-1.21.1-477442)](#導入方法)
[![Fabric | NeoForge](https://img.shields.io/badge/Fabric_%7C_NeoForge-Java_21-45576b)](#導入方法)
[![0.1.0-rc.2](https://img.shields.io/badge/0.1.0--rc.2-プレリリース-946217)](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.1.0-rc.2)

明け方の桜の林ではメジロがさえずり、日が暮れると水辺でカエルが鳴きます。焚き火のそばでは、熾火の音に時折、薪の爆ぜる音が重なります。

Ambience は Minecraft Java 版の環境音と、松明や焚き火の炎・火の粉・煙の動きを変える MOD です。鳥や虫など49種の実録音を、バイオームや時刻、雨雪に合わせて再生します。

**[配布ファイルとリリースノート](https://github.com/xpotato-mc/principia-ambience/releases/tag/v0.1.0-rc.2)** · [野鳥4種を試聴する（MP3・48秒）](https://github.com/xpotato-mc/principia-ambience/releases/download/v0.1.0-rc.2/Ambience-RC1-Birds.mp3)

## 導入方法

Minecraft Java 1.21.1 と Java 21 を使用します。プレイする環境に合わせて **JAR を1本だけ** 選んでください。

| ローダー | ダウンロード | 必要なもの |
|---|---|---|
| Fabric | [Fabric 版 JAR](https://github.com/xpotato-mc/principia-ambience/releases/download/v0.1.0-rc.2/principia-ambience-fabric-1.21.1-0.1.0-rc.2.jar) | Fabric Loader 0.16.0 以上と Fabric API（または `fabric-resource-loader-v0`） |
| NeoForge | [NeoForge 版 JAR](https://github.com/xpotato-mc/principia-ambience/releases/download/v0.1.0-rc.2/principia-ambience-neoforge-1.21.1-0.1.0-rc.2.jar) | NeoForge 1.21.1 用。21.1.268 でビルドし、ゲーム起動は未確認 |

1. ゲームを終了し、使用するインスタンスの `mods` フォルダーから旧版の Ambience を外します。
2. 選んだ JAR をそのまま `mods` に置き、対応するローダーで起動します。
3. ワールドで焚き火を置き、火の粉と燃える音を確認します。近づいたり離れたりすると音量が変わります。

基本の環境音は Ambience 単体で使えます。鳥や虫を聞くときは、晴れた日の屋外で少し待ってみてください。短い鳴き声は、同じ音源が連続しないように再生します。

## 場所と時間で変わる音

| 場面 | 聞こえる音や見えるもの |
|---|---|
| 朝の川沿い | オオルリの声。流れる水に近づくと水音が重なります。 |
| 昼の石だらけの海岸 | イソヒヨドリやウミネコの声が聞こえます。 |
| 夜の湿地 | 水面の近くでカエルが鳴き、条件がそろうとホタルのような光が浮かびます。 |
| 雪のタイガ | セミの声は止まり、夜にはオオカミの遠吠えが聞こえることがあります。 |

短い鳴き声は同じ種の録音をひと巡りさせてから順番を変えます。近くにオオカミやキツネがいるときは、その種の環境音を休ませます。鳴き声やホタルの光で新しい Mob は出現しません。

## 音量と連携

ゲームのサウンド設定で、鳥・虫・葉擦れは「環境音」、火と流水は「ブロック」、雨と風は「天候」を調整します。種類ごとの停止方法は[再生と設定](GUIDE.md#再生と設定)にまとめています。

- **Principia Weather** を NeoForge で併用すると、季節・気温・湿度が鳴き声に反映されます。北風なら北から風音が聞こえ、煙や火の粉は南へ流れます。Weather がない場合はバニラの時刻と天候、地形を使います。
- **Strata** の対応バイオームにも鳴き声を割り当てています。登録された生き物が近くにいると、その種の環境音を抑えます。
- **Vesper** の風に連動する描画には、風の情報を受け取れるシェーダーが必要です。今回の配布物にシェーダーは含まれません。

## ライセンスとMODパックへの同梱

本体は [All Rights Reserved（MODパック同梱の例外あり）](LICENSE) です。公式版の利用と、自分で使うためのビルド・改変ができます。

他のMODと組み合わせて遊ぶパックには、未改変の公式JARを同梱できます。マニフェスト方式にも対応します。元のファイル名と音源クレジットを含むすべての権利表示を保ち、パックの説明欄か同梱クレジットに次の表記とリンクを載せてください。

> [Principia: Ambience by Xpotato1024](https://github.com/xpotato-mc/principia-ambience)

単体の転載、ミラー、改変版の配布、転載を主目的にしたパック、Ambience単体への課金は許可していません。出所を隠したり、作者がパックを公認しているように表示したりしないでください。

**録音には素材ごとの条件が適用されます。** [生物音142本の索引](AUDIO-CREDITS.csv)で、ファイル名から録音者、出典、ライセンスの版、加工内容を確認できます。CC BY・CC BY-SA の加工音には元の録音と同じ版の条件を適用し、CC0・パブリックドメインの表示も維持しています。本体の配布制限で録音の利用条件を狭めることはありません。

[生息地・連携・ビルド手順](GUIDE.md) · [検証記録](TESTS.md) · [録音の作者・加工内容・ライセンス](INSECT-CREDITS.txt)
