package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.logging.Logger;

/**
 * 不可破坏墙 —— 永久障碍物，仅阻挡移动，不可被攻击或摧毁。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   CanBeDrawn          ← 绘制（纯色矩形 + 黑色边框）
 *   OverlapSensitive    ← 碰撞几何体（仅阻挡移动，isAttackable=false）
 * </pre>
 *
 * <h3>设计哲学</h3>
 * <p>Wall 只实现两个最小接口，不实现 CanBeAttacked（不可被攻击）
 * 和 CanOfferStrength（不提供生命值）。这体现了接口组合的灵活性：
 * 实体的行为完全由实现的接口决定，而非继承体系。
 *
 * <h3>用途</h3>
 * <ul>
 *   <li>画布四周边界（防止坦克/子弹越界）</li>
 *   <li>永久掩体（提供战术遮挡）</li>
 *   <li>核心保护墙顶部（配合 Wallp 构成防御工事）</li>
 * </ul>
 *
 * @see Wallp
 * @see Tree
 */
public class Wall implements CanBeDrawn, OverlapSensitive {

    private static final Logger LOG = Commons.getLogger(Wall.class);

    private final Collection<Collection<?>> whereIAmIn = new ArrayList<>();
    {
        Helper.addTo(whereIAmIn, this, GameEntries.drawingPanelItems, GameEntries.overlapItems);
    }

    private int x, y, w, h;
    private Color color;

    public Wall(int x, int y, int w, int h, Color color) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        this.color = color;
    }

    @Override
    public void drawMyself(Graphics g) {
        g.setColor(color);
        g.fillRect(x, y, w, h);
        g.setColor(Color.BLACK);
        g.drawRect(x, y, w, h);
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getW() { return w; }
    @Override public int getH() { return h; }
    @Override public int getCx() { return x + w / 2; }
    @Override public int getCy() { return y + h / 2; }
}
