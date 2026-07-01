package cn.edu.sdjzu.xg.dove.base;

/**
 * 可提供生命值接口 —— 定义「碰撞 + 索取」的行为契约，继承 {@link OverlapSensitive} 以消除 instanceof。
 *
 * <h3>设计动机</h3>
 * <p>本接口继承 {@link OverlapSensitive} 的原因与 {@link CanBeAttacked} 相同：
 * 「可提供生命值」意味着「有碰撞体」，因此道具对象天生就是 {@code OverlapSensitive}。
 * 此继承关系使得 {@link PlayerTank#interact()} 中可直接调用
 * {@link #checkOverlapAndOffer} 完成碰撞 + 索取，无需 instanceof 判断。
 *
 * <h3>双向回调模式</h3>
 * <p>本接口与 {@link CanReceiveStrength} 构成双向回调：
 * <ol>
 *   <li>{@link PlayerTank}（实现 {@code CanReceiveStrength}）移动后遍历 {@code toClaimStrengths}</li>
 *   <li>调用 {@link #checkOverlapAndOffer}，若碰撞重叠则触发 {@link #onClaimedStrength}</li>
 *   <li>{@code onClaimedStrength} 内部调用 {@link CanReceiveStrength#onReceiveStrength}，
 *       将生命值传递给接收者</li>
 * </ol>
 *
 * @see CanReceiveStrength
 * @see OverlapSensitive
 */
public interface CanOfferStrength extends OverlapSensitive {

    /**
     * 当本道具被索取生命值时调用。
     *
     * <p>实现方应在此方法中：
     * <ol>
     *   <li>调用 {@link CanReceiveStrength#onReceiveStrength} 将生命值传递给接收者</li>
     *   <li>标记自身为已消耗（consumed）</li>
     *   <li>通过 {@link cn.edu.sdjzu.xg.dove.util.Helper#removeFromAll} 从全局集合注销</li>
     * </ol>
     *
     * @param receiver 生命值接收者（通常是 PlayerTank）
     */
    void onClaimedStrength(CanReceiveStrength receiver);

    /**
     * 碰撞检测 + 索取生命值的一体化便捷方法。
     *
     * <p>因为本接口继承 {@link OverlapSensitive}，{@code this} 本身就是
     * {@code OverlapSensitive}，可直接传入 {@link OverlapUtil#checkOverlap} 进行碰撞检测，
 * 无需 instanceof 判断或强制转换。
     *
     * <p>调用模式（在 PlayerTank.interact() 中）：
     * <pre>
     *   for (CanOfferStrength provider : toClaimStrengths) {
     *       if (provider.checkOverlapAndOffer(this, this)) {
     *           // 碰撞重叠 + 索取成功，收集待移除
     *       }
     *   }
     * </pre>
     *
     * @param source   碰撞源对象（通常是玩家坦克）
     * @param receiver 生命值接收者
     * @return true 如果碰撞重叠且成功提供生命值
     */
    default boolean checkOverlapAndOffer(OverlapSensitive source, CanReceiveStrength receiver) {
        if (cn.edu.sdjzu.xg.dove.util.OverlapUtil.checkOverlap(source, this)) {
            onClaimedStrength(receiver);
            return true;
        }
        return false;
    }
}
