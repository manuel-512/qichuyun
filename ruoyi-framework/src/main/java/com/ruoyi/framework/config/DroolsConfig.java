package com.ruoyi.framework.config;

import java.io.IOException;
import org.kie.api.KieBase;
import org.kie.api.KieServices;
import org.kie.api.builder.KieBuilder;
import org.kie.api.builder.KieFileSystem;
import org.kie.api.builder.KieRepository;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Drools规则引擎配置
 *
 * @author ruoyi
 */
@Configuration
public class DroolsConfig
{
    private static final Logger log = LoggerFactory.getLogger(DroolsConfig.class);

    /** 规则文件路径 */
    private static final String RULES_PATH = "rules/**/*.drl";

    @Bean
    public KieContainer kieContainer() throws IOException
    {
        KieServices kieServices = KieServices.Factory.get();
        KieFileSystem kieFileSystem = kieServices.newKieFileSystem();

        // 加载所有规则文件
        Resource[] resources = new PathMatchingResourcePatternResolver()
                .getResources("classpath*:" + RULES_PATH);
        for (Resource resource : resources)
        {
            // 从URL中提取 rules/ 之后的相对路径，保留子目录结构
            String url = resource.getURL().toString();
            String relativePath = url.substring(url.indexOf("rules/"));
            String path = "src/main/resources/" + relativePath;
            kieFileSystem.write(path,
                    kieServices.getResources().newInputStreamResource(resource.getInputStream()));
            log.info("加载Drools规则文件: {}", relativePath);
        }

        // 编译规则
        KieBuilder kieBuilder = kieServices.newKieBuilder(kieFileSystem).buildAll();
        if (kieBuilder.getResults().hasMessages(Message.Level.ERROR))
        {
            throw new RuntimeException("Drools规则编译失败:\n"
                    + kieBuilder.getResults().getMessages());
        }

        KieRepository kieRepository = kieServices.getRepository();
        KieContainer container = kieServices.newKieContainer(
                kieRepository.getDefaultReleaseId());
        log.info("Drools规则引擎初始化完成，已加载 {} 个规则文件", resources.length);
        return container;
    }

    @Bean
    public KieBase kieBase(KieContainer kieContainer)
    {
        return kieContainer.getKieBase();
    }
}
