package com.ruoyi.common.utils;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * 加密工具类测试
 */
public class EncryptUtilTest
{
    @Test
    public void testEncryptAndDecrypt()
    {
        String original = "敏感客户信息123";
        String encrypted = EncryptUtil.encrypt(original);
        String decrypted = EncryptUtil.decrypt(encrypted);
        assertEquals(original, decrypted);
    }

    @Test
    public void testEncryptWithCustomKey()
    {
        String original = "测试数据";
        String key = "MyCustomKey12345";
        String encrypted = EncryptUtil.encrypt(original, key);
        String decrypted = EncryptUtil.decrypt(encrypted, key);
        assertEquals(original, decrypted);
    }
}
