package com.ruoyi.system.service.impl;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
import java.text.SimpleDateFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.CustomerArchiveMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.domain.CustomerArchive;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.CustomerArchiveTreeDTO;
import com.ruoyi.system.service.ICustomerArchiveService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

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

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Override
    public CustomerArchive selectCustomerArchiveById(Long id) {
        CustomerArchive a = customerArchiveMapper.selectCustomerArchiveById(id);
        if (a == null || !customerVisibilityHelper.canAccessArchive(a)) {
            return null;
        }
        return a;
    }

    @Override
    public List<CustomerArchive> selectCustomerArchiveList(CustomerArchive customerArchive) {
        customerVisibilityHelper.applyArchiveScopedFilter(customerArchive);
        return customerArchiveMapper.selectCustomerArchiveList(customerArchive);
    }

    @Override
    public int insertCustomerArchive(CustomerArchive customerArchive) {
        if (StringUtils.isEmpty(customerArchive.getUploadBy())) {
            customerArchive.setUploadBy(SecurityUtils.getUsername());
        }
        return customerArchiveMapper.insertCustomerArchive(customerArchive);
    }

    @Override
    public int updateCustomerArchive(CustomerArchive customerArchive) {
        CustomerArchive existing = customerArchiveMapper.selectCustomerArchiveById(customerArchive.getId());
        if (existing == null) {
            throw new ServiceException("档案不存在");
        }
        if (!customerVisibilityHelper.canAccessArchive(existing)) {
            throw new ServiceException("无权修改该档案");
        }
        return customerArchiveMapper.updateCustomerArchive(customerArchive);
    }

    @Override
    public int deleteCustomerArchiveByIds(Long[] ids) {
        if (ids == null) {
            return 0;
        }
        for (Long id : ids) {
            CustomerArchive a = customerArchiveMapper.selectCustomerArchiveById(id);
            if (a == null || !customerVisibilityHelper.canAccessArchive(a)) {
                throw new ServiceException("无权删除档案");
            }
        }
        return customerArchiveMapper.deleteCustomerArchiveByIds(ids);
    }

    @Override
    public int deleteCustomerArchiveById(Long id) {
        CustomerArchive a = customerArchiveMapper.selectCustomerArchiveById(id);
        if (a == null || !customerVisibilityHelper.canAccessArchive(a)) {
            throw new ServiceException("无权删除该档案");
        }
        return customerArchiveMapper.deleteCustomerArchiveById(id);
    }

    @Override
    public List<CustomerArchiveTreeDTO> selectCustomerArchiveTree() {
        CustomerArchive query = new CustomerArchive();
        customerVisibilityHelper.applyArchiveScopedFilter(query);
        List<CustomerArchive> allArchives = customerArchiveMapper.selectCustomerArchiveList(query);

        Map<Long, List<CustomerArchive>> archivesByCustomer = allArchives.stream()
            .filter(archive -> archive.getCustomerId() != null)
            .collect(Collectors.groupingBy(CustomerArchive::getCustomerId));

        List<CustomerArchiveTreeDTO> treeList = new ArrayList<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        for (Map.Entry<Long, List<CustomerArchive>> entry : archivesByCustomer.entrySet()) {
            Long customerId = entry.getKey();
            List<CustomerArchive> archives = entry.getValue();

            CustomerInfo customer = customerInfoMapper.selectCustomerInfoById(customerId);
            if (customer == null) {
                continue;
            }

            if (customer.getCustomerStatus() == null || customer.getCustomerStatus() != 2) {
                continue;
            }

            CustomerArchiveTreeDTO treeNode = new CustomerArchiveTreeDTO();
            treeNode.setCustomerId(customerId);
            treeNode.setCustomerName(customer.getCustomerName());
            treeNode.setFileCount(archives.size());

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
