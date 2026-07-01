package cn.edu.sdjzu.xg.dove.base;

/**
 * 可被攻击接口 —— 定义"可被攻击 + 反击"的行为契约，继承 {@link OverlapSensitive} 以消除 instanceof。
 *
 * <h3>设计动机</h3>
 * <p>本接口继承 {@link OverlapSensitive} 的核心原因：在碰撞系统中，
 * 「可被攻击」意味着「有碰撞体」，因此每个 {@code CanBeAttacked} 天然就是一个
 * {@code OverlapSensitive}。此继承关系带来两个关键好处：
 * <ol>
 *   <li><b>消除 instanceof</b>：调用方持有 {@code CanBeAttacked} 引用时，
 *       可直接调用 {@link #checkOverlapWith(OverlapSensitive)} 做碰撞检测，
 *       而无需 {@code instanceof OverlapSensitive} 判断或强制转换</li>
 *   <li><b>继承 asAttackable()</b>：本接口覆写 {@link OverlapSensitive#asAttackable()}
 *       返回 {@code this}，使得碰撞路由方只需一次多态调用即可获取可攻击视图</li>
 * </ol>
 *
 * <h3>阵营系统</h3>
 * <p>游戏中的对象分三个阵营，由两个 boolean 标记组合表示：
 * <pre>
 *   阵营        | isPlayerSide | isNeutral | 说明
 *   ────────────|──────────────|───────────|────────────────────
 *   玩家方      | true         | false     | PlayerTank, CoreTarget
 *   敌方        | false        | false     | EnemyTank
 *   中立        | false        | true      | Wallp（可破坏墙）, RepairBox
 * </pre>
 * 子弹在 {@code Bullet.checkHit()} 中根据阵营判定命中与否：
 * <ul>
 *   <li>玩家子弹（{@code fromPlayer=true}）→ 只打敌方和中立</li>
 *   <li>敌方子弹（{@code fromPlayer=false}）→ 只打玩家方和中立</li>
 * </ul>
 *
 * @author 佀同光 STGLJY@126.COM
 * @see CanAttack
 * @see OverlapSensitive
 */
public interface CanBeAttacked extends OverlapSensitive {

    /**
     * 当被攻击时调用。
     *
     * <p>实现方应在此方法中扣除生命值、记录日志，并在生命归零时执行
     * 死亡清理逻辑（如从全局集合中注销）。返回 false 后，调用方
     * （如 {@link PlayerTank#interact()}）负责从攻击列表和重叠列表中移除该目标。
     *
     * @param attacker 攻击者（可能是子弹或实体碰撞）
     * @return {@code true} 仍存活；{@code false} 已死亡，调用方应将其从交互集合中移除
     */
    boolean onAttacked(CanAttack attacker);

    /**
     * 阵营过滤：是否接受来自指定攻击者的攻击。
     *
     * <p>本方法用于排除友军伤害和实现中立目标机制，是消除 instanceof 的关键设计：
     * <ul>
     *   <li>替代 {@code !(item instanceof EnemyTank)} 的同类排除逻辑</li>
     *   <li>替代碰撞路由中的复杂多重 if 判断</li>
     *   <li>每个实体自行决定谁可以攻击自己，遵循 Tell-Don't-Ask 原则</li>
     * </ul>
     *
     * <p>覆写示例：
     * <ul>
     *   <li>{@link EnemyTank}：接受玩家攻击和中立目标碰撞，拒绝同阵营碰撞</li>
     *   <li>{@link Wallp}：(默认) 接受所有攻击</li>
     *   <li>{@link CoreTarget}：(默认) 接受所有攻击</li>
     * </ul>
     *
     * @param attacker 攻击者
     * @return true 表示接受本次攻击，将进入 {@link #onAttacked} 流程
     */
    default boolean acceptsAttackFrom(CanAttack attacker) { return true; }

    /**
     * 本对象是否属于玩家方阵营。
     *
     * <p>与 {@link #isNeutral()} 配合使用，见类注释中的阵营表。
     * 默认 {@code false}（敌方），{@link PlayerTank} 和 {@link CoreTarget} 覆写为 {@code true}。
     */
    default boolean isPlayerSide() { return false; }

    /**
     * 本对象是否为中立目标。
     *
     * <p>中立目标可以被任何攻击者攻击，无论攻击者来自玩家方还是敌方。
     * 默认 {@code false}。{@link Wallp}（可破坏墙）和 {@link RepairBox} 覆写为 {@code true}，
     * 因为子弹和敌方坦克都应该能摧毁它们。
     */
    default boolean isNeutral() { return false; }

    /**
     * 检测本对象与 source 的矩形是否重叠（碰撞检测的便捷封装）。
     *
     * <p>因为本接口继承 {@link OverlapSensitive}，{@code this} 本身就是
     * {@code OverlapSensitive}，因此可直接传入 {@link OverlapUtil#checkOverlap}
     * 进行矩形 AABB 碰撞检测，无需 instanceof 判断或强制转换。
     *
     * @param source 碰撞源对象
     * @return true 如果两个矩形发生重叠
     */
    default boolean checkOverlapWith(OverlapSensitive source) {
        return cn.edu.sdjzu.xg.dove.util.OverlapUtil.checkOverlap(source, this);
    }

    /**
     * 覆写 {@link OverlapSensitive#asAttackable()}：本接口的实现类
     * 天然具有可攻击能力，因此直接返回 {@code this}。
     *
     * <p>这是消除 instanceof 的最后一环：
     * 调用方在 {@link OverlapSensitive#tryOverlapAttack} 中调用
     * {@code item.asAttackable()} 时，若 item 同时实现了本接口，
     * 将触发此覆写返回非 null，从而进入攻击判定流程。
     */
    @Override
    default CanBeAttacked asAttackable() { return this; }
}
