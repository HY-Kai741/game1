package cn.edu.sdjzu.xg.dove.util;

import javax.swing.*;
import java.awt.*;
import java.net.URL;
import java.util.logging.Logger;

/**
 * 图片加载工具类 —— 通过 classpath 加载资源图片，兼容 JAR 打包和 IDE 运行。
 *
 * <h3>加载策略</h3>
 * <p>使用 {@code ClassLoader.getResource()} 从 classpath 加载图片，
 * 而非 {@code File} 路径。这意味着：
 * <ul>
 *   <li>IDE 运行时：从 {@code src/main/resources/img/} 加载</li>
 *   <li>JAR 打包后：从 JAR 内的 {@code img/} 目录加载</li>
 * </ul>
 * 两种场景下路径一致，无需修改代码。
 *
 * <h3>容错处理</h3>
 * <p>若图片资源未找到（url == null），记录 WARNING 日志并返回 null。
 * 调用方（各实体的 drawMyself）检测到 null 后使用兜底绘制
 * （{@link CanBeDrawn#drawFallback}），确保游戏不会因缺图崩溃。
 *
 * @see CanBeDrawn#drawFallback
 */
public final class ImgHelper {

    private static final Logger LOG = Commons.getLogger(ImgHelper.class);

    private ImgHelper() {}

    public static Image getImage(String filename) {
        URL url = ImgHelper.class.getClassLoader().getResource(filename);
        if (url == null) {
            LOG.warning("资源未找到: " + filename);
            return null;
        }
        return new ImageIcon(url).getImage();
    }
}
