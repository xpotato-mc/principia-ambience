# 焚き火の音源と再制作

連続音と、薪が爆ぜたときの単発音を別々に録音した素材から作成しました。両方とも配布元の表示は [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) です。録音の利用条件については各リンク先を参照してください。

| 配布ファイル | 録音者・原題・出典 | 使用した部分 |
|---|---|---|
| `embers0.ogg` | aerror, [campfire.wav](https://freesound.org/people/aerror/sounds/350757/) | 0.5～38.5秒を使い、両端を1秒重ねた37秒のループ |
| `snap0.ogg` ～ `snap2.ogg` | arseniiv, [2018 07 campfire.flac](https://freesound.org/people/arseniiv/sounds/459703/) | 3.19、16.11、22.89秒付近の破裂をそれぞれ0.28秒切り出し |

配布元が公開する高音質プレビュー（MP3）を使用しました。原題のWAVやFLACとは異なるファイルです。ゲーム内ではすべて32 kHz、モノラル、Ogg Vorbisです。

## 加工工程

1. 最初の録音のうち、過大なピークのある9か所を同じ録音の短い区間で置き換えます。各編集点にクロスフェードをかけます。
2. 低い振動と超高域を減らし、650 Hz付近を境に低い燃焼音と細かな破裂音に分けます。別々に音量の変化を整え、元のタイミングで足し合わせます。実録音の帯域分割なので、個々の現象を完全には分離できません。
3. 両端を等電力でつなぎ、静かな位置をループ境界にします。別録音の単発音は帯域を整え、両端をフェードします。これら3本はゲーム側で重ねます。

## 再制作

リポジトリのルートで実行します。Python、NumPy、SciPy、libvorbis対応のFFmpegが必要です。制作時はNumPy 2.3.5、SciPy 1.17.0、FFmpeg 7.1.6を使用しました。再制作すると上記4本を上書きします。入力ファイルは処理前にSHA-256で照合します。

```sh
mkdir -p originals
curl --fail --location https://cdn.freesound.org/previews/350/350757_2472895-hq.mp3 --output originals/350757.mp3
curl --fail --location https://cdn.freesound.org/previews/459/459703_1951924-hq.mp3 --output originals/459703.mp3
python tools/build_fire_audio.py
python qa/check_fire_audio.py
python qa/check_fire_tones.py
```

`fire-review/` に単独試聴用のWAVと合成例が生成されます。`originals/` と `fire-review/` は制作作業用で、ゲームへの導入は不要です。

| Ambience-Fire-Stems.wav の再生位置 | 内容 |
|---|---|
| 0～5秒 | 低域 |
| 6～11秒 | 高域 |
| 12～17秒 | ループ音 |
| 18～21秒 | 破裂音3種 |
| 22～32秒 | 合成例 |

`Ambience-Fire-Mix.wav` は37秒のループに試聴用の固定時刻で6回、単発音を重ねたものです。実際の発生間隔、ゲーム内の距離減衰、周囲の反響は再現していません。

## 検査結果

Oggの復号後に連続音の10 msごとの実効値を測定すると、−37.51～−22.55 dBFSでした。ループ境界の隣接サンプル差はフルスケールを1として0.000231でした。単発音3種と開始位置5か所の組合せは全15件で既存の音量検査に合格しました。

1秒ごとにハン窓を掛けて周波数分析し、各周波数の振幅レベルと周囲31点の中央値の差を測定します。37区間の差の中央値を周波数ごとに求め、100～11,000 Hzで最大の値を調べます。旧版0.2.0では18.70 dB（1,600 Hz）、今回の素材では3.01 dB（7,285 Hz）でした。9 dBはこの素材向けの回帰検査のしきい値です。この測定では短い摩擦音や聴感上の違和感までは判定できません。
