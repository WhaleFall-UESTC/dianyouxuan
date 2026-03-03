# 鐢典紭閫夛紙UESTC 鏍″洯鏈嶅姟骞冲彴锛?
鐢典紭閫夋槸闈㈠悜楂樻牎鍦烘櫙鐨勬湰鍦扮敓娲讳笌鏈嶅姟鑱氬悎鍚庣锛岃仛鐒︹€滄牎鍥晢鎴锋湇鍔?+ 鍐呭绀惧尯 + 娲诲姩鎶㈣喘鈥濅笁绫昏兘鍔涳紝鏀寔瀛︾敓蹇€熷彂鐜版湇鍔°€佸弬涓庢椿鍔ㄣ€佹矇娣€鍙ｇ鍐呭銆?
## 鎶€鏈爤
- `Spring Boot 2.7` + `MyBatis-Plus`
- `MySQL`锛堜笟鍔℃暟鎹級
- `Redis`锛堢櫥褰曟€併€佺紦瀛樸€佸垎甯冨紡閿併€丼tream 娑堟伅娴侊級
- `Redisson`锛堝苟鍙戞帶鍒讹級

## 鏍稿績浜偣
- 楠岃瘉鐮佺櫥褰曪細浣跨敤 Redis 淇濆瓨楠岃瘉鐮佷笌鐧诲綍鎬侊紝闄嶄綆鏁版嵁搴撳帇鍔涖€?- 缂撳瓨娌荤悊锛氬疄鐜扮紦瀛樼┛閫忥紙绌哄€肩紦瀛橈級銆佸嚮绌匡紙浜掓枼閿?閫昏緫杩囨湡锛夈€侀洩宕╋紙TTL 鍒嗘暎锛夐槻鎶ょ瓥鐣ャ€?- 闃茶秴鍗栵細娲诲姩涓嬪崟閾捐矾閫氳繃 Lua + Redis 鍒嗗竷寮忛攣淇濊瘉鍘熷瓙鏍￠獙涓庢墸鍑忋€?- 寮傛鍓婂嘲锛氬熀浜?Redis Stream 闃诲闃熷垪 + 绾跨▼姹犲紓姝ュ垱寤鸿鍗曪紝瑙ｈ€︿笅鍗曟帴鍙ｃ€?- 杩愯惀鐪嬫澘锛氭柊澧?`GET /campus-admin/overview` 鑱氬悎鐢ㄦ埛銆佹湇鍔°€佸笘瀛愩€佸綋鏃ヨ鍗曟寚鏍囥€?
## 鐩綍缁撴瀯
- `src/main/java/cn/uestc/dianyouxuan`锛氫富浠ｇ爜
- `src/main/resources/application.yaml`锛氳繍琛岄厤缃?- `src/main/resources/mapper`锛歁yBatis XML
- `src/main/resources/flash-activity.lua`锛氭椿鍔ㄤ笅鍗?Lua 鑴氭湰
- `src/test/java`锛氭祴璇曚唬鐮?- `dianyouxuan.sql`锛氬垵濮嬪寲鏁版嵁搴撹剼鏈?
## 鏈湴杩愯
1. 鍑嗗 MySQL 涓?Redis銆?2. 瀵煎叆鏁版嵁搴撹剼鏈細`dianyouxuan.sql`銆?3. 淇敼鏈湴閰嶇疆锛歚src/main/resources/application.yaml`銆?4. 鍚姩搴旂敤锛歚mvn spring-boot:run`锛堟垨 IDE 杩愯 `DianYouXuanCampusApplication`锛夈€?
## Redis Stream 鍒濆鍖栵紙棣栨锛?鑻ュ嚭鐜版秷璐圭粍涓嶅瓨鍦ㄦ姤閿欙紝璇锋墽琛岋細

```text
XGROUP CREATE stream.campus.orders g1 $ MKSTREAM
```


