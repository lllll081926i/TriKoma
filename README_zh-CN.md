<div align="center">

<img src="docs/branding/png/trikoma_256x256.png" width="104" height="104" alt="TriKoma Logo" />

# TriKoma

**nHentai · E-Hentai / ExHentai · JMComic 三合一原生 Android 漫画客户端**

[English](README.md) | **简体中文**

[![Release](https://img.shields.io/github/v/release/lllll081926i/TriKoma?style=for-the-badge&color=2563EB)](https://github.com/lllll081926i/TriKoma/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/lllll081926i/TriKoma/android.yml?branch=main&style=for-the-badge&label=CI)](https://github.com/lllll081926i/TriKoma/actions/workflows/android.yml)
[![Android](https://img.shields.io/badge/Android-9.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/lllll081926i/TriKoma/releases/latest)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-M3_Expressive-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)

[下载最新版](https://github.com/lllll081926i/TriKoma/releases/latest) · [界面预览](#界面预览) · [核心特性](#核心特性) · [从源码构建](#从源码构建)

</div>

---

## 界面预览

<div align="center">
<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/drawer.png" alt="三站侧边栏" /><br />
      <sub><b>三站切换侧边栏</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/detail.png" alt="详情与连载目录" /><br />
      <sub><b>详情与连载目录</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/downloads.png" alt="统一离线下载" /><br />
      <sub><b>统一离线下载</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/accounts.png" alt="统一账号中心" /><br />
      <sub><b>统一账号中心</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/settings.png" alt="统一设置中心" /><br />
      <sub><b>统一设置中心</b></sub>
    </td>
  </tr>
</table>
</div>

---

## 核心特性

- **Material 3 Expressive × 液态玻璃**：实时折射悬浮顶栏、通顶抽屉、可拖拽底部导航岛、Material You 动态取色，全站四档信息密度实时同步。
- **平板与折叠屏**　按窗口宽度切换底栏、侧栏和固定导航。列表与详情可并排显示。半折阅读时分区显示正文和控件，刷新率交由系统调度。
- **三站统一阅读器**：支持条漫 / 左至右 / 右至左、JM 多章节条漫下滑自动续接、Telephoto 无级缩放、GIF 流畅播放、最高 7 页预加载、音量键翻页与沉浸式玻璃操控坞。
- **离线下载与隐私**：三站统一离线下载与选章下载、图片保存与分享、PIN 与生物识别锁、后台隐私遮罩、伪装计算器图标、应用内更新（内置 HTTPS 镜像加速、直连回退与 APK 签名预校验）。
- **多语言**：支持 English / 简体中文 / 繁體中文，应用内实时切换。

### 站点支持

| 站点 | 登录方式 | 核心能力 |
| :--- | :--- | :--- |
| **nHentai** | 原生账密（API v2 + PoW/Turnstile）、API Key | 云端收藏夹、标签包含/排除筛选、随机漫游、统一评论 |
| **E-Hentai / ExHentai** | 网页登录 / Cookie 导入 | **表站 / 里站一键切换**、10 槽位云端收藏管理（重命名/备注/批量操作/搜索）、排行榜、热门、关注、以图搜图、种子与配额 |
| **JMComic** | 原生账密 | 多 API/图片线路切换、**车牌号直达**、每日签到月历与历史打卡、推荐/每周必看/排行榜/分类、自适应连载目录、原生反混淆解码、云端收藏与评论 |

---

## 安装与升级

前往 [Releases](https://github.com/lllll081926i/TriKoma/releases/latest) 下载对应架构安装包：

| 安装包 | 适用设备 |
| :--- | :--- |
| `TriKoma_<ver>_arm64-v8a.apk` | 64 位 ARM 设备**（推荐）** |
| `TriKoma_<ver>_armeabi-v7a.apk` | 32 位老旧 ARM 设备 |
| `TriKoma_<ver>_universal.apk` | 全架构通用 / 模拟器 |

> 自 `v1.2.0` 起包名固定为 `com.trikoma.app`，官方发布包使用统一签名证书（`SHA-256: 71eeaa50...1c31f5ad`），支持应用内直接覆盖更新。

---

## 从源码构建

需要 **JDK 17** 与 Android SDK（`compileSdk 37`）：

```bash
# 构建 Debug 包
./gradlew assemblePost28Debug

# 构建 Release 包（通过本地 keystore.properties 或 CI Secrets 签名，缺省时回退 Debug 签名）
./gradlew assemblePost28Release

# 运行单元测试
./gradlew testPost28DebugUnitTest
```

主版本 Release 副本位于 `app/build/outputs/apk/release/`。各变体位于 `app/build/outputs/apk/<flavor>/<buildType>/`。pre28 仅供本地构建，需自行编译并用相同签名更新。

自选下载目录会额外保存一份导出副本。删除本地下载时保留副本。清除应用数据或卸载后，应用无法自动恢复副本关联。

---

## 致谢

- [maxwai/NClientV3](https://github.com/maxwai/NClientV3) & [Dar9586/NClientV2](https://github.com/Dar9586/NClientV2) — 原生 nHentai 客户端架构渊源
- [erosTeam/eros_fe](https://github.com/erosTeam/eros_fe) — E-Hentai / ExHentai 协议与功能参考
- [Dedicatus546/jm-mobile](https://github.com/Dedicatus546/jm-mobile) — JMComic 接口协议与图片反混淆参考
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) — 实时液态玻璃折射渲染
- [saket/telephoto](https://github.com/saket/telephoto) — Compose 手势缩放图像组件
