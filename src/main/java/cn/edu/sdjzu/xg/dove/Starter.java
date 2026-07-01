package cn.edu.sdjzu.xg.dove;

import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.domain.*;
import cn.edu.sdjzu.xg.dove.platform.*;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * 多线程版游戏入口 —— 坦克对战。
 *
 * <h2>线程架构（4 类线程）</h2>
 * <table border="1">
 *   <tr><th>线程</th><th>数量</th><th>职责</th></tr>
 *   <tr><td>EDT</td><td>1</td><td>键盘输入、paintComponent 渲染</td></tr>
 *   <tr><td>EnemyAI-*</td><td>1</td><td>EnemyAITask 驱动敌方坦克 AI 移动</td></tr>
 *   <tr><td>EnemySpawn-*</td><td>1</td><td>EnemySpawnTask 定时生成敌方坦克</td></tr>
 *   <tr><td>Countdown-*</td><td>1</td><td>GameCountdownTask 驱动 60s 倒计时</td></tr>
 *   <tr><td>Bullet-*</td><td>N</td><td>子弹独立飞行 + 碰撞（任务类 Runnable）</td></tr>
 * </table>
 *
 * <h2>核心并发技术</h2>
 * <ul>
 *   <li>{@code CopyOnWriteArrayList} — 共享集合，写时复制，迭代安全</li>
 *   <li>{@code Thread + Runnable} — 传统多线程（子弹 + 三个定时任务）</li>
 *   <li>{@code volatile} — 停止标志的跨线程可见性</li>
 *   <li>{@code SwingUtilities.invokeLater} — 非 EDT → EDT 调度</li>
 *   <li><b>不使用 javax.swing.Timer</b> — 所有定时逻辑均用独立线程实现</li>
 * </ul>
 */
public final class Starter {

    private static final int PANEL_W = 800;
    private static final int PANEL_H = 600;

    public static void main(String[] args) {

        // ======================== ① 线程安全集合（OO1 核心） ========================
        List<CanBeDrawn>        drawItems    = new CopyOnWriteArrayList<>();
        List<OverlapSensitive>   overlaps     = new CopyOnWriteArrayList<>();
        List<CanBeAttacked>      attackables  = new CopyOnWriteArrayList<>();
        List<CanOfferStrength>   strengths    = new CopyOnWriteArrayList<>();
        List<Bullet>             bullets      = new CopyOnWriteArrayList<>();
        List<EnemyTank>         enemyItems   = new CopyOnWriteArrayList<>();

        // ======================== ② DrawingPanel ========================
        DrawingPanel drawingPanel = new DrawingPanel();
        drawingPanel.setItems(drawItems);

        // 全局注册（供实例初始化块自注册）
        GameEntries.drawingPanelItems = drawItems;
        GameEntries.overlapItems      = overlaps;
        GameEntries.attackableItems   = attackables;
        GameEntries.strengthItems     = strengths;
        GameEntries.bullets          = bullets;
        GameEntries.drawingPanel     = drawingPanel;
        GameEntries.enemyItems       = enemyItems;

        // ======================== ③ 静态障碍物（实例初始化块自动注册到全局集合） ========================
        // 补给箱
        new RepairBox(120, 100, 30, 30, 80);
        new RepairBox(170, 310, 30, 30, 60);

        // 树（纯障碍）
        new Tree(30, 200, 40, 40);
        new Tree(650, 200, 40, 40);

        // 可破坏墙（列阵）
        new Wallp(300, 100, 30, 50, 100);
        new Wallp(300, 150, 30, 50, 100);
        new Wallp(300, 200, 30, 50, 100);
        new Wallp(300, 350, 30, 50, 100);
        new Wallp(300, 400, 30, 50, 100);

        // 不可破坏墙（边界 + 掩体）
        new Wall(150, 450, 200, 25, new Color(100, 100, 100));
        new Wall(150, 50,  200, 25, new Color(100, 100, 100));
        new Wall(0,    0,  800, 20, new Color(100, 100, 100)); // 上边界
        new Wall(0,  580,  800, 20, new Color(100, 100, 100)); // 下边界
        new Wall(0,    0,   20, 600, new Color(100, 100, 100)); // 左边界
        new Wall(780,   0,  20, 600, new Color(100, 100, 100)); // 右边界

        // 守护核心 + 保护墙
        new Wallp(80,  200, 20, 50, 100);
        new Wallp(150, 200, 20, 50, 100);
        new Wall(85, 177, 80, 20, new Color(100, 100, 100)); // 顶盖
        CoreTarget core = new CoreTarget(100, 200, 50, 50, 20);

        // ======================== ④ 玩家坦克（依赖注入） ========================
        PlayerTank myHero = new PlayerTank(
                100, 300, 50, 25,
                300, 25,                     // 生命值, 攻击力
                drawItems, bullets,           // 绘制 + 子弹列表
                overlaps, strengths, attackables  // 碰撞 + 道具 + 攻击列表
        );
        GameEntries.myHero = myHero;

        // ======================== ⑤ 胜利 / 失败回调 ========================
        // 统一停止所有线程的辅助方法
        Runnable stopAllThreads = () -> {
            if (GameEntries.enemyAITask      != null) GameEntries.enemyAITask.stop();
            if (GameEntries.enemySpawnTask   != null) GameEntries.enemySpawnTask.stop();
            if (GameEntries.gameCountdownTask != null) GameEntries.gameCountdownTask.stop();
        };

        GameEntries.winCallback = () -> {
            stopAllThreads.run();
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(null, "胜利！积分达到 100！");
                System.exit(0);
            });
        };

        GameEntries.loseCallback = () -> {
            // 防止重复触发
            if (GameEntries.gameOver) return;
            GameEntries.gameOver = true;
            stopAllThreads.run();
            SwingUtilities.invokeLater(() -> {
                String reason = GameEntries.timeLeft <= 0 ? "时间到！" : "玩家或核心被摧毁！";
                JOptionPane.showMessageDialog(null, "失败！" + reason);
                System.exit(0);
            });
        };

        // ======================== ⑥ 启动多线程任务 ========================
        // 敌方 AI 线程 — 驱动所有敌方坦克移动
        EnemyAITask enemyAITask = new EnemyAITask();
        GameEntries.enemyAITask = enemyAITask;
        new Thread(enemyAITask, "EnemyAI-Task").start();

        // 敌方生成线程 — 每 5 秒生成一辆敌方坦克
        EnemySpawnTask enemySpawnTask = new EnemySpawnTask(bullets, drawItems, attackables);
        GameEntries.enemySpawnTask = enemySpawnTask;
        new Thread(enemySpawnTask, "EnemySpawn-Task").start();

        // 倒计时线程 — 每秒递减，超时触发失败
        GameEntries.timeLeft = 60;
        GameEntries.gameOver = false;
        GameCountdownTask countdownTask = new GameCountdownTask();
        GameEntries.gameCountdownTask = countdownTask;
        new Thread(countdownTask, "Countdown-Task").start();

        // ======================== ⑦ 控制面板 ========================
        ControlPanel controlPanel = new KeyboardControlPanel(Arrays.asList(myHero));

        // ======================== ⑧ 显示窗口 ========================
        GameFrame gameFrame = new GameFrame(drawingPanel, controlPanel);
        gameFrame.setSize(PANEL_W, PANEL_H);
        gameFrame.setLocationRelativeTo(null);
        gameFrame.setVisible(true);
    }
}
