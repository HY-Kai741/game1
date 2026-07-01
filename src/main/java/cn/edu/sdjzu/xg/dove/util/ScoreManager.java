package cn.edu.sdjzu.xg.dove.util;

import cn.edu.sdjzu.xg.dove.GameEntries;

/**
 * 积分管理器 —— 单例模式，记录玩家积分并在达到阈值时触发胜利回调。
 *
 * <h3>胜利条件</h3>
 * <p>当积分累计达到 {@code WIN_SCORE}（默认 100 分）时，触发
 * {@link GameEntries#winCallback}，游戏显示胜利对话框并退出。
 * 每击杀一辆敌方坦克获得 10 分，因此需要击杀 10 辆才能获胜。
 *
 * <h3>线程安全</h3>
 * <p>{@link #addScore} 可能从 EDT（碰撞攻击）或子弹线程（子弹命中）调用。
 * 当前实现使用基本 int 类型，依赖 JVM 的原子性保证（int 写入在 Java 中是原子的）。
 * 若需要更严格的线程安全，可替换为 {@link java.util.concurrent.atomic.AtomicInteger}。
 *
 * @see GameEntries#winCallback
 * @see EnemyTank
 */
public class ScoreManager {

    private static int score = 0;
    private static final int WIN_SCORE = 100;

    public static void addScore(int points) {
        score += points;
        System.out.println("当前积分: " + score);
        if (score >= WIN_SCORE) {
            if (GameEntries.winCallback != null) {
                GameEntries.winCallback.run();
            }
        }
    }

    public static int getScore() { return score; }

    public static void reset() { score = 0; }
}
