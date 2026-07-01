package cn.edu.sdjzu.xg.dove.platform;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * 游戏主窗口 —— 顶层 JFrame 容器，组装 DrawingPanel 和 ControlPanel。
 *
 * <h3>布局</h3>
 * <pre>
 *   ┌─────────────────────────┐
 *   │     DrawingPanel        │  ← CENTER（游戏画面）
 *   │   （背景 + 实体 + HUD）   │
 *   ├─────────────────────────┤
 *   │     ControlPanel        │  ← SOUTH（控制栏）
 *   │  （退出按钮 + 提示/方向键） │
 *   └─────────────────────────┘
 * </pre>
 *
 * <h3>关闭确认</h3>
 * <p>拦截窗口关闭事件，弹出确认对话框，防止误关。选择「是」才执行 System.exit(0)。
 *
 * @see DrawingPanel
 * @see ControlPanel
 */
public final class GameFrame extends JFrame {

    private DrawingPanel drawingPanel;

    public GameFrame(DrawingPanel drawingPanel, ControlPanel controlPanel) {
        super("面向对象程序设计实验平台 by 佀同光");
        this.drawingPanel = drawingPanel;
        this.add(drawingPanel);
        this.add(controlPanel, BorderLayout.SOUTH);
        this.initGui();
    }

    public GameFrame(DrawingPanel drawingPanel) {
        super("面向对象程序设计实验平台 by 佀同光");
        this.drawingPanel = drawingPanel;
        this.add(drawingPanel);
        this.initGui();
    }

    private void initGui() {
        this.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                int choice = JOptionPane.showConfirmDialog(
                        GameFrame.this, "确认退出吗", "提示", JOptionPane.YES_NO_OPTION);
                if (choice == JOptionPane.YES_OPTION) System.exit(0);
            }
        });
    }

    public DrawingPanel getDrawingPanel() { return this.drawingPanel; }
}
