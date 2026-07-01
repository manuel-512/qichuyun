package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CompanyLocation;

/**
 * 公司位置Service接口
 * 
 * @author 伊甸
 * @date 2026-02-19
 */
public interface ICompanyLocationService 
{
    /**
     * 查询公司位置
     * 
     * @param id 公司位置主键
     * @return 公司位置
     */
    public CompanyLocation selectCompanyLocationById(Long id);

    /**
     * 查询公司位置列表
     * 
     * @param companyLocation 公司位置
     * @return 公司位置集合
     */
    public List<CompanyLocation> selectCompanyLocationList(CompanyLocation companyLocation);

    /**
     * 新增公司位置
     * 
     * @param companyLocation 公司位置
     * @return 结果
     */
    public int insertCompanyLocation(CompanyLocation companyLocation);

    /**
     * 修改公司位置
     * 
     * @param companyLocation 公司位置
     * @return 结果
     */
    public int updateCompanyLocation(CompanyLocation companyLocation);

    /**
     * 批量删除公司位置
     * 
     * @param ids 需要删除的公司位置主键集合
     * @return 结果
     */
    public int deleteCompanyLocationByIds(Long[] ids);

    /**
     * 删除公司位置信息
     * 
     * @param id 公司位置主键
     * @return 结果
     */
    public int deleteCompanyLocationById(Long id);
}
