package cn.edu.sdjzu.xg.dove.util;

import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 项目公共常量 / 公共方法 —— 日志级别配置和 Logger 工厂方法。
 *
 * <h3>日志配置</h3>
 * <p>静态初始化块将 {@code cn.edu.sdjzu.xg.dove} 包的日志级别设为 {@code FINE}，
 * 并将根 Logger 的所有 Handler 也设为 {@code FINE}，
 * 确保项目内的 {@code LOG.fine()} 调用能输出到控制台。
 *
 * <h3>Logger 工厂</h3>
 * <p>{@link #getLogger(Class)} 根据类名创建 Logger，
 * 约定项目内所有类通过此方法获取 Logger 实例，
 * 统一日志命名空间为类的全限定名。
 */
public final class Commons {

    static {
        Logger.getLogger("cn.edu.sdjzu.xg.dove").setLevel(Level.FINE);
        for (Handler handler : Logger.getLogger("").getHandlers()) {
            handler.setLevel(Level.FINE);
        }
    }

    private Commons() {}

    public static Logger getLogger(Class<?> clazz) {
        return Logger.getLogger(clazz.getName());
    }
}
