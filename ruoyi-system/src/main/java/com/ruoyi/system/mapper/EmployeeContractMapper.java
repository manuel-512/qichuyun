package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.EmployeeContract;

public interface EmployeeContractMapper
{
    EmployeeContract selectEmployeeContractById(Long id);

    List<EmployeeContract> selectEmployeeContractList(EmployeeContract employeeContract);

    List<EmployeeContract> selectEmployeeContractListByEmployeeId(Long employeeId);

    List<EmployeeContract> selectExpiringContracts(int days);

    int insertEmployeeContract(EmployeeContract employeeContract);

    int updateEmployeeContract(EmployeeContract employeeContract);

    int clearCurrentFlagByEmployeeId(Long employeeId);

    int updateLastReminderTime(EmployeeContract employeeContract);

    int deleteEmployeeContractById(Long id);

    int deleteEmployeeContractByIds(Long[] ids);
}
