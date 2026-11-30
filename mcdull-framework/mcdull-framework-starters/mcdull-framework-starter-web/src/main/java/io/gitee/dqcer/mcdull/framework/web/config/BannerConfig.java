package io.gitee.dqcer.mcdull.framework.web.config;

import cn.hutool.core.thread.ThreadUtil;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;

import java.util.concurrent.TimeUnit;

/**
 * banner
 *
 * @author dqcer
 * @since 2023/05/04
 */
public class BannerConfig implements ApplicationRunner {

    protected Logger log = LoggerFactory.getLogger(getClass());

    @Resource
    private Environment environment;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        ThreadUtil.execute(() -> {
            ThreadUtil.sleep(1, TimeUnit.SECONDS); // 延迟 1 秒，等端口就绪
            String port = environment.getProperty("server.port", "8080");
            // 控制台默认关闭（mcdull.datasource.druid-console.enabled=false），关闭时不再打印入口，避免误导
            boolean druidConsole = Boolean.parseBoolean(
                    environment.getProperty("mcdull.datasource.druid-console.enabled", "false"));
            StringBuilder banner = new StringBuilder("\n----------------------------------------------------------\n");
            if (druidConsole) {
                banner.append("\tDruid monitor url: \t").append("http://localhost:").append(port).append("/druid\n\t");
            }
            banner.append("API Doc url: \t").append("http://localhost:").append(port).append("/doc.html\n\t")
                    .append("Monitoring url: \t").append("http://localhost:").append(port).append("/monitoring\n")
                    .append("----------------------------------------------------------");
            LogHelp.info(log, banner.toString());
        });
    }
}
