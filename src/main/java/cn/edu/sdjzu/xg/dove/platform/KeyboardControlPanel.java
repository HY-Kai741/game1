package cn.edu.sdjzu.xg.dove.platform;

import cn.edu.sdjzu.xg.dove.base.CanBeControlled;
import cn.edu.sdjzu.xg.dove.util.ControlUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 键盘控制面板 —— 方向键移动 + 空格开火 + Shift 切换控制对象，采用轮询式输入采集。
 *
 * <h3>轮询 vs 事件驱动</h3>
 * <p>本类不使用 keyPressed 事件直接驱动移动（按住键时只触发一次），
 * 而是通过 {@link Timer} 每 50ms 轮询 {@code pressedKeys} 集合：
 * <ul>
 *   <li>优点：按住方向键可连续移动，支持同时按两个方向键实现对角线移动</li>
 *   <li>缺点：引入 50ms 的输入延迟（对教学项目可忽略）</li>
 * </ul>
 *
 * <h3>输入映射</h3>
 * <table border="1">
 *   <tr><th>按键</th><th>动作</th></tr>
 *   <tr><td>↑↓←→</td><td>移动（支持同时按两个方向键）</td></tr>
 *   <tr><td>空格</td><td>开火（弹起→按下瞬间触发，防止连射）</td></tr>
 *   <tr><td>Shift</td><td>切换控制对象（多态演示）</td></tr>
 *   <tr><td>ESC</td><td>停止轮询并退出</td></tr>
 * </table>
 *
 * <h3>空格防连射</h3>
 * <p>通过 {@code spaceWasDown} 标记实现边沿检测：只在空格从弹起→按下的瞬间调用 fire()，
 * 持续按住不会重复开火。配合 PlayerTank 内部的 500ms 冷却线程，双重防护。
 *
 * @see ControlPanel
 * @see MouseControlPanel
 * @see CanBeControlled
 */
public final class KeyboardControlPanel extends ControlPanel implements KeyListener {

    private static final int POLL_INTERVAL_MS = 50;

    private final Set<Integer> pressedKeys = new HashSet<>();
    private boolean spaceWasDown = false;
    private final Timer pollTimer;
    private final JLabel hintLabel;

    public KeyboardControlPanel(List<CanBeControlled> targets) {
        super(targets);

        hintLabel = new JLabel("", SwingConstants.CENTER);
        hintLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        hintLabel.setForeground(Color.GRAY);
        this.add(hintLabel);
        updateHint();

        setFocusable(true);
        addKeyListener(this);

        pollTimer = new Timer(POLL_INTERVAL_MS, e -> pollAndMove());
        pollTimer.start();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_SHIFT) { switchToNext(); return; }
        pressedKeys.add(code);
        if (code == KeyEvent.VK_ESCAPE) { pollTimer.stop(); System.exit(0); }
    }

    @Override
    public void keyReleased(KeyEvent e) { pressedKeys.remove(e.getKeyCode()); }
    @Override
    public void keyTyped(KeyEvent e) {}

    private void switchToNext() {
        if (!target.isAlive()) removeFromAll(target);
        if (controllableTargets.isEmpty()) {
            hintLabel.setText("⌨ 无存活可控对象 | ESC 退出"); return;
        }
        currentTargetIndex = ControlUtil.nextAliveIndex(controllableTargets, currentTargetIndex);
        this.target = controllableTargets.get(currentTargetIndex);
        updateHint();
        repaintDrawingPanel();
    }

    private void updateHint() {
        String name = target.getClass().getSimpleName();
        long alive = controllableTargets.stream().filter(CanBeControlled::isAlive).count();
        hintLabel.setText("⌨ 控制: " + name + " [" + alive + "/" + controllableTargets.size()
                + "] | ↑↓←→ 移动 | 空格 开火 | Shift 切换 | ESC 退出");
    }

    private void pollAndMove() {
        boolean right = pressedKeys.contains(KeyEvent.VK_RIGHT);
        boolean left  = pressedKeys.contains(KeyEvent.VK_LEFT);
        boolean up    = pressedKeys.contains(KeyEvent.VK_UP);
        boolean down  = pressedKeys.contains(KeyEvent.VK_DOWN);

        boolean moved = false;
        if (right && down)       { target.moveDownRight(); moved = true; }
        else if (right && up)    { target.moveUpRight();   moved = true; }
        else if (right)          { target.moveRight();     moved = true; }
        else if (left)           { target.moveLeft();      moved = true; }
        else if (up)             { target.moveUp();        moved = true; }
        else if (down)           { target.moveDown();      moved = true; }

        // 空格：弹起→按下瞬间才调用 fire()
        boolean spaceDown = pressedKeys.contains(KeyEvent.VK_SPACE);
        if (spaceDown && !spaceWasDown) { target.fire(); repaintDrawingPanel(); }
        spaceWasDown = spaceDown;

        if (moved) {
            repaintDrawingPanel();
            if (!target.isAlive()) switchToNext();
        }
    }
}
