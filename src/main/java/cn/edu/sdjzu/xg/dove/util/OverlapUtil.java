package cn.edu.sdjzu.xg.dove.util;

import cn.edu.sdjzu.xg.dove.base.OverlapSensitive;

/**
 * 重叠检测工具类 —— 基于 AABB（Axis-Aligned Bounding Box）的矩形碰撞检测。
 *
 * <h3>算法</h3>
 * <p>两个矩形在 x 轴和 y 轴上的投影都重叠时，判定为碰撞：
 * <pre>
 *   overlap_x = |cx_a - cx_b| &lt; (w_a + w_b) / 2
 *   overlap_y = |cy_a - cy_b| &lt; (h_a + h_b) / 2
 *   collision = overlap_x AND overlap_y
 * </pre>
 * 其中 (cx, cy) 为中心点坐标，(w, h) 为宽高。此算法要求实现类提供
 * {@link OverlapSensitive#getCx()}, {@link OverlapSensitive#getCy()},
 * {@link OverlapSensitive#getW()}, {@link OverlapSensitive#getH()} 四项几何属性。
 *
 * <h3>性能</h3>
 * <p>时间复杂度 O(1)，适用于教学项目。若实体数量增大，
 * 可替换为空间哈希或四叉树等加速结构，接口无需修改。
 *
 * @see OverlapSensitive
 */
public final class OverlapUtil {

    private OverlapUtil() {}

    public static boolean checkOverlap(OverlapSensitive a, OverlapSensitive b) {
        int dx = Math.abs(a.getCx() - b.getCx());
        int dy = Math.abs(a.getCy() - b.getCy());
        return (dx < (a.getW() + b.getW()) / 2) && (dy < (a.getH() + b.getH()) / 2);
    }
}
