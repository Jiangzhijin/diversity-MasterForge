# MasterForge

MasterForge 是为 **Ominiworld 5** 开发的匠魂风格模组。玩家可以用不同材料制作部件，在工具装配台组合工具、武器和盔甲，并通过冶炼、浇铸和更换部件扩展装备的能力。游戏内手册提供材料属性和词条说明。

## 运行与开发环境

| 项目 | 版本 |
| --- | --- |
| MasterForge | 0.36.7 |
| Minecraft | 26.3 |
| NeoForge | 26.3.0.103 或更高的兼容版本 |
| Java | 25 |
| 模组 ID | `masterforge` |

## 构建

在仓库根目录运行以下命令。Windows 上可用 `gradlew.bat`。

```sh
./gradlew build ominiworldMasterForge
```

构建产物位于 `build/libs/`。带 `-ominiworld5` 后缀的 JAR 内置 O5 材料数据。普通构建和 O5 构建使用同一个模组 ID，每个实例只安装其中一份。联机时客户端和服务端使用相同构建。

- `src/main/java/` 包含模组逻辑。
- `src/main/resources/` 包含贴图、模型、语言文件和游戏数据。
- `datapacks/ominiworld5-masterforge-materials/` 包含 O5 专用材料数据。
- `development/` 包含部件和盔甲的贴图生成脚本。

## 从旧命名空间升级

现有存档可通过旧注册 ID 的别名读取方块、物品、流体、实体和组件。旧目录 `data/<pack>/tinkers2/tool_material/` 仍可加载，同一材料 ID 同时出现在两个目录时优先使用 `masterforge` 定义。先在存档副本上验证。自定义资源包、命令、函数、标签与配方 ID 的直接引用应更新到 `masterforge`。

## 许可

项目采用 [MIT 许可证](LICENSE)。第三方素材的许可声明随对应资源保留。
