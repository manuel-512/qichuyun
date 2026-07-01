package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 客户档案文件对象 customer_file
 *
 * @author 伊甸
 * @date 2026-02-20
 */
public class CustomerFile extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 所属文件夹ID（关联customer_folder.id） */
    @Excel(name = "所属文件夹ID", readConverterExp = "关=联customer_folder.id")
    private Long folderId;

    /** 文件名 */
    @Excel(name = "文件名")
    private String fileName;

    /** 文件类型（pdf/doc/docx/xls/xlsx/jpg/png/zip） */
    @Excel(name = "文件类型", readConverterExp = "p=df/doc/docx/xls/xlsx/jpg/png/zip")
    private String fileType;

    /** 文件大小（字节） */
    @Excel(name = "文件大小", readConverterExp = "字=节")
    private Long fileSize;

    /** 文件存储路径 */
    private String fileUrl;

    /** 版本号 */
    @Excel(name = "版本号")
    private Long version;

    /** 上传人ID（关联sys_user.user_id） */
    @Excel(name = "上传人ID", readConverterExp = "关=联sys_user.user_id")
    private Long uploadBy;

    /** 上传时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "上传时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date uploadTime;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }

    public void setFolderId(Long folderId)
    {
        this.folderId = folderId;
    }

    public Long getFolderId()
    {
        return folderId;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    public String getFileName()
    {
        return fileName;
    }

    public void setFileType(String fileType)
    {
        this.fileType = fileType;
    }

    public String getFileType()
    {
        return fileType;
    }

    public void setFileSize(Long fileSize)
    {
        this.fileSize = fileSize;
    }

    public Long getFileSize()
    {
        return fileSize;
    }

    public void setFileUrl(String fileUrl)
    {
        this.fileUrl = fileUrl;
    }

    public String getFileUrl()
    {
        return fileUrl;
    }

    public void setVersion(Long version)
    {
        this.version = version;
    }

    public Long getVersion()
    {
        return version;
    }

    public void setUploadBy(Long uploadBy)
    {
        this.uploadBy = uploadBy;
    }

    public Long getUploadBy()
    {
        return uploadBy;
    }

    public void setUploadTime(Date uploadTime)
    {
        this.uploadTime = uploadTime;
    }

    public Date getUploadTime()
    {
        return uploadTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("folderId", getFolderId())
            .append("fileName", getFileName())
            .append("fileType", getFileType())
            .append("fileSize", getFileSize())
            .append("fileUrl", getFileUrl())
            .append("version", getVersion())
            .append("uploadBy", getUploadBy())
            .append("uploadTime", getUploadTime())
            .toString();
    }
}
