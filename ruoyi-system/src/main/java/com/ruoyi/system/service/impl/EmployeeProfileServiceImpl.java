package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.EmployeeProfile;
import com.ruoyi.system.mapper.EmployeeProfileMapper;
import com.ruoyi.system.service.IEmployeeProfileService;

@Service
public class EmployeeProfileServiceImpl implements IEmployeeProfileService
{
    @Autowired
    private EmployeeProfileMapper employeeProfileMapper;

    @Override
    public EmployeeProfile selectEmployeeProfileById(Long id)
    {
        employeeProfileMapper.syncEmployeeProfilesFromSysUser();
        return employeeProfileMapper.selectEmployeeProfileById(id);
    }

    @Override
    public List<EmployeeProfile> selectEmployeeProfileList(EmployeeProfile employeeProfile)
    {
        employeeProfileMapper.syncEmployeeProfilesFromSysUser();
        return employeeProfileMapper.selectEmployeeProfileList(employeeProfile);
    }

    @Override
    public int insertEmployeeProfile(EmployeeProfile employeeProfile)
    {
        if (employeeProfile.getEmploymentStatus() == null)
        {
            employeeProfile.setEmploymentStatus(0);
        }
        return employeeProfileMapper.insertEmployeeProfile(employeeProfile);
    }

    @Override
    public int updateEmployeeProfile(EmployeeProfile employeeProfile)
    {
        return employeeProfileMapper.updateEmployeeProfile(employeeProfile);
    }

    @Override
    public int deleteEmployeeProfileByIds(Long[] ids)
    {
        return employeeProfileMapper.deleteEmployeeProfileByIds(ids);
    }

    @Override
    public int deleteEmployeeProfileById(Long id)
    {
        return employeeProfileMapper.deleteEmployeeProfileById(id);
    }
}
