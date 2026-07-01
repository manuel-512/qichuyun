package com.ruoyi.system.service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.system.domain.EmployeeContract;

public interface IEmployeeContractService
{
    String TYPE_EMPLOYEE_CONTRACT_EXPIRY = "employee_contract_expiry";

    EmployeeContract selectEmployeeContractById(Long id);

    List<EmployeeContract> selectEmployeeContractList(EmployeeContract employeeContract);

    List<EmployeeContract> selectEmployeeContractListByEmployeeId(Long employeeId);

    int insertEmployeeContract(EmployeeContract employeeContract);

    int updateEmployeeContract(EmployeeContract employeeContract);

    int deleteEmployeeContractByIds(Long[] ids);

    EmployeeContract uploadContract(Long employeeId, MultipartFile file, Long currentUserId, String currentUserName) throws Exception;

    EmployeeContract extractContract(Long contractId);

    EmployeeContract confirmExtractedContract(EmployeeContract employeeContract);

    int executeExpiryReminder();
}
