package cn.edu.sdjzu.xg.dove.util;

import java.util.Collection;

/**
 * 集合管理工具 —— 提供实体在多集合间注册与注销的通用方法，是自注册机制的核心。
 *
 * <h3>设计动机</h3>
 * <p>游戏中的实体通常需要同时注册到多个全局集合（如绘制集合、碰撞集合、攻击集合）。
 * 传统做法是在构造器中逐个调用 {@code list.add(this)}，但这有两个问题：
 * <ol>
 *   <li>注册代码冗长，容易遗漏</li>
 *   <li>死亡时需要从所有集合中注销，但实体不知道自己注册了哪些集合</li>
 * </ol>
 *
 * <h3>注册-注销配对</h3>
 * <p>{@link #addTo} 方法在注册实体的同时，将目标集合记录到 {@code registry} 中；
 * {@link #removeFromAll} 方法遍历 {@code registry}，从所有记录的集合中移除实体。
 * 这实现了「构造时自注册，死亡时一键注销」的生命周期管理。
 *
 * <h3>使用模式</h3>
 * <pre>
 *   // 实体类内部
 *   private final Collection&lt;Collection&lt;?&gt;&gt; whereIAmIn = new ArrayList&lt;&gt;();
 *
 *   // 构造时注册
 *   Helper.addTo(whereIAmIn, this, drawItems, overlapItems, attackableItems);
 *
 *   // 死亡时注销
 *   Helper.removeFromAll(whereIAmIn, this);
 * </pre>
 *
 * @see cn.edu.sdjzu.xg.dove.domain.EnemyTank
 * @see cn.edu.sdjzu.xg.dove.domain.CoreTarget
 */
public final class Helper {

    private Helper() {}

    @SafeVarargs
    public static <T> void addTo(Collection<Collection<?>> registry,
                                  T entity,
                                  Collection<? super T>... targets) {
        for (Collection<? super T> target : targets) {
            target.add(entity);
            registry.add(target);
        }
    }

    public static void removeFromAll(Collection<Collection<?>> registry, Object entity) {
        for (Collection<?> col : registry) {
            col.remove(entity);
        }
        registry.clear();
    }
}
