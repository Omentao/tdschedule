package org.tiedan.ugo.core.zk.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Author: tiedan
 * Date: 2025/8/7 15:45
 * Description:
 **/
@Data
@Configuration
@ConfigurationProperties(prefix = "ugo.registry.zookeeper")
public class ZookeeperConfig {

    private String address;
    private String userName;
    private String password;
    private String rootPath;
    private int sessionTimeout = 60000;
    private int connectionTimeout = 60000;

    @Override
    public String toString() {
        return "ZookeeperConfig{" +
                "address='" + address + '\'' +
                ", userName='" + userName + '\'' +
                ", password='" + password + '\'' +
                ", rootPath='" + rootPath + '\'' +
                ", sessionTimeout=" + sessionTimeout +
                ", connectionTimeout=" + connectionTimeout +
                '}';
    }
}
