package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.EmployeeProfile;

public interface EmployeeProfileMapper
{
    int syncEmployeeProfilesFromSysUser();

    EmployeeProfile selectEmployeeProfileById(Long id);

    List<EmployeeProfile> selectEmployeeProfileList(EmployeeProfile employeeProfile);

    int insertEmployeeProfile(EmployeeProfile employeeProfile);

    int updateEmployeeProfile(EmployeeProfile employeeProfile);

    int deleteEmployeeProfileById(Long id);

    int deleteEmployeeProfileByIds(Long[] ids);
}
