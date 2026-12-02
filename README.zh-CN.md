# Sure Socket

**一名学生上报一个坏插座，第二名学生确认，维修人员修复，下一位读者看到日期。**

<a href="scripts/check-readmes.sh"><img src="https://img.shields.io/badge/structure_check-scripts%2Fcheck--readmes.sh-2f855a?style=flat-square" alt="structure check"></a> <a href="docs/technical.md"><img src="https://img.shields.io/badge/Java-21-informational?style=flat-square" alt="java 21"></a> <img src="https://img.shields.io/badge/licence-coursework-lightgrey?style=flat-square" alt="licence">

简体中文 · [English](README.md) · [繁體中文](README.zh-TW.md)

[文档](docs/README.zh-CN.md) · [技术说明](docs/technical.zh-CN.md) · [部署](docs/deployment.zh-CN.md) · [界面](docs/screens.zh-CN.md)

![找插座：楼栋、房间和可用的插座](docs/screens/desktop/01-find-a-socket.jpg)

## 这是什么

Sure Socket 帮助港大学生找到可以充电的座位。选好楼栋和房间，就能看到每个插座最近记录的状态和核查日期。

单位是插座，不是房间：一个大体上都好的房间，在你面前那张空桌子是坏的时候毫无用处。每个插座都有自己的编号（`CPD-LG01-0001`：楼栋、房间、序号，永不复用）和自己的历史。

→ [90 秒导览](docs/highlights.zh-CN.md)

## 循环

学生报告在座位旁看到的情况，维修人员处理故障并关单。

1. 打开房间页，查看预置插座及核查日期。
2. 报告正常、松动或没电，上报立即保存。
3. 最近的证据同时达到下方两道门槛时，插座状态才会改变。
4. 维修人员从队列处理故障，按最近核查时间从旧到新排列，修好后标记为已修复。
5. 下一位学生能看到维修日期，也能上报之后的一次核查。

![循环：核查、上报、确认、修复、再核查](docs/diagrams/loop-zh-CN.png)

→ [循环如何一步步运转](docs/loop.zh-CN.md)

## 界面

同一套 Vue 应用服务两种角色。学生查找插座并上报，维修人员处理队列。API 会在每次写入前核对角色。

| 一个房间，笔记本 | 上报，手机 |
|---|---|
| ![房间里的桌子，每个插座按它的状态上色](docs/screens/desktop/02-room-and-plan.jpg) | ![手机上的上报表单，每行一个字段](docs/screens/mobile/06-phone-report.jpg) |

→ [所有界面，桌面与手机](docs/screens.zh-CN.md)

## 为什么状态值得信任

规则很少，由服务端强制执行；只有维修人员可以关闭一次修复。

- 对每种状态，取过去 72 小时内每个账号最新的未结算上报，累计其中三个最高权重。胜出的状态总权重至少为 1.6，且至少是次高状态的 1.5 倍。
- 新账号的权重是 1.0。在没有竞争证据时，两个结论相同的新账号就能改变状态。
- 同一账号在 24 小时内重复上报同一插座，或一天内超过十次上报，API 返回 HTTP 429。

应用会标记超过 30 天的核查。会话在八小时后或服务重启时失效。演示登录没有限流。

→ [规则、数字和已知限制](docs/trust.zh-CN.md)

## 运行

Postgres 17、API 和 Vue 构建一起启动，数据库结构已迁移，账号已写入种子数据。

```bash
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

在浏览器中打开[演示页面](http://localhost:8080)，手机布局在 [/m](http://localhost:8080/m)。

`student1@connect.hku.hk` 和 `student2@connect.hku.hk` 的密码是 `demo1234`（这一对可以凑够 1.6），`estates@hku.hk` 也是。

→ [部署、环境变量和重置](docs/deployment.zh-CN.md)

## 各部分如何拼在一起

- **后端** — Java 21 上的 Spring Boot，PostgreSQL 17，Flyway；规则是纯函数，不用数据库就能测试。
- **前端** — Vue 3 和 Vite，一套构建同时服务两个角色；房间平面图是一个 SVG 组件。
- **对外服务** — nginx 提供构建产物并代理 `/api`：同一个源，所以 CORS 从不生效。

→ [架构与数据路径](docs/architecture.zh-CN.md)

## 文档

| 页面 | 回答的问题 | 长度 |
|---|---|---|
| [90 秒导览](docs/highlights.zh-CN.md) | 这是什么、给谁用、长什么样 | 2 分钟 |
| [循环](docs/loop.zh-CN.md) | 每一步由谁行动，什么让插座在状态之间移动 | 4 分钟 |
| [为什么状态值得信任](docs/trust.zh-CN.md) | 用数字说明的证据规则、限流、已知限制 | 5 分钟 |
| [功能](docs/features.zh-CN.md) | 按角色列出的每一项能力，以及在哪里能看到 | 3 分钟 |
| [架构](docs/architecture.zh-CN.md) | 三个进程、规则，以及一条上报经过的路径 | 5 分钟 |
| [界面](docs/screens.zh-CN.md) | 全部 6 个界面，桌面与手机 | 1 分钟 |
| [技术参考](docs/technical.zh-CN.md) | 数据库结构、端点、以代码写成的规则、下一步 | 12 分钟 |
| [部署](docs/deployment.zh-CN.md) | Docker、环境变量、备份、重置、故障 | 6 分钟 |

中文版本：[技术说明](docs/technical.zh-CN.md) · [技术说明，繁](docs/technical.zh-TW.md) · [部署](docs/deployment.zh-CN.md) · [部署，繁](docs/deployment.zh-TW.md)。

英文版见[技术说明](docs/technical.md)和[部署](docs/deployment.md)。

## 课程最终演示

最终演示涵盖网页、Spring Boot、PostgreSQL、插座上报、维修及信誉规则，也提出二维码入口和优惠券。这一版支持通过位置图或编号查找，并显示个人徽章。校园房间与插座数据用于演示。

---

HKU CCST9003 课程作业，第 R21 组；不授权重复使用。
