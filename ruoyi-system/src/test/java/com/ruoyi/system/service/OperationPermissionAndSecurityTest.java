package com.ruoyi.system.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.ruoyi.common.enums.DesensitizedType;
import com.ruoyi.common.utils.DesensitizedUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 权限与数据安全测试（8.2.2）
 */
class OperationPermissionAndSecurityTest
{
    private static final Pattern MAPPING_PATTERN = Pattern.compile("@(GetMapping|PostMapping|PutMapping|DeleteMapping|PatchMapping)");

    @Test
    void testOperationControllersPermissionIsolation() throws IOException
    {
        assertControllerPermission("ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/OperationLeadAiController.java",
            "operation:lead:query");
        assertControllerPermission("ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/OperationDashboardController.java",
            "operation:dashboard:list");
        assertControllerPermission("ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/OperationLeadTransferController.java",
            "operation:transfer:query");
    }

    @Test
    void testSensitiveDataMasking() {
        assertEquals("138****5678", DesensitizedType.PHONE.desensitizer().apply("13812345678"));
        assertEquals("********", DesensitizedUtil.password("Abc12345"));
    }

    private void assertControllerPermission(String relativePath, String permissionKey) throws IOException
    {
        Path root = Path.of(System.getProperty("user.dir"));
        if (root.getFileName() != null && "ruoyi-system".equals(root.getFileName().toString()))
        {
            root = root.getParent();
        }
        Path file = root.resolve(relativePath);
        String content = Files.readString(file, StandardCharsets.UTF_8);

        int mappingCount = countByPattern(content, MAPPING_PATTERN);
        int permissionCount = countByText(content, "@PreAuthorize(\"@ss.hasPermi('" + permissionKey + "')\")");

        assertTrue(mappingCount > 0, "未检测到接口映射: " + relativePath);
        assertEquals(mappingCount, permissionCount,
            "权限注解数量与接口映射数量不一致: " + relativePath + " (mapping=" + mappingCount + ", perm=" + permissionCount + ")");
    }

    private int countByPattern(String content, Pattern pattern)
    {
        Matcher matcher = pattern.matcher(content);
        int count = 0;
        while (matcher.find())
        {
            count++;
        }
        return count;
    }

    private int countByText(String content, String text)
    {
        int count = 0;
        int index = 0;
        while (index >= 0)
        {
            index = content.indexOf(text, index);
            if (index >= 0)
            {
                count++;
                index += text.length();
            }
        }
        return count;
    }
}
