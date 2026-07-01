package com.ruoyi.system.domain.dto;

import java.util.List;

/**
 * 客户档案树状结构DTO
 * 用于前端展示客户-文件两级树状结构
 *
 * @author 阿然
 */
public class CustomerArchiveTreeDTO {
    /** 客户ID */
    private Long customerId;

    /** 客户名称 */
    private String customerName;

    /** 该客户的档案文件列表 */
    private List<ArchiveFileDTO> files;

    /** 文件总数 */
    private Integer fileCount;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public List<ArchiveFileDTO> getFiles() {
        return files;
    }

    public void setFiles(List<ArchiveFileDTO> files) {
        this.files = files;
    }

    public Integer getFileCount() {
        return fileCount;
    }

    public void setFileCount(Integer fileCount) {
        this.fileCount = fileCount;
    }

    /**
     * 档案文件DTO（树状结构的子节点）
     */
    public static class ArchiveFileDTO {
        private Long id;
        private String fileName;
        private String filePath;
        private String fileType;
        private Long fileSize;
        private String content;
        private String status;
        private String author;
        private String uploadBy;
        private String uploadTime;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getFilePath() {
            return filePath;
        }

        public void setFilePath(String filePath) {
            this.filePath = filePath;
        }

        public String getFileType() {
            return fileType;
        }

        public void setFileType(String fileType) {
            this.fileType = fileType;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public void setFileSize(Long fileSize) {
            this.fileSize = fileSize;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getAuthor() {
            return author;
        }

        public void setAuthor(String author) {
            this.author = author;
        }

        public String getUploadBy() {
            return uploadBy;
        }

        public void setUploadBy(String uploadBy) {
            this.uploadBy = uploadBy;
        }

        public String getUploadTime() {
            return uploadTime;
        }

        public void setUploadTime(String uploadTime) {
            this.uploadTime = uploadTime;
        }
    }
}
