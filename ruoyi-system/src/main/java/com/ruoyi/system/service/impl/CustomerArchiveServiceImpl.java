package com.ruoyi.system.service.impl;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
import java.text.SimpleDateFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.CustomerArchiveMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.domain.CustomerArchive;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.CustomerArchiveTreeDTO;
import com.ruoyi.system.service.ICustomerArchiveService;

/**
 * 客户档案Service实现
 *
 * @author 阿然
 */
@Service
public class CustomerArchiveServiceImpl implements ICustomerArchiveService {

    @Autowired
    private CustomerArchiveMapper customerArchiveMapper;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Override
    public CustomerArchive selectCustomerArchiveById(Long id) {
        return customerArchiveMapper.selectCustomerArchiveById(id);
    }

    @Override
    public List<CustomerArchive> selectCustomerArchiveList(CustomerArchive customerArchive) {
        return customerArchiveMapper.selectCustomerArchiveList(customerArchive);
    }

    @Override
    public int insertCustomerArchive(CustomerArchive customerArchive) {
        return customerArchiveMapper.insertCustomerArchive(customerArchive);
    }

    @Override
    public int updateCustomerArchive(CustomerArchive customerArchive) {
        return customerArchiveMapper.updateCustomerArchive(customerArchive);
    }

    @Override
    public int deleteCustomerArchiveByIds(Long[] ids) {
        return customerArchiveMapper.deleteCustomerArchiveByIds(ids);
    }

    @Override
    public int deleteCustomerArchiveById(Long id) {
        return customerArchiveMapper.deleteCustomerArchiveById(id);
    }

    @Override
    public List<CustomerArchiveTreeDTO> selectCustomerArchiveTree() {
        // 查询所有档案
        List<CustomerArchive> allArchives = customerArchiveMapper.selectCustomerArchiveList(new CustomerArchive());

        // 按客户ID分组
        Map<Long, List<CustomerArchive>> archivesByCustomer = allArchives.stream()
            .filter(archive -> archive.getCustomerId() != null)
            .collect(Collectors.groupingBy(CustomerArchive::getCustomerId));

        // 构建树状结构
        List<CustomerArchiveTreeDTO> treeList = new ArrayList<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        for (Map.Entry<Long, List<CustomerArchive>> entry : archivesByCustomer.entrySet()) {
            Long customerId = entry.getKey();
            List<CustomerArchive> archives = entry.getValue();

            // 获取客户信息
            CustomerInfo customer = customerInfoMapper.selectCustomerInfoById(customerId);
            if (customer == null) {
                continue; // 跳过不存在的客户
            }

            // 只显示成交客户（customerStatus = 2）
            if (customer.getCustomerStatus() == null || customer.getCustomerStatus() != 2) {
                continue;
            }

            // 构建树节点
            CustomerArchiveTreeDTO treeNode = new CustomerArchiveTreeDTO();
            treeNode.setCustomerId(customerId);
            treeNode.setCustomerName(customer.getCustomerName());
            treeNode.setFileCount(archives.size());

            // 构建文件列表
            List<CustomerArchiveTreeDTO.ArchiveFileDTO> files = new ArrayList<>();
            for (CustomerArchive archive : archives) {
                CustomerArchiveTreeDTO.ArchiveFileDTO fileDTO = new CustomerArchiveTreeDTO.ArchiveFileDTO();
                fileDTO.setId(archive.getId());
                fileDTO.setFileName(archive.getFileName());
                fileDTO.setFilePath(archive.getFilePath());
                fileDTO.setFileType(archive.getFileType());
                fileDTO.setFileSize(archive.getFileSize());
                fileDTO.setContent(archive.getContent());
                fileDTO.setStatus(archive.getStatus());
                fileDTO.setAuthor(archive.getAuthor());
                fileDTO.setUploadBy(archive.getUploadBy());
                if (archive.getUploadTime() != null) {
                    fileDTO.setUploadTime(dateFormat.format(archive.getUploadTime()));
                }
                files.add(fileDTO);
            }

            treeNode.setFiles(files);
            treeList.add(treeNode);
        }

        return treeList;
    }
}
