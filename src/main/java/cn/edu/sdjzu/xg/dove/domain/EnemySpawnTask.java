package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.CanBeAttacked;
import cn.edu.sdjzu.xg.dove.base.CanBeDrawn;

import javax.swing.SwingUtilities;
import java.util.Collection;
import java.util.List;
import java.util.logging.Logger;

import cn.edu.sdjzu.xg.dove.util.Commons;

/**
 * 敌方坦克生成任务类 —— 多线程定时生成新敌方坦克。
 *
 * <p>替代原 javax.swing.Timer 方案：
 * <ul>
 *   <li>独立线程以固定间隔在画布右侧生成敌方坦克</li>
 *   <li>{@code volatile running} 控制线程安全退出</li>
 *   <li>生成后通过 SwingUtilities.invokeLater 刷新 UI</li>
 * </ul>
 *
 * <p>与 Bullet / EnemyAITask 的多线程模型一致：
 * 任务类实现 Runnable，自行管理生命周期。
 */
public class EnemySpawnTask implements Runnable {

    private static final Logger LOG = Commons.getLogger(EnemySpawnTask.class);

    /** 生成间隔（毫秒） */
    private static final int SPAWN_INTERVAL_MS = 5000;

    private volatile boolean running = true;

    /** 注入的集合引用（构造时传入，与 Starter 中的 CopyOnWriteArrayList 同一份） */
    private final List<Bullet> bulletList;
    private final Collection<CanBeDrawn> drawItems;
    private final Collection<CanBeAttacked> attackables;

    /**
     * @param bulletList  子弹注册列表（全局 CopyOnWriteArrayList）
     * @param drawItems   绘制列表
     * @param attackables 可攻击列表
     */
    public EnemySpawnTask(List<Bullet> bulletList,
                          Collection<CanBeDrawn> drawItems,
                          Collection<CanBeAttacked> attackables) {
        this.bulletList = bulletList;
        this.drawItems = drawItems;
        this.attackables = attackables;
    }

    public void stop() {
        running = false;
    }

    /**
     * 生成主循环 —— 每隔 5 秒在右侧随机位置生成一辆敌方坦克。
     */
    @Override
    public void run() {
        LOG.info("敌方生成线程启动: " + Thread.currentThread().getName());

        while (running) {
            try {
                Thread.sleep(SPAWN_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }

            if (!running) break;

            // 随机 Y 坐标
            int y = 50 + (int) (Math.random() * 500);

            // 创建敌方坦克（构造器内通过实例初始化块自注册到全局集合）
            new EnemyTank(700, y, 50, 50, 80, 15,
                    bulletList, drawItems, attackables);

            LOG.info("生成敌方坦克 at y=" + y);

            // 刷新 UI
            SwingUtilities.invokeLater(() -> GameEntries.drawingPanel.repaint());
        }

        LOG.info("敌方生成线程退出: " + Thread.currentThread().getName());
    }
}
