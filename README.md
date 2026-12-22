# 校园集市（CampusMarket）

《移动应用开发技术》项目实战 —— 选题 6：校园集市 / 综合商城。

- 开发作者：秦铭阳
- 学　　号：202434075304
- 包　　名：`com.qinmy.campusmarket`

## 一、开发环境

| 项目 | 版本 |
| --- | --- |
| 操作系统 | Windows 10/11 x64 |
| IDE | Android Studio Chipmunk 2021.2.1 |
| JDK | OpenJDK 11.0.12（Android Studio 内置 JRE） |
| Gradle | 7.3.3（gradle/wrapper/gradle-wrapper.properties） |
| Android Gradle Plugin | 7.2.0 |
| compileSdk / targetSdk | 33 |
| minSdk | 24（Android 7.0） |
| 运行设备 | Pixel 5 API 33 模拟器（1080×2340） |

## 二、编译与运行步骤

1. 用 Android Studio 打开本工程根目录（含 `settings.gradle`）。
2. 首次打开时在 `local.properties` 中确认 `sdk.dir` 指向本机 Android SDK。
3. 等待 Gradle 同步完成（依赖：appcompat、material、recyclerview、constraintlayout、swiperefreshlayout、cardview）。
4. 连接 API 24 以上的真机或启动模拟器，点击 Run 运行 `app` 模块。
5. 命令行方式：

```
gradlew.bat assembleDebug
gradlew.bat installDebug
```

生成的安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 三、演示账号

| 账号 | 密码 | 说明 |
| --- | --- | --- |
| demo | 123456 | 首次安装自动写入，附带 8 条初始商品数据 |

也可以直接在注册页新建账号。

## 四、模块说明

| 包名 | 职责 | 关键类 |
| --- | --- | --- |
| `ui` | 11 个页面（欢迎、登录、注册、主界面、商品列表、商品详情、发布/编辑、购物车、结算、订单、设置） | `MainActivity`、`ProductDetailActivity`、`CheckoutActivity` |
| `adapter` | 三套 RecyclerView 适配器 | `ProductAdapter`、`CartAdapter`、`OrderAdapter` |
| `data` | SQLiteOpenHelper 与四张业务表的 DAO | `DBHelper`、`ProductDao`、`CartDao`、`OrderDao`、`UserDao` |
| `data.model` | 实体类 | `User`、`Product`、`CartItem`、`Order`、`OrderItem` |
| `provider` | 自定义 ContentProvider，共享商品数据并支持 notifyChange | `MarketProvider` |
| `service` | 订单提醒服务（Started + Bound），周期性检查待付款订单并发通知 | `OrderReminderService` |
| `receiver` | 数据变更广播接收者，驱动列表自动刷新 | `DataChangeReceiver` |
| `util` | SharedPreferences、密码摘要、图片压缩、HTTP+JSON、日期格式化 | `Prefs`、`SecurityUtils`、`ImageUtils`、`HttpUtil` |
| `common` | 常量（SP 键、广播 Action、Provider 授权名、请求码） | `Const` |

## 五、数据表

| 表名 | 说明 |
| --- | --- |
| `user` | 用户：账号、SHA-256 密码摘要、昵称、手机号 |
| `product` | 商品：名称、价格、分类、成色、描述、封面路径、卖家外键、状态 |
| `cart` | 购物车：用户外键 + 商品外键 + 数量，`UNIQUE(user_id, product_id)` |
| `orders` | 订单：订单号、收货人、电话、地址、总额、状态（表名避开 SQL 关键字 order） |
| `order_item` | 订单明细：商品名与价格快照、数量、订单外键 |

外键均声明 `FOREIGN KEY ... REFERENCES`，并在 `DBHelper.onConfigure` 中开启
`setForeignKeyConstraintsEnabled(true)`，删除商品或用时会级联清理购物车与明细。

## 六、技术点对照

| 章节 | 落点 |
| --- | --- |
| 第 1 章 Android 基础 | 工程结构、AndroidManifest 权限与服务注册、Logcat 日志（Service 生命周期、广播接收） |
| 第 2 章 界面布局 | LinearLayout / FrameLayout / ScrollView / CardView / RecyclerView 网格与列表、响应式适配 |
| 第 3 章 界面控件 | RecyclerView 卡片列表、AlertDialog 删除确认与订单操作、Spinner 分类选择、SwitchCompat 开关 |
| 第 4 章 Activity 与 Intent | 11 个页面显式 Intent 跳转、参数传递（关键词/分类/商品 id/购物车 id 数组）、`setResult` 结果回传、`ACTION_PICK` 隐式 Intent |
| 第 5 章 数据存储与 IO | SharedPreferences 登录态/记住账号/提醒开关；SQLite 五张表 CRUD；File 存储压缩后的封面图与 CSV 导出 |
| 第 6 章 内容提供者 | 自定义 `MarketProvider` + `ContentObserver` 自动刷新；系统通讯录 `ACTION_PICK` 读取联系人 |
| 第 7 章 广播机制 | 自定义广播 `PRODUCT/CART/ORDER_CHANGED`，页面动态注册接收者，数据变更后全局列表自动刷新 |
| 第 8 章 服务 | `OrderReminderService` Started + Bound，Handler 周期任务 + 通知提醒 |
| 第 9 章 网络编程 | `HttpUtil` 用 HttpURLConnection 请求 JSON 公告，解析失败回退 assets；WebView 加载用户协议 |

## 七、目录结构

```
CampusMarket/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/                 notice.json、agreement.html
│       ├── java/com/qinmy/campusmarket/
│       │   ├── CampusMarketApp.java
│       │   ├── adapter/            ProductAdapter、CartAdapter、OrderAdapter
│       │   ├── common/Const.java
│       │   ├── data/               DBHelper、UserDao、ProductDao、CartDao、OrderDao
│       │   ├── data/model/         User、Product、CartItem、Order、OrderItem
│       │   ├── provider/MarketProvider.java
│       │   ├── receiver/DataChangeReceiver.java
│       │   ├── service/OrderReminderService.java
│       │   ├── ui/                 11 个 Activity
│       │   └── util/               Prefs、SecurityUtils、ImageUtils、HttpUtil、DateUtils
│       └── res/                    layout（14）、drawable、values、mipmap
├── build.gradle
├── gradle/wrapper/
├── gradle.properties
└── settings.gradle
```

## 八、说明

- 工程已删除 `build/`、`.gradle/` 目录，解压后可直接同步编译。
- `local.properties` 为本机 SDK 路径，换机器后由 Android Studio 自动重建。
- 网络公告接口为公开测试接口 `jsonplaceholder.typicode.com`，断网时自动回退到 `assets/notice.json`，不影响功能演示。

## 九、报告与截图

- 实验报告（可编辑）：docs/202434075304_秦铭阳_实验报告.docx
- 运行界面截图：docs/screenshots/（18 张，1080×2340，命名与报告正文一一对应）
- 报告中的代码段均直接取自本工程源码，段前标注了文件、类与方法

