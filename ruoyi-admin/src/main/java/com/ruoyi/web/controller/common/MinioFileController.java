package com.ruoyi.web.controller.common;

import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.framework.service.MinioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * MinIO文件控制器
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/common/minio")
public class MinioFileController
{
    @Autowired
    private MinioService minioService;

    /**
     * 上传文件
     */
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file)
    {
        try
        {
            String fileName = minioService.uploadFile(file);
            return AjaxResult.success("上传成功", fileName);
        }
        catch (Exception e)
        {
            return AjaxResult.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 下载文件
     */
    @GetMapping("/download/{fileName}")
    public void download(@PathVariable String fileName, HttpServletResponse response)
    {
        try (InputStream inputStream = minioService.downloadFile(fileName);
             OutputStream outputStream = response.getOutputStream())
        {
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=" + fileName);

            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0)
            {
                outputStream.write(buffer, 0, length);
            }
            outputStream.flush();
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    /**
     * 删除文件
     */
    @DeleteMapping("/delete/{fileName}")
    public AjaxResult delete(@PathVariable String fileName)
    {
        try
        {
            minioService.deleteFile(fileName);
            return AjaxResult.success("删除成功");
        }
        catch (Exception e)
        {
            return AjaxResult.error("删除失败: " + e.getMessage());
        }
    }
}
