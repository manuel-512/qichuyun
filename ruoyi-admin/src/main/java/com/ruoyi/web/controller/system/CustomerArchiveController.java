package com.ruoyi.web.controller.system;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CustomerArchive;
import com.ruoyi.system.domain.dto.CustomerArchiveTreeDTO;
import com.ruoyi.system.service.ICustomerArchiveService;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.framework.service.MinioService;

/**
 * 客户档案Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/archive")
public class CustomerArchiveController extends BaseController {
    @Autowired
    private ICustomerArchiveService customerArchiveService;

    @Autowired
    private MinioService minioService;

    @PreAuthorize("@ss.hasPermi('system:archive:list')")
    @GetMapping("/list")
    public TableDataInfo list(CustomerArchive customerArchive) {
        startPage();
        List<CustomerArchive> list = customerArchiveService.selectCustomerArchiveList(customerArchive);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:archive:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(customerArchiveService.selectCustomerArchiveById(id));
    }

    @PreAuthorize("@ss.hasPermi('system:archive:add')")
    @Log(title = "客户档案", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CustomerArchive customerArchive) {
        return toAjax(customerArchiveService.insertCustomerArchive(customerArchive));
    }

    @PreAuthorize("@ss.hasPermi('system:archive:edit')")
    @Log(title = "客户档案", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CustomerArchive customerArchive) {
        return toAjax(customerArchiveService.updateCustomerArchive(customerArchive));
    }

    @PreAuthorize("@ss.hasPermi('system:archive:remove')")
    @Log(title = "客户档案", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        for (Long id : ids) {
            try {
                CustomerArchive archive = customerArchiveService.selectCustomerArchiveById(id);
                if (archive != null && archive.getFilePath() != null && !archive.getFilePath().isEmpty()) {
                    minioService.deleteFile(archive.getFilePath());
                }
            } catch (Exception e) {
                logger.error("删除MinIO文件失败: {}", e.getMessage());
            }
        }
        return toAjax(customerArchiveService.deleteCustomerArchiveByIds(ids));
    }

    @PreAuthorize("@ss.hasPermi('system:archive:add')")
    @Log(title = "上传客户档案", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    public AjaxResult uploadFile(MultipartFile file, Long customerId, String folderPath) {
        if (file.isEmpty()) {
            return error("上传文件不能为空");
        }
        try {
            String minioFileName = minioService.uploadFile(file);

            CustomerArchive archive = new CustomerArchive();
            archive.setCustomerId(customerId);
            String originalName = file.getOriginalFilename();
            if (originalName != null && originalName.contains("/")) {
                originalName = originalName.substring(originalName.lastIndexOf("/") + 1);
            }
            archive.setFileName(originalName);
            archive.setFilePath(minioFileName);
            archive.setFileType(file.getContentType());
            archive.setFileSize(file.getSize());
            archive.setFolderPath(folderPath);
            archive.setUploadBy(getUsername());
            archive.setUploadTime(new java.util.Date());

            customerArchiveService.insertCustomerArchive(archive);
            return success(archive);
        } catch (Exception e) {
            return error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 获取客户档案树状结构（客户-文件两级结构）
     */
    @PreAuthorize("@ss.hasPermi('system:archive:list')")
    @GetMapping("/tree")
    public AjaxResult getArchiveTree() {
        List<CustomerArchiveTreeDTO> tree = customerArchiveService.selectCustomerArchiveTree();
        return success(tree);
    }

    /**
     * 下载客户档案文件
     */
    @PreAuthorize("@ss.hasPermi('system:archive:query')")
    @GetMapping("/download/{id}")
    public void download(@PathVariable Long id, HttpServletResponse response) {
        CustomerArchive archive = customerArchiveService.selectCustomerArchiveById(id);
        if (archive == null || archive.getFilePath() == null) {
            return;
        }
        try (java.io.InputStream inputStream = minioService.downloadFile(archive.getFilePath());
             java.io.OutputStream outputStream = response.getOutputStream()) {
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition",
                "attachment; filename=" + java.net.URLEncoder.encode(archive.getFileName(), "UTF-8"));
            byte[] buffer = new byte[4096];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }
            outputStream.flush();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
