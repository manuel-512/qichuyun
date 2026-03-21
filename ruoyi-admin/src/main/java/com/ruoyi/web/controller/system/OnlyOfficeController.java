package com.ruoyi.web.controller.system;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.CustomerArchive;
import com.ruoyi.system.service.ICustomerArchiveService;
import com.ruoyi.framework.service.MinioService;

/**
 * OnlyOffice 文档编辑 Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/onlyoffice")
public class OnlyOfficeController {

    private static final Logger log = LoggerFactory.getLogger(OnlyOfficeController.class);

    @Autowired
    private ICustomerArchiveService customerArchiveService;

    @Autowired
    private MinioService minioService;

    @Value("${onlyoffice.docServerUrl}")
    private String docServerUrl;

    @Value("${onlyoffice.callbackBaseUrl}")
    private String callbackBaseUrl;

    @Value("${onlyoffice.jwtSecret}")
    private String jwtSecret;

    /**
     * 获取 OnlyOffice 编辑器配置（前端调用，需认证）
     */
    @GetMapping("/config/{id}")
    public AjaxResult getEditorConfig(@PathVariable Long id) {
        CustomerArchive archive = customerArchiveService.selectCustomerArchiveById(id);
        if (archive == null || archive.getFilePath() == null) {
            return AjaxResult.error("文件不存在");
        }

        String fileName = archive.getFileName();
        String fileExt = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        String documentType = getDocumentType(fileExt);

        if (documentType == null) {
            return AjaxResult.error("不支持编辑该文件格式");
        }

        // 文件下载地址（OnlyOffice 容器通过此地址获取文件）
        String fileUrl = callbackBaseUrl + "/onlyoffice/file/" + id;
        // 编辑完成回调地址
        String callbackUrl = callbackBaseUrl + "/onlyoffice/callback";

        // 文档唯一标识（用 id + 修改时间 生成，确保每次编辑后 key 变化）
        String docKey = "doc_" + id + "_" + System.currentTimeMillis();

        Map<String, Object> config = new HashMap<>();

        // document 配置
        Map<String, Object> document = new HashMap<>();
        document.put("fileType", fileExt);
        document.put("key", docKey);
        document.put("title", fileName);
        document.put("url", fileUrl);
        config.put("document", document);

        // documentType
        config.put("documentType", documentType);

        // editorConfig 配置
        Map<String, Object> editorConfig = new HashMap<>();
        editorConfig.put("callbackUrl", callbackUrl + "?id=" + id);
        editorConfig.put("lang", "zh-CN");
        editorConfig.put("mode", "edit");
        config.put("editorConfig", editorConfig);

        // 用 JWT 签名 config（OnlyOffice 要求 token 在 config 内部）
        String token = Jwts.builder()
                .setClaims(config)
                .signWith(SignatureAlgorithm.HS256, jwtSecret.getBytes())
                .compact();
        config.put("token", token);

        // 返回 docServerUrl 供前端加载 JS API
        Map<String, Object> result = new HashMap<>();
        result.put("config", config);
        result.put("docServerUrl", docServerUrl);

        return AjaxResult.success(result);
    }

    /**
     * 提供文件下载（供 OnlyOffice 容器拉取，匿名访问）
     */
    @GetMapping("/file/{id}")
    public void getFile(@PathVariable Long id, HttpServletResponse response) {
        CustomerArchive archive = customerArchiveService.selectCustomerArchiveById(id);
        if (archive == null || archive.getFilePath() == null) {
            response.setStatus(404);
            return;
        }
        try (InputStream is = minioService.downloadFile(archive.getFilePath());
             OutputStream os = response.getOutputStream()) {
            String ext = archive.getFileName().substring(archive.getFileName().lastIndexOf(".") + 1).toLowerCase();
            response.setContentType(getContentType(ext));
            byte[] buffer = new byte[4096];
            int len;
            while ((len = is.read(buffer)) > 0) {
                os.write(buffer, 0, len);
            }
            os.flush();
        } catch (Exception e) {
            log.error("OnlyOffice 获取文件失败", e);
            response.setStatus(500);
        }
    }

    /**
     * OnlyOffice 编辑回调（匿名访问）
     * status: 1=正在编辑, 2=准备保存, 6=编辑已关闭可保存, 7=强制保存
     */
    @PostMapping("/callback")
    public Map<String, Object> callback(@RequestParam Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> response = new HashMap<>();
        response.put("error", 0);

        int status = (int) body.getOrDefault("status", 0);
        String downloadUrl = (String) body.get("url");

        // status 2 或 6 表示文档可以保存
        if ((status == 2 || status == 6) && downloadUrl != null) {
            try {
                saveEditedFile(id, downloadUrl);
                log.info("OnlyOffice 回调保存成功, archiveId={}", id);
            } catch (Exception e) {
                log.error("OnlyOffice 回调保存失败, archiveId={}", id, e);
                response.put("error", 1);
            }
        }
        return response;
    }

    /**
     * 从 OnlyOffice 下载编辑后的文件并保存回 MinIO
     */
    private void saveEditedFile(Long archiveId, String downloadUrl) throws Exception {
        CustomerArchive archive = customerArchiveService.selectCustomerArchiveById(archiveId);
        if (archive == null) {
            throw new RuntimeException("档案不存在: " + archiveId);
        }

        // OnlyOffice 返回的 downloadUrl 是容器内部地址（如 http://localhost/cache/files/...）
        // 后端在宿主机上，需要替换为宿主机可访问的 docServerUrl（http://localhost:8088）
        String fixedUrl = downloadUrl.replaceFirst("https?://[^/]+", docServerUrl);
        log.info("OnlyOffice 下载URL重写: {} -> {}", downloadUrl, fixedUrl);
        URL url = new URL(fixedUrl);
        try (InputStream is = url.openStream()) {
            // 删除旧文件
            String oldFilePath = archive.getFilePath();
            // 上传新文件到 MinIO（复用原文件名前缀）
            String newFileName = java.util.UUID.randomUUID().toString() + "-" + archive.getFileName();
            minioService.uploadStream(is, newFileName, getContentType(
                archive.getFileName().substring(archive.getFileName().lastIndexOf(".") + 1).toLowerCase()));

            // 更新数据库记录
            archive.setFilePath(newFileName);
            archive.setUploadTime(new java.util.Date());
            customerArchiveService.updateCustomerArchive(archive);

            // 删除旧文件
            try {
                minioService.deleteFile(oldFilePath);
            } catch (Exception e) {
                log.warn("删除旧文件失败: {}", oldFilePath, e);
            }
        }
    }

    /**
     * 根据扩展名判断 OnlyOffice 文档类型
     */
    private String getDocumentType(String ext) {
        return switch (ext) {
            case "doc", "docx", "odt", "rtf", "txt" -> "word";
            case "xls", "xlsx", "ods", "csv" -> "cell";
            case "ppt", "pptx", "odp" -> "slide";
            default -> null;
        };
    }

    /**
     * 根据扩展名返回 Content-Type
     */
    private String getContentType(String ext) {
        return switch (ext) {
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "doc" -> "application/msword";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "xls" -> "application/vnd.ms-excel";
            case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "ppt" -> "application/vnd.ms-powerpoint";
            case "pdf" -> "application/pdf";
            case "csv" -> "text/csv";
            default -> "application/octet-stream";
        };
    }
}