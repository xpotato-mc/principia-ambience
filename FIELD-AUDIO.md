# 葉擦れと流水

10 tick ごとに半径6ブロックを調べます。背景音は従来の leaves0 と stream0 を使い、プレイヤーを中心に鳴らします。方角ごとの音は各方向の最寄りの葉や流水で鳴らします。各方向に割り当てる音量は、その方向の重みが全体に占める割合の平方根に比例します。方向別の音量の二乗和は、基準音量の二乗に対して葉で最大約18%、水で最大36%です。ゲーム内の減衰や録音ごとの音量差で聴感は変わります。

NeoForge で Weather の風を受け取ると、風上から風下に向かって葉擦れの強弱が伝わります。流水は水位から勢いを、水平に連続した流水の列から幅を、縦に続く落水から落差を推定します。水源だけで構成された川や池は対象外です。枝のきしみと葉のざわめきは葉の位置で、水しぶきは落水の下端で、水滴は流水の位置で鳴ります。

## 追加録音

| 音 | Freesound の録音者と素材 | 使用箇所 |
|---|---|---|
| 葉擦れ | [teadrinker](https://freesound.org/people/teadrinker/sounds/403050/) | canopy0–7 |
| 流水 | [SamsterBirdies](https://freesound.org/people/SamsterBirdies/sounds/584269/) | brook0–7 |
| きしみ | [HMTSCCSound](https://freesound.org/people/HMTSCCSound/sounds/554651/) | creak0–1 |
| 葉のざわめき | [giddster](https://freesound.org/people/giddster/sounds/336652/) | rustle0–1 |
| 水しぶき | [qubodup](https://freesound.org/people/qubodup/sounds/210427/) | splash0 |
| 水滴 | [bolkmar](https://freesound.org/people/bolkmar/sounds/451126/) | drop0 |

6件は [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) で提供されています。配布元、HQ MP3、入力ファイルの SHA-256 は [field-sources.json](field-sources.json) に記載しています。各 MP3 を録音 ID に .mp3 を付けた名前で同じフォルダーに置き、NumPy、SciPy と FFmpeg がある環境で `python tools/build_sound_fields.py フォルダー名` を実行します。24 kHz モノラルに変換し、帯域と音量を調整します。方向別のループは異なる区間を切り出し、端を0.55秒重ねています。
