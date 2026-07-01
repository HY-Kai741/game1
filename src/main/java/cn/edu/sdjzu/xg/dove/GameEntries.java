package cn.edu.sdjzu.xg.dove;

import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.domain.Bullet;
import cn.edu.sdjzu.xg.dove.domain.EnemyAITask;
import cn.edu.sdjzu.xg.dove.domain.EnemySpawnTask;
import cn.edu.sdjzu.xg.dove.domain.EnemyTank;
import cn.edu.sdjzu.xg.dove.domain.GameCountdownTask;
import cn.edu.sdjzu.xg.dove.domain.PlayerTank;
import cn.edu.sdjzu.xg.dove.platform.DrawingPanel;

import java.util.Collection;
import java.util.List;

/**
 * 游戏条目表 —— 持有所有功能集合与多线程任务的静态引用，是全局状态的唯一入口。
 *
 * <h3>设计定位</h3>
 * <p>本类是「全局服务定位器」，所有实体类的实例初始化块通过此类的静态字段
 * 访问全局集合，实现自注册。这种设计简化了构造器参数传递，
 * 但引入了全局可变状态的耦合——适用于教学项目，大型项目应考虑依赖注入框架。
 *
 * <h3>功能集合</h3>
 * <table border="1">
 *   <tr><th>集合</th><th>类型</th><th>用途</th></tr>
 *   <tr><td>drawingPanelItems</td><td>Collection&lt;CanBeDrawn&gt;</td><td>绘制列表，DrawingPanel 遍历此集合渲染</td></tr>
 *   <tr><td>overlapItems</td><td>Collection&lt;OverlapSensitive&gt;</td><td>碰撞列表，所有有碰撞体的实体</td></tr>
 *   <tr><td>attackableItems</td><td>Collection&lt;CanBeAttacked&gt;</td><td>可攻击列表，子弹遍历此集合做命中检测</td></tr>
 *   <tr><td>strengthItems</td><td>Collection&lt;CanOfferStrength&gt;</td><td>道具列表，玩家遍历此集合做碰撞索取</td></tr>
 *   <tr><td>bullets</td><td>List&lt;Bullet&gt;</td><td>子弹列表，供 Bullet 注册</td></tr>
 *   <tr><td>enemyItems</td><td>List&lt;EnemyTank&gt;</td><td>敌方坦克列表，供 EnemyAITask 驱动</td></tr>
 * </table>
 *
 * <h3>多线程任务引用</h3>
 * <p>持有三个后台任务的引用，用于在胜利/失败时调用 {@code stop()} 方法：
 * <ul>
 *   <li>{@link EnemyAITask} — 敌方 AI 驱动线程</li>
 *   <li>{@link EnemySpawnTask} — 敌方生成线程</li>
 *   <li>{@link GameCountdownTask} — 倒计时线程</li>
 * </ul>
 *
 * <h3>游戏状态</h3>
 * <ul>
 *   <li>{@code timeLeft} — 剩余秒数，由倒计时线程每秒递减</li>
 *   <li>{@code gameOver} — 防止失败回调重复触发的标志</li>
 *   <li>{@code winCallback} / {@code loseCallback} — 胜利/失败回调</li>
 * </ul>
 *
 * @see Starter
 * @see EnemyAITask
 * @see EnemySpawnTask
 * @see GameCountdownTask
 */
public final class GameEntries {

    // ======================== 功能集合 ========================
    public static Collection<CanBeDrawn> drawingPanelItems;
    public static Collection<OverlapSensitive> overlapItems;
    public static Collection<CanBeAttacked> attackableItems;
    public static Collection<CanOfferStrength> strengthItems;
    public static List<Bullet> bullets;
    public static DrawingPanel drawingPanel;

    /** 玩家坦克引用（供敌方坦克注册到英雄私有集合） */
    public static PlayerTank myHero;

    /** 敌方坦克集合（供 AI 线程驱动移动） */
    public static List<EnemyTank> enemyItems;

    // ======================== 多线程任务引用 ========================
    /** 敌方 AI 任务（stop 用） */
    public static EnemyAITask enemyAITask;
    /** 敌方生成任务（stop 用） */
    public static EnemySpawnTask enemySpawnTask;
    /** 倒计时任务（stop 用） */
    public static GameCountdownTask gameCountdownTask;

    // ======================== 游戏状态 ========================
    /** 胜利/失败回调 */
    public static Runnable winCallback;
    public static Runnable loseCallback;

    /** 倒计时（秒） */
    public static int timeLeft = 60;
    /** 游戏是否结束（防止重复触发回调） */
    public static boolean gameOver = false;

    private GameEntries() {}
}
