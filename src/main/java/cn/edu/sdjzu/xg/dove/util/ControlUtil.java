package cn.edu.sdjzu.xg.dove.util;

import cn.edu.sdjzu.xg.dove.base.CanBeControlled;
import java.util.List;

/**
 * 控制工具类 —— 提供与可控对象集合相关的通用算法。
 *
 * <h3>nextAliveIndex 算法</h3>
 * <p>从当前索引开始环形遍历列表，找到下一个存活的对象索引。
 * 用于 {@link cn.edu.sdjzu.xg.dove.platform.ControlPanel#switchToNext()} 切换控制对象时，
 * 跳过已死亡的对象。若列表中仅剩一个对象，直接返回索引 0。
 *
 * <p>算法复杂度：O(n)，最坏情况遍历整个列表一圈。
 *
 * @see cn.edu.sdjzu.xg.dove.platform.ControlPanel
 * @see CanBeControlled
 */
public final class ControlUtil {

    private ControlUtil() {}

    public static int nextAliveIndex(List<? extends CanBeControlled> targets, int currentIndex) {
        int size = targets.size();
        if (size <= 1) return 0;
        int next = (currentIndex + 1) % size;
        while (next != currentIndex && !targets.get(next).isAlive()) {
            next = (next + 1) % size;
        }
        return next;
    }
}
