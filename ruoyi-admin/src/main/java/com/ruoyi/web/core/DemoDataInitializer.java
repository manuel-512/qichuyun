package com.ruoyi.web.core;

import java.util.Date;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import com.ruoyi.system.config.PlatformConfig;
import com.ruoyi.system.domain.OperationChannelAccount;
import com.ruoyi.system.domain.OperationContentPost;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.mapper.OperationChannelAccountMapper;
import com.ruoyi.system.mapper.OperationContentPostMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.service.platform.PlatformApiAdapter.ContentData;
import com.ruoyi.system.service.platform.PlatformApiAdapter.InteractionData;
import com.ruoyi.system.utils.RealisticDataGenerator;

/**
 * 演示数据自动初始化器
 * 当 platform.demo-mode=true 且数据库为空时，自动填充多样化演示数据
 * 启动后立即可在前端看到内容、评论和线索数据
 *
 * @author 阿然
 */
@Component
public class DemoDataInitializer implements CommandLineRunner
{
    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final PlatformConfig platformConfig;
    private final OperationChannelAccountMapper accountMapper;
    private final OperationContentPostMapper contentMapper;
    private final OperationInteractionRawMapper interactionMapper;

    public DemoDataInitializer(PlatformConfig platformConfig,
            OperationChannelAccountMapper accountMapper,
            OperationContentPostMapper contentMapper,
            OperationInteractionRawMapper interactionMapper)
    {
        this.platformConfig = platformConfig;
        this.accountMapper = accountMapper;
        this.contentMapper = contentMapper;
        this.interactionMapper = interactionMapper;
    }

    @Override
    public void run(String... args)
    {
        if (!platformConfig.isDemoMode())
        {
            log.info("[演示数据] demo-mode=false，跳过自动初始化");
            return;
        }

        // 检查是否已有数据
        OperationChannelAccount query = new OperationChannelAccount();
        List<OperationChannelAccount> existing = accountMapper.selectOperationChannelAccountList(query);
        if (existing != null && !existing.isEmpty())
        {
            log.info("[演示数据] 已有{}个渠道账号，跳过初始化", existing.size());
            return;
        }

        log.info("[演示数据] 检测到空数据库 + demo模式，开始自动填充演示数据...");

        try
        {
            // 创建3个演示渠道账号
            Long mpAccountId = createDemoAccount("wechat_mp", "七出云科技公众号", "gh_demo_qichuyun");
            Long videoAccountId = createDemoAccount("wechat_video", "七出云视频号", "sph_demo_qichuyun");
            Long douyinAccountId = createDemoAccount("douyin", "七出云科技抖音号", "dy_demo_qichuyun");

            // 为每个账号生成内容和互动数据
            generateDataForAccount(mpAccountId, "wechat_mp", 6, 20);
            generateDataForAccount(videoAccountId, "wechat_video", 4, 15);
            generateDataForAccount(douyinAccountId, "douyin", 5, 25);

            log.info("[演示数据] ✅ 演示数据初始化完成！3个渠道、15篇内容、约60条互动评论已就绪");
        }
        catch (Exception e)
        {
            log.error("[演示数据] 初始化失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 创建演示渠道账号
     */
    private Long createDemoAccount(String channelType, String accountName, String accountId)
    {
        OperationChannelAccount account = new OperationChannelAccount();
        account.setChannelType(channelType);
        account.setAccountName(accountName);
        account.setAccountId(accountId);
        account.setAuthStatus("1"); // 已授权
        account.setAccessToken("demo_token_" + channelType);
        account.setTokenExpireTime(new Date(System.currentTimeMillis() + 365L * 24 * 3600 * 1000));
        account.setCreateBy("system");
        account.setCreateTime(new Date());
        account.setUpdateBy("system");
        account.setUpdateTime(new Date());
        accountMapper.insertOperationChannelAccount(account);
        log.info("[演示数据] 创建渠道账号: {} ({})", accountName, channelType);
        return account.getId();
    }

    /**
     * 为指定账号生成内容和互动数据
     */
    private void generateDataForAccount(Long accountId, String channelType, int contentCount, int interactionPerContent)
    {
        String batchNo = "demo_init_" + System.currentTimeMillis();

        // 生成内容
        List<ContentData> contents = RealisticDataGenerator.generateContents(channelType, contentCount);
        for (ContentData cd : contents)
        {
            OperationContentPost post = new OperationContentPost();
            post.setChannelAccountId(accountId);
            post.setPlatformPostId(cd.getPlatformPostId());
            post.setPullBatchNo(batchNo);
            post.setContentType(cd.getContentType());
            post.setTitle(cd.getTitle());
            post.setPublishTime(cd.getPublishTime());
            post.setImpressionCnt(Long.valueOf(cd.getImpressionCnt()));
            post.setViewCnt(cd.getViewCnt());
            post.setLikeCnt(cd.getLikeCnt());
            post.setFavoriteCnt(cd.getFavoriteCnt());
            post.setShareCnt(cd.getShareCnt());
            post.setCommentCnt(cd.getCommentCnt());
            post.setDmCnt(Long.valueOf(cd.getDmCnt()));
            post.setRawJson(cd.getRawJson());
            post.setCreateBy("system");
            post.setCreateTime(new Date());
            post.setUpdateBy("system");
            post.setUpdateTime(new Date());
            contentMapper.insertOperationContentPost(post);

            // 为每篇内容生成互动评论
            List<InteractionData> interactions = RealisticDataGenerator.generateInteractions(
                    channelType, cd.getPlatformPostId(), interactionPerContent);
            for (InteractionData id : interactions)
            {
                OperationInteractionRaw raw = new OperationInteractionRaw();
                raw.setChannelAccountId(accountId);
                raw.setPlatformPostId(id.getPlatformPostId());
                raw.setPlatformInteractionId(id.getPlatformInteractionId());
                raw.setPullBatchNo(batchNo);
                raw.setInteractionType(id.getInteractionType());
                raw.setUserOpenId(id.getUserOpenId());
                raw.setUserName(id.getUserName());
                raw.setInteractionContent(id.getContent());
                raw.setInteractionTime(id.getInteractionTime());
                raw.setRawJson(id.getRawJson());
                raw.setCreateBy("system");
                raw.setCreateTime(new Date());
                raw.setUpdateBy("system");
                raw.setUpdateTime(new Date());
                interactionMapper.insertOperationInteractionRaw(raw);
            }
        }

        log.info("[演示数据] {} 生成 {} 篇内容, {} 条互动", channelType, contentCount, contentCount * interactionPerContent);
    }
}
