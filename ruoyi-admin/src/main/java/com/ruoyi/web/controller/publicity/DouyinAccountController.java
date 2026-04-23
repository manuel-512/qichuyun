package com.ruoyi.web.controller.publicity;

import java.io.IOException;
import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.uuid.UUID;
import com.ruoyi.system.config.PublicityDouyinConfig;
import com.ruoyi.system.domain.publicity.DouyinAccount;
import com.ruoyi.system.domain.publicity.DouyinAuthToken;
import com.ruoyi.system.service.IDouyinAccountService;
import com.ruoyi.system.service.IDouyinAnalysisService;
import com.ruoyi.system.utils.douyin.DouyinOpenApiClient;

@RestController
@RequestMapping("/publicity/douyin/account")
public class DouyinAccountController extends BaseController {

    @Autowired
    private IDouyinAccountService accountService;

    @Autowired
    private IDouyinAnalysisService analysisService;

    @Autowired
    private DouyinOpenApiClient douyinClient;

    @Autowired
    private PublicityDouyinConfig config;

    @Value("${server.public-url:http://localhost:8080}")
    private String serverPublicUrl;

    @PreAuthorize("@ss.hasPermi('publicity:douyin:account:list')")
    @GetMapping("/list")
    public TableDataInfo list(DouyinAccount query) {
        startPage();
        List<DouyinAccount> list = accountService.selectDouyinAccountList(query);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:account:auth')")
    @GetMapping("/authUrl")
    public AjaxResult authUrl() {
        String state = UUID.randomUUID().toString().replace("-", "");
        String url = douyinClient.buildAuthUrl(state);
        AjaxResult result = AjaxResult.success();
        result.put("data", url);
        return result;
    }

    @GetMapping("/callback")
    public void callback(@RequestParam("code") String code,
                         @RequestParam(value = "state", required = false) String state,
                         HttpServletResponse response) throws IOException {
        try {
            DouyinAuthToken token = douyinClient.exchangeCode(code);
            accountService.saveAuthorizedAccount(token);
            String redirect = config.getSuccessRedirect();
            if (StringUtils.isEmpty(redirect)) {
                redirect = serverPublicUrl + "/#/publicity/douyin/account?auth=success";
            }
            response.sendRedirect(redirect);
        } catch (Exception e) {
            response.setContentType("text/plain; charset=utf-8");
            response.getWriter().write("授权失败：" + e.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:account:sync')")
    @PostMapping("/sync/{id}")
    public AjaxResult sync(@PathVariable("id") Long id) {
        accountService.syncAccountProfile(id);
        return AjaxResult.success(analysisService.syncAll(id));
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:account:refresh')")
    @PostMapping("/refresh/{id}")
    public AjaxResult refresh(@PathVariable("id") Long id) {
        return toAjax(accountService.refreshToken(id));
    }
}
