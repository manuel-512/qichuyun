package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.EmployeeProfile;

public interface IEmployeeProfileService
{
    EmployeeProfile selectEmployeeProfileById(Long id);

    List<EmployeeProfile> selectEmployeeProfileList(EmployeeProfile employeeProfile);

    int insertEmployeeProfile(EmployeeProfile employeeProfile);

    int updateEmployeeProfile(EmployeeProfile employeeProfile);

    int deleteEmployeeProfileByIds(Long[] ids);

    int deleteEmployeeProfileById(Long id);
}
