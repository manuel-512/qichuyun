package com.ruoyi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启动程序
 *
 * @author ruoyi
 */
@EnableScheduling
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
public class RuoYiApplication
{
    public static void main(String[] args)
    {
        // System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(RuoYiApplication.class, args);
        
        // \u001B[36m(亮青色)渲染头部，\u001B[34m(蓝色)渲染实心英文字母块，\u001B[0m重置颜色
        System.out.println("\u001B[36m(♥◠‿◠)ﾉﾞ  起初云启动成功   ლ(´ڡ`ლ)ﾞ  \u001B[0m\n" +
                "\u001B[34m  ██████╗ ██╗ ██████╗██╗  ██╗██╗   ██╗     ██████╗██╗      ██████╗ ██╗   ██╗██████╗\n" +
                " ██╔═══██╗██║██╔════╝██║  ██║██║   ██║    ██╔════╝██║     ██╔═══██╗██║   ██║██╔══██╗\n" +
                " ██║   ██║██║██║     ███████║██║   ██║    ██║     ██║     ██║   ██║██║   ██║██║  ██║\n" +
                " ██║▄▄ ██║██║██║     ██╔══██║██║   ██║    ██║     ██║     ██║   ██║██║   ██║██║  ██║\n" +
                " ╚██████╔╝██║╚██████╗██║  ██║╚██████╔╝    ╚██████╗███████╗╚██████╔╝╚██████╔╝██████╔╝\n" +
                "  ╚══▀▀═╝ ╚═╝ ╚═════╝╚═╝  ╚═╝ ╚═════╝      ╚═════╝╚══════╝ ╚═════╝  ╚═════╝ ╚═════╝\u001B[0m\n");
    }
}