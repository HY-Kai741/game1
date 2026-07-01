package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import cn.edu.sdjzu.xg.dove.util.Commons;

/**
 * 敌方坦克 AI 任务类 —— 多线程驱动所有敌方坦克的自主移动。
 *
 * <p>替代原 javax.swing.Timer 方案：
 * <ul>
 *   <li>每个游戏实例一根 AI 线程，以固定间隔驱动所有 EnemyTank.move()</li>
 *   <li>{@code volatile running} 控制线程安全退出</li>
 *   <li>{@code SwingUtilities.invokeLater} 将 repaint 调度回 EDT</li>
 * </ul>
 *
 * <p>与 Bullet 的多线程模型一致：任务类实现 Runnable，
 * 自行管理生命周期，外部只需 start / stop。
 */
public class EnemyAITask implements Runnable {

    private static final Logger LOG = Commons.getLogger(EnemyAITask.class);

    /** 驱动间隔（毫秒） */
    private static final int TICK_INTERVAL_MS = 50;

    /** 线程运行标志 —— volatile 保证跨线程可见性 */
    private volatile boolean running = true;

    /**
     * 停止 AI 线程（由胜利/失败回调调用）。
     * 写入 volatile 变量，run() 循环中立即可见并退出。
     */
    public void stop() {
        running = false;
    }

    /**
     * AI 主循环 —— 每帧遍历 enemyItems，驱动移动 + 清理死亡坦克。
     *
     * <p>与 Bullet.run() 结构一致：
     * <ol>
     *   <li>执行业务逻辑（move / cleanUp）</li>
     *   <li>SwingUtilities.invokeLater 刷新 UI</li>
     *   <li>Thread.sleep 控制帧率</li>
     * </ol>
     */
    @Override
    public void run() {
        LOG.info("敌方 AI 线程启动: " + Thread.currentThread().getName());

        while (running) {
            // ① 遍历敌方坦克，驱动 AI 移动
            // CopyOnWriteArrayList 的迭代器是快照迭代器，不支持 remove()
            // 因此收集死亡坦克，循环结束后统一从原列表删除
            List<EnemyTank> deadTanks = new ArrayList<>();
            for (EnemyTank tank : GameEntries.enemyItems) {
                tank.move();
                if (!tank.isAlive()) {
                    tank.cleanUp();
                    deadTanks.add(tank);
                }
            }
            // 批量移除死亡坦克（COWArrayList 支持 remove(Object)）
            if (!deadTanks.isEmpty()) {
                GameEntries.enemyItems.removeAll(deadTanks);
            }

            // ② 刷新 UI（Swing 铁律：非 EDT 不能碰 UI）
            SwingUtilities.invokeLater(() -> GameEntries.drawingPanel.repaint());

            // ③ 帧率控制
            try {
                Thread.sleep(TICK_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        LOG.info("敌方 AI 线程退出: " + Thread.currentThread().getName());
    }
}
