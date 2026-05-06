# Mace Reforged

一个面向 Minecraft 1.21.1 的 Fabric 模组，把原版重锤改造成可以蓄力投掷、命中召雷、自动回旋归来的雷电重锤。

## 功能

- 长按右键蓄力，松开后投掷重锤。
- 蓄力越久，飞行距离和伤害越高。
- 重锤飞出后会自动回旋，优先回到投掷时使用的手。
- 命中实体时造成伤害并召唤闪电。
- 飞行过程中带有电弧粒子和旋转渲染效果。
- 支持自定义音效：
  - `mace_throw`：投掷音效
  - `mace_return`：回旋接近提示音
  - `mace_hit`：命中音效
- 接回手上的瞬间保留原版三叉戟回收音效。
- 保留原始重锤的物品数据，例如名称、附魔、耐久和组件数据。

## 运行环境

- Minecraft `1.21.1`
- Fabric Loader `>=0.16.0`
- Fabric API `0.107.0+1.21.1`
- Java `21`

## 安装

1. 安装 Fabric Loader 和 Fabric API。
2. 将构建后的 `mace-reforged-1.0.0.jar` 放入客户端的 `mods` 文件夹。
3. 启动游戏。

构建产物默认位于：

```text
build/libs/mace-reforged-1.0.0.jar
```

## 构建

在项目根目录执行：

```text
gradlew.bat build
```

开发环境启动客户端：

```text
gradlew.bat runClient
```

## 资源

主要资源路径：

```text
src/main/resources/assets/macereforged/icon.png
src/main/resources/assets/macereforged/sounds.json
src/main/resources/assets/macereforged/sounds/mace_throw.ogg
src/main/resources/assets/macereforged/sounds/mace_return.ogg
src/main/resources/assets/macereforged/sounds/mace_hit.ogg
```

## 来源

- 音频素材来自国外视频截取。
- 玩法想法来自 MCMOD 用户。

## 开源协议

本项目使用 GPL-3.0-only 开源，允许使用、修改和分发；如果发布修改版，也需要继续公开对应源码。
