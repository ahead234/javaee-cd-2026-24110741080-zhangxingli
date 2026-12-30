package com.example.scriptbooking.util;

import com.example.scriptbooking.exception.BusinessException;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 数据库连接管理：内置轻量连接池（无第三方依赖，符合 Java EE 8 + 原生 JDBC 基线）。
 *
 * <p>设计要点：</p>
 * <ol>
 *   <li>配置优先级：环境变量 &gt; db.properties（或 {@code -Dscriptbooking.config} 指定的外部文件）&gt;
 *       随包默认配置 {@code db.pool.properties} &gt; 代码兜底默认值；</li>
 *   <li>连接池参数来自配置文件：{@code db.pool.max}（默认 10）、{@code db.pool.timeoutMs}（默认 5000），
 *       见 {@code src/main/resources/db.pool.properties} 与 {@code db.properties.example}；也可用环境变量
 *       {@code DB_POOL_MAX}、{@code DB_POOL_TIMEOUT_MS} 覆盖；</li>
 *   <li>借出：优先复用空闲连接，借用前用 {@code isValid(2s)} 做存活校验；无空闲且未达上限时新建；
 *       达到上限则最多等待 {@code timeoutMs}，超时抛出 {@link BusinessException}，避免请求线程无限堆积；</li>
 *   <li>归还：DAO / Service 仍按 try-with-resources 调用 {@code Connection.close()}，代理拦截后并不真正关闭物理连接，
 *       而是先回滚未提交事务、恢复 {@code autoCommit=true}，再放回空闲队列；连接已损坏则丢弃并递减计数；</li>
 *   <li>释放：JVM 退出钩子关闭所有空闲物理连接。</li>
 * </ol>
 *
 * <p>调用方式与未引入连接池前完全一致：{@code try (Connection c = Database.getConnection()) { ... }}。</p>
 */
public final class Database {

    private static final String POOL_DEFAULTS_FILE = "db.pool.properties";
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/script_booking?useUnicode=true&characterEncoding=UTF-8" +
            "&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true";
    private static final int VALIDATE_TIMEOUT_SECONDS = 2;

    private static final Properties PROPERTIES = new Properties();
    /** 空闲连接队列；队列长度不会超过 MAX_POOL_SIZE，因为只有 CREATED &lt; MAX_POOL_SIZE 时才新建。 */
    private static final BlockingQueue<Connection> IDLE = new LinkedBlockingQueue<Connection>();
    /** 已创建的物理连接数（含借出与空闲）。 */
    private static final AtomicInteger CREATED = new AtomicInteger(0);

    private static final int MAX_POOL_SIZE;
    private static final long BORROW_TIMEOUT_MS;

    private static volatile boolean shutdown;

    static {
        int maxPoolSize;
        long borrowTimeoutMs;
        try {
            // 1) 先加载随包默认连接池配置（db.pool.properties），让池参数有明确的配置文件来源
            loadPoolDefaults();
            // 2) 再加载部署配置（db.properties 或 -Dscriptbooking.config 外部文件），同名键覆盖默认值
            String externalPath = System.getProperty("scriptbooking.config");
            try (InputStream input = externalPath == null
                    ? Database.class.getClassLoader().getResourceAsStream("db.properties")
                    : new FileInputStream(externalPath)) {
                if (input != null) {
                    PROPERTIES.load(input);
                }
            }
            // 3) 环境变量优先级最高，由 value() 统一处理
            Class.forName(value("DB_DRIVER", "db.driver", "com.mysql.cj.jdbc.Driver"));
            maxPoolSize = positiveInt(value("DB_POOL_MAX", "db.pool.max", "10"), 10);
            borrowTimeoutMs = positiveLong(value("DB_POOL_TIMEOUT_MS", "db.pool.timeoutMs", "5000"), 5000L);
        } catch (IOException | ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
        MAX_POOL_SIZE = maxPoolSize;
        BORROW_TIMEOUT_MS = borrowTimeoutMs;
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                Database.shutdown();
            }
        }, "scriptbooking-db-pool-shutdown"));
    }

    private Database() {
    }

    /**
     * 借出一条连接。返回的 Connection 由代理包装，{@code close()} 表示归还连接池。
     * 调用方保持原有 try-with-resources 写法即可，不需要改任何 DAO / Service。
     */
    public static Connection getConnection() throws SQLException {
        try {
            return wrap(borrow());
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage();
            if (message.contains("连接池")) {
                throw new BusinessException("数据库连接繁忙：" + message, e);
            }
            throw new BusinessException("数据库连接失败：" + DbErrors.describe(e), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("等待数据库连接时线程被中断", e);
        }
    }

    /** 当前池内状态，供健康检查或排障使用：{@code 活跃=已创建-空闲} 或直接返回两个计数。 */
    public static int createdCount() {
        return CREATED.get();
    }

    public static int idleCount() {
        return IDLE.size();
    }

    public static int maxPoolSize() {
        return MAX_POOL_SIZE;
    }

    /** 关闭空闲连接并标记池已关闭；由 JVM 退出钩子调用，也可在测试或运维脚本中显式调用。 */
    public static void shutdown() {
        shutdown = true;
        Connection connection;
        while ((connection = IDLE.poll()) != null) {
            closeQuietly(connection);
            CREATED.decrementAndGet();
        }
    }

    // ---------------------------------------------------------------- 池内逻辑

    private static Connection borrow() throws SQLException, InterruptedException {
        if (shutdown) {
            throw new SQLException("连接池已关闭");
        }
        long deadline = System.currentTimeMillis() + BORROW_TIMEOUT_MS;
        while (true) {
            Connection idle = IDLE.poll();
            if (idle != null) {
                if (isUsable(idle)) {
                    return idle;
                }
                discard(idle);
                continue;
            }
            if (CREATED.get() < MAX_POOL_SIZE) {
                CREATED.incrementAndGet();
                try {
                    return openPhysical();
                } catch (SQLException e) {
                    CREATED.decrementAndGet();
                    throw e;
                }
            }
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                throw new SQLException("连接池已满（上限 " + MAX_POOL_SIZE + "，已创建 " + CREATED.get()
                        + "），等待 " + BORROW_TIMEOUT_MS + "ms 超时");
            }
            Connection waited = IDLE.poll(remaining, TimeUnit.MILLISECONDS);
            if (waited == null) {
                throw new SQLException("连接池已满（上限 " + MAX_POOL_SIZE + "，已创建 " + CREATED.get()
                        + "），等待 " + BORROW_TIMEOUT_MS + "ms 超时");
            }
            if (isUsable(waited)) {
                return waited;
            }
            discard(waited);
        }
    }

    private static Connection openPhysical() throws SQLException {
        return DriverManager.getConnection(
                value("DB_URL", "db.url", DEFAULT_URL),
                value("DB_USERNAME", "db.username", "root"),
                value("DB_PASSWORD", "db.password", ""));
    }

    private static boolean isUsable(Connection connection) {
        try {
            return !connection.isClosed() && connection.isValid(VALIDATE_TIMEOUT_SECONDS);
        } catch (SQLException e) {
            return false;
        }
    }

    /** 归还连接：回滚未提交事务、恢复自动提交后放回空闲队列；异常或已关闭则丢弃。 */
    private static void release(Connection physical) {
        if (physical == null) {
            return;
        }
        try {
            if (shutdown || physical.isClosed()) {
                discard(physical);
                return;
            }
            if (!physical.getAutoCommit()) {
                try {
                    physical.rollback();
                } catch (SQLException ignored) {
                    // 回滚失败说明连接状态不可信，交由下面统一校验 / 丢弃
                }
                physical.setAutoCommit(true);
            }
            if (!IDLE.offer(physical)) {
                discard(physical);
            }
        } catch (SQLException e) {
            discard(physical);
        }
    }

    private static void discard(Connection physical) {
        CREATED.decrementAndGet();
        closeQuietly(physical);
    }

    private static void closeQuietly(Connection physical) {
        if (physical == null) {
            return;
        }
        try {
            physical.close();
        } catch (SQLException ignored) {
            // 丢弃连接时不覆盖原始异常
        }
    }

    /** 用 JDK 动态代理包装物理连接：close() 变为归还，其余方法原样委派。 */
    private static Connection wrap(final Connection physical) {
        return (Connection) Proxy.newProxyInstance(
                Database.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                new InvocationHandler() {
                    private boolean returned;

                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        String name = method.getName();
                        if ("close".equals(name)) {
                            if (!returned) {
                                returned = true;
                                release(physical);
                            }
                            return null;
                        }
                        if ("isClosed".equals(name)) {
                            return returned || physical.isClosed();
                        }
                        if ("equals".equals(name)) {
                            return proxy == args[0];
                        }
                        if ("hashCode".equals(name)) {
                            return System.identityHashCode(proxy);
                        }
                        if ("toString".equals(name)) {
                            return "PooledConnection[" + physical + "]";
                        }
                        if (returned) {
                            throw new SQLException("连接已归还连接池，不能继续使用");
                        }
                        try {
                            return method.invoke(physical, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                    }
                });
    }

    // ---------------------------------------------------------------- 配置读取

    /** 读取随包默认连接池参数；文件缺失时不阻断启动，由 value() 的兜底值接管。 */
    private static void loadPoolDefaults() throws IOException {
        try (InputStream input = Database.class.getClassLoader().getResourceAsStream(POOL_DEFAULTS_FILE)) {
            if (input != null) {
                PROPERTIES.load(input);
            }
        }
    }

    private static String value(String envName, String propertyName, String defaultValue) {
        String env = System.getenv(envName);
        return env == null || env.trim().isEmpty() ? PROPERTIES.getProperty(propertyName, defaultValue) : env;
    }

    private static int positiveInt(String raw, int fallback) {
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static long positiveLong(String raw, long fallback) {
        try {
            long parsed = Long.parseLong(raw.trim());
            return parsed > 0L ? parsed : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
