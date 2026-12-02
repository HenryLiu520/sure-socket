# Sure Socket

**一個學生報告插座壞了，第二個學生確認，職員修好，下一位讀者看到日期。**

<a href="scripts/check-readmes.sh"><img src="https://img.shields.io/badge/structure_check-scripts%2Fcheck--readmes.sh-2f855a?style=flat-square" alt="structure check"></a> <a href="docs/technical.md"><img src="https://img.shields.io/badge/Java-21-informational?style=flat-square" alt="java 21"></a> <img src="https://img.shields.io/badge/licence-coursework-lightgrey?style=flat-square" alt="licence">

[English](README.md) · [简体中文](README.zh-CN.md)

[文件](docs/README.zh-TW.md) · [技術](docs/technical.zh-TW.md) · [部署](docs/deployment.zh-TW.md) · [截圖](docs/screens.zh-TW.md)

![找插座：樓、房間，以及還能用的插座](docs/screens/desktop/01-find-a-socket.jpg)

## 這是什麼

Sure Socket 幫助港大學生找到可以充電的座位。選好樓宇和房間，就能看到每個插座最近記錄的狀態和核查日期。

單位是插座，不是房間：一間大致正常的房間，若唯一空著的桌子是壞的，也毫無用處。每個插座都有自己的編號（`CPD-LG01-0001`：樓、房間、序號，永不重用）和自己的歷史。

→ [90 秒導覽](docs/highlights.zh-TW.md)

## 循環

學生報告在座位旁看到的情況，維修人員處理故障並關單。

1. 打開房間頁，查看預先載入的插座及核查日期。
2. 報告正常、鬆脫或無電，上報即時儲存。
3. 近期的證據同時達到下方兩道門檻時，插座狀態才會改變。
4. 維修人員從隊列處理故障，按最近核查時間由舊到新排列，修好後標示為已修復。
5. 下一位學生能看到維修日期，也能上報之後的一次核查。

![循環：核查、報告、確認、維修、再核查](docs/diagrams/loop-zh-TW.png)

→ [循環如何一步步運作](docs/loop.zh-TW.md)

## 介面

同一套 Vue 應用服務兩種角色。學生尋找插座並上報，維修人員處理隊列。API 會在每次寫入前核對角色。

| 一個房間，筆記型電腦 | 報告，手機 |
|---|---|
| ![房間的桌子，每個插座按它的狀態上色](docs/screens/desktop/02-room-and-plan.jpg) | ![手機上的報告表格，每行一個欄位](docs/screens/mobile/06-phone-report.jpg) |

→ [所有介面，桌面與手機](docs/screens.zh-TW.md)

## 為什麼狀態可以信

規則不多，全部在伺服器端執行；只有職員可以關閉一項維修。

- 對每種狀態，取過去 72 小時內每個帳號最新的未結算上報，累計其中三個最高權重。勝出的狀態總權重至少為 1.6，且至少是次高狀態的 1.5 倍。
- 新帳號的權重是 1.0。在沒有競爭證據時，兩個結論相同的新帳號便能改變狀態。
- 同一帳號在 24 小時內重複上報同一插座，或一天內超過十次上報，API 回傳 HTTP 429。

應用會標示超過 30 天的核查。工作階段在八小時後或服務重啟時失效。示範登入沒有速率限制。

→ [規則、數字與已知限制](docs/trust.zh-TW.md)

## 執行它

Postgres 17、API 和 Vue 建置一起啟動，結構已遷移，帳號已預置。

```bash
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

在瀏覽器中開啟[示範頁面](http://localhost:8080)，手機版面在 [/m](http://localhost:8080/m)。

`student1@connect.hku.hk` 和 `student2@connect.hku.hk` 的密碼是 `demo1234`（這一對可越過 1.6），`estates@hku.hk` 也一樣。

→ [部署、環境變數與重設](docs/deployment.zh-TW.md)

## 各部分如何湊在一起

- **後端** —— Java 21 上的 Spring Boot、PostgreSQL 17、Flyway；規則是純函數，不用資料庫也能測試。
- **前端** —— Vue 3 與 Vite，一次建置服務兩個角色；房間平面圖是一個 SVG 元件。
- **服務** —— nginx 提供建置檔並代理 `/api`：單一來源，所以 CORS 永不適用。

→ [架構與資料路徑](docs/architecture.zh-TW.md)

## 文件

| 頁面 | 回答甚麼 | 長度 |
|---|---|---|
| [90 秒導覽](docs/highlights.zh-TW.md) | 這是甚麼、寫給誰、看起來怎樣 | 2 分鐘 |
| [循環](docs/loop.zh-TW.md) | 每一步由誰動手，以及甚麼讓插座在狀態之間移動 | 4 分鐘 |
| [為什麼狀態可以信](docs/trust.zh-TW.md) | 以數字說明證據規則、速率限制、已知限制 | 5 分鐘 |
| [功能](docs/features.zh-TW.md) | 每個角色的每項能力，以及在哪裡看到 | 3 分鐘 |
| [架構](docs/architecture.zh-TW.md) | 三個程序、規則，以及一條報告走過的路徑 | 5 分鐘 |
| [截圖](docs/screens.zh-TW.md) | 全部 6 個畫面，桌面與手機 | 1 分鐘 |
| [技術參考](docs/technical.zh-TW.md) | 資料結構、端點、以程式碼表述的規則、下一步 | 12 分鐘 |
| [部署](docs/deployment.zh-TW.md) | Docker、環境變數、備份、重設、故障 | 6 分鐘 |

中文版本：[技術](docs/technical.zh-CN.md) · [技術，繁](docs/technical.zh-TW.md) · [部署](docs/deployment.zh-CN.md) · [部署，繁](docs/deployment.zh-TW.md)。

英文版見[技術說明](docs/technical.md)和[部署](docs/deployment.md)。

## 課程最終示範

最終示範涵蓋網頁、Spring Boot、PostgreSQL、插座回報、維修及信譽規則，也提出 QR 碼入口和優惠券。這一版可透過位置圖或編號查找，並在個人頁顯示徽章。校園房間和插座資料用於示範。

---

HKU CCST9003 課程作業，第 R21 組；不授權重用。
