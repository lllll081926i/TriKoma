# TriKoma 1.2.5 全量审查

审查日期为 2026-12-29。基准为 `main` 的 `b32c6dd69d153a4cb7d2dd4b8a4486a17188b156`。另见[Android 15–18 适配方案](file:///D:/Code/NClientV4/docs/Android-15-18-20261229.md)。

**建议先保护用户文件，修正页码和任务状态，再推进 targetSdk 37。** 现有单测全绿，但没有覆盖本次复现的六个边界条件。当前最需要防范的是把用户自己的图片目录列为下载作品后整目录删除。未执行删除，未发现实际损失的证据。

## 范围与证据

四路分工覆盖构建与发布、下载与存储、内容源及数据、Compose 与阅读器。盘点 227 个跟踪文件，主代码包含 55 个 Java 文件和 61 个 Kotlin 文件，共 52,083 行。另查 6 个测试文件、Manifest、资源、脚本、标签数据和 CI。按入口和调用链复核，未逐张鉴定图像素材。仓库原有未跟踪报告未作为证据。

| 验证 | 结果 |
|---|---|
| 从 Git 快照运行两种 Debug 单测 | post28 和 pre28 各 27 项，零失败、零跳过。两者为同一组测试 |
| 两种 Debug Lint | post28 有 367 条警告、9 条提示。pre28 有 361 条警告、9 条提示。均无错误。两者各有 246 条未用资源警告 |
| 两种 Release 打包 | 均经过 R8，得到 6 个 APK。aapt2 确认主包 min 28 / target 36，兼容包 min 26 / target 28。两者 compile 37、versionCode 120500 |
| 原生兼容性 | 6 包全部通过 `zipalign -c -P 16 4`。逐个解析包内 libandroidx.graphics.path.so，全部 PT_LOAD 的 p_align 为 16384。通用包包含 ARM 和 x86 的 32/64 位库 |
| 仅修改副本的 post28 target 至 37 | 强制重跑 27 项单测通过。Debug、Release 构建成功，aapt2 确认 target 37。Lint 按规则、消息、行号和数量比较无增量 |
| 资源与数据 | 英文、简中、繁中各有 668 个可翻译字符串键。两份标签 JSON 解析后相等，86,249 个 ID 全部唯一 |

构建使用 JDK 17、Gradle 9.6.0、AGP 9.5.3 和 SDK 37.0。使用隔离目录及本机 Gradle 缓存，未复制发布密钥，使用项目的调试签名回退。未验证正式签名、线上升级、第三方服务或设备运行。ADB 无连接设备，本机无模拟器及系统镜像。临时回归用例与基准单测分开执行，未加入工程。

**证据标记**　“复现”指运行具体方法观察到输出，后续界面和系统影响依据调用链推断。“静态”指结合代码或依赖实现确认触发条件，仍需设备或故障测试。P1 建议在下一次正式发布前处理，P2 为明确条件下的功能问题，P3 为一致性或维护问题。

## 六项独立复现

在 post28 Debug JVM 测试中使用工程已有的启动图标作为临时 PNG。下列六个预期断言均失败。前两项只核验目录扫描与列表返回，未执行文件删除或模拟设备显示。

| 编号 | 调用与输入 | 实际输出 | 回归验收 |
|---|---|---|---|
| T1 | 用含 `0001.png` 和 `notes.txt` 的无标记目录构造 GalleryFolder | pageCount=1、id=-1，满足 LocalGallery 的有效条件 | 外部文件不得进入可递归删除的下载集合 |
| T2 | 调用 listDownloadedPages，目录仅有 0001、0003 | 第二个元素是 0003，文件列表不含缺页槽 | 阅读器按原始页号映射。缺页保留第 2 页位置，续读页号不变 |
| T3 | GalleryFolder 仅含 0011–0020，按阅读器的 1..pageCount 查 getPage | min=11、max=20、size=10，命中 0 个文件 | 10 张文件均能依次打开，首尾为原第 11、20 页 |
| T4 | 图库只有 A，调用 hasTags，查询包含 A、排除 X | 负条件序列化为 `-tag:"X"`，本地判定 false | 仅 A 通过，A 和 X 同时出现时拒绝 |
| T5 | Ranges.toQuery 的上下界分别为 1 天和 1 年 | 仅输出 `uploaded:1d` | 输出 `uploaded:>=1d uploaded:<=1y` |
| T6 | 从首页打开设置、设置子页，经抽屉再次进入设置，再按返回 | 返回前栈为首页、设置、设置。返回一次仍在设置 | 返回一次即到首页 |

## P1　文件、下载与阅读

### 01　自定义目录内的无关文件可能被整目录删除 · T1 + 静态
[Global.java:160](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/Global.java#L160) 允许已有可写目录。[GalleryFolder.java:34](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/files/GalleryFolder.java#L34) 按数字文件名识别图片，[LocalGallery.java:70](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/api/local/LocalGallery.java#L70) 只要求有页。[MultiSourceStore.kt:395](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceStore.kt#L395) 将无作品标记的目录也标成已完成。[UnifiedDownloadsScreen.kt:577](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedDownloadsScreen.kt#L577) 在用户确认删除作品后对记录目录调用 deleteRecursively。用户必须先选中可写混合目录，并确认删除对应条目，才会出现损失。多个无标记目录还会共用 ID -1。

先暂停对归属不明的目录执行整目录删除。把导入与应用创建的下载分开记录，校验所属作品、受管根目录及文件清单。旧记录缺证据时仅移除索引。使用隔离测试目录验证混合内容、旧数据和两本同名作品，验收无关文件的内容和数量不变。

### 02　EH 缺页仍可能显示完成 · 静态
[EhApiClient.kt:441](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/eh/EhApiClient.kt#L441) 将缩略图分页失败转为空集合并停止。[MultiSourceDownloader.kt:498](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L498) 用返回数量重设总数，[MultiSourceDownloader.kt:598](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L598) 再按该总数判完成。标称 60 页、首批 20 页、第二批失败时可显示 20/20。保留预期总页数，逐页核对成功文件和页号集合。总数未知时保留未确认状态。中断第 2 批后应能继续，集齐 60 页才能完成。

### 03　部分下载改变页号，NH 范围下载可能整段无法打开 · T2、T3 + 静态
[UnifiedReaderScreen.kt:323](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L323) 遇到任意非空离线目录就提前返回，按数组下标重新编号。[UnifiedReaderScreen.kt:695](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L695) 下一章预取重复此逻辑，[UnifiedReaderScreen.kt:411](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L411) 持久化压缩后的下标。NH 在 [GalleryFolder.java:130](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/files/GalleryFolder.java#L130) 按文件数计页，[GalleryFolder.java:157](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/files/GalleryFolder.java#L157) 按原页号查找，[ZoomReaderScreen.kt:921](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/reader/ZoomReaderScreen.kt#L921) 和 [ZoomReaderScreen.kt:1132](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/reader/ZoomReaderScreen.kt#L1132) 都传入位置加一。

建立原始页号与文件的映射。区分有意选择的范围与中断导致的缺页。范围阅读按有序页号取文件，在线缺页按流量策略补齐，离线显示缺页。分页、条漫、预取、跳页、续读和分享共用这一映射。

### 04　重建进程后暂停、删除及恢复可能失效 · 静态
[MultiSourceDownloader.kt:252](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L252) 通过可空进程变量取消 WorkManager。冷启动后持久任务仍在等待、变量未赋值时，取消会被跳过。[MultiSourceDownloader.kt:290](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L290) 即使查不到记录也会新建目录，未核验暂停状态。另一条 NH 路径在 [DownloadGalleryV2.java:74](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/async/downloader/DownloadGalleryV2.java#L74) 把恢复记录全部设为暂停，[DownloadGalleryV2.java:123](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/async/downloader/DownloadGalleryV2.java#L123) 只读取内存队列。[CrashApplication.java:71](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/components/activities/CrashApplication.java#L71) 又在异步恢复，Worker 可能提前结束。

持久化用户意图和任务代次。显式传入应用上下文，先保存停止意图，再取消任务。Worker 启动和写入前核对记录及代次。等写入退出后清理。验证排队时系统回收进程、重启后先暂停或删除、等待网络恢复，以及用户主动暂停后重启。

### 05　选中的目录和真实写入目录可能不同 · 静态
[SettingsScreen.kt:217](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/settings/SettingsScreen.kt#L217) 取得树 URI 后仅保留推算出的路径。[SettingsScreen.kt:1295](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/settings/SettingsScreen.kt#L1295) 只接受 primary。[Global.java:160](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/Global.java#L160) 在路径不可写时静默回退，[SettingsScreen.kt:607](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/settings/SettingsScreen.kt#L607) 仍显示偏好中的目录。保留树 URI，用 ContentResolver 和 DocumentsContract 完成全链路读写。验证授权和实际写入后再保存设置。撤权或移除存储卡时提示重新选择。分别验证主卷、SD 卡、文档提供方和重启。

### 06　导出或分享可能覆盖另一章的同页图片 · 静态
[UnifiedReaderScreen.kt:774](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L774) 导出名缺章节 ID。[UnifiedReaderScreen.kt:1521](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L1521) 在 API 26–28 直接写同名文件，已有写权限时同作品不同章的同页会覆盖，未授权时可能写入失败。[UnifiedReaderScreen.kt:788](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L788) 分享缓存还缺来源标识。为导出加入来源、作品、章和页号，遇到重名先处理冲突。分享采用唯一临时文件。API 29+ 使用 MediaStore 的 IS_PENDING，写失败时回滚本次插入。验收两章第 1 页都可保留，接收端延迟读取仍得到对应图片。

## P1　数据、网络与首屏

### 07　JM 写请求可能重复提交 · 静态
[JmApiClient.kt:246](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/jm/JmApiClient.kt#L246) 构造 POST，[JmApiClient.kt:272](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/jm/JmApiClient.kt#L272) 将失败请求换节点重发。[JmApiClient.kt:849](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/jm/JmApiClient.kt#L849) 收藏切换和 [JmApiClient.kt:982](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/jm/JmApiClient.kt#L982) 发表评论均走此路径。若服务端已执行而响应丢失，重发可能重复评论或再次切换收藏。按操作语义控制重试。结果未知时先回查，无法确认则提示用户。用本地受控响应测试提交后断流，写入次数应为一。

### 08　NH 退出或换号后旧请求可能回写账号状态 · 静态
[UnifiedAccountHubScreen.kt:972](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedAccountHubScreen.kt#L972) 退出时清除账号。[ApiAuthInterceptor.java:90](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/ApiAuthInterceptor.java#L90) 在刷新过程中可能返回已更换的账号信息，[ApiAuthInterceptor.java:119](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/ApiAuthInterceptor.java#L119) 收到迟到响应后仍调用保存。[AuthStore.java:85](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/AuthStore.java#L85) 与 [AuthStore.java:110](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/AuthStore.java#L110) 单次写操作加锁，无法区分请求所属登录周期。为登录、退出和换号分配递增版本，原子核对后再回写或重试。延迟旧响应后退出或换号，确认退出状态和新账号状态保持不变。

### 09　EH/JM 横向阅读忽略“不加载” · 静态
[SettingsScreen.kt:624](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/settings/SettingsScreen.kt#L624) 提供移动网络策略。[UnifiedReaderScreen.kt:474](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L474) 限制预取，[UnifiedReaderScreen.kt:1681](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L1681) 却直接加载横向原图。条漫 [GlideAsyncImage.kt:130](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/GlideAsyncImage.kt#L130) 也只检查 NONE，未实现仅缩略图降级。[NetworkUtil.java:28](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/utility/network/NetworkUtil.java#L28) 将未知网络按 Wi-Fi 处理。

在选取远程图片之前统一执行策略，覆盖当前页、邻页、预取、重试和跨章。明确区分本地、缩略图和原图。无缩略图时给出提示。直接消费 onCapabilitiesChanged 参数，网络未知时避免放宽策略。验证未缓存图片在受限模式下原图请求数为零，切换网络立即生效。

### 10　收藏和分类页可能一直停在空态 · 静态及依赖字节码
[UnifiedFavoritesScreen.kt:469](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedFavoritesScreen.kt#L469) 在首次加载之前挂起等待 gridState.scrollToItem。[UnifiedFavoritesScreen.kt:551](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedFavoritesScreen.kt#L551) 仅在有内容时挂载该网格。[UnifiedBrowseScreen.kt:506](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedBrowseScreen.kt#L506) 从 JM 推荐切到未缓存分类时存在同一顺序。Compose Foundation 1.12.1 的 LazyGridState.scroll 在未布局时等待首次布局。预热成功或曾挂载网格会掩盖问题。

先提交数据加载，滚动放进独立效果，或使用 requestScrollToItem。测试预热失败后首次进入收藏和首次切换分类，均应主动请求并退出空态，无需手动刷新。

### 11　NH 精确标签匹配误删符合条件的结果 · T4 + 静态
[Tag.java:89](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/api/components/Tag.java#L89) 区分负条件，[InspectorV3.java:522](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/api/InspectorV3.java#L522) 再调用 [InspectorV3.java:425](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/api/InspectorV3.java#L425) 过滤结果。[TagList.java:105](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/api/components/TagList.java#L105) 要求所有标签都存在。按响应中的原始标签 ID 分开判断包含和排除，补仅含负条件及本地标签库不全的测试。

### 12　手动发布选择的标签可能和编译的代码不一致 · 静态
[release.yml:29](file:///D:/Code/NClientV4/.github/workflows/release.yml#L29) 默认检出工作流所选引用，另从输入取发布标签。[release.yml:98](file:///D:/Code/NClientV4/.github/workflows/release.yml#L98) 可替换同名资产。重新发布旧标签时可能把当前分支编出的 APK 上传到旧版本页面。当前证书检查不能证明版本一致。手动任务应检出所选标签，校验提交、versionName、versionCode 与资产名。用两个不同版本执行仅构建演练，错配时在上传前终止。未运行发布工作流。

## P2　其余功能问题

| 编号 | 触发与证据 | 修复及验收 |
|---|---|---|
| 13 | 静态。[MultiSourceDownloader.kt:60](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L60) 忽略前台提升异常，[MultiSourceDownloader.kt:72](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L72) 正常返回即报告成功。[MultiSourceDownloader.kt:598](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L598) 可能刚把数据库写为 FAILED。NH 在 [DownloadGalleryV2.java:115](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/async/downloader/DownloadGalleryV2.java#L115) 未等待前台提升，整本之间才检查停止 | 统一返回完成、可重试、需用户处理和已停止。让网络请求与页任务响应取消。断网、取消、配额用尽后对照 WorkInfo 和数据库 |
| 14 | 静态。[UnifiedDetailScreen.kt:1774](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedDetailScreen.kt#L1774) 主线程逐章调用 [MultiSourceDownloader.kt:201](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceDownloader.kt#L201) 查库、写库和调度。[MultiSourceStore.kt:304](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceStore.kt#L304) 的写入失败没有传回界面 | 移至 IO，批量写入并按实际调度结果计数。多选长连载并模拟写入失败，核对提示、队列和界面响应 |
| 15 | 静态。[GalleryDetailScreen.kt:252](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/gallery/GalleryDetailScreen.kt#L252) 在 NH 下载前申请通知权限，[UnifiedDetailScreen.kt:856](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedDetailScreen.kt#L856) 和 [UnifiedDetailScreen.kt:1774](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedDetailScreen.kt#L1774) 的 EH/JM 入口未走该流程 | Android 13+ 全新安装后直接从 EH/JM 发起下载时说明通知用途。拒绝后保持站内进度和暂停入口 |
| 16 | 静态。[UnifiedDetailScreen.kt:288](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedDetailScreen.kt#L288) 在缓存命中后直接返回，跳过 [UnifiedDetailScreen.kt:306](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedDetailScreen.kt#L306) 的历史写入。[AppCacheRegistry.kt:30](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/AppCacheRegistry.kt#L30) 的详情键不含账号 | 统一成功显示后的历史记录入口，账号相关字段按账号隔离并在变更时失效。验证 A→B→A 置顶 A、清历史再打开 A、切换账号后收藏标记 |
| 17 | 静态。[SettingsScreen.kt:585](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/settings/SettingsScreen.kt#L585) 允许 5–100 条，默认 25。[MultiSourceStore.kt:37](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceStore.kt#L37) 和 [MultiSourceStore.kt:77](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/core/MultiSourceStore.kt#L77) 至少保留 50 条。[UnifiedHistoryScreen.kt:126](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedHistoryScreen.kt#L126) 调用的查询默认上限 150 | 明确上限按来源或全局计算，查询和清理共用设置。设为 5 后交替访问两个来源，缩小上限并重启复查 |
| 18 | 静态。NH 离开收藏页后新增收藏，[FavoritesScreen.kt:360](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/favorites/FavoritesScreen.kt#L360) 重入时将当前版本当作已观察版本，[UnifiedFavoritesViewModel.kt:138](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedFavoritesViewModel.kt#L138) 仅按时间判断，[FavoritesScreen.kt:413](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/favorites/FavoritesScreen.kt#L413) 只能过滤旧列表 | 缓存保存加载时的同步版本，或变更时失效。验证十分钟内离开、新增、返回后立即可见 |
| 19 | 静态。[SearchScreen.kt:229](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/search/SearchScreen.kt#L229) 检查账号标签开关，[InspectorV3.java:211](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/api/InspectorV3.java#L211) 却直接合并 [Queries.java:491](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/async/database/Queries.java#L491) 读取的云端黑名单 | 统一账号和开关条件。同步后关闭开关、退出再登录，验证默认搜索结果 |
| 20 | T5。[SearchScreen.kt:284](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/search/SearchScreen.kt#L284) 允许不同日期单位，[Ranges.java:91](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/api/components/Ranges.java#L91) 仅按数字合并 | 两端数值与单位均相同才合并。覆盖未填一端、同值异单位和同值同单位 |
| 21 | T6。[MainActivity.kt:1479](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/MainActivity.kt#L1479) 调用 [NavRoutes.kt:357](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/navigation/NavRoutes.kt#L357)，移除子页后未再次检查栈顶 | 弹栈后再次去重，保留从设置进入账号中心的合法返回层级 |
| 22 | 静态。[UnifiedBrowseScreen.kt:238](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedBrowseScreen.kt#L238) 和 [UnifiedBrowseScreen.kt:340](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedBrowseScreen.kt#L340) 对空白子搜索写入 -1，[UnifiedBrowseScreen.kt:621](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedBrowseScreen.kt#L621) 和 [UnifiedBrowseScreen.kt:647](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedBrowseScreen.kt#L647) 却显示普通标签页 | 请求和渲染使用同一个键，或留空时只展示搜索历史。用 Ctrl+F、抽屉搜索和清空输入验证 |
| 23 | 静态。[UnifiedCommentsScreen.kt:294](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedCommentsScreen.kt#L294) 翻页失败保留旧页码和 hasMore。[UnifiedCommentsScreen.kt:306](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedCommentsScreen.kt#L306) 解除加载状态后可能再次触发底部请求 | 记录失败页码，点击重试或刷新后解锁。断网停留在 NH/JM 评论底部 30 秒，应只请求一次 |
| 24 | 静态。[EhNetwork.kt:34](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/eh/EhNetwork.kt#L34) 以墙钟计算间隔，[EhNetwork.kt:59](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/sources/eh/EhNetwork.kt#L59) 直接休眠。校时回拨会异常延长等待 | 改用 SystemClock.elapsedRealtime，支持取消并限制单次等待。模拟墙钟回拨一小时 |
| 25 | 静态。[ZoomReaderScreen.kt:367](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/reader/ZoomReaderScreen.kt#L367) 与 [UnifiedReaderScreen.kt:606](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L606) 用根视图高度翻动条漫。[UnifiedReaderScreen.kt:995](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L995) 半折时阅读区仅占上部 | 用实际列表视口高度。默认步长 0.86，在等分屏时约为 1.72 个视口。用连续编号测试页验证音量键和点击都不跳段 |
| 26 | 静态。[CommonComponents.kt:294](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/CommonComponents.kt#L294) 与 [CommonComponents.kt:546](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/CommonComponents.kt#L546) 仅依赖父级手势判断点击位置，主导航项缺少点击动作、选中语义与独立键盘焦点 | 各项提供 selectable 和 Role.Tab，父级保留拖动。TalkBack 双击、Tab 与 Enter 应各触发一次切换 |
| 27 | 静态。[UnifiedBrowseScreen.kt:778](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedBrowseScreen.kt#L778)、[UnifiedFavoritesScreen.kt:519](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedFavoritesScreen.kt#L519) 只使用上下安全区，横向边距固定 6dp | 给滚动内容加左右安全区，避免与顶栏重复。横屏双方向、三键导航和侧边挖孔下检查首末列 |
| 28 | 静态。[AppCacheRegistry.kt:127](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/settings/AppCacheRegistry.kt#L127) 将详情等缓存清理设在 MODERATE。API 34 起系统不再发这个级别 | 在 UI_HIDDEN 与 BACKGROUND 分级释放可重建资源，前台服务期间另处理界面停止。验证 20、40、60 三种输入 |
| 29 | 静态。[AppUpdateDialog.kt:251](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/AppUpdateDialog.kt#L251) 在主线程检查已有 APK，[AppUpdateDialog.kt:422](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/AppUpdateDialog.kt#L422) 读文件并解析归档，[AppUpdateDialog.kt:455](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/AppUpdateDialog.kt#L455) 安装前再次调用 | 将文件、归档和包信息检查放到 IO，只在主线程提交状态和启动安装。用已缓存大包及慢存储测试 |
| 30 | 静态。[build.gradle.kts:127](file:///D:/Code/NClientV4/app/build.gradle.kts#L127) 不因 Lint 错误退出，关闭 Release 检查。[build.gradle.kts:211](file:///D:/Code/NClientV4/app/build.gradle.kts#L211) 禁用设备测试。[proguard-rules.pro:15](file:///D:/Code/NClientV4/app/proguard-rules.pro#L15) 全局忽略 R8 警告。[android.yml:47](file:///D:/Code/NClientV4/.github/workflows/android.yml#L47) 只编译 Release Kotlin | 先让新增错误阻断 CI，逐项压缩忽略范围。启用主变体设备测试和真实 R8 打包，保留现有发布证书检查 |
| 31 | 静态。[build.gradle.kts:176](file:///D:/Code/NClientV4/app/build.gradle.kts#L176) 将删除公共 release 输出目录的任务挂到各 assemble 变体，[build.gradle.kts:204](file:///D:/Code/NClientV4/app/build.gradle.kts#L204) 使 Debug 组装也可能清除旧发布副本 | 按变体隔离重命名产物，显式清理本次产物。先组装 Release 再组装 Debug，验证前者仍在。审查未在原目录运行此任务 |

## P3　一致性与维护

- **32　预载上限。** [ReaderOverlayControls.kt:1074](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/reader/ReaderOverlayControls.kt#L1074) 提供 1–7 页，[UnifiedReaderScreen.kt:485](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/multisource/UnifiedReaderScreen.kt#L485) 对 EH/JM 截断为 5。按实测内存决定上限，同步界面及 README。核对选 5、6、7 后的实际请求窗口。
- **33　应用语言。** [SettingsScreen.kt:1115](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/settings/SettingsScreen.kt#L1115) 使用 AppCompat 切语言，[SettingsScreen.kt:440](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/settings/SettingsScreen.kt#L440) 却从应用上下文获取提示语。API 32 及以下用界面资源或 ContextCompat.getString，分别在 API 32、33 验证英文系统切简中后的提示。
- **34　兼容版本分发。** [release.yml:70](file:///D:/Code/NClientV4/.github/workflows/release.yml#L70) 只发布 post28，[AppUpdateDialog.kt:385](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/AppUpdateDialog.kt#L385) 和 [AppUpdateDialog.kt:730](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/ui/components/AppUpdateDialog.kt#L730) 为 pre28 构造或筛选独立资产。README 仅承诺 Android 9+。若保留本地兼容构建，明确自建包更新方式，避免提示不存在的资产。若对外支持，再增加对应构建和测试。
- **35　标签计数变化会被忽略。** [update_tags.py:46](file:///D:/Code/NClientV4/scripts/update_tags.py#L46) 仅按 ID 比较，[update_tags.py:114](file:///D:/Code/NClientV4/scripts/update_tags.py#L114) 改数量后 [update_tags.py:119](file:///D:/Code/NClientV4/scripts/update_tags.py#L119) 仍可能判断无变化。独立执行脚本内的 TagInfo 定义，将首条数量改成两倍加一，两个列表仍相等。比较完整序列化行，保留 ID 去重。给 [update_tags.py:67](file:///D:/Code/NClientV4/scripts/update_tags.py#L67) 的请求设置超时及有限重试。
- **36　静态高刷和文档承诺。** [GeneralActivity.java:48](file:///D:/Code/NClientV4/app/src/main/java/com/trikoma/app/components/activities/GeneralActivity.java#L48) 遍历同分辨率最高刷新率，恢复时再次请求。[README_zh-CN.md:56](file:///D:/Code/NClientV4/README_zh-CN.md#L56) 的零掉帧表述缺少设备和测试场景。建议记录设备、分辨率、帧耗时分位数、丢帧率和耗电。对照系统默认与当前请求策略。

## 建议修复顺序与复测

1. 先处理 01–06。给目录归属、页号映射、任务恢复建立可重复的文件和数据库测试。保留原始文件，迁移完成前禁用归属不明目录的整目录删除。
2. 再处理 07–12。用受控的延迟、断流和缓存未命中场景验证写入次数、账号状态、首屏加载和搜索。发布演练限定在本地构建，校验标签与 APK 版本。
3. 将 T1–T6 转为对应修复的回归测试。优先补 13–15、25–30 的设备用例。按[平台方案](file:///D:/Code/NClientV4/docs/Android-15-18-20261229.md)在 Android 17 上并排比较 target 36 和 37。
4. 在隔离副本依次运行 `gradlew.bat :app:testPost28DebugUnitTest :app:testPre28DebugUnitTest :app:lintPost28Debug :app:lintPre28Debug` 和 `gradlew.bat :app:packagePost28Release :app:packagePre28Release`。解析 Lint XML 的 severity，避免只看进程退出码。逐包检查 ZIP、ELF、版本与 ABI。

本次交付为审查和方案。没有修改应用逻辑、发布配置或现有测试，也没有将临时测试、构建日志与 APK 纳入仓库。
