package cn.edu.sdjzu.xg.dove.platform;

import cn.edu.sdjzu.xg.dove.base.CanBeControlled;

import javax.swing.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 抽象控制面板 —— 管理被控对象集合和基础 UI，是 {@link KeyboardControlPanel} 和 {@link MouseControlPanel} 的公共基类。
 *
 * <h3>设计定位</h3>
 * <p>本类是「输入层」的核心抽象，持有 {@link CanBeControlled} 引用并通过接口方法驱动实体。
 * 子类只需关注输入采集方式（键盘轮询 vs 鼠标按钮），移动/开火逻辑由本类和接口统一处理。
 *
 * <h3>多态切换</h3>
 * <p>维护 {@code controllableTargets} 列表和 {@code currentTargetIndex} 索引，
 * 支持 Shift 键切换当前控制对象。当控制对象死亡时，自动从列表移除并切换到下一个存活对象。
 * 这是面向对象多态的经典演示：控制面板不知道具体控制的是什么，只通过接口引用操作。
 *
 * <h3>退出按钮</h3>
 * <p>所有控制面板均内置「退出」按钮，点击调用 {@code System.exit(0)}。
 *
 * @see KeyboardControlPanel
 * @see MouseControlPanel
 * @see CanBeControlled
 */
public abstract class ControlPanel extends JPanel {

    protected final List<CanBeControlled> controllableTargets;
    protected int currentTargetIndex = 0;
    protected CanBeControlled target;

    protected ControlPanel(CanBeControlled target) {
        this(Collections.singletonList(target));
    }

    protected ControlPanel(List<CanBeControlled> targets) {
        this.controllableTargets = new ArrayList<>(targets);
        this.target = targets.get(0);
        addExitButton();
    }

    private void addExitButton() {
        JButton closeBtn = new JButton("退出");
        this.add(closeBtn);
        closeBtn.addActionListener(e -> System.exit(0));
    }

    protected void repaintDrawingPanel() {
        GameFrame gameFrame = (GameFrame) ControlPanel.this.getRootPane().getParent();
        gameFrame.getDrawingPanel().repaint();
    }

    protected void removeFromAll(CanBeControlled dead) {
        controllableTargets.remove(dead);
    }
}
