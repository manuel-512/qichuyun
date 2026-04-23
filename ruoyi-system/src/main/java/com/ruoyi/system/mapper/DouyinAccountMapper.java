package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.publicity.DouyinAccount;

public interface DouyinAccountMapper {
    DouyinAccount selectDouyinAccountById(Long id);

    DouyinAccount selectDouyinAccountByAccountId(String accountId);

    List<DouyinAccount> selectDouyinAccountList(DouyinAccount account);

    int insertDouyinAccount(DouyinAccount account);

    int updateDouyinAccount(DouyinAccount account);

    int deleteDouyinAccountByIds(Long[] ids);
}
