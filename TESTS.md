# dev.5 試験記録

## 実施済み

- Java 21、Minecraft 1.21.1。Fabric、NeoForge でビルドし全24本の OGG と日英字幕、ライセンス、74バイオームの設定を check.py で確認。
- Fabric では配布用 JAR を読み込み、平原、森、サバンナなどの昼夜を切り替えた。6種すべてについて異なる座標で近距離と遠距離の再生を確認。Weather 未接続時に風音は開始しなかった。
- Weather e88da6e と Core の Atmosphere をコンパイルし、WeatherLink が連携先の3メソッドを取得できること、依存先がない場合は取得を見送ることを確認。
- FlowCheck で WeatherGrid の出力1000件を NeoForge の StreamCodec と RegistryFriendlyByteBuf で往復した。各8バイト、値の一致、風の進行方向と音源の向き、異常値の拒否、通信途絶後の無風への復帰を確認。
- クライアントの動作試験には Fabric の試験用 Mixin（qa/TestWind.java）から WeatherGrid の出力を注入した。続いて東へ6 m/s、西へ6 m/s の試験値を各9秒与えた。音源はプレイヤーの西4ブロック、東4ブロックの順に移動し、更新停止でフェードした。葉のある昼の森、焚き火と葉のある夜の森で実施。試験用の入力コードは配布 JAR に入っていない。

## 試聴用の録音

- Insects は54秒。約9秒ずつ、Tettigonia cantans、アブラゼミ、ヒグラシ、スズムシ、Cicada orni、Gryllus pennsylvanicus。+28 dB。
- Wind は36秒。開始時は WeatherGrid の弱風、約9秒で西風、約18秒で東風。約27秒で送信を停止し、その後風が弱くなる。+19 dB。
- 両方とも OpenAL のステレオ出力を切り出し両端をフェード。試聴用ミックスは CC BY-SA 4.0。各録音の出典は INSECT-CREDITS.txt と MP3 のコメントに記載。

## 未確認の範囲

NeoForge 上での Weather との同時起動、実通信と実機の描画は未確認。風向の確認にはログとステレオ録音を使った。試験用アセット索引は空で、標準効果音や音楽とのバランスは評価していない。オフライン環境の認証鍵とアイコン取得は失敗した。通常のワールドは使用していない。
