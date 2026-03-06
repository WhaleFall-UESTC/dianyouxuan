# 电优选（UESTC）校园服务平台（后端）

电优选是面向高校场景的校园本地服务平台后端，提供“账号登录 + 服务发现 + 内容社区 + 活动抢购 + 运营看板”的一体化能力。

## 技术栈
- `Spring Boot 2.7` + `MyBatis-Plus`
- `MySQL`（业务数据）
- `Redis`（登录态、缓存、分布式锁、Stream 消息队列）
- `Redisson`（分布式锁）

## 核心亮点
- 验证码登录：验证码与登录态写入 Redis，降低数据库压力
- 缓存治理：空值缓存防穿透、互斥锁/逻辑过期防击穿、TTL 随机化防雪崩
- 闪购下单：Lua 脚本原子校验库存与一人一单，避免超卖
- 异步削峰：Redis Stream + 线程池异步落库，缩短下单接口响应
- 运营看板：`GET /campus-admin/overview` 聚合关键指标

## 目录结构
- `src/main/java/cn/uestc/dianyouxuan`：主代码
- `src/main/resources/application.yaml`：运行配置
- `src/main/resources/mapper`：MyBatis XML
- `src/main/resources/flash-activity.lua`：闪购下单 Lua 脚本
- `src/main/resources/unlock-activity.lua`：分布式锁释放脚本
- `src/test/java`：测试代码
- `dianyouxuan.sql`：数据库初始化脚本

## 本地运行
1. 准备 MySQL、Redis
2. 导入数据库脚本：`dianyouxuan.sql`
3. 修改本地配置：`src/main/resources/application.yaml`
4. 启动应用：`mvn spring-boot:run`（或 IDE 运行 `DianYouXuanCampusApplication`）

## Redis Stream 初始化（首次）
若出现消费组不存在报错，请执行：

```text
XGROUP CREATE stream.campus.orders g1 $ MKSTREAM
```
