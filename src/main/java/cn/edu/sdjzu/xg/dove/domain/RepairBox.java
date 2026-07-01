package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.logging.Logger;

/**
 * 补给箱 —— 双重功能实体：玩家碰撞可恢复生命值，也可被子弹/敌人摧毁。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   CanBeDrawn          ← 绘制（箱子图片 + 恢复量标注）
 *   CanOfferStrength    ← 提供生命值（继承 OverlapSensitive）
 *       └ OverlapSensitive ← 碰撞几何体
 *   CanBeAttacked       ← 被攻击（中立阵营 isNeutral=true）
 *       └ OverlapSensitive ← 碰撞几何体
 * </pre>
 *
 * <h3>双重交互逻辑</h3>
 * <p>补给箱同时存在于两个交互集合中：
 * <ul>
 *   <li>{@code strengthItems} — 玩家移动后遍历此集合，碰撞重叠则触发 {@link #onClaimedStrength}，
 *       调用 {@link CanReceiveStrength#onReceiveStrength} 恢复玩家生命值</li>
 *   <li>{@code attackableItems} — 子弹飞行时遍历此集合，碰撞重叠则触发 {@link #onAttacked}，
 *       补给箱被击毁（consumed=true）</li>
 * </ul>
 * 无论被索取还是被击毁，补给箱都会标记 consumed 并从全局集合注销。
 *
 * <h3>中立阵营</h3>
 * <p>{@code isNeutral=true} 意味着任何攻击者（玩家/敌方）都可以攻击补给箱。
 * 这为游戏增加了战术深度：敌方可能故意摧毁补给箱来阻止玩家恢复。
 *
 * @see CanOfferStrength
 * @see CanReceiveStrength
 * @see PlayerTank
 */
public class RepairBox implements CanBeDrawn, CanOfferStrength, CanBeAttacked {

    private static final Logger LOG = Commons.getLogger(RepairBox.class);

    private final Image img = ImgHelper.getImage("img/箱子.png");
    private final Collection<Collection<?>> whereIAmIn = new ArrayList<>();
    {
        Helper.addTo(whereIAmIn, this,
                GameEntries.drawingPanelItems,
                GameEntries.overlapItems,
                GameEntries.strengthItems,
                GameEntries.attackableItems);
    }

    private int x, y, w, h;
    private int strength;
    private boolean consumed = false;

    public RepairBox(int x, int y, int w, int h, int strength) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        this.strength = strength;
    }

    @Override
    public void onClaimedStrength(CanReceiveStrength receiver) {
        if (consumed) return;
        consumed = true;
        receiver.onReceiveStrength(strength);
        Helper.removeFromAll(whereIAmIn, this);
    }

    @Override
    public boolean onAttacked(CanAttack attacker) {
        if (consumed) return false;
        consumed = true;
        LOG.info("RepairBox 被击毁");
        Helper.removeFromAll(whereIAmIn, this);
        return false;
    }

    @Override
    public void drawMyself(Graphics g) {
        if (consumed) return;
        if (img != null) {
            g.drawImage(img, x, y, w, h, null);
        } else {
            drawFallback(g, getClass().getSimpleName(), Color.ORANGE);
        }
        g.setColor(Color.RED);
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        g.drawString("+" + strength, x + 5, y + 12);
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getW() { return w; }
    @Override public int getH() { return h; }
    @Override public int getCx() { return x + w / 2; }
    @Override public int getCy() { return y + h / 2; }
    @Override public boolean isNeutral() { return true; }
}
