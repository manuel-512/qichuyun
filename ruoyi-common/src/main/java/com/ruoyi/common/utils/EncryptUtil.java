package com.ruoyi.common.utils;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 加密工具类
 *
 * @author ruoyi
 */
public class EncryptUtil
{
    private static final String ALGORITHM = "AES";
    private static final String DEFAULT_KEY = "RuoYi2024System!"; // 16字节密钥

    /**
     * AES加密
     *
     * @param content 待加密内容
     * @return 加密后的Base64字符串
     */
    public static String encrypt(String content)
    {
        return encrypt(content, DEFAULT_KEY);
    }

    /**
     * AES加密
     *
     * @param content 待加密内容
     * @param key 密钥(16字节)
     * @return 加密后的Base64字符串
     */
    public static String encrypt(String content, String key)
    {
        try
        {
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), ALGORITHM);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encrypted = cipher.doFinal(content.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        }
        catch (Exception e)
        {
            throw new RuntimeException("加密失败", e);
        }
    }

    /**
     * AES解密
     *
     * @param encryptedContent 加密的Base64字符串
     * @return 解密后的内容
     */
    public static String decrypt(String encryptedContent)
    {
        return decrypt(encryptedContent, DEFAULT_KEY);
    }

    /**
     * AES解密
     *
     * @param encryptedContent 加密的Base64字符串
     * @param key 密钥(16字节)
     * @return 解密后的内容
     */
    public static String decrypt(String encryptedContent, String key)
    {
        try
        {
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), ALGORITHM);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedContent));
            return new String(decrypted, StandardCharsets.UTF_8);
        }
        catch (Exception e)
        {
            throw new RuntimeException("解密失败", e);
        }
    }
}
