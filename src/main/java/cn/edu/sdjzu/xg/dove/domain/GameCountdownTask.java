package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;

import javax.swing.SwingUtilities;
import java.util.logging.Logger;

import cn.edu.sdjzu.xg.dove.util.Commons;

/**
 * 游戏倒计时任务类 —— 多线程驱动 60 秒倒计时，超时则触发失败。
 *
 * <p>替代原 javax.swing.Timer 方案：
 * <ul>
 *   <li>独立线程以 1 秒间隔递减倒计时</li>
 *   <li>{@code volatile running} 控制线程安全退出</li>
 *   <li>倒计时归零时通过 GameEntries.loseCallback 触发失败</li>
 * </ul>
 *
 * <p>与 Bullet / EnemyAITask / EnemySpawnTask 的多线程模型完全一致：
 * 任务类实现 Runnable，自行管理生命周期，外部只需 start / stop。
 */
public class GameCountdownTask implements Runnable {

    private static final Logger LOG = Commons.getLogger(GameCountdownTask.class);

    /** 倒计时刷新间隔（毫秒） */
    private static final int TICK_INTERVAL_MS = 1000;

    private volatile boolean running = true;

    public void stop() {
        running = false;
    }

    /**
     * 倒计时主循环 —— 每秒递减 timeLeft，归零时触发失败回调。
     *
     * <p>与 Bullet.run() 结构一致：
     * <ol>
     *   <li>执行业务逻辑（递减倒计时）</li>
     *   <li>SwingUtilities.invokeLater 刷新 UI</li>
     *   <li>Thread.sleep 控制间隔</li>
     * </ol>
     */
    @Override
    public void run() {
        LOG.info("倒计时线程启动: " + Thread.currentThread().getName()
                + " 初始时间=" + GameEntries.timeLeft + "s");

        while (running && GameEntries.timeLeft > 0) {
            try {
                Thread.sleep(TICK_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }

            if (!running) break;

            GameEntries.timeLeft--;
            LOG.fine("倒计时: " + GameEntries.timeLeft + "s");

            // 刷新 UI（显示更新后的倒计时）
            SwingUtilities.invokeLater(() -> GameEntries.drawingPanel.repaint());

            // 超时判定
            if (GameEntries.timeLeft <= 0) {
                LOG.info("时间到！");
                if (GameEntries.loseCallback != null) {
                    GameEntries.loseCallback.run();
                }
                break;
            }
        }

        LOG.info("倒计时线程退出: " + Thread.currentThread().getName());
    }
}
