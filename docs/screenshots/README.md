# 演示截图（真实运行页面）

本目录存放课程设计中期检查与答辩演示用的真实页面截图，全部由**实际运行本项目构建产物**后截取，不是设计稿、拼接图或 AI 生成图片。

## 1. 截图环境（2026-12-30）

| 项 | 值 |
| --- | --- |
| 代码版本 | 分支 `fix/review-round2`（2026-12-30，含房间分页每页条数切换、越界页码修复）；`08b-reschedule-selected.png` 补充于分支 `fix/review-round3`（2026-12-30 15:15） |
| 构建产物 | `mvn clean package` → `target/script-booking-system.war` |
| 运行容器 | 独立 Tomcat 9.0.122 实例（端口 18080，上下文 `/script-booking-system`） |
| JDK | OpenJDK 1.8.0_504（`D:\appdata\jdk`） |
| 数据库 | MySQL 9.0.1（与 MySQL 8.0 协议/schema 兼容），独立演示库 `script_booking_ui`，由 `sql/schema.sql` + `sql/seed.sql` + `sql/demo-screenshot-data.sql` 初始化 |
| 浏览器 | Google Chrome 159（无头模式，1440 × 900 视口；无头模式仅用于自动截图，页面渲染与普通 Chrome 相同） |
| 登录账号 | `manager`（店长）、`player`（玩家），口令 `123456`（`seed.sql` 演示账号） |

演示库与日常开发库隔离：截图时使用 `script_booking_ui`，通过环境变量 `DB_URL` 注入应用，未改动本机原有的 `script_booking` 库。

## 2. 截图清单

| 文件 | 页面 / 操作 | 对应证据点 |
| --- | --- | --- |
| `01-login.png` | `/login` 登录页 | 系统入口、统一登录表单 |
| `02-dashboard.png` | `manager` 登录后 `/admin/dashboard` | 后台报表页、指标卡与本地 ECharts 图表 |
| `03-rooms-page1.png` | `/admin/rooms`（每页 10 条，第 1 页） | 房间列表 10 行、筛选栏「每页 10 条」、分页「第 1 / 2 页 · 共 12 条」 |
| `04-rooms-page2.png` | `/admin/rooms?page=2` | 第 2 页 2 行（R09 检修、R12 停用）、分页「第 2 / 2 页」 |
| `04b-rooms-page-size20.png` | `/admin/rooms?pageSize=20` | 每页条数切换为 20 条后 12 行一页展示、不显示分页条 |
| `04c-rooms-page-out-of-range.png` | `/admin/rooms?page=99` | 越界页码修复：收敛到第 2 页并返回 2 行，不再出现“第 99 / 2 页”空列表 |
| `04d-rooms-keyword-page2.png` | `/admin/rooms?keyword=房&pageSize=10` 点击「下一页」 | 分页链接保留 `keyword` 与 `pageSize`：URL 为 `?page=2&keyword=房&pageSize=10`，关键词回显“房”、每页 10 条、第 2 / 2 页 |
| `05-rooms-filter.png` | `/admin/rooms?keyword=推理` | 关键词筛选：仅 1 条结果，结果不足一页不显示分页条 |
| `05b-rooms-empty.png` | `/admin/rooms?keyword=不存在的房间` | 筛选无结果空状态提示 |
| `06-player-bookings.png` | `player` 登录后 `/my/bookings` | 我的预约列表（含可改期预约 BK202610290001） |
| `07-booking-before-reschedule.png` | `/bookings/detail?id=1`（改期前） | 状态 `CONFIRMED`、场次 `2027-01-05 14:00`、有「申请改期」入口、无改期记录 |
| `08-reschedule-form.png` | `/bookings/reschedule?id=1` | 改期候选场次仅同剧本 `SS-20270108-01`，剩余改期次数 1 次 |
| `08b-reschedule-selected.png` | 在 `08` 页面选中候选场次 `SS-20270108-01`（单选框已选中，尚未提交） | 改期流程的“选择场次”中间态：选中目标场次后点击「确认改期」，与 `07 → 08 → 08b → 09 → 10` 构成连续操作序列 |
| `09-booking-after-reschedule.png` | 提交改期后 `/bookings/detail?id=1` | 提示“改期成功”、场次变为 `2027-01-08 19:00`、改期记录“已改期 1 次”、改期入口消失 |
| `10-reschedule-second-attempt.png` | 改期后再次访问 `/bookings/reschedule?id=1` | 被拦截并提示“该预约当前不可改期：仅已确认、未改过期且距开演 2 小时以上的预约可以改期” |
| `11-sessions.png` | `/sessions` 场次列表 | 平移后的未来场次与余位展示 |
| `12-health.png` | `/health` | 健康检查 JSON：`status=UP`、`checks.database.status=UP` |
| `13-admin-bookings.png` | `/admin/bookings` | 后台预约列表，BK202610290001 已显示改期后的场次与时间 |
| `14-admin-booking-detail.png` | `/admin/bookings/detail?id=1` | 后台预约详情与状态处理入口（登记到店 / 标记未到店） |
| `15-booking-checked-in.png` | `staff` 登录，对 `BK202610300001`（id=3）点「登记到店」 | 状态 `CONFIRMED → CHECKED_IN`，提示“预约状态已更新”，操作日志 `BOOKING_STATUS_CHECKED_IN` |
| `16-booking-complete-rejected.png` | 继续对 id=3 点「标记完成」（场次尚未结束） | 状态转换被拒：跳回列表并提示“场次结束前不能标记完成”，状态仍为 `CHECKED_IN` |

> 说明：`04c-rooms-page-out-of-range.png` 与 `04-rooms-page2.png` 的页面画面逐像素一致（MD5 相同），这正是修复后的预期结果——`page=99` 被 `Page.clampPage` 收敛到第 2 页，所以与直接访问 `?page=2` 渲染结果相同；两者差异仅在请求 URL，可用 `?page=99` 直接复核。同理，`04d-rooms-keyword-page2.png` 的关键词回显为“房”。

## 3. 复现步骤

```bash
# 1. 准备演示库（不要用已有业务库；schema.sql 会 DROP 重建）
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/schema.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/seed.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/demo-screenshot-data.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/check_booking_capacity.sql"   # 预期空结果

# 2. 构建并部署到 Tomcat 9（详见 DEPLOY.md）
mvn clean package
cp target/script-booking-system.war "$CATALINA_BASE/webapps/"

# 3. 浏览器访问
#    http://127.0.0.1:18080/script-booking-system/login

# 4. 复现改期截图（07 → 08 → 08b → 09 → 10，连续操作序列）
#    用 player / 123456 登录 → 我的预约 → BK202610290001 详情（07）
#    → 点「申请改期」进入候选列表（08）→ 选中目标场次 SS-20270108-01（08b）
#    → 点「确认改期」→ 跳回详情显示“改期成功”（09）
#    → 再次访问 /bookings/reschedule?id=1 复现“不可改期”提示（10）
```

> `sql/demo-screenshot-data.sql` 用 `CURDATE()` 计算平移天数：2026-12-30 执行时 OPEN 场次落在 2027-01-05 ～ 2027-01-09，追加的改期目标场次编号为 `SS-20270108-01`，与本目录截图一致；其他日期执行时场次日期会顺延到当天之后，编号与时间相应变化，但页面结构与操作路径不变。

## 4. 已脱敏说明

- 截图中仅出现 `seed.sql` 的教学演示账号与虚构联系人（林小舟、陈默、苏晓等），无真实个人信息；
- 页面未展示数据库口令、Session ID 等敏感信息；
- 截图未做任何内容修饰（仅由 Chrome 截取整个页面），如需核对可现场按第 3 节复现。
