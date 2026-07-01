package cn.edu.sdjzu.xg.dove.base;

import java.awt.*;

/**
 * 可绘制接口 —— 定义所有可绘制对象的渲染契约，是绘制系统的核心抽象。
 *
 * <h3>设计定位</h3>
 * <p>本接口是「实体层 → 渲染层」的桥梁。{@link cn.edu.sdjzu.xg.dove.platform.DrawingPanel}
 * 持有 {@code List<CanBeDrawn>} 集合，在 {@code paintComponent} 中遍历调用
 * {@link #drawMyself(Graphics)} 实现多态绘制。所有可见实体均实现本接口。
 *
 * <h3>几何属性</h3>
 * <p>本接口声明了四项几何属性（x, y, w, h），与 {@link OverlapSensitive} 的属性有重叠。
 * 两个接口选择独立声明而非继承，是为了保持接口职责单一：
 * {@code CanBeDrawn} 关注左上角定位，{@code OverlapSensitive} 关注中心点碰撞。
 * 实体类同时实现两个接口时，在 getter 中进行坐标换算（如 {@code getCx() = x + w/2}）。
 *
 * <h3>兜底绘制</h3>
 * <p>{@link #drawFallback} 提供图片加载失败时的默认绘制方案：彩色矩形 + 类名 + 附加信息。
 * 确保即使图片缺失，实体仍可见可调试。
 *
 * @see cn.edu.sdjzu.xg.dove.platform.DrawingPanel
 */
public interface CanBeDrawn {

    int getX();
    int getY();
    int getW();
    int getH();

    void drawMyself(Graphics g);

    default void drawFallback(Graphics g, String className, Color fillColor, String... infoLines) {
        g.setColor(fillColor);
        g.fillRect(getX(), getY(), getW(), getH());
        g.setColor(Color.BLACK);
        g.drawRect(getX(), getY(), getW(), getH());
        FontMetrics fm = g.getFontMetrics();
        int lineHeight = fm.getHeight();
        int yOffset = getY() + lineHeight;
        g.drawString("[" + className + "]", getX() + 5, yOffset);
        for (String line : infoLines) {
            yOffset += lineHeight;
            g.drawString(line, getX() + 5, yOffset);
        }
    }
}
