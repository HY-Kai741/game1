package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.logging.Logger;

/**
 * 树 —— 纯视觉障碍物，阻挡移动但不参与攻击/道具交互。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   CanBeDrawn          ← 绘制（树图片 / 兜底绿色矩形）
 *   OverlapSensitive    ← 碰撞几何体（仅阻挡移动，isAttackable=false）
 * </pre>
 *
 * <h3>与 Wall 的对比</h3>
 * <p>Tree 和 Wall 的接口组合完全相同，区别仅在视觉效果：
 * Tree 用自然图片渲染，Wall 用纯色矩形渲染。
 * 在游戏逻辑中两者等价——都只阻挡移动，不可被摧毁。
 * 如果未来需要「可被燃烧摧毁的树」，只需让 Tree 额外实现 CanBeAttacked 即可。
 *
 * @see Wall
 * @see Wallp
 */
public class Tree implements CanBeDrawn, OverlapSensitive {

    private static final Logger LOG = Commons.getLogger(Tree.class);

    private final Collection<Collection<?>> whereIAmIn = new ArrayList<>();
    {
        Helper.addTo(whereIAmIn, this, GameEntries.drawingPanelItems, GameEntries.overlapItems);
    }

    private int x, y, w, h;
    private final Image img = ImgHelper.getImage("img/tree.png");

    public Tree(int x, int y, int w, int h) {
        this.x = x; this.y = y; this.w = w; this.h = h;
    }

    @Override
    public void drawMyself(Graphics g) {
        if (img != null) {
            g.drawImage(img, x, y, w, h, null);
        } else {
            drawFallback(g, getClass().getSimpleName(), new Color(0, 100, 0), "Tree");
        }
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getW() { return w; }
    @Override public int getH() { return h; }
    @Override public int getCx() { return x + w / 2; }
    @Override public int getCy() { return y + h / 2; }
}
