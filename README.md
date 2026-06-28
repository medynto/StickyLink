# StickyLink

Androidのホーム画面に置ける付箋ウィジェットアプリです。端末内で付箋を管理し、必要な時にObsidianのMarkdownフォルダまたはNotionへ同期します。

## 現在の機能

- 付箋の作成、編集、削除
- 付箋ごとに角丸または直角の長方形ウィジェットデザインを選択。新規付箋の初期値は長方形
- 付箋ごとに背景の透明度を25%、50%、75%、100%から選択
- 付箋と文字のカラーをカラーコード、RGB、HSVで指定
- 文字サイズ、上揃え、中央揃え、下揃えを指定
- ウィジェットに付箋タイトルを表示するか選択
- 編集画面を開いた時のカーソル位置をテキストの先頭または末尾から選択
- ホーム画面ウィジェットごとに表示する付箋を選択
- ウィジェット追加時に既存付箋の選択または新規付箋の作成
- ホーム画面でのリサイズに応じてコンパクト、標準、大型レイアウトを自動切替
- 保存後に配置済みウィジェットを即時更新
- Storage Access Frameworkで選択したObsidian Vault内フォルダへMarkdownを書き出し
- Markdownファイルを新しい付箋として取り込み
- Notion Integration tokenと親ページIDを端末設定に保存
- Notionの親ページ配下に付箋ページを作成し、更新時は本文スナップショットを追記
- 一覧画面からObsidianとNotionの外部編集を付箋へ再取り込み
- 一覧画面の付箋長押しで複製または削除

## ビルド

このPCでは次の環境を使用してDebug APKのビルドを確認済みです。

- JDK 17: `C:\Program Files (x86)\Android\openjdk\jdk-17.0.14`
- Android SDK: `C:\Program Files (x86)\Android\android-sdk`
- Compile SDK: 35
- Build Tools: 35.0.0
- Gradle Wrapper: 8.9

## 依存ライブラリ

外部ライブラリは追加していません。Android標準APIとJava標準ライブラリのみを使用しています。

- Android Gradle Plugin: 8.7.3
- Gradle Wrapper: 8.9
- Android SDK: 35
- Java: 17

PowerShellで再ビルドする場合:

```powershell
$env:JAVA_HOME='C:\Program Files (x86)\Android\openjdk\jdk-17.0.14'
.\gradlew.bat assembleDebug
```

生成されたAPKは `app\build\outputs\apk\debug\app-debug.apk` にあります。

Android Studioを使う場合は、このフォルダを開いてGradle JDKに上記JDK 17を指定し、`app`構成をAndroid端末またはエミュレータで実行します。

## ウィジェットの見た目

付箋編集画面の上部中央にある `設定` から、編集画面に重なる設定ポップアップを開けます。角丸または直角の長方形デザイン、背景の透明度、付箋と文字のカラー、文字サイズ、文字位置、カーソル初期位置、ウィジェット上のタイトル表示を変更できます。

付箋カラーまたはフォントカラーを押すと、色選択専用のポップアップが開きます。プリセット色、カラーコード、HSVスライダー、RGBスライダーのいずれでも指定できます。保存すると配置済みのウィジェットにも即時反映されます。

ホーム画面でウィジェットを長押ししてリサイズすると、利用できる領域に合わせてコンパクト、標準、大型のレイアウトが自動的に選ばれます。

## Obsidian連携

`連携設定`からVault内の任意フォルダを選びます。Androidのフォルダ権限を利用するため、Vault全体への不要なアクセス権は要求しません。付箋は `sticky-{id}.md` として保存されます。

ObsidianでMarkdownを編集した後、一覧画面の `Obsidian / Notionの変更を取り込む` を押すと、`stickylink-id` が一致する付箋へタイトルと本文を反映します。

## Notion連携

1. NotionでInternal Integrationを作成します。
2. 同期先の親ページをIntegrationへ共有します。
3. `連携設定`でIntegration tokenと親ページIDを保存します。
4. 付箋編集画面から `保存してNotionへ同期` を押します。

REST APIリクエストには `Notion-Version: 2026-03-11` を指定しています。

Notionで付箋ページを編集した後、一覧画面の `Obsidian / Notionの変更を取り込む` を押すと、タイトルと段落本文を付箋へ反映します。Notion Integrationには読み取り権限も必要です。

## セキュリティと注意事項

- Notion Integration tokenや親ページIDはソースコードに含めません。
- 端末内のSharedPreferencesに設定値を保存します。
- `.env`、秘密鍵、署名用keystore、`local.properties`、ビルド成果物はGit管理対象外です。
- 公開リポジトリへAPIキーや署名鍵をpushしないでください。
- Obsidian / Notionからの取り込みは手動同期です。同時編集時は、取り込みボタンを押した時点の外部側の内容で付箋が上書きされます。

## ライセンス

MIT License

Copyright (c) 2026 medynto

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.
