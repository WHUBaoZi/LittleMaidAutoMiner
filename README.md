# Little Maid Auto Miner

Touhou Little Maid 附属模组，添加“自动挖矿”工作任务。

作者与维护者：**WHUBaoZi**

本项目的女仆任务接入思路参考了
[LittleMaidMoreAction](https://github.com/xiaozhaoz1/LMA-Releases)，
自动挖矿、寻路、目标选择、挖掘与测试代码由本项目独立实现。

## 功能

- 在女仆任务列表中添加“自动挖矿”
- 主手持可用镐时，在默认水平 16 格、上下 8 格范围内搜索矿石
- 自动寻路并连锁采集相连的同种矿石
- 支持从斜下方等可达站位采集悬空矿石和天花板矿石
- 非 Home 模式以女仆当前位置搜索，并将工作限制在主人附近
- 使用镐参与战利品计算，矿物优先进入女仆背包，背包装不下时掉落在世界中
- 尊重方块破坏权限、女仆工作范围和工具挖掘等级
- 保留指定耐久，避免自动挖坏镐
- 不依赖 Create、Cloth Config 或 LittleMaidMoreAction

## 版本

- Minecraft 1.21.1
- NeoForge 21.1+
- Touhou Little Maid 1.5.3+

## 使用

1. 给女仆主手装备镐。
2. 在女仆工作设置中选择“自动挖矿”。
3. 女仆会搜索可寻路到达的矿石并采集相连矿脉。该任务不会主动挖掘隧道，因此完全封闭、无法到达的矿石不会成为目标。

配置文件首次启动后生成于 `config/littlemaid_auto_miner-common.toml`。
其中 `miningReach` 控制球形挖掘半径，默认 4 格，可设置为 2 至 6 格。

矿石搜索不依赖视线，因此能够发现墙后或地下的矿石；但矿石旁必须存在女仆能够站立、且能通过现有道路抵达的位置。

## 构建

```bash
./gradlew build
```

构建产物位于 `build/libs/`。
