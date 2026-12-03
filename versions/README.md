# Music Assistant iOS 版本索引

每个 Build 有独立目录，记录该版本的**源码提交、Actions 测试/编译结果及已核实的本地 IPA**。源码以仓库 Git 提交为准，不重复复制整套源码进仓库。

> 本索引只是归档已有 Build 80–93；没有重新编译、修改应用功能、安装设备或创建 Build 94。候选 IPA 与 Actions 未签名包不同；文件存在不等于真机验收。

| 版本 | 源码 | 测试 | 设备构建 |
|---|---|---|---|
| [Build 80](build-080/) | [`605d58e5e1d2`](https://github.com/knight914/music-assistant-ios16/tree/605d58e5e1d2603dd9ce47a59814f366dffe7405) | success | success |
| [Build 81](build-081/) | [`c15075a7ab40`](https://github.com/knight914/music-assistant-ios16/tree/c15075a7ab40f61b4a1855e734d46aebdef145fa) | failure | skipped |
| [Build 82](build-082/) | [`2d8b6223738e`](https://github.com/knight914/music-assistant-ios16/tree/2d8b6223738e3de052c41b7c74f7643729b63a4c) | failure | skipped |
| [Build 83](build-083/) | [`216d3fb42d0b`](https://github.com/knight914/music-assistant-ios16/tree/216d3fb42d0b0abd010f9ede169f51c162f16dd3) | success | success |
| [Build 84](build-084/) | [`703c8ec17446`](https://github.com/knight914/music-assistant-ios16/tree/703c8ec1744686e8a29987fccced58e4ad647c8c) | success | success |
| [Build 85](build-085/) | [`20d98c84daed`](https://github.com/knight914/music-assistant-ios16/tree/20d98c84daed46635c996270b049d0e903c40daa) | failure | skipped |
| [Build 86](build-086/) | [`403a799c5ec7`](https://github.com/knight914/music-assistant-ios16/tree/403a799c5ec75d916406a5da7aff1869d3b786db) | failure | skipped |
| [Build 87](build-087/) | [`2e9b1b1f6c0c`](https://github.com/knight914/music-assistant-ios16/tree/2e9b1b1f6c0c7b044be2598511fd232e584647af) | success | success |
| [Build 88](build-088/) | [`5799d33690a6`](https://github.com/knight914/music-assistant-ios16/tree/5799d33690a6a26a92162a7144c029c9c6aa48fc) | failure | skipped |
| [Build 89](build-089/) | [`0613ce8803c5`](https://github.com/knight914/music-assistant-ios16/tree/0613ce8803c57d8dcf9de9b261bcb3fde9946b6d) | success | success |
| [Build 90](build-090/) | [`e167deacc294`](https://github.com/knight914/music-assistant-ios16/tree/e167deacc294cfa2a2b0478945ae23cd435d9cc9) | failure | skipped |
| [Build 91](build-091/) | [`7d09737c5a28`](https://github.com/knight914/music-assistant-ios16/tree/7d09737c5a2812171c1797bbdb24b3979e75d178) | failure | skipped |
| [Build 92](build-092/) | [`630d767ebdd6`](https://github.com/knight914/music-assistant-ios16/tree/630d767ebdd6502afd80f53bf3455ee441acceb5) | success | cancelled |
| [Build 93](build-093/) | [`2450ec6405f8`](https://github.com/knight914/music-assistant-ios16/tree/2450ec6405f86bcfba68b3485af8354a57db1d39) | success | success |

## 范围说明
- Git 仓库的每个提交就是对应版本的完整源码，历史提交未删除。
- Build 81、82、85、86、88、90、91：测试失败，设备构建跳过；Build 92：测试通过但 runner 未分配，设备构建取消。
- Build 80、83、84、87、89、93：Actions 测试及设备构建成功；是否安装验收请看各版本记录，不凭构建成功推断。
- 本目录不包含 IPA 二进制；其本地路径与 SHA-256 记录在分版本页面。
