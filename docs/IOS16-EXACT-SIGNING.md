# iOS 16 精确签名（Exact install identity）

本文件说明 **为什么媒体卡点击回不到 App**，以及如何把 CI 产出的无签名 IPA 变成可回跳的
Exact 包。适用于 `knight914/music-assistant-ios16` 的 iOS 16 实验构建。

## 结论（2026-12-14 真机 A/B 验证）

iOS 的媒体卡（灵动岛、锁屏、控制中心）点击后，由 SpringBoard 按安装签名里的
`application-identifier` 查找并唤起 App。

| 安装包的 `application-identifier` | 媒体卡点击 |
| --- | --- |
| `TROLLTROLL.*`（TrollStore 对无签名 IPA 的兜底通配签名） | 无反应，停在 SpringBoard |
| `TROLLTROLL.io.music-assistant.mobile-client`（Exact） | 正常回到 Music Assistant |

两份包的 Bundle ID（`io.music-assistant.mobile-client`）、SwiftUI 场景配置、播放代码完全一致，
差别只在签名标识。因此：

- **不是** `beginReceivingRemoteControlEvents()` 的问题（build 96 实验，已取消）；
- **不是** `MPNowPlayingInfoCenter.playbackState` 的问题（build 98 实验，已取消）；
- 不需要把媒体卡点击改成 `musicassistant://` 深链——系统媒体返回与 App 内深链是两件事；
- 媒体会话保持原样：`NowPlayingCoordinator` 管会话，`NowPlayingInfoStore` 是
  `nowPlayingInfo` 唯一写入方，`NativeAudioController.activatePlayback()` 在真实播放时
  激活 `AVAudioSession`。

CI 的 `ios16-unsigned.yml` 只产出无签名 IPA（`CODE_SIGNING_ALLOWED=NO`）。直接安装会被
TrollStore 兜底签成通配标识，媒体卡就点不动。**必须安装本流程产出的 Exact 包。**

## 两种安装包怎么选

| 场景 | 用哪个包 | 签名标识 | 媒体卡回跳 |
| --- | --- | --- | --- |
| 只改 UI/功能，日常使用，不需要灵动岛回跳 | CI 直接产出的 `MusicAssistant-iOS16-unsigned.ipa` | `TROLLTROLL.*`（TrollStore 兜底） | 不可用 |
| 需要灵动岛 / 锁屏 / 控制中心点回 App，或做媒体相关验收 | 本流程签出的 `*-Exact.ipa` | `TROLLTROLL.io.music-assistant.mobile-client` | 正常 |

两种包都能安装、播放、连服务器；差别只在系统媒体卡能不能唤起 App。**没有媒体卡需求时不必强行
走 Exact**，普通包更省事。

注意：两种标识的 keychain access group 不同，互换安装后 App 可能要求重新登录（服务器地址等
UserDefaults 数据保留）；Exact 包之间互相覆盖不影响。

## 1. 准备 ldid

iSH / Alpine 没有 `ldid` 包，需要自编（只需一次）：

```sh
apk add --no-cache git make g++ libplist-dev openssl-dev
git clone --depth=1 https://github.com/ProcursusTeam/ldid.git /root/ldid-src
cd /root/ldid-src && make -j2
install -m 0755 ldid /usr/local/bin/ldid
ldid 2>&1 | head -1   # Link Identity Editor v2.1.5-procursus8
```

## 2. 签名

```sh
./scripts/ios16-exact-sign.sh \
  /path/to/MusicAssistant-iOS16-unsigned.ipa \
  /path/to/MA-B97-Exact.ipa
```

脚本做三件事：解包、用 `scripts/ios16-exact-entitlements.plist` 对主可执行文件
`ldid -S`、自检 `application-identifier` 后重新打包。权限内容：

```xml
<key>application-identifier</key><string>TROLLTROLL.io.music-assistant.mobile-client</string>
<key>com.apple.developer.team-identifier</key><string>TROLLTROLL</string>
<key>com.apple.private.security.container-required</key><string>io.music-assistant.mobile-client</string>
<key>get-task-allow</key><true/>
<key>keychain-access-groups</key>
<array>
  <string>TROLLTROLL.io.music-assistant.mobile-client</string>
  <string>com.apple.token</string>
</array>
```

注意 `ldid` 的参数是 `-Sfile.xml`，**不能**写成 `-S file.xml`，否则 plist 会被当成
Mach-O 报 `Unknown header magic`。

## 3. 安装

`/var/minis` 对 iOS root 不可见，先通过 SSH 放到设备可见路径，再用 TrollStore 助手安装：

```sh
scp MA-B97-Exact.ipa iphone:/var/mobile/Documents/

# 需要设备解锁亮屏
sudo sh -c 'H=/var/containers/Bundle/Application/*/TrollStore.app; \
  P=$(jbroot /var/mobile/Documents/MA-B97-Exact.ipa); \
  "$H/trollstorehelper" install "$P"'
```

助手会打印 `Encoding unsigned superblob / Signing binary / Writing superblob to MachO`，
它从主可执行文件 dump 权限，因此精确标识会被保留。

## 4. 验证

```sh
minis-mcp-cli call minis-automation get_app_info \
  '{"bundle_id":"io.music-assistant.mobile-client"}'
```

`entitlements.application-identifier` 必须是
`TROLLTROLL.io.music-assistant.mobile-client`。若显示 `TROLLTROLL.*`，说明装的是无签名包，
重新执行第 2、3 步。

真机逐项验收（源码/编译/测试通过都不能代替）：

1. 本机播放（投送目标“我的手机”）→ 点灵动岛 → 回到 App；
2. 锁屏媒体卡 → 点开回到 App（需要解锁）；
3. 控制中心媒体卡 → 展开后点封面 → 回到 App；
4. 后台回跳、冷启动回跳；
5. 切到远端播放器（音箱）时 iPhone 不出媒体卡，属正常；
6. 灵动岛同一时刻只挂一个实时活动：Minis 自己的“运行中”活动会占岛，验收前先结束任务。

## 5. 已知坑

- 无签名 IPA 直接安装后 `application-identifier = TROLLTROLL.*`，媒体卡点不动；
- 设备锁屏时 `sudo` 不可用（automation 返回 `device_locked_or_screen_off`）；
- iSH push 偶发 `OpenSSL SSL_read: unexpected eof`，用 `git -c http.version=HTTP/1.1 push`；
- macos-26 冷构建约 65 分钟（测试约 25 分钟 + 构建约 40 分钟），workflow 超时 60 分钟/ job。
