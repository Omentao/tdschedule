package org.tiedan.ugo.core;

import lombok.Setter;
import org.apache.zookeeper.CreateMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.tiedan.ugo.core.zk.ZookeeperManager;
import org.tiedan.ugo.core.zk.config.ZookeeperConfig;

/**
 * Author: tiedan
 * Date: 2025/8/8 17:25
 * Description:
 **/
public class UgoManagerFactory {

    protected static final Logger logger = LoggerFactory.getLogger(UgoManagerFactory.class);

    @Setter
    ZookeeperConfig zookeeperConfig;

    ZookeeperManager zookeeperManager;

    public void init(){
        this.zookeeperManager=new ZookeeperManager(zookeeperConfig.getAddress(),
               zookeeperConfig.getSessionTimeout(),
               zookeeperConfig.getConnectionTimeout());

        try {
            if(zookeeperManager.checkNodeExists(zookeeperConfig.getRootPath())!=null){
                logger.warn("Ugo调度任务根目录已存在:"+zookeeperConfig.getRootPath());
            }else{
                zookeeperManager.createNode(zookeeperConfig.getRootPath(),"根目录".getBytes(), CreateMode.PERSISTENT);
                logger.info("Ugo调度任务根目录创建成功:"+zookeeperConfig.getRootPath());
            }
        } catch (Exception e) {
            logger.error("Ugo调度任务根目录创建失败！！！");
        }
    }
}
