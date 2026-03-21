package com.ruoyi.system.utils;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Random;
import com.ruoyi.system.service.platform.PlatformApiAdapter.ContentData;
import com.ruoyi.system.service.platform.PlatformApiAdapter.InteractionData;

/**
 * 真实感演示数据生成器
 * 当平台API未配置时，生成多样化、符合业务场景的模拟数据
 * 替代原来只有一条硬编码mock数据的方式
 *
 * @author 阿然
 */
public class RealisticDataGenerator
{
    private RealisticDataGenerator() {}

    // ========== 评论模板池（模拟真实用户评论） ==========

    /** 高意向评论（A级：明确需求+联系方式） */
    private static final List<String> HIGH_INTENT_COMMENTS = Arrays.asList(
        "你好，我们是上海博瑞汽车零部件有限公司，想咨询一下贵公司的自动化焊接生产线，目前有3条产线需要升级，预算大概在500万左右，方便的话请联系我 13912345678",
        "我们集团正在做2026年设备采购招标，贵公司的数控机床很感兴趣，能否发一份详细的技术参数和报价？我的微信: zhangwei_buyer",
        "你好，深圳鑫达精密制造的采购经理，急需20台CNC加工中心，希望下周能到贵公司考察，联系电话 0755-8866xxxx 转 2301",
        "我是苏州工业园区某新能源汽车公司的工程总监，对你们的电池包装配线非常感兴趣，预算充足，想尽快落地合作，微信号：liming_engineer",
        "江苏恒力重工集团计划新建智能仓储物流系统，看到贵公司的AGV解决方案很专业，希望能面谈。联系人：王总 139xxxx5566",
        "我们是杭州华泰汽车配件，年采购额2000万+，想长期合作，贵公司有代理政策吗？电话15812349876随时可联系",
        "重庆长安系供应商，想咨询贵公司冲压模具的产能和交期，有具体项目需要对接，我微信 cq_stamping_2026"
    );

    /** 中意向评论（B级：有兴趣但不明确） */
    private static final List<String> MEDIUM_INTENT_COMMENTS = Arrays.asList(
        "这个自动化产线看着不错，产能怎么样？一条线投入大概多少？",
        "请问你们的设备支持定制化改造吗？我们有一些特殊工艺需求",
        "看了好几家供应商了，你们的性价比怎么样？有没有案例参考？",
        "这个焊接工艺精度能到多少？我们之前用的XX品牌经常出问题",
        "能发一份产品目录和价格表吗？我们下半年有采购计划",
        "你们在华东有售后服务网点吗？设备维护响应速度怎么样？",
        "很想了解一下新能源电池产线的解决方案，你们做过哪些项目？",
        "请问贵公司支持融资租赁或分期付款吗？",
        "这个方案看起来不错，但我们预算可能不太够，有没有入门级配置？",
        "我们工厂正在规划智能化改造，这方面你们能提供整体方案吗？"
    );

    /** 低意向/一般咨询（C级） */
    private static final List<String> LOW_INTENT_COMMENTS = Arrays.asList(
        "学习了，涨知识了",
        "请问这个技术是你们自主研发的吗？",
        "看着好高大上",
        "这个视频拍得真好，工厂好整洁",
        "以前在这家公司实习过，确实不错",
        "什么时候开放参观啊？想去工厂看看",
        "同行路过，关注一下",
        "这个行业发展前景挺好的",
        "好像在哪个展会见过你们的展位"
    );

    /** 无效/垃圾评论 */
    private static final List<String> SPAM_COMMENTS = Arrays.asList(
        "兼职赚钱加我微信 scam12345",
        "办理各类证件贷款 联系QQ 888888",
        "关注我送iPhone 私聊领取",
        "刷单日入500 不需要任何投入",
        "代开增值税发票 税点低 联系我",
        "666",
        ".",
        "😂😂😂",
        "转发了"
    );

    /** 内容标题模板 */
    private static final List<String> CONTENT_TITLES_MP = Arrays.asList(
        "【技术干货】汽车焊接自动化产线如何实现99.8%良品率？",
        "走进智能工厂：一条产线如何年产100万台零部件",
        "新能源汽车电池装配线全面升级，效率提升40%",
        "客户案例 | 某上市车企如何用智能物流降本增效",
        "2026年制造业数字化转型白皮书（免费下载）",
        "揭秘：自动化改造的真实成本到底是多少？",
        "从手工到智能：中小制造企业的升级路径",
        "展会回顾 | 2026上海国际汽车制造展精彩瞬间"
    );

    private static final List<String> CONTENT_TITLES_DOUYIN = Arrays.asList(
        "一分钟看完一台车是怎么造出来的 #智能制造 #汽车工厂",
        "这台机器人焊接速度也太快了吧！ #自动化 #工业机器人",
        "老板说要建智能仓库，我花3个月搞出来了 #AGV #智能物流",
        "参观世界500强汽车工厂，被震撼到了 #工厂实拍",
        "新能源电池产线长什么样？带你实拍 #新能源 #电池制造",
        "如何选一台靠谱的数控机床？老师傅教你3招 #CNC #加工中心",
        "这才是现代化工厂该有的样子 #制造业 #工业4.0"
    );

    /** 用户名模板 */
    private static final List<String> USER_NAMES = Arrays.asList(
        "华东制造采购张经理", "深圳精密李工", "苏州园区王总", "设备选型刘工",
        "汽车配件赵采购", "重庆机械陈总", "浙江注塑周经理", "山东设备孙工",
        "上海自动化马经理", "智能制造小白", "工厂改造研究", "工业4.0爱好者",
        "制造业观察", "机械工程小林", "产线升级张工", "快乐小鱼儿",
        "烟花三月", "阳光灿烂的日子", "不知道叫啥", "路过看看"
    );

    private static final Random RANDOM = new Random();

    /**
     * 生成一批多样化的互动数据
     *
     * @param channelType 渠道类型
     * @param contentId   关联的内容ID
     * @param count       生成数量
     * @return 互动数据列表
     */
    public static List<InteractionData> generateInteractions(String channelType, String contentId, int count)
    {
        List<InteractionData> result = new java.util.ArrayList<>();
        long baseTime = System.currentTimeMillis();

        for (int i = 0; i < count; i++)
        {
            InteractionData data = new InteractionData();
            data.setPlatformInteractionId(channelType + "_demo_" + baseTime + "_" + i);
            data.setPlatformPostId(contentId);
            data.setInteractionType("comment");
            data.setUserOpenId("demo_user_" + (RANDOM.nextInt(200) + 1));
            data.setUserName(randomFrom(USER_NAMES));

            // 按比例分配不同意向等级的评论
            double roll = RANDOM.nextDouble();
            if (roll < 0.08)
            {
                // 8% 高意向
                data.setContent(randomFrom(HIGH_INTENT_COMMENTS));
            }
            else if (roll < 0.28)
            {
                // 20% 中意向
                data.setContent(randomFrom(MEDIUM_INTENT_COMMENTS));
            }
            else if (roll < 0.75)
            {
                // 47% 低意向/一般
                data.setContent(randomFrom(LOW_INTENT_COMMENTS));
            }
            else
            {
                // 25% 垃圾/无效
                data.setContent(randomFrom(SPAM_COMMENTS));
            }

            // 随机时间偏移（过去7天内）
            long timeOffset = (long)(RANDOM.nextDouble() * 7 * 24 * 3600 * 1000);
            data.setInteractionTime(new Date(baseTime - timeOffset));

            data.setRawJson("{\"demo\":true,\"channel\":\"" + channelType + "\"}");
            result.add(data);
        }

        return result;
    }

    /**
     * 生成一批内容数据
     *
     * @param channelType 渠道类型
     * @param count       数量
     * @return 内容数据列表
     */
    public static List<ContentData> generateContents(String channelType, int count)
    {
        List<ContentData> result = new java.util.ArrayList<>();
        long baseTime = System.currentTimeMillis();

        List<String> titles = "douyin".equals(channelType) ? CONTENT_TITLES_DOUYIN : CONTENT_TITLES_MP;

        for (int i = 0; i < count; i++)
        {
            ContentData content = new ContentData();
            content.setPlatformPostId(channelType + "_post_" + baseTime + "_" + i);
            content.setContentType("douyin".equals(channelType) ? "short_video" : "article");
            content.setTitle(titles.get(i % titles.size()));

            long timeOffset = (long)(RANDOM.nextDouble() * 30 * 24 * 3600 * 1000);
            content.setPublishTime(new Date(baseTime - timeOffset));

            // 模拟真实的互动数据分布（长尾分布）
            int baseImpression = 500 + RANDOM.nextInt(50000);
            content.setImpressionCnt(baseImpression);
            content.setViewCnt((long)(baseImpression * (0.3 + RANDOM.nextDouble() * 0.5)));
            content.setLikeCnt((long)(baseImpression * (0.01 + RANDOM.nextDouble() * 0.05)));
            content.setCommentCnt((long)(baseImpression * (0.001 + RANDOM.nextDouble() * 0.01)));
            content.setShareCnt((long)(baseImpression * (0.002 + RANDOM.nextDouble() * 0.02)));
            content.setFavoriteCnt((long)(baseImpression * (0.003 + RANDOM.nextDouble() * 0.02)));
            content.setDmCnt(RANDOM.nextInt(10));

            content.setRawJson("{\"demo\":true,\"channel\":\"" + channelType + "\"}");
            result.add(content);
        }

        return result;
    }

    /**
     * 从列表中随机选择
     */
    private static <T> T randomFrom(List<T> list)
    {
        return list.get(RANDOM.nextInt(list.size()));
    }
}
