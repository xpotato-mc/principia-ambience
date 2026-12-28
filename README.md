# Principia: Ambience 0.1.0-dev.4

Minecraft Java 1.21.1 / Java 21。クライアントの mods に対応する JAR を一つだけ置き、前版を外す。Fabric は Fabric API か fabric-resource-loader-v0 が必要。NeoForge は 21.1.268 でビルドした。サーバーへの導入、Vesper、Principia Core、Strata は不要。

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

10 tick ごとに現在地のバイオームを確認し、同じ候補が3回続いたら切り替える。雨天時と屋内では虫の声を抑える。屋外の判定は頭上と東西南北2ブロック先の空の見え方から推定する。屋根の縁や密な樹冠の下では判定に限界がある。小さな屋外の背景音は虫の休止中も維持し、葉擦れや水音は範囲外に出ても約1.5秒待ってフェードする。焚き火と流水はブロック、雨は天候、葉と虫は環境音のスライダーに従う。

Strata は受信した strata 名前空間のバイオームIDとの完全一致で自動連携する。Strata 独自のクラスには依存しない。未知のIDには虫を割り当てない。JVM 引数で個別に停止できる。

- `-Dambience.disable.strata=true` で Strata の割り当てを無効にする。
- `-Dambience.disable.insects=true` で全種を、`-Dambience.disable.bell=true` でスズムシのみを止める。
- `-Dambience.disable.still=true` で屋外の背景音を止める。同様に leaves、stream、rain も指定できる。
- `-Dambience.disableFire=true` で火の演出をバニラに戻す。
- `-Dambience.trace=true` で切り替えと再生のログを出す。

## ビルド

Python 3.10 以上と JDK 21 を使用。LIBS に Minecraft 1.21.1 依存 JAR と Sponge Mixin 0.8.7 のクラスパスを設定し、FABRIC_JAR に Fabric Loader 0.16.14 の client-intermediary.jar、NEOFORGE_JAR に ModDevGradle の neoforge-21.1.268-merged.jar を指定する。python build.py で両版を作成し、python check.py で検証する。中間名変換表は1.21.1の本ソース専用。

加工済み音源は同梱。再加工時のみ NumPy、SciPy、FFmpeg と libvorbis が必要。prepare_field_audio.py は出典一覧と同名の元録音を空白をアンダースコアに置き換えて wildlife/ に配置してから実行する。sounds.py は雨と流水用。焚き火は dev.3 の素材を維持した。

**qa は使い捨ての試験ワールド専用。** 時刻・天候・バイオーム・ゲームルールを書き換える。通常のワールドには絶対に入れない。
