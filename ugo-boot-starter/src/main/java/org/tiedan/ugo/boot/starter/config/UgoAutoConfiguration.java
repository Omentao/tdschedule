package org.tiedan.ugo.boot.starter.config;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Role;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.tiedan.ugo.core.UgoManagerFactory;
import org.tiedan.ugo.core.zk.config.ZookeeperConfig;
import javax.annotation.Resource;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.springframework.beans.factory.config.BeanDefinition.ROLE_INFRASTRUCTURE;

/**
 * Author: tiedan
 * Date: 2025/8/7 15:40
 * Description:
 **/
@Order(Ordered.LOWEST_PRECEDENCE - 10_000)
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "ugo.enable", havingValue = "true", matchIfMissing = true)
@Import(ZookeeperConfig.class)
@Role(value = ROLE_INFRASTRUCTURE)
@ComponentScan(basePackages = "org.tiedan.ugo")
public class UgoAutoConfiguration implements SmartInitializingSingleton, ApplicationListener<ContextClosedEvent> {

    private volatile UgoManagerFactory ugoManagerFactory;

    /**
     * 是否已经初始化
     */
    private final AtomicBoolean initialized = new AtomicBoolean(false);

    /**
     * 是否已经被停止
     */
    private final AtomicBoolean destroyed = new AtomicBoolean(false);

    @Resource
    private ZookeeperConfig zkConfig;

    @Override
    public void afterSingletonsInstantiated() {
        try {
            if (!initialized.compareAndSet(false, true)) {
                return;
            }
            ugoManagerFactory = new UgoManagerFactory();
            ugoManagerFactory.setZookeeperConfig(zkConfig);
            ugoManagerFactory.init();
        } catch (Exception e) {
        }
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent event) {

    }
}
