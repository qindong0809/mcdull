# 国际化翻译开发流程与生成导入指南

> 面向对象：前端开发、后端开发、实施与运维人员。  
> 适用场景：新增/修改国际化文案；把前后端国际化配置文件导入后台；覆盖已有译文；向生产环境迁移翻译。

---

## 0. 核心链路

```text
① 开发写代码里的 key + 静态兜底文件
   ↓
② 生成可导入的配置文件（前端 JSON / 后端 properties / 测试环境导出 ZIP）
   ↓
③ 后台导入：预览差异 → 覆盖二次确认 → 确认导入
   ↓
④ 写入 administrator_i18n_message（默认已发布）→ 清缓存 → 审计留痕
   ↓
⑤ 生产环境：测试环境导出 ZIP → 生产导入 ZIP → 验证
```

三个关键结论：

1. **开发不必等后台**：代码里写 `key` 并在静态语言包/properties 补兜底，功能即可正常运行；后台是运行时覆盖层。
2. **后台已发布文案优先于静态兜底**：`DB 已发布文案 > 静态语言包 / properties > key 本身`。
3. **覆盖必须走二次确认**：预览存在覆盖项时弹确认框，确认后才以 `force=true` 提交；被覆盖的旧值进入审计日志。

---

## 1. 职责与交付物

| 阶段 | 负责人 | 交付物 | 是否必须 |
|---|---|---|---|
| 代码开发 | 前端 | 代码中 `$t('key')` + `src/i18n/lang/<语言>/<系统code>.json` 兜底文案 | 必须 |
| 代码开发 | 后端 | `message_*.properties` / `framework_*.properties` + 使用 `MessageSource` 或 `@Transform` | 必须 |
| 配置生成 | 开发/实施 | 整理好的前端 JSON、后端 properties，或后台导出的 `i18n-patch.zip` | 推荐 |
| 后台导入 | 开发/实施 | 预览批次 `batchNo`、二次确认后的导入结果 | 推荐 |
| 环境迁移 | 实施/运维 | 测试环境导出 ZIP → 生产导入 ZIP | 生产必须 |
| 日常维护 | 业务 | 在后台修改已有 key 的译文并发布 | 常态 |

---

## 2. 开发流程

### 2.1 前端：写 key 与静态兜底

语言包位置：

```text
mcdull-vue3/src/i18n/
├── index.js                       # 自动 glob 加载 lang/*/*.json
└── lang/
    ├── zh-CN/
    │   ├── system.json
    │   ├── administrator.json
    │   └── workflow.json
    └── en-US/
        ├── system.json
        ├── administrator.json
        └── workflow.json
```

规则：

- 文件名即 `applicationCode`，并自动作为 key 的顶层前缀，例如 `system.json` 中的 `setting.title` 对应 `system.setting.title`。
- 语言目录使用连字符 `zh-CN` / `en-US`；导入后台时对应语言代码为下划线格式 `zh_CN` / `en_US`（由 `src/i18n/index.js` 的 `LOCALE_DIR_MAP` 映射）。
- 新增系统时，在**每种语言目录**下新增同名 JSON 文件即可，无需改 `index.js`。
- 代码中统一使用 `$t('system.setting.title')`；兼容纯 JS 场景用 `src/utils/i18n-t.js` 导出的 `t`。
- 静态 JSON 按语言分文件、值为字符串，示例：

`lang/zh-CN/system.json`

```json
{
  "setting": {
    "title": "网站设置"
  }
}
```

`lang/en-US/system.json`

```json
{
  "setting": {
    "title": "Website Settings"
  }
}
```

> 静态语言包用于运行时兜底；后台同 key 的已发布文案会覆盖它。前端启动时通过 `/api/administrator/i18n/bundle` 拉取已发布文案并合并，失败时自动回退静态包。

### 2.2 后端：properties 与错误提示

| 文件 | 位置 | scope |
|---|---|---|
| `message.properties` / `message_zh_CN.properties` / `message_en_US.properties` | `mcdull-.../system-core/src/main/resources/i18n/` | `backend` |
| `framework.properties` / `framework_zh_CN.properties` / `framework_en_US.properties` | `mcdull-framework-starter-web/src/main/resources/i18n/` | `framework` |

规则：

- 业务提示/错误码用 `backend`，框架通用提示与枚举文案用 `framework`；导入时文件名含 `framework` 会识别为 `framework`，否则为 `backend`。
- key 使用小写点分格式，示例：

```properties
system.user.not.found=用户 {0} 不存在
framework.common.success=操作成功
```

- 占位符统一用 `{0}`（同时兼容 vue-i18n 与 Java `MessageFormat`），不要写 `{name}`、`%s`、`${name}`。
- 取文案顺序：当前语言 → 默认语言 → properties → key 本身。

### 2.3 存量硬编码文案的一次性迁移

前端提供了迁移脚本，位于 `mcdull-vue3/scripts/`：

```bash
# 仅统计，不写文件
npm run i18n:migrate:dry

# 执行迁移：把 .vue 中硬编码中文替换为 $t(key) / i18nT(key)，并合并进语言包
npm run i18n:migrate

# JS 文件中的中文迁移
npm run i18n:migrate:js
```

注意：

- 迁移脚本生成的 key 在冲突时会追加 6 位哈希后缀（含 `-`），**不符合导入校验规范**，需人工改成合法的小写点分 key。
- 脚本只能做机械替换，翻译质量与 key 语义必须由开发复核。

### 2.4 Key 命名规范（导入校验同样适用）

```text
<系统code>.<模块>.<对象>.<动作/字段>
```

- 正则：`^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+$`，长度不超过 128。
- 只允许小写字母、数字与点；禁止冒号、下划线、连字符、驼峰、中文、空格。
- 一个 key 只表达一个含义；节点自身文案用 `.value` 叶子，如 `administrator.i18n.manage.add.value`。
- `scope + application_code + key_code` 必须唯一。

### 2.5 开发自测

1. 切换中英文，确认代码 key 与静态兜底文案正确显示。
2. 故意删除某语言译文，确认回退到默认语言 `zh_CN`。
3. 确认没有把中文硬编码在业务代码里。

---

## 3. 生成流程（产出可导入文件）

### 3.1 前端 JSON

- 直接取 `src/i18n/lang/<语言目录>/<系统code>.json` 作为导入文件。
- 导入时必须指定 `applicationCode`（文件名含 `system`/`administrator`/`workflow` 等会自动带出）与 `languageCode`。
- 后端会把嵌套 JSON 拍平为 key：`setting.title` → `system.setting.title`，并把该文件的值作为所选语言的译文写入 `message_json`。
- 该 `languageCode` 必须已在后台「语言管理」中存在；不存在的语言会在预览时报错。
- 同名 key 在不同语言分别导入时按语言合并，不会用单语言文件覆盖其他语言译文。

### 3.2 后端 properties

- 直接取 `message_zh_CN.properties`、`framework_en_US.properties` 等。
- 文件名必须包含 `zh_CN` 或 `en_US`，语言代码从文件名识别；导入时仍需选择 `applicationCode`。
- 不支持 Excel；当前支持 JSON / properties / ZIP。

### 3.3 测试环境导出 ZIP

需要整批迁移或跨环境同步时，在后台「文案管理」按 `scope / 系统 / 语言` 筛选后点「导出 ZIP」，得到 `i18n-patch.zip`。ZIP 内含 `data.json`，自带系统信息，导入时无需再选系统与语言。

### 3.4 生成自检

| 检查项 | 要求 |
|---|---|
| key 格式 | 符合 `^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+$`，无哈希后缀 |
| 语言代码 | 使用 `zh_CN` / `en_US` 下划线格式，禁止 `zh-CN`；且后台语言表中已存在（正常展示还需启用） |
| 前端 JSON 结构 | 必须是对象，叶子节点是字符串；导入时按层级拍平成 key |
| 后台 message_json | 必须是对象，value 必须是字符串，必须包含默认语言 |
| 占位符 | 统一 `{0}`，各语言数量与顺序一致 |
| scope | 页面/菜单 `frontend`，业务错误 `backend`，框架/枚举 `framework` |
| 唯一性 | `scope + applicationCode + keyCode` 不重复 |

不合规的条目在预览中会标记为 `INVALID` 并给出原因，校验不通过的数据不会导入。

---

## 4. 导入后台系统与覆盖二次确认

### 4.1 入口与权限

菜单：`后台管理 → 国际化文案管理 → 文案管理 → 导入`。

| 权限点 | 用途 |
|---|---|
| `administrator:i18n:import` | 导入预览与确认 |
| `administrator:i18n:export` | 导出 ZIP |
| `administrator:i18n:read` | 查看文案 |
| `administrator:i18n:publish` | 发布/取消发布 |
| `administrator:i18n:refresh` | 缓存刷新 |

### 4.2 三种导入方式

| 方式 | 文件 | 需选择 | 接口 |
|---|---|---|---|
| 前端 JSON | `system.json` / `administrator.json` / `workflow.json` | 系统 + 语言 | `POST /api/administrator/i18n/import/frontend` |
| 后端 properties | `message_zh_CN.properties` 等 | 系统（语言从文件名识别） | `POST /api/administrator/i18n/import/backend` |
| ZIP | `i18n-patch.zip` | 无，数据自带系统信息 | `POST /api/administrator/i18n/import/zip` |

### 4.3 预览 → 二次确认 → 导入

```text
选择文件并上传
  ↓ 预览接口返回 batchNo 与差异明细
新增 ADD / 覆盖 UPDATE / 相同 SAME / 非法 INVALID
  ↓
存在覆盖项（updateCount > 0）→ 弹出二次确认框
  ↓ 点「确认覆盖」
提交 batchNo + force=true + 仅 ADD/UPDATE 条目
  ↓ 服务端逐条校验 + 写入 + 写审计 + 清缓存
返回实际 addCount / updateCount / conflictCount / invalidCount
```

关键行为：

- 全量新增（无覆盖）时，点「导入」直接提交，`force=false`。
- **覆盖二次确认由前端 `i18n-import-modal.vue` 在预览后触发**；只有确认后才把 `force` 置为 `true`。
- 服务端在未确认（`force=false`）时，如果预览后库中旧值已变化（并发修改），该条记为 `conflictCount` 并跳过，防止误覆盖。
- `force=true` 时按预览批次允许覆盖，旧值写入审计日志（`AdminI18nAudit`）。
- `SAME` 自动跳过，`INVALID` 不会被导入。
- 导入默认按**已发布**写入（`publish` 缺省为 true），导入后无需逐条发布。
- 多语言按语言合并：只覆盖文件中包含的语种，其他语种译文保留。

### 4.4 导入后验证

1. 查看导入结果的数量是否符合预期（尤其 `conflictCount` 是否为 0）。
2. 在文案管理搜索对应 key，核对各语言 `message_json`。
3. 需要时点「缓存刷新」，再让用户刷新浏览器。
4. 切换语言验证前端页面、菜单名与后端接口提示。

---

## 5. 生产环境翻译导入

### 5.1 推荐路径

```text
测试环境完成开发导入与业务校对
  ↓
测试环境按 scope/系统/语言导出 i18n-patch.zip
  ↓
生产环境语言表先启用对应语言（如新增 ja_JP）
  ↓
生产后台导入 ZIP → 预览差异 → 覆盖二次确认 → 确认导入
  ↓
缓存刷新 + 页面/接口验证
```

> 生产环境优先使用「测试导出 ZIP → 生产导入 ZIP」，避免在生产重复拼接 JSON/properties，也避免人工漏翻。

### 5.2 操作步骤

1. **导入前**
   - 在生产「语言管理」确认目标语言已存在且启用，默认语言唯一。
   - 先在生产导出一次当前文案 ZIP 作为备份（当前版本没有多版本与一键回滚）。
   - 选择低峰窗口，确认有 `administrator:i18n:import` 权限。
2. **导入中**
   - 上传测试环境导出的 ZIP，点「预览」，核对 `addCount` / `updateCount` / `sameCount` / `invalidCount`。
   - 逐条检查覆盖项的新旧值；有覆盖时必须走二次确认，不允许跳过。
   - 确认后导入，记录 `batchNo` 与操作人。
3. **导入后**
   - 点「缓存刷新」。
   - 用测试账号切换语言，验证页面标题、按钮、菜单与接口错误提示。
   - 若发现文案错误：在后台修改对应 key 并发布（或用备份 ZIP 重新导入），不要直接改数据库。

### 5.3 生产红线

- 不要在预览出现 `INVALID` 或数量异常时强行导入。
- 不要绕过二次确认，不要在没有备份的情况下覆盖已有译文。
- 不要在生产直接修改 `administrator_i18n_message.message_json`。
- 不要忘记先启用目标语言；语言未启用时该语言译文不会正常展示。
- 不要让导入与业务人员的批量改文案同时进行，避免 `conflictCount` 增加。

---

## 6. 接口与权限速查

| 接口 | 说明 | 权限 |
|---|---|---|
| `POST /api/administrator/i18n/import/frontend` | 前端 JSON 预览 | `administrator:i18n:import` |
| `POST /api/administrator/i18n/import/backend` | 后端 properties 预览 | `administrator:i18n:import` |
| `POST /api/administrator/i18n/import/zip` | ZIP 预览 | `administrator:i18n:import` |
| `POST /api/administrator/i18n/import/confirm` | 确认导入（`batchNo`、`force`、`items`） | `administrator:i18n:import` |
| `POST /api/administrator/i18n/export/zip` | 导出 ZIP | `administrator:i18n:export` |
| `GET /api/administrator/i18n/bundle` | 前端按 scope + 语言拉取已发布文案 | 公开 |
| `GET /api/administrator/i18n/cache/refresh` | 手动清缓存 | `administrator:i18n:refresh` |

缓存 key 格式：`mcdull:i18n:bundle:{scope}:{languageCode}`，例如 `mcdull:i18n:bundle:frontend:zh_CN`。

---

## 7. 验收清单

- [ ] 代码中没有硬编码中文，全部使用 `$t('key')` / `t('key')`。
- [ ] 静态 JSON / properties 已补默认语言与其他语言兜底。
- [ ] key 符合小写点分规范，无哈希后缀、无中文、无空格。
- [ ] `scope` 与 `applicationCode` 选择正确。
- [ ] 占位符统一 `{0}`，各语言一致。
- [ ] 导入前已预览差异，覆盖项已二次确认。
- [ ] `conflictCount = 0`，`invalidCount = 0`。
- [ ] 导入后已刷新缓存并验证页面与接口。
- [ ] 生产导入使用的是测试环境校对后的 ZIP，且已备份当前文案。
- [ ] 生产目标语言已启用，默认语言唯一。

---

## 8. 常见问题

| 现象 | 原因与处理 |
|---|---|
| 预览中大量 `INVALID` | key 含 `-`/中文/空格，或语言代码写成 `zh-CN`；按规范修正后重新生成文件 |
| 确认导入后 `conflictCount > 0` | 预览后库中值被改动且未确认覆盖；重新预览并走二次确认 |
| 页面不显示新文案 | 未发布、scope 选错、key 不一致、缓存未清或浏览器未刷新 |
| 后端接口仍返回 key | 文案不在 `backend`/`framework` scope，或语言代码不匹配 |
| 英文没翻译 | 自动回退默认语言 `zh_CN`，属正常现象，后续补译即可 |
| 覆盖错了要回滚 | 当前版本无多版本/一键回滚：改回原值并发布，或用导入前备份的 ZIP 重新导入 |
