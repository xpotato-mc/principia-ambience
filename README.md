# Principia: Ambience 0.1.0-dev.1

Minecraft Java 1.21.1 / Java 21 のクライアント用試作。mods に環境と一致する JAR だけを入れる。Fabric では Fabric API または fabric-resource-loader-v0 が必要。NeoForge 版は 21.1.268 でコンパイルのみ。サーバー、Principia Core、Vesper は不要。JVM 引数 `-Dambience.disableFire=true` で処理をバニラに戻せる。

## 演出の担当範囲

設置した松明、壁付け松明、点火中の焚き火と各魂版だけが対象。既存の animateTick を置き換え、松明の煙と炎の揺れ、焚き火の火の粉と音を処理する。焚き火本体の炎テクスチャ、調理と信号の煙、光量、当たり判定は維持する。魂の炎は青い粒子と低い音程。手持ちの松明は対象外。ほかの MOD が同じ animateTick を変更する場合は競合の可能性がある。

音はブロック音量に従い、字幕は日英に対応。合成した単発音を確率的に鳴らす。1 tick の新規再生を3件までに抑えたが、密集時の聴感と負荷は未評価。音が重なることや途切れることがある。今後は近距離の連続燃焼音、炎の形状、周囲の照明の明滅を別々に評価する。各 Principia MOD の固有音は各 MOD が管理する。

## 再ビルド

Python 3.10 以上と JDK 21 を使う。環境変数 LIBS に Minecraft 1.21.1 の依存 JAR と Sponge Mixin 0.8.7 のクラスパスを設定。FABRIC_JAR に Fabric Loader 0.16.14 が生成した client-intermediary.jar、NEOFORGE_JAR に ModDevGradle の neoforge-21.1.268-merged.jar を指定する。python build.py fabric または python build.py neoforge で作成する。Fabric 変換表はこの版とこのソースに限定される。API を増やす際は変換表も更新する。

OGG は同梱済み。再生成時のみ NumPy、SciPy、FFmpeg と libvorbis が必要。python sounds.py で生成する。ゲーム本体や他社のサウンドは収録していない。

## 試験記録

Fabric Loader 0.16.14 で専用のフラットワールドに6種類を配置。Sodium 同梱の fabric-resource-loader-v0 1.3.1 で音声リソースの読込、対象3クラスへの Mixin 適用、OpenAL の波形出力を確認。試験用アセット索引は空で、標準効果音や音楽とのバランスは未評価。オフライン試験で認証鍵とウィンドウアイコンの取得エラーあり。通常のゲーム環境での聴感、RTX 描画、NeoForge 起動は未確認。

同梱の qa は専用の空の試験ワールド用データパック。プレイヤーの足元と周囲を上書きするため、通常ワールドには入れない。
