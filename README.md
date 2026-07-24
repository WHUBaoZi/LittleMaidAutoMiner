# Little Maid Auto Miner

一个面向 Minecraft 1.21.1 NeoForge 的精简 Touhou Little Maid 附属模组，只添加“自动挖矿”工作任务。

## 功能

- 在女仆任务列表中添加“自动挖矿”
- 主手持可用镐时，在默认水平 16 格、上下 8 格范围内搜索矿石
- 自动寻路并连锁采集相连的同种矿石
- 使用镐参与战利品计算，矿物优先进入女仆背包，背包装不下时掉落在世界中
- 尊重方块破坏权限、女仆工作范围和工具挖掘等级
- 保留指定耐久，避免自动挖坏镐
- 不依赖 Create、Cloth Config 或 LittleMaidMoreAction

## 依赖

- Minecraft 1.21.1
- NeoForge 21.1+
- Touhou Little Maid 1.5.3+
- Java 21

## 使用

1. 给女仆主手装备镐。
2. 在女仆工作设置中选择“自动挖矿”。
3. 建议开启女仆 Home 模式并设置工作范围。
4. 女仆会搜索可寻路到达的矿石并采集相连矿脉。该任务不会主动挖掘隧道，因此完全封闭、无法到达的矿石不会成为目标。

配置文件首次启动后生成于 `config/littlemaid_auto_miner-common.toml`。

矿石搜索不依赖视线，因此能够发现墙后或地下的矿石；但矿石旁必须存在女仆能够站立、且能通过现有道路抵达的位置。

## 构建

```bash
./gradlew build
```

构建产物位于 `build/libs/`。

运行自动化集成测试：

```bash
./gradlew runGameTestServer
```

测试会验证近处铁矿、远处寻路与连锁采矿，以及旧目标失效后的自动恢复。
