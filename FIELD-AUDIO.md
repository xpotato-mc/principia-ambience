# 葉擦れ・流水・雨音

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

## 雨音

[SamsterBirdies の Rain on grass and leaves](https://freesound.org/people/SamsterBirdies/sounds/584268/)（CC0 1.0）の [HQ MP3](https://cdn.freesound.org/previews/584/584268_5487341-hq.mp3) を使います。再生成は `python tools/build_rain.py 584268.mp3` を実行します。rain0 は離れた2区間を重ね、近くで弾ける雨粒を抑えた持続音です。patter0 はさらに別の区間から、草木を打つ雨の強弱を残しています。

水面には [Mjeno の Rain on pond](https://freesound.org/people/Mjeno/sounds/399281/)（CC0 1.0）の [HQ MP3](https://cdn.freesound.org/previews/399/399281_3958938-hq.mp3) を使用します。再生成時には 399281.mp3 を 584268.mp3 と同じ場所に置きます。岸辺では距離で重み付けした水面の割合に応じて、陸地と水面の音が混ざります。

3本とも44.1 kHzのステレオで収録区間の左右の違いを残します。大きな水滴の音には左右共通の音量補正をかけています。端を3秒重ねた後の長さは持続音45秒、草木59秒、水面31秒です。
