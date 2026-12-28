# Principia: Ambience 0.1.0-dev.2

Minecraft Java 1.21.1 / Java 21 のクライアント用試作。mods に使用中のローダーに対応する JAR を一つだけ入れ、旧版は外す。Fabric では Fabric API または fabric-resource-loader-v0 が必要。NeoForge は 21.1.268 でコンパイルのみ。サーバー側への導入、ほかの Principia MOD、Vesper は不要。

## 音の聞こえ方

| 音 | 条件 | Minecraft の音量設定 |
|---|---|---|
| 焚き火 | 点火した通常・魂の焚き火。薪が爆ぜると火の粉が舞う | ブロック |
| 松明 | 設置型・壁掛けとそれぞれの魂版。近くで小さく鳴る | ブロック |
| 流水 | 水源を除く水ブロック。滝を含む | ブロック |
| 葉擦れ | 空に面した葉ブロック | 環境音 |
| 虫の声 | 夜間（13000～22999 tick）、空が見え、バイオームの基準気温が0.25を超え、現在地に雨が降っていない時 | 環境音 |
| 雨 | プレイヤー位置に雨が降っている時。屋根越しの雨はバニラに任せる | 天候 |

火と葉と流水は半径6ブロック（下方向は5まで）で最寄りの対象に音源を置く。10 tick ごとに確認し、位置と音量を滑らかに変える。同じ種類の連続音は同時に1本まで。雨と虫はプレイヤーを中心に鳴る。降雨時は他の連続音を73%に下げる。火の爆ぜ音と松明の音はそれぞれ全体で発音間隔を制限する。バニラの流水音と屋外の降雨音は対応する環境音の再生中に抑制する。判定はイベント単位なので、別の MOD が同じ音を使う場合にも影響しうる。

音源は合成したモノラルの Ogg Vorbis。連続音は種類ごとに29～43秒のループ。風向や遮音、洞窟の反響、壁に映る光の揺れは未実装。焚き火の調理と信号の煙、ブロックの光量は維持する。

## 切り替え

JVM 引数に `-Dambience.disableFire=true` を加えると火の演出をバニラに戻せる。個別の連続音を切る場合は `-Dambience.disable.insects=true` の末尾の項目名を insects、leaves、stream、rain、embers から選ぶ。embers のみを切っても火の粉と爆ぜ音は残る。各引数は再起動で反映する。

## 開発と検証

Python 3.10 以上と JDK 21 を使う。LIBS に Minecraft 1.21.1 の依存 JAR と Sponge Mixin 0.8.7 のクラスパスを設定。FABRIC_JAR に Fabric Loader 0.16.14 が生成した client-intermediary.jar、NEOFORGE_JAR に ModDevGradle の neoforge-21.1.268-merged.jar を指定する。python build.py fabric または python build.py neoforge を実行する。Fabric 用変換表はこの版とソース専用。音源の再生成には NumPy、SciPy、FFmpeg、libvorbis を用意し python sounds.py を実行する。

**qa は使い捨ての試験ワールド専用。** 周辺のブロック、天気、時刻とゲームルールを書き換えるため、普段のワールドには絶対に入れない。空の平原フラットワールドで焚き火1台、20台、夜の葉と流水、雨、撤去の順に切り替える。JVM 引数 `-Dambience.trace=true` で開始とフェードのログを記録する。
