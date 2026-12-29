# Ambience 0.2.0-dev.1 の炎と音量

Minecraft Java 1.21.1、Java 21 用の開発版です。旧版を外し、Fabric 版か NeoForge 版のどちらか一方だけを `mods` に入れてください。Fabric では Fabric API または fabric-resource-loader-v0 も必要です。

## 炎の描画

通常と魂の焚き火、松明、壁掛け松明、火ブロック、点火中のかまどが対象です。焚き火には自動生成した32コマのアニメーションを使い、近くでは最大7枚の炎を重ねます。炎の根元は動かず、先端ほど大きく曲がります。かまどの炎は開口部に沿って動きます。光源レベル、湧き条件、調理時間は変わりません。

屋外では Weather の風で炎が傾きます。Weather がない場合も揺れます。プレイヤーの周囲10ブロックを5回に分けて調べ、追加描画は最大96か所です。カメラから5ブロックを超えると炎の分割数を減らし、8～10ブロックで追加描画を消します。リソースパックが焚き火の画像を上書きすると見た目は変わります。

- `-Dambience.disableFlames=true` で立体的な炎の追加描画を停止します。焚き火のアニメーション画像は残ります。
- `-Dambience.disableFire=true` で追加描画、火の粒子と音の置き換えを停止します。焚き火の画像と Weather の煙への作用は独立しています。

## 音の調整

燃焼音は37秒のループです。録音中でパチッと鳴る直前に音量が落ちる部分を同じ録音の安定した区間でつなぎ、低域を抑えました。薪の爆ぜる音は火の粉と同じタイミングで別に再生します。燃焼音は3～9ブロックで徐々に弱まり、範囲外に出てから約1秒は再生位置を保持します。

必要に応じて JVM 引数で各倍率を0から1の範囲で調整できます。たとえば `-Dambience.gain.steps=0.65` でプレイヤーの足音を少し大きくできます。

| 引数の末尾 | 初期値 | 対象 |
|---|---:|---|
| steps | 0.42 | バニラのプレイヤーの足音 |
| wood | 0.52 | バニラの木材の設置・破壊など |
| leaves | 0.38 | Ambience の葉擦れ |
| fire | 0.34 | 燃焼音、松明の音、薪の爆ぜる音 |
| snap | 0.58 | 火の倍率に加えて、薪の爆ぜる音だけに掛ける倍率 |

## Vesper 連携の試験

追加の光と熱による揺らぎには、[Vesper の対象ソース](https://github.com/xpotato-mc/vesper-shaders/tree/053817523863fd2071a0b879cfc4f2d100f77f18/shaderpacks/Vesper) に [Vesper-fire.patch](Vesper-fire.patch) を適用したシェーダーを使用します。Vesper のリポジトリのルートで `git apply --directory=shaderpacks/Vesper /path/to/Vesper-fire.patch` を実行してください。以前の風連携パッチは不要です。

Iris に渡す焚き火は一度に1か所です。通常は最寄りの火を選び、薪が爆ぜた瞬間はその火を優先します。Vesper の光源グリッドと遮蔽判定を通った光を変調し、炎の上の空気をわずかに揺らします。周囲の増光には Vesper のローカルシャドウとカスタム画像のサポートが必要です。`-Dambience.disable.vesper=true` で連携を停止できます。

## 検査

- `python qa/check_fire_audio.py` で10ミリ秒ごとの音量とループの継ぎ目、3種類の破裂音を5か所に重ねたときの音量差を確認します。ffmpeg が必要です。
- `javac -d build/check src/FlameMotion.java src/Mix.java qa/FlameCheck.java` の後に `java -cp build/check net.xpotato.ambience.FlameCheck` で動き、距離による減衰と音量の適用範囲を確認できます。
