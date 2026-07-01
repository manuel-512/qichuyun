package com.ruoyi.system.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.domain.CompanyLocation;
import com.ruoyi.system.service.ICompanyLocationService;

/**
 * 公司位置Service业务层处理
 * 
 * @author 伊甸
 * @date 2026-02-19
 */
@Service
public class CompanyLocationServiceImpl implements ICompanyLocationService 
{
    @Autowired
    private CompanyLocationMapper companyLocationMapper;

    /**
     * 查询公司位置
     * 
     * @param id 公司位置主键
     * @return 公司位置
     */
    @Override
    public CompanyLocation selectCompanyLocationById(Long id)
    {
        return companyLocationMapper.selectCompanyLocationById(id);
    }

    /**
     * 查询公司位置列表
     * 
     * @param companyLocation 公司位置
     * @return 公司位置
     */
    @Override
    public List<CompanyLocation> selectCompanyLocationList(CompanyLocation companyLocation)
    {
        return companyLocationMapper.selectCompanyLocationList(companyLocation);
    }

    /**
     * 新增公司位置
     * 
     * @param companyLocation 公司位置
     * @return 结果
     */
    @Override
    public int insertCompanyLocation(CompanyLocation companyLocation)
    {
        companyLocation.setCreateTime(DateUtils.getNowDate());
        return companyLocationMapper.insertCompanyLocation(companyLocation);
    }

    /**
     * 修改公司位置
     * 
     * @param companyLocation 公司位置
     * @return 结果
     */
    @Override
    public int updateCompanyLocation(CompanyLocation companyLocation)
    {
        companyLocation.setUpdateTime(DateUtils.getNowDate());
        return companyLocationMapper.updateCompanyLocation(companyLocation);
    }

    /**
     * 批量删除公司位置
     * 
     * @param ids 需要删除的公司位置主键
     * @return 结果
     */
    @Override
    public int deleteCompanyLocationByIds(Long[] ids)
    {
        return companyLocationMapper.deleteCompanyLocationByIds(ids);
    }

    /**
     * 删除公司位置信息
     * 
     * @param id 公司位置主键
     * @return 结果
     */
    @Override
    public int deleteCompanyLocationById(Long id)
    {
        return companyLocationMapper.deleteCompanyLocationById(id);
    }
}
