package cn.edu.sdjzu.xg.dove.base;

/**
 * 可攻击接口 —— 定义攻击者的行为契约，包括攻击力查询、阵营标识和反击回调。
 *
 * <h3>设计定位</h3>
 * <p>本接口是攻击体系的「主动方」，与 {@link CanBeAttacked}（被动方）成对出现。
 * 攻击者通过 {@link #getAttackDamage()} 提供伤害值，被攻击者在
 * {@link CanBeAttacked#onAttacked(CanAttack)} 中消费该值；
 * 若被攻击者具备反击能力（如 EnemyTank 的 counterDamage），
 * 则通过 {@link #onCounterAttacked(int)} 反馈给攻击者。
 *
 * <h3>阵营判定</h3>
 * <p>{@link #isFromPlayer()} 用于区分攻击来源，是子弹命中判定和碰撞攻击过滤的依据：
 * <ul>
 *   <li>{@code PlayerTank} → {@code true}（玩家方攻击）</li>
 *   <li>{@code EnemyTank} → {@code false}（敌方攻击）</li>
 *   <li>{@code Bullet} → 继承发射者的阵营标记</li>
 * </ul>
 *
 * @author 佀同光 STGLJY@126.COM
 * @see CanBeAttacked
 */
public interface CanAttack {

    /**
     * 获取攻击力数值。
     *
     * <p>此值在 {@link CanBeAttacked#onAttacked(CanAttack)} 中被消费，
     * 用于计算被攻击者受到的伤害量。不同实体的攻击力来源不同：
     * <ul>
     *   <li>{@link PlayerTank} → 构造器传入的 attackDamage</li>
     *   <li>{@link EnemyTank} → 固定值 15</li>
     *   <li>{@link Bullet} → 继承发射者的 attackDamage</li>
     * </ul>
     *
     * @return 攻击力数值
     */
    int getAttackDamage();

    /**
     * 当攻击者被反击时调用。
     *
     * <p>典型场景：玩家子弹命中敌方坦克时，敌方坦克在
     * {@link CanBeAttacked#onAttacked} 中存活后，调用
     * {@code attacker.onCounterAttacked(counterDamage)} 反馈反击伤害。
     * 玩家坦克在此方法中扣除反击伤害值。
     *
     * @param damage 受到的反击伤害值
     */
    void onCounterAttacked(int damage);

    /**
     * 本攻击者是否来自玩家方阵营。
     *
     * <p>此标记在子弹命中判定（{@code Bullet.checkHit()}）中用于阵营过滤：
     * <ul>
     *   <li>{@code fromPlayer=true} 的子弹 → 只命中 {@code isPlayerSide=false} 的目标</li>
     *   <li>{@code fromPlayer=false} 的子弹 → 只命中 {@code isPlayerSide=true} 的目标</li>
     * </ul>
     * 默认 {@code false}（敌方）。{@link PlayerTank} 和玩家子弹覆写为 {@code true}。
     *
     * @return {@code true} 表示攻击来自玩家方
     */
    default boolean isFromPlayer() { return false; }
}
