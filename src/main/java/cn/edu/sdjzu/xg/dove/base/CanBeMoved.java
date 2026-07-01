package cn.edu.sdjzu.xg.dove.base;

/**
 * 可移动接口 —— 定义外部可调用的 6 方向移动行为契约。
 *
 * <h3>设计定位</h3>
 * <p>本接口是「控制层 → 实体层」的移动抽象。{@link CanBeControlled} 继承本接口，
 * 使得控制面板可通过接口引用驱动实体移动，无需知道具体实体类型。
 *
 * <h3>6 方向移动</h3>
 * <p>提供 4 个基本方向 + 2 个对角方向。实体内部将方向映射为坐标增量（dx, dy）
 * 和朝向角度（direction），例如：
 * <pre>
 *   moveRight()      → dx=+5, dy=0,  dir=0       (朝右)
 *   moveUpRight()    → dx=+5, dy=-5, dir=-π/4    (朝右上)
 *   moveDown()       → dx=0,  dy=+5, dir=π/2     (朝下)
 * </pre>
 *
 * <h3>外部调用原则</h3>
 * <p>本接口的方法由外部（控制面板）调用，而非实体自身调用。
 * 移动的内部实现（边界检测、碰撞回退、交互触发）由实体私有方法处理，
 * 不暴露在接口中。
 *
 * @see CanBeControlled
 */
public interface CanBeMoved {
    void moveRight();
    void moveLeft();
    void moveUp();
    void moveDown();
    void moveUpRight();
    void moveDownRight();
}
