# MySQL 自动备份与恢复说明

适用环境：当前 RuoYi-Vue Docker MySQL 容器（`qichuyun-mysql`）

## 1. 备份脚本

脚本路径：

- [scripts/backup_mysql.ps1](../scripts/backup_mysql.ps1)

默认行为：

- 备份数据库 `ry-vue`
- 输出到 `RuoYi-Vue/backup/mysql`
- 自动生成 `.sha256` 校验文件
- 自动清理 30 天前旧备份

手动执行：

```powershell
powershell -ExecutionPolicy Bypass -File "D:\biancheng\新建文件夹\RuoYi-Vue\scripts\backup_mysql.ps1"
```

自定义保留天数：

```powershell
powershell -ExecutionPolicy Bypass -File "D:\biancheng\新建文件夹\RuoYi-Vue\scripts\backup_mysql.ps1" -KeepDays 14
```

## 2. 恢复脚本

脚本路径：

- [scripts/restore_mysql.ps1](../scripts/restore_mysql.ps1)

执行恢复：

```powershell
powershell -ExecutionPolicy Bypass -File "D:\biancheng\新建文件夹\RuoYi-Vue\scripts\restore_mysql.ps1" -BackupFile "D:\biancheng\新建文件夹\RuoYi-Vue\backup\mysql\ry-vue_20260303_010000.sql"
```

如目标库不存在可加 `-CreateDatabase`。

## 3. Windows 计划任务（每天自动备份）

建议每日凌晨执行：

```powershell
schtasks /Create /SC DAILY /TN "RuoYi-MySQL-Backup" /TR "powershell -ExecutionPolicy Bypass -File \"D:\biancheng\新建文件夹\RuoYi-Vue\scripts\backup_mysql.ps1\"" /ST 02:30
```

检查任务：

```powershell
schtasks /Query /TN "RuoYi-MySQL-Backup" /V /FO LIST
```

删除任务：

```powershell
schtasks /Delete /TN "RuoYi-MySQL-Backup" /F
```

## 4. 建议的备份策略

- 每天 1 次全量（本地）
- 每周同步一份到外置盘或网盘（异地）
- 至少保留 14~30 天
- 每月做一次恢复演练，确保备份可用
