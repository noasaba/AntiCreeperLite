# AntiCreeperLite

提供された `AntiCreeperLite-1.1.0(1).jar` から復元した Paper プラグインです。復元コードを読み直し、爆発ダメージの設定が互いに干渉しないよう修正しています。

## 開き方・ビルド

1. このフォルダを IntelliJ IDEA または VS Code で **Gradleプロジェクト**として開きます。
2. Java 21 以上を用意します。
3. プロジェクトルートで `gradlew.bat clean build`（Windows）または `./gradlew clean build`（macOS/Linux）を実行します。Gradle と依存関係は初回実行時に自動取得されます。
4. ビルドした JAR は `build/libs/AntiCreeperLite-1.1.1.jar` に出力されます。

依存ライブラリは **Paper API `1.21.4-R0.1-SNAPSHOT`** で、リポジトリは `https://repo.papermc.io/repository/maven-public/` です。Gradle Wrapper は 9.8.2 を使い、Java 21 をターゲットにします。

## 収録内容

- `build.gradle`、`settings.gradle` — Gradle 設定
- `gradlew`、`gradlew.bat` — Gradle Wrapper
- `src/main/java/com/example/anticreeper/AntiCreeperLite.java` — プラグイン本体
- `src/main/resources/plugin.yml` — プラグイン定義
- `src/main/resources/config.yml` — ダメージ設定

## 注意事項

- Javaの**元ソースそのもの**を取り戻すことはできません。失われた元のコメントや書式は復元されず、Javaコードは逆アセンブル結果から動作を再構成したものです。
- Gradle成果物、`plugin.yml`、起動ログのバージョンは **1.1.1** にそろえています。
- プレイヤー、Mob、その他のエンティティへのダメージ設定は個別に適用されます。敵対Mobも `disable_mob_damage` の対象です。
- 帯電クリーパーにはブロック保護やダメージ変更を適用せず、ブロック破壊やMobを巻き込む挙動を含めてPaper標準の爆発処理に任せます。通常クリーパーの爆発と取り違えないよう、爆発イベントの識別情報を短時間だけ保持します。
- クリーパー爆発の照合にはワールドUUIDと爆発半径を使い、近隣の別ワールドや遠くの爆発を誤ってクリーパー爆発として扱わないようにしています。
- ビルドには Paper API の取得が必要です。ゲーム内の動作確認は Paper サーバー上で行ってください。

## バージョン

この修正版は **1.1.1** です。復元元JARのバージョン表記が一致していなかったため、Gradle成果物、プラグイン定義、起動ログで同じバージョンを参照するようにしています。
