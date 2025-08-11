package org.tiedan.ugo.core.zk;

import lombok.Getter;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.framework.api.BackgroundCallback;
import org.apache.curator.framework.api.CuratorEvent;
import org.apache.curator.framework.recipes.cache.CuratorCache;
import org.apache.curator.framework.recipes.cache.CuratorCacheListener;
import org.apache.curator.framework.state.ConnectionState;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.data.Stat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * ZooKeeper管理器，封装了常见的ZooKeeper操作
 */
public class ZookeeperManager {

    protected static transient Logger logger = LoggerFactory.getLogger(ZookeeperManager.class);

    /**
     * -- GETTER --
     *  获取Curator客户端实例
     *
     * @return CuratorFramework实例
     */
    @Getter
    private CuratorFramework client;
    private String connectString;
    private int sessionTimeout;
    private int connectionTimeout;

    /**
     * 构造函数
     * @param connectString ZooKeeper连接字符串，格式为host1:port1,host2:port2
     * @param sessionTimeout 会话超时时间(毫秒)
     * @param connectionTimeout 连接超时时间(毫秒)
     */
    public ZookeeperManager(String connectString, int sessionTimeout, int connectionTimeout) {
        this.connectString = connectString;
        this.sessionTimeout = sessionTimeout;
        this.connectionTimeout = connectionTimeout;
        initClient();
    }

    /**
     * 初始化Curator客户端
     */
    private void initClient() {
        // 重试策略：初始重试间隔1秒，最多重试3次
        ExponentialBackoffRetry retryPolicy = new ExponentialBackoffRetry(1000, 3);

        // 创建客户端

        client = CuratorFrameworkFactory.builder()
                .connectString(connectString)
                .sessionTimeoutMs(sessionTimeout)
                .connectionTimeoutMs(connectionTimeout)
                .retryPolicy(retryPolicy)
                .build();

        client.getConnectionStateListenable().addListener((client, newState) -> {
            if (newState == ConnectionState.CONNECTED) {
                logger.info("成功连接到ZooKeeper");
            } else if (newState == ConnectionState.LOST) {
                logger.error("与ZooKeeper的连接已丢失");
            } else if (newState == ConnectionState.RECONNECTED) {
                logger.info("重新连接到ZooKeeper");
            }
        });

        // 启动客户端
        client.start();
    }

    /**
     * 创建节点
     * @param path 节点路径
     * @param data 节点数据
     * @param createMode 节点类型(持久、临时、顺序等)
     * @return 创建的节点路径
     * @throws Exception 异常
     */
    public String createNode(String path, byte[] data, CreateMode createMode) throws Exception {
        return client.create()
                .creatingParentsIfNeeded()  // 递归创建父节点
                .withMode(createMode)
                .forPath(path, data);
    }

    /**
     * 异步创建节点
     * @param path 节点路径
     * @param data 节点数据
     * @param createMode 节点类型
     * @param callback 回调函数
     * @throws Exception 异常
     */
    public void createNodeAsync(String path, byte[] data, CreateMode createMode, BackgroundCallback callback) throws Exception {
        client.create()
                .creatingParentsIfNeeded()
                .withMode(createMode)
                .inBackground(callback)
                .forPath(path, data);
    }

    /**
     * 删除节点
     * @param path 节点路径
     * @param version 版本号，-1表示无视版本
     * @throws Exception 异常
     */
    public void deleteNode(String path, int version) throws Exception {
        client.delete()
                .guaranteed()  // 确保删除，即使会话中断也会在重连后继续删除
                .deletingChildrenIfNeeded()  // 递归删除子节点
                .withVersion(version)
                .forPath(path);
    }

    /**
     * 检查节点是否存在
     * @param path 节点路径
     * @return 节点状态，如果不存在返回null
     * @throws Exception 异常
     */
    public Stat checkNodeExists(String path) throws Exception {
        return client.checkExists().forPath(path);
    }

    /**
     * 获取节点数据
     * @param path 节点路径
     * @return 节点数据
     * @throws Exception 异常
     */
    public byte[] getNodeData(String path) throws Exception {
        return client.getData().forPath(path);
    }

    /**
     * 获取节点数据并获取状态
     * @param path 节点路径
     * @param stat 节点状态对象
     * @return 节点数据
     * @throws Exception 异常
     */
    public byte[] getNodeDataWithStat(String path, Stat stat) throws Exception {
        return client.getData().storingStatIn(stat).forPath(path);
    }

    /**
     * 更新节点数据
     * @param path 节点路径
     * @param data 新数据
     * @param version 版本号，-1表示无视版本
     * @return 新的节点状态
     * @throws Exception 异常
     */
    public Stat updateNodeData(String path, byte[] data, int version) throws Exception {
        return client.setData()
                .withVersion(version)
                .forPath(path, data);
    }

    /**
     * 获取子节点列表
     * @param path 节点路径
     * @return 子节点名称列表
     * @throws Exception 异常
     */
    public List<String> getChildren(String path) throws Exception {
        return client.getChildren().forPath(path);
    }

    /**
     * 监听节点变化（使用CuratorCache替代已弃用的NodeCache）
     * @param path 节点路径
     * @param listener 监听器
     * @return 已初始化的CuratorCache实例
     */
    public CuratorCache watchNode(String path, CuratorCacheListener listener) {
        // 创建CuratorCache实例
        CuratorCache curatorCache = CuratorCache.build(client, path);

        // 添加监听器
        curatorCache.listenable().addListener(listener);

        // 启动缓存
        curatorCache.start();

        return curatorCache;
    }

    /**
     * 关闭客户端连接
     */
    public void close() {
        if (client != null) {
            client.close();
        }
    }

    // 示例用法
    public static void main(String[] args) {
        String connectString = "localhost:2181";
        int sessionTimeout = 5000;
        int connectionTimeout = 3000;

        ZookeeperManager zkManager = new ZookeeperManager(connectString, sessionTimeout, connectionTimeout);

        try {
            // 创建节点示例
            String path = "/test/node1";
            String sampleData = "Hello ZooKeeper";
            zkManager.createNode(path, sampleData.getBytes(), CreateMode.PERSISTENT);
            System.out.println("Created node: " + path);

            // 读取节点数据
            byte[] nodeData = zkManager.getNodeData(path);
            System.out.println("Node data: " + new String(nodeData));

            // 更新节点数据
            String newData = "Updated data";
            zkManager.updateNodeData(path, newData.getBytes(), -1);
            System.out.println("Updated node data");

            // 再次读取节点数据
            nodeData = zkManager.getNodeData(path);
            System.out.println("New node data: " + new String(nodeData));

            // 监听节点变化
            CuratorCache curatorCache = zkManager.watchNode(path, (type, oldData, data) -> {
                switch (type) {
                    case NODE_CREATED:
                        System.out.println("节点被创建: " + data.getPath());
                        System.out.println("节点数据: " + new String(data.getData()));
                        break;
                    case NODE_CHANGED:
                        System.out.println("节点被更新: " + data.getPath());
                        System.out.println("旧数据: " + (oldData != null ? new String(oldData.getData()) : "null"));
                        System.out.println("新数据: " + new String(data.getData()));
                        break;
                    case NODE_DELETED:
                        System.out.println("节点被删除: " + oldData.getPath());
                        break;
                    default:
                        break;
                }
            });

            // 异步创建节点示例
            CountDownLatch latch = new CountDownLatch(1);
            zkManager.createNodeAsync("/test/asyncNode", "async data".getBytes(),
                    CreateMode.PERSISTENT, new BackgroundCallback() {
                        @Override
                        public void processResult(CuratorFramework client, CuratorEvent event) throws Exception {
                            System.out.println("Async create result: " + event.getResultCode());
                            System.out.println("Created path: " + event.getPath());
                            latch.countDown();
                        }
                    });
            latch.await();

            // 删除节点
//            zkManager.deleteNode(path, -1);
//            System.out.println("Deleted node: " + path);

            zkManager.deleteNode("/test/asyncNode", -1);
            System.out.println("Deleted node: /test/asyncNode");

            // 关闭监听器
            curatorCache.close();

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            zkManager.close();
        }
    }
}
