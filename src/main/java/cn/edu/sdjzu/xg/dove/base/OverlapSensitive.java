package cn.edu.sdjzu.xg.dove.base;

/**
 * 重叠敏感接口 —— 定义碰撞检测所需的最小几何契约，是整个碰撞系统的根接口。
 *
 * <h3>设计定位</h3>
 * <p>本接口是碰撞体系的基础层，仅声明四项几何属性（中心坐标 + 宽高），
 * 使得任何实现类都可用 {@link cn.edu.sdjzu.xg.dove.util.OverlapUtil#checkOverlap}
 * 进行矩形碰撞检测。所有需要参与碰撞的实体（坦克、子弹、障碍物、道具）
 * 均直接或间接实现本接口。
 *
 * <h3>接口继承体系</h3>
 * <pre>
 *   OverlapSensitive              ← 最小几何契约
 *   ├── CanBeAttacked             ← 可被攻击（继承本接口，因为被攻击者必须有碰撞体）
 *   └── CanOfferStrength          ← 可提供生命值（继承本接口，因为道具必须有碰撞体）
 * </pre>
 * 此继承关系使得 {@code CanBeAttacked} / {@code CanOfferStrength}
 * 的引用可直接调用 {@link OverlapUtil#checkOverlap}，
 * 无需 {@code instanceof OverlapSensitive} 检查或强制转换。
 *
 * <h3>消除 instanceof 的核心方法</h3>
 * <ul>
 *   <li>{@link #asAttackable()} —— 类型安全的多态转换：默认返回 null；
 *       同时实现 {@code CanBeAttacked} 的类覆写为 {@code return this;}。
 *       调用方通过 null 检查替代 {@code instanceof CanBeAttacked}。</li>
 *   <li>{@link #tryOverlapAttack(CanAttack)} —— 封装完整碰撞攻击链：
 *       isAttackable → asAttackable → acceptsAttackFrom → onAttacked。</li>
 * </ul>
 *
 * @see cn.edu.sdjzu.xg.dove.util.OverlapUtil
 * @see CanBeAttacked
 * @see CanAttack
 */
public interface OverlapSensitive {

    int getCx();
    int getCy();
    int getW();
    int getH();

    /**
     * 本对象是否允许通过碰撞触发攻击逻辑。
     *
     * <p>碰撞路由时，只有 {@code isAttackable() == true} 的对象
     * 才会进入攻击判定流程（{@link #tryOverlapAttack}）。
     * 默认 {@code false}（纯障碍物如 Tree、Wall 不可被攻击）。
     *
     * <p>覆写示例：
     * <ul>
     *   <li>{@code EnemyTank} → {@code true}（可被玩家碰撞攻击）</li>
     *   <li>{@code Wallp} → {@code true}（可被子弹/碰撞摧毁）</li>
     *   <li>{@code Tree} / {@code Wall} → {@code false}（纯障碍）</li>
     * </ul>
     *
     * @return true 表示本对象参与碰撞攻击判定
     */
    default boolean isAttackable() { return false; }

    /**
     * 将本对象安全地转换为 {@link CanBeAttacked} 视图，用于替代 {@code instanceof} 判断。
     *
     * <p>设计动机：碰撞路由时，调用方持有 {@code OverlapSensitive} 引用，
     * 需要判断该对象是否可被攻击并获取其攻击视图。传统做法是
     * {@code if (item instanceof CanBeAttacked) ((CanBeAttacked) item)...}，
     * 这违反开闭原则。本方法通过多态覆写实现零-instanceof 的类型安全转换。
     *
     * <p>行为约定：
     * <ul>
     *   <li>仅实现 {@code OverlapSensitive} 的类（如 Tree、Wall）→ 返回 {@code null}</li>
     *   <li>同时实现 {@code CanBeAttacked} 的类（如 EnemyTank、Wallp）→
     *       由 {@link CanBeAttacked#asAttackable()} 覆写返回 {@code this}</li>
     * </ul>
     *
     * <p>使用模式：
     * <pre>
     *   // 旧写法（instanceof + 强转）
     *   if (item instanceof CanBeAttacked) {
     *       ((CanBeAttacked) item).onAttacked(attacker);
     *   }
     *
     *   // 新写法（多态方法，零 instanceof）
     *   CanBeAttacked target = item.asAttackable();
     *   if (target != null) {
     *       target.onAttacked(attacker);
     *   }
     * </pre>
     *
     * @return 本对象的 {@link CanBeAttacked} 视图；若本对象不可被攻击则返回 null
     */
    default CanBeAttacked asAttackable() { return null; }

    /**
     * 碰撞攻击的完整判定链：将「是否可攻击 → 类型转换 → 阵营过滤 → 执行攻击」
     * 四步逻辑封装为一个方法调用，供碰撞路由方（如 EnemyTank.move()）直接使用。
     *
     * <p>判定流程（短路求值）：
     * <ol>
     *   <li>{@link #isAttackable()} — 本对象是否参与碰撞攻击？若 false，返回 null</li>
     *   <li>{@link #asAttackable()} — 本对象能否转为 CanBeAttacked？若 null，返回 null</li>
     *   <li>{@link CanBeAttacked#acceptsAttackFrom(CanAttack)} — 阵营过滤（如敌军不伤友军）
     *       若被拒绝，返回 null</li>
     *   <li>{@link CanBeAttacked#onAttacked(CanAttack)} — 执行攻击，返回目标存活状态</li>
     * </ol>
     *
     * <p>返回值语义：
     * <ul>
     *   <li>{@code null} — 本对象不可被攻击（前 3 步任一未通过）</li>
     *   <li>{@code true} — 攻击成功，目标存活</li>
     *   <li>{@code false} — 攻击成功，目标已死亡</li>
     * </ul>
     *
     * @param attacker 发起碰撞攻击的攻击者
     * @return 攻击结果（见返回值语义说明）
     */
    default Boolean tryOverlapAttack(CanAttack attacker) {
        if (!isAttackable()) return null;
        CanBeAttacked target = asAttackable();
        if (target == null) return null;
        if (!target.acceptsAttackFrom(attacker)) return null;
        return target.onAttacked(attacker);
    }
}
