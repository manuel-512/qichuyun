package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.publicity.DouyinAccount;
import com.ruoyi.system.domain.publicity.DouyinAuthToken;

public interface IDouyinAccountService {
    List<DouyinAccount> selectDouyinAccountList(DouyinAccount query);

    DouyinAccount selectDouyinAccountById(Long id);

    DouyinAccount saveAuthorizedAccount(DouyinAuthToken token);

    DouyinAccount syncAccountProfile(Long id);

    int refreshToken(Long id);
}
