<div align="center">

[English](README.md) · [Español](README.es.md) · **日本語**

<img src="docs/images/banner.png" alt="MochiSU: Android 向けカーネルベースの root。マスコットの Mochi、Hoshi、Kitsune。" width="100%">

### 🍡 やさしい顔をした、Android 向けカーネルベースの root 🍡

[![License](https://img.shields.io/badge/License-GPL%20v3-8ecae6?style=for-the-badge)](LICENSE)
[![Status](https://img.shields.io/badge/Status-実機3台で確認済み-b5ead7?style=for-the-badge)](#-状況-何を確認し何を確認していないか)

</div>

---

## 🐾 家族を紹介します

<table>
<tr>
<td align="center" width="33%">
<img src="docs/images/mochi.png" alt="Mochi: さくらの髪飾りをつけたクリーム色の猫" width="180"><br>
<b>Mochi</b><br>
<sub>MochiSU、<b>どの端末にも</b>。<br>root が動いていると元気、まだ入っていないと眠っています。</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/hoshi.png" alt="Hoshi: 星の首飾りをつけたラベンダー色の猫" width="180"><br>
<b>Hoshi</b> (星)<br>
<sub>MochiSU Hoshi、<b>Samsung 端末向け</b>。<br>Mochi のラベンダー色の妹。同じコードに Samsung 用のレイヤーを足したものです。</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/kitsune.png" alt="Kitsune: 忍者の鉢巻をしたキツネ" width="180"><br>
<b>Kitsune</b><br>
<sub>MochiSU Kitsune、<b>SuSFS エディション</b>。<br>ホーム画面に SuSFS の状態カードを追加します。</sub>
</td>
</tr>
</table>

<p align="center"><sub>すべての状態を並べた図 (<a href="docs/images/mascots.png">docs/images/mascots.png</a>) は<b>コンセプトアート</b>です。アプリは 3 匹とも自前で描画し、今は「元気・眠い・心配・ハート目」の 4 つの表情だけを表示します。「root 許可」のきらめきと「困惑」の顔は図の中にしかありません。</sub></p>

## 🧭 どちらのアプリが必要？

| | **MochiSU** | **MochiSU Hoshi** | **MochiSU Kitsune** |
|---|---|---|---|
| 対象 | すべての Android 端末 | Samsung 端末 | SuSFS を前面に出したい端末 |
| マスコット | Mochi | Hoshi | Kitsune |
| アプリ ID | `app.mochisu` | `app.mochisu.hoshi` | `app.mochisu.kitsune` |
| ワークフロー | [`build-mochisu.yml`](.github/workflows/build-mochisu.yml) | [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) | [`build-kitsune.yml`](.github/workflows/build-kitsune.yml) |
| ブランチ | `main` | `hoshi` | `susfs` |

3 つのアプリは**同じコード**から作られ、**同じ鍵**で署名されているので、MochiSU のカーネルはどれも認識します。Hoshi には
Samsung 用のビルドプロファイル、Samsung 互換レイヤー (KDP / RKP / DEFEX、クレジット: Ben2557)、専用の見た目が加わります。
2 つのエディションを分けておくことで、Samsung だけで起きる問題と、どの端末でも起きる問題を見分けられます。
詳細: [docs/BRANCHES.md](docs/BRANCHES.md)

## 🖼️ 見た目

> **これらはスクリーンショットではなくモックアップです。** アプリの実際のレイアウト、実際のパレット色、実際のフォント (Nunito)、実際のスペイン語の文言を使って、架空のデータ (偽の root アプリや偽のモジュール) の上に描き直したものです。実機やエミュレーターからは取得していません。コンテナの色はパレットから近似しています。

| | |
|---|---|
| **MochiSU** | [ホーム 4 状態](docs/images/mockups/mochi_inicio.png) · [スーパーユーザー・モジュール・設定](docs/images/mockups/mochi_pantallas.png) |
| **MochiSU Hoshi** | [ホーム 4 状態](docs/images/mockups/hoshi_inicio.png) · [スーパーユーザー・モジュール・設定](docs/images/mockups/hoshi_pantallas.png) |
| **MochiSU Kitsune** | [ホーム 4 状態](docs/images/mockups/kitsune_inicio.png) · [スーパーユーザー・モジュール・設定・SuSFS](docs/images/mockups/kitsune_pantallas.png) |

<p align="center"><img src="docs/images/mockups/mochi_inicio.png" alt="MochiSU のモックアップ: 動作中、未インストール、カーネルが応答しない、警告" width="100%"></p>

## ✨ できること

- 🔏 **root を得られるのはあなたのマネージャーだけ。** カーネルはビルド時に固定された**ひとつ**の署名鍵だけを信頼します。KernelSU Next の純正マネージャーや他人のビルドは root を奪えません。ホーム画面で、このアプリがその鍵で署名されているか確認できます。
- 🩺 **何が悪いかを教えてくれる診断レポート。** ワンタップで判定 (カーネルとの接続は動いているか、カーネルが見つかったか、このアプリが認識されたか) と、端末・カーネル・ブートローダー・署名の情報が得られるので、報告を推測なしで読み解けます。
- 🎨 **自分好みに。** 5 つのパレット (**Sakura**、**Yoru**、**Sora**、**Matcha**、**Monet**)、ライト / ダーク / システム / AMOLED、丸い Nunito フォント、舞い落ちる花びら。Hoshi は夜のパレットで始まります。
- 🧩 **KernelSU Next の機能はそのまま。** モジュールとメタモジュール、アプリごとの root プロファイル、WebUI、SUSFS の読み込み、su ログ、バックアップと復元。
- 📊 ホーム画面の**回転するカウンター**と**モジュールのドーナツグラフ** (FinaSU から改変、[NOTICE.md](NOTICE.md) 参照)。
- 🌍 **English・Español・日本語**をすべての画面で、さらに KernelSU Next から引き継いだ言語。

## 📥 インストール

1. **アプリを入れる。** [Releases ページ](https://github.com/Arkot-t/MochiSU/releases)から `MochiSU_*-release.apk` (すべての端末) または `MochiSU_Hoshi_*-release.apk` (Samsung) をダウンロードします。ランダムなパッケージ名が必要だと分かっている場合を除き、`spoofed` は選ばないでください。
2. **カーネルのバージョンを確認する。** *設定 → 端末情報 → ソフトウェア情報 → カーネルバージョン* (たとえば `5.15.x-android14` は KMI `android14-5.15`)。
3. **カーネル側を入れる。** お使いの端末に合う行を選びます。

| 端末 | 書き込むもの | 方法 |
| --- | --- | --- |
| **GKI 5.10 以降** (Android 12 以降のほとんどの端末) | お使いの KMI 用の LKM | アプリでインストールをタップし、`boot.img` (Android 13 以降は `init_boot.img`) にパッチして書き込みます。ブートローダーのロック解除が必要です。 |
| **標準の GKI カーネルを使う Samsung** (A / S シリーズ) | 通常は**カーネル全体** (下の注意を参照) | カーネルのソースを指定して [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) を実行し、自分の `boot.img` を作り直して `.tar` を Odin (AP) で書き込みます。Samsung 用 LKM もありますが**実験的**です。 |
| **GKI カーネルの Samsung Exynos** (Galaxy A14 5G で確認、**暫定**) | LKM を `init_boot.img` **と** `vendor_boot.img` の**両方**にパッチ | **Hoshi** アプリを入れます。*インストール → ファイルを選択* で `init_boot.img` にパッチし、次に `vendor_boot.img` にパッチして (アプリは 1 回に 1 つのイメージにパッチします)、パッチ済みの**両方**を書き込みます (その端末ではこれで動きました)。パッチ済みの `vendor_boot` を、パッチ済みの `init_boot` **なしで**書き込まないでください。下の Exynos の注意を参照してください。 |
| **非 GKI / 古いカーネル** (4.4–5.4: Poco F1、OnePlus 6/8、LineageOS のカーネル) | **legacy ドライバー**入りのカーネル全体 | カーネルのリポジトリ、ブランチ、defconfig を指定して [`build-mochisu.yml`](.github/workflows/build-mochisu.yml) を実行します。カーネルをビルドし、root のフックが本当に入っているか確認し、TWRP / OrangeFox 用の AnyKernel3 zip を作ります (先に boot パーティションをバックアップします)。 |
| **古いベンダーカーネルの Samsung** (4.14 / 4.19: S9、S10、S20、多くの A シリーズ) | Samsung の保護機能を切ったカーネル全体 | [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) を実行し、`scripts/kernel-build/repack_boot.py` で自分の `boot.img` を作り直します。 |

再起動してアプリを開くと **Working (動作中)** と表示され、**マネージャー署名: MochiSU 公式キー ✓** と出るはずです。完全なガイド: **[docs/KERNEL_BUILD.md](docs/KERNEL_BUILD.md)**

> 💾 何かを書き込む*前に*、純正の `boot` / `init_boot` イメージのコピーを保存し、戻し方 (Odin のダウンロードモード、fastboot、リカバリー) を確認しておいてください。間違ったカーネルはブートループを起こし、間違った書き込みはデータ消去が必要になることがあります。
>
> 📱 **Samsung とロード可能モジュールについて。** Samsung の保護機能 (RKP / RDP) により、標準の GKI カーネルではモジュールがロードできないことがあります。Galaxy A06 (`android15-6.6.56`) では汎用モジュールのロードがブートループになり、同じ機種・カーネルのユーザーが [KernelSU の issue #3500](https://github.com/tiann/KernelSU/issues/3500) で同じ報告をしています。そこでメンテナーは、カーネルソースに KernelSU を組み込んでビルドするしかないと答えています。MochiSU Hoshi はまさにそれを行い、そのカーネル全体は **A06 で起動して root が使えます** (状況の表を参照)。Samsung 向けモジュールも Galaxy A56 では RAM にロードして動作しました。Samsung が無理なわけではなく、追加の作業が必要なだけで、そのために Hoshi エディションがあります。
>
> 🔧 **Exynos: Galaxy A14 5G (Exynos 1330) で動いた方法。** メンテナーは、アプリで `init_boot.img` と `vendor_boot.img` の**両方**にパッチして両方を書き込んだときに初めて root が使えました。どちらか一方だけだと、端末は起動しても root は付きませんでした。これは**1 台だけ**の結果で、メンテナー自身の結論であり、対照テストではありません。その後、そのファームウェア (`A146MUBU8DYF4`) の純正イメージを開いて調べました。`/init` があるのは `init_boot` だけで (`vendor_boot` の ramdisk にはファームウェアのファイルとベンダーモジュールが入っています)、パッチすべきイメージは `init_boot` です。パッチ済みの `vendor_boot` だけでは root は付きません (何も変わらないか、起動すべき init がなくなってブートループすることがあります)。それでもなぜ 2 つ目のイメージが必要だったのかは、この構造では**説明できません**。`init_boot` だけにパッチするテストが未実施です ([詳細](docs/KERNEL_BUILD.md#samsung-exynos-what-worked-on-one-phone-and-what-its-stock-images-show))。それまでは、`init_boot` にパッチし、パッチ済みの `vendor_boot` は必ずそれと**一緒に**書き込み、それぞれを元に戻せるよう**両方**の純正イメージのコピーを保存しておいてください。

## 🧪 状況: 何を確認し、何を確認していないか

メンテナーが、種類ごとに 1 台ずつ試しました。「確認済み」とは、その端末で動くのを見たという意味で、大規模にテストしたわけではありません。 v0.2.0 の 3 つのエディションのアプリは、その後メンテナーの端末にインストールされ、動作しました。

| 端末 | 試した内容 | 結果 |
| --- | --- | --- |
| **Galaxy A06 4G** (`SM-A065M`、ファームウェア `A065MUBUBCZD2`、`android15-6.6.56`) | Samsung がその機種向けに公開しているカーネルソースから、GitHub Actions で公開 AOSP ツールチェーン (Samsung 独自のツールチェーンパッケージなし) を使って **カーネル全体** をビルドし、元の `boot.img` に入れ直して Odin で書き込み | 初回から起動し、ブートループも AVB/vbmeta エラーもなし。MochiSU Hoshi は `MochiSU release key ✓` 付きで **動作中** と表示し、本物の root (`uid=0`) を取得、モジュールもロードされ動作、Wi-Fi・カメラなどのハードウェアも純正のベンダーモジュールのまま正常。書き込み済みカーネルなので永続的です。 |
| **Poco F1** (LineageOS 22.2、カーネル 4.9) | **レガシードライバー** 付きの **カーネル全体** を GitHub Actions でビルドし、カスタムリカバリーで書き込み | 起動し、MochiSU は **動作中** (`BUILT-IN (LEGACY)`)、`adb shell su` はコンテキスト `u:r:ksu:s0` で `uid=0`。 |
| **Galaxy A56** (`android15-6.6`) | **Samsung 向けのロード可能モジュール** (Hoshi) を RAM にロード。ブートパーティションには何も書き込まない | 動作し、モジュールも実行されます。一時的で、再起動すると消えます。汎用 (Samsung 向けでない) モジュールはこの端末を **再起動させました**。Samsung では Hoshi ビルドを使ってください。 |
| **Galaxy A14 5G** (`SM-A146M`、Exynos 1330、Android 15 / One UI 7.0、ファームウェア `A146MUBU8DYF4`、バイナリ 8): **暫定** | **ロード可能モジュール** (LKM、GKI 2) をアプリ自身のパッチ機能でブートイメージに組み込み、通常の方法で書き込み (RAM へのロードではなく、端末に書き込み) | **MochiSU (Mochi)** 0.2.1: ブートループ。**Hoshi** 1回目: 起動するが root なし。**Hoshi** 2回目: 起動し、アプリは **動作中** と *LKM (GKI2)*、インターセプト方式 *Tracepoint*、*MochiSU 公式キー ✓* を表示。カウンターはスーパーユーザー 0、モジュール 0。メンテナーがこの端末で確認したのは、root には `init_boot` と `vendor_boot` の**両方**をアプリでパッチして書き込む必要があり、どちらか一方だけだと起動しても root が付かない、ということです。ただし、同じビルドでイメージ 1 つと 2 つを比べた対照テストの記録はないため、それが Hoshi の 2 回の試行を分けた理由かどうかは **確認できていません**。カーネルは `5.15.153-android13-3-31192385` (KMI `android13-5.15`) で、端末自体ではなく、純正 `vendor_boot` に入っているベンダーモジュールから読み取りました。この KMI では 2 つのアプリが**同じ**汎用モジュールを内蔵しているため、この端末での Mochi と Hoshi の違いはモジュールにはありません。アプリへの root 付与 (`uid=0`)、モジュール、安定性は **未確認** で、管理者自身の端末で試す予定です。 |

| まだ未確認 |
| --- |
| 各端末での SuSFS の実際の動作 (**MochiSU Kitsune**)。アプリはインストールされ動作しましたが、SuSFS の挙動はカーネルに依存し、検証していません。 |
| 他の端末や ROM。上記以外の Samsung 機種、他社の端末、他のカーネルバージョン。 |
| Galaxy A14 5G で本当に `init_boot` と `vendor_boot` の**両方**にパッチする必要があるか (純正イメージでは `/init` は `init_boot` にしかないため、`init_boot` だけで足りるはずで、そのテストは未実施)、そして他の Exynos 端末でも同じか。 |
| 数日〜数週間の安定性、バッテリーや性能への影響。 |
| Samsung レイヤー (KDP / RKP / DEFEX) が各端末で実際に何を変えるか。組み込まれていて端末は起動しますが、効果は測っていません。 |
| 他のアプリから root を隠すこと。**MochiSU は root を隠しません**。検出アプリには見えます。 |
| `server-build` ブランチの Windows 用ビルドスクリプト (目視で確認しただけで、Windows では一度も実行していません)。 |
| 画面が実機でどう見えるか: 上の画像はモックアップで、スクリーンショットではありません。 |

## 💖 クレジット

MochiSU は、これらのプロジェクトとその開発者たちの上に成り立っています。何をどう取り込み、何を変えたかは **[NOTICE.md](NOTICE.md)** にあります。

| | プロジェクト | MochiSU が負っているもの |
| :---: | --- | --- |
| 🧠 | **[KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next)** ([rifsxd](https://github.com/rifsxd)、[fatalcoder524](https://github.com/fatalcoder524)、[pershoot](https://github.com/pershoot)、[maxsteeel](https://github.com/maxsteeel)、[すべてのコントリビューター](https://github.com/KernelSU-Next/KernelSU-Next/graphs/contributors)) | 土台のすべて: カーネルドライバー、`ksud`、モジュールシステム、マネージャー。 |
| 🌸 | **[BakaSU](https://github.com/Baka-SU/BakaSU)** ([Baka-SU](https://github.com/Baka-SU) チーム) | アニメ風フォークという元のアイデア (とこのプロジェクトの初期の名前)。 |
| 📱 | **[Ben2557 / android_kernel_samsung_sm8550_dm2q](https://github.com/Ben2557/android_kernel_samsung_sm8550_dm2q)** | Samsung の KDP / RKP / DEFEX 互換レイヤー。ファイルに作者名がないため作者は分かりません。ご本人でしたらお知らせください。クレジットを記載します。 |
| 🎛️ | **[FinaSU](https://github.com/LyraVoid/FinaSU)** (LyraVoid) | ホーム画面の回転するカウンターとモジュールのドーナツグラフ。 |
| 🔎 | **SukiSU Nova**、**diabl0w/KernelSU** | 参考として読んだだけです (隠蔽、Samsung の実行時互換)。コードは取り込んでいません。 |
| 🧱 | **[KernelSU](https://github.com/tiann/KernelSU)** ([tiann](https://github.com/tiann)) | すべての始まり。 |

アプリの動きは Emil Kowalski の[デザインエンジニアリング skills](https://github.com/emilkowalski/skills) (ease-out カーブ、目的のある動きだけ) に従っています。

---

<details>
<summary><b>🛠️ メンテナー向け: 署名、ビルド、ワークフロー</b></summary>

### 何かを実行する前に
ここのワークフローはすべて意図的に**手動** (`workflow_dispatch`) で、Actions は同時に 1 回しか実行できない制限がかかっている場合があります。[docs/CI_MANUAL.md](docs/CI_MANUAL.md) を読んでください。

### 署名
1. `kernel/Kbuild` が証明書のサイズと SHA-256 (`KSU_NEXT_MANAGER_SIZE` / `KSU_NEXT_MANAGER_HASH`) を固定します。
2. カーネルは候補となる APK の v2 署名を検査し、一致したものだけにマネージャーの役割を与えます。
3. アプリはビルド時に同じハッシュを読み、ホーム画面に表示します。

リリース鍵の証明書は **1278 バイト** (RSA-4096) です。KernelSU 系のカーネルは証明書を 1024 バイトまでに制限しているので、MochiSU は上限を 8192 に引き上げ、固定した証明書が上限を超えるとビルドが失敗する検査 (`scripts/kernel-build/check_signature_limits.py`) を加えました。

リリース用ワークフローのシークレット (**Settings → Secrets and variables → Actions**):

| シークレット | 値 |
| --- | --- |
| `KEYSTORE` | `.jks` ファイルを base64 にしたもの |
| `KEYSTORE_PASSWORD` | キーストアのパスワード |
| `KEY_ALIAS` | 鍵のエイリアス |
| `KEY_PASSWORD` | 鍵のパスワード |

**`.jks` やそのパスワードは、非公開リポジトリであっても絶対にコミットしないでください。バックアップも必ず保管してください。鍵を失うとアプリを二度と更新できなくなります。**

### アプリをローカルでビルドする
```sh
cd manager
./gradlew assembleMochiRelease assembleHoshiRelease \
  -PKEYSTORE_FILE=/path/key.jks -PKEYSTORE_PASSWORD=... -PKEY_ALIAS=... -PKEY_PASSWORD=...
```
バージョン番号はリポジトリのルートにある `VERSION` ファイルにあり、アプリ・`ksud`・カーネルドライバーがそれを表示し、リリースのワークフローはタグが一致することを確認します。アプリはソースコードとして `https://github.com/Arkot-t/MochiSU` にリンクし、アプリ内アップデーターはこのリポジトリのリリースを読みます。フォークでは `-PMOCHISU_REPO=owner/repo` を渡し、`-PBAKASU_UPDATE_REPO=` (空) でアップデーターを無効にできます。

### マスコット
絵は [`tools/make_mascots.py`](tools/make_mascots.py) で生成します。アプリ内のものは `BakaMascot.kt` の Compose Canvas コードと、`manager/app/src/hoshi/res/drawable` のベクター画像です。

</details>

## 📜 ライセンス

- カーネル: **GPL-2.0** ([kernel/LICENSE](kernel/LICENSE))。マネージャーとユーザー空間: **GPL-3.0** ([LICENSE](LICENSE))。
- [Nunito](https://github.com/googlefonts/nunito) フォント: SIL Open Font License 1.1 ([docs/licenses/Nunito-OFL.txt](docs/licenses/Nunito-OFL.txt))。
- Mochi、Hoshi、Kitsune、アイコン、バナー、パレットはこのプロジェクトのオリジナルです。

<p align="center"><sub>💗 と たくさんの にゃ~ をこめて · ฅ^•ﻌ•^ฅ</sub></p>
