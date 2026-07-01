package cn.edu.sdjzu.xg.dove.platform;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.CanBeDrawn;
import cn.edu.sdjzu.xg.dove.util.ImgHelper;
import cn.edu.sdjzu.xg.dove.util.ScoreManager;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 画图面板 —— 游戏渲染核心，负责背景绘制、实体绘制和 HUD（积分 + 倒计时）叠加。
 *
 * <h3>渲染流程</h3>
 * <p>{@link #paintComponent} 每帧按以下顺序绘制：
 * <ol>
 *   <li>背景图（缩放至面板全尺寸）</li>
 *   <li>游戏元素（遍历 {@code itemsToDraw}，多态调用 {@link CanBeDrawn#drawMyself}）</li>
 *   <li>积分 HUD（右上角半透明黑底白字）</li>
 *   <li>倒计时 HUD（积分下方，显示剩余秒数）</li>
 * </ol>
 *
 * <h3>集合管理</h3>
 * <p>持有 {@code List<CanBeDrawn>} 集合，由 {@link Starter} 创建后注入 {@link GameEntries}。
 * 所有可见实体在构造时通过 {@link Helper#addTo} 自注册到此集合。
 * 提供addItem/removeItem方法用于动态增删实体（如子弹注册/注销）。
 *
 * @see CanBeDrawn
 * @see GameEntries
 */
public final class DrawingPanel extends JPanel {

    private List<CanBeDrawn> itemsToDraw;
    private final Image bg = ImgHelper.getImage("img/背景.png");

    public DrawingPanel() {
        itemsToDraw = new ArrayList<>();
    }

    public List<CanBeDrawn> getItems() { return itemsToDraw; }

    public void setItems(List<CanBeDrawn> items) { this.itemsToDraw = items; }

    public void addItem(CanBeDrawn item) { itemsToDraw.add(item); }
    public void removeItem(CanBeDrawn item) { itemsToDraw.remove(item); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // 背景图
        if (bg != null) {
            g.drawImage(bg, 0, 0, getWidth(), getHeight(), this);
        }

        // 游戏元素
        for (CanBeDrawn item : itemsToDraw) {
            item.drawMyself(g);
        }

        // 积分板（右上角）
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(getWidth() - 160, 10, 150, 40);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString("积分: " + ScoreManager.getScore(), getWidth() - 150, 38);

        // 倒计时
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(getWidth() - 160, 55, 150, 30);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("时间: " + GameEntries.timeLeft + "s", getWidth() - 150, 78);
    }
}
