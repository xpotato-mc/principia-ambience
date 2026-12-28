# Principia: Ambience 0.1.0-dev.7

Minecraft Java 1.21.1 / Java 21。クライアントの mods に対応する JAR を一つだけ置き、前版を外す。Fabric は Fabric API か fabric-resource-loader-v0 が必要。NeoForge は 21.1.268 でビルドした。通常の環境音は単体で動作する。Weather 連携の導入条件は下記参照。

## Vesper との連携

1. 通常の環境音のみなら Ambience を導入する。Strata、Weather、Core、Vesper は任意。
2. 気象に連動させる場合は NeoForge 版で下記の Weather 構成を揃える。Weather が必要とする Core に Material Lib のコードが含まれるため、Material Lib の単体 JAR は不要。
3. 描画にも反映する場合はクライアントに対応する Iris と Sodium を入れる。同梱の shaderpacks/Vesper-Ambience-dev6.zip は展開せず shaderpacks に置き、Iris で選択する。Vesper 0.3.0 をもとにした試験版で、通常版 0.3.0 には風を受ける処理がない。シェーダーのソースとライセンスはその ZIP 内にある。

Weather から届くプレイヤー位置の水平風を、草木とその影、水面と水たまり、雲と雲影、雨雪の傾きに反映する。上空と地表の風の違いは未実装。描画設定で無効な効果を強制的に有効にはしない。雲と波の移動量は毎フレーム積算し、風が反転しても位置を保つ。連携中の無風では雲の移動が止まる。受信前は Vesper 本来の動きで、通信途絶時には雲の現在位置を保って通常速度に戻る。

Iris の内部 API を使うため、試験した 1.8.8 以外の互換性は未確認。起動引数 `-Dambience.disable.vesper=true` で風の描画連携のみを停止できる。

## 風向の読み方と導入

- NeoForge のシングルプレイでは Ambience、Principia Weather、Principia Coreを同じ環境に入れる。
- NeoForge のマルチプレイではサーバー側に Weather とその依存先、Ambience を導入する。風を受信するクライアントにも Ambience が必要。接続時に対応を確認できたプレイヤーにだけ送る。
- 現行の Weather は NeoForge 専用。Fabric 版では虫の鳴き分けと通常の環境音を利用できる。Weather の風を受け取れない場合、独自の地域風は生成しない。

Weather の計器は風が来る方角を表示する。北風なら北から風音が聞こえ、火の粉・煙や空中の粒は南へ流れる。風が強いほど葉擦れも大きくなる。屋外・屋内は簡易判定で、風上の壁や谷に沿う局地風、風で木全体がしなる表現は対象外。

サーバーの PlayerTickEvent.Post で10 tick ごとにプレイヤーの位置を WeatherMod.sample に渡す。気圧場の勾配から求めた風を Weather が返す。東向き・南向きの速度を m/s 単位の float 2個で送る。本文8バイトで、シードと気圧場全体の送信は不要。0.1 m/s 未満を無風とし、受信が60 tick を超えて止まったら滑らかに減衰する。風向は水平ベクトルのまま補間する。

## 季節・寒さと虫の声

NeoForge の WeatherMod.calendar から 1 秒ごとに年内の日を取得し、対応するクライアントに風とは別の 1 バイトの本文で送る。暦は Weather 導入後の夜明けが基準で、1季24日、1年96日。バイオームと時刻の表から選んだ種を次の期間に限定する。これはゲーム向けの仮設定で、熱帯も同じ暦で扱う。

| 種 | 年内の日（両端を含む） |
|---|---|
| アブラゼミ・ヒグラシ・Cicada orni | 25～48 |
| スズムシ | 41～72 |
| Gryllus pennsylvanicus | 25～72 |
| Tettigonia cantans | 17～56 |

暦がない場合と100 tickの受信途絶後は季節で制限しない。全構成で、バニラの標高を考慮した降雪温度判定か、足元とその下の雪・雪ブロック・粉雪で虫を抑える。音源候補の水平位置もプレイヤーと同じ高さで確認する。斜面の実際の地表までは探索しない。雪のブロックは人工物でも判定対象になる。

## 虫の位置

6種それぞれに近くと遠くの2音源を割り当てた。1回の鳴き声は5～12秒、休止は3～7.5秒。2本目は約2～5秒遅れて始まる。音源の位置は鳴いている間固定し、移動で離れたら次の音源に切り替える。草むらの虫は足元の高さ、セミは2～4ブロック高い位置に置く。実際の樹木や個体を追跡する機能はない。

ヒグラシ、スズムシ、Tettigonia cantans、Cicada orni は別録音を追加した。アブラゼミと Gryllus pennsylvanicus は1本の別区間を利用した。実際に別個体の声かどうかは確認できない。

## 生息地と時間

バニラ64種は minecraft.csv、Strata 10種は strata.csv に分けた。生物地理や季節を厳密に再現する設定ではなく、ゲーム内の景観をもとにした選曲。両表の列はバイオームID、昼（0～10999）、夕（11000～13499）、夜（13500～22499）、明け方（22500～23999）の順。時刻は1日24000 tick。ハイフンは虫の声を流さない時間帯。バニラ24種、Strata 6種に鳴き声を割り当てた。表はビルド時に JAR に格納する。

| ID | 実録音の種 | 主な場面 |
|---|---|---|
| abura | アブラゼミ / Graptopsaltria nigrofuscata | 森の昼 |
| higurashi | ヒグラシ / Tanna japonensis | 森の朝夕 |
| bell | スズムシ / Meloimorpha japonica | 森の夜、湿地の夕方から夜 |
| bush | Tettigonia cantans | 平原の昼、竹林の夜 |
| ash | Cicada orni | サバンナの昼 |
| field | Gryllus pennsylvanicus | 平原の夜 |

音源の作者、配布元、加工内容とライセンスは INSECT-CREDITS.txt に記載。再配布時も各素材の条件を守る。虫の声は録音ごとに低域の雑音を抑え、鳴き声の高さを維持してつないだ。収録地の背景音も一部残る。

## 再生と設定

10 tick ごとに現在地のバイオームを確認し、同じ候補が3回続いたら鳴き始める。対象外になったら次の判定でフェードを始める。雨天時と屋内では虫の声を抑える。屋外の判定は頭上と東西南北2ブロック先の空の見え方から推定する。屋根の縁や密な樹冠の下では判定に限界がある。小さな屋外の背景音は虫の休止中も維持し、葉擦れや水音は範囲外に出ても約1.5秒待ってフェードする。焚き火と流水はブロック、雨は天候、葉と虫は環境音のスライダーに従う。

Strata は受信した strata 名前空間のバイオームIDとの完全一致で自動連携する。Strata 独自のクラスには依存しない。未知のIDには虫を割り当てない。JVM 引数で個別に停止できる。

- `-Dambience.disable.strata=true` で Strata の割り当てを無効にする。
- `-Dambience.disable.insects=true` で全種を、`-Dambience.disable.bell=true` でスズムシのみを止める。
- `-Dambience.disable.still=true` で屋外の背景音を止める。同様に leaves、stream、rain も指定できる。
- `-Dambience.disableFire=true` で火の粒子と音の置換を止める。Weather の焚き火煙への作用は独立。
- `-Dambience.disable.wind=true` で風音のみ、`-Dambience.disable.drift=true` で浮遊粒子のみを止める。
- `-Dambience.trace=true` で切り替えと再生のログを出す。

## ビルド

Python 3.10 以上と JDK 21 を使用。LIBS に Minecraft 1.21.1 依存 JAR、Iris 1.8.8 と Sponge Mixin 0.8.7 のクラスパスを設定し、NeoForge 用には FML loader 4.0.45、bus 8.0.5 と mergetool 2.0.0 api を追加する。FABRIC_JAR に Fabric Loader 0.16.14 の client-intermediary.jar、NEOFORGE_JAR に ModDevGradle の neoforge-21.1.268-merged.jar を指定する。python build.py で両版を作成し、python check.py で検証する。中間名変換表は1.21.1の本ソース専用。

加工済み音源は同梱。再加工時のみ NumPy、SciPy、FFmpeg と libvorbis が必要。prepare_field_audio.py は出典一覧と同名の元録音を空白をアンダースコアに置き換えて wildlife/ に配置してから実行する。次に prepare_pairs.py で追加録音と風音を作成する。sounds.py は雨と流水用。焚き火は dev.3 の素材を維持した。

**qa は使い捨ての試験ワールド専用。** 時刻・天候・バイオーム・ゲームルールを書き換える。通常のワールドには絶対に入れない。
