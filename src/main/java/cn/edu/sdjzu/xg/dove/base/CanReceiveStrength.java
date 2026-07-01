package cn.edu.sdjzu.xg.dove.base;

/**
 * 可接收生命值接口 —— 定义「接收生命值恢复」的行为契约，与 {@link CanOfferStrength} 构成双向回调。
 *
 * <h3>设计定位</h3>
 * <p>本接口是道具系统的「接收方」。当玩家坦克与补给箱碰撞时，
 * {@link CanOfferStrength#onClaimedStrength} 调用本接口的
 * {@link #onReceiveStrength(int)} 将生命值传递给玩家。
 *
 * <p>此接口独立于 {@link CanBeAttacked}，因为「能恢复生命」和「能被攻击」
 * 是正交关注点——虽然当前只有 PlayerTank 同时实现两者，但未来可能有
 * 「可被攻击但不能恢复」或「可恢复但不能被攻击」的实体。
 *
 * @see CanOfferStrength
 */
public interface CanReceiveStrength {
    /**
     * 当接收到生命值恢复时调用。
     *
     * <p>实现方应在此方法中将生命值加到当前血量（上限为 maxHealth），
     * 并记录日志。典型实现：
     * <pre>
     *   this.health = Math.min(maxHealth, this.health + strength);
     * </pre>
     *
     * @param strength 恢复的生命值数量
     */
    void onReceiveStrength(int strength);
}
