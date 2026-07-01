package cn.edu.sdjzu.xg.dove.base;

/**
 * 可被控制接口 —— 继承 {@link CanBeMoved}，标记该对象可被 {@link cn.edu.sdjzu.xg.dove.platform.ControlPanel} 控制。
 *
 * <h3>设计定位</h3>
 * <p>本接口是「输入层 → 实体层」的桥梁。{@link cn.edu.sdjzu.xg.dove.platform.KeyboardControlPanel}
 * 和 {@link cn.edu.sdjzu.xg.dove.platform.MouseControlPanel} 持有 {@code CanBeControlled} 引用，
 * 通过 {@link CanBeMoved} 的移动方法驱动实体移动，通过 {@link #fire()} 驱动开火。
 *
 * <h3>多态切换</h3>
 * <p>控制面板维护一个 {@code List<CanBeControlled>} 集合，通过 Shift 键切换当前控制对象
 * （{@link cn.edu.sdjzu.xg.dove.platform.ControlPanel#currentTargetIndex}），
 * 演示面向接口编程的多态特性。
 *
 * @author 佀同光 STGLJY@126.COM
 * @see CanBeMoved
 * @see cn.edu.sdjzu.xg.dove.platform.ControlPanel
 */
public interface CanBeControlled extends CanBeMoved {

    /**
     * 本对象是否存活。
     *
     * <p>控制面板通过此方法判断是否需要切换控制对象：
     * 若当前控制对象死亡（{@code isAlive() == false}），
 * 则在下次操作时自动切换到下一个存活对象。
     * 默认 {@code true}。有生命值的类（如 PlayerTank）覆写为 {@code return health > 0}。
     */
    default boolean isAlive() {
        return true;
    }

    /**
     * 开火（发射子弹）。
     *
     * <p>由输入层调用（{@code KeyboardControlPanel} 检测到空格键时调用
     * {@code target.fire()}）。实体内部自行判断冷却、存活状态等前置条件。
     *
     * <p>默认空实现。{@link PlayerTank} 覆写为：
     * <ol>
     *   <li>检查 {@code isAlive() && canFire}</li>
     *   <li>根据 {@code direction} 计算子弹出生坐标</li>
     *   <li>创建 Bullet 并启动飞行线程</li>
     *   <li>启动 500ms 冷却线程</li>
     * </ol>
     */
    default void fire() {
    }
}
