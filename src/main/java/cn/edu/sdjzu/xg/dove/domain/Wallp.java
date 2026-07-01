package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.logging.Logger;

/**
 * 可破坏墙 —— 有生命值的障碍物，可被子弹或碰撞攻击摧毁，摧毁后不再阻挡移动。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   CanBeDrawn          ← 绘制（墙图片 + 血条）
 *   CanBeAttacked       ← 被攻击（中立阵营 isNeutral=true）
 *       └ OverlapSensitive ← 碰撞几何体
 * </pre>
 *
 * <h3>与 Wall 的对比</h3>
 * <table border="1">
 *   <tr><th></th><th>Wallp</th><th>Wall</th></tr>
 *   <tr><td>生命值</td><td>有（可被摧毁）</td><td>无（永久存在）</td></tr>
 *   <tr><td>isAttackable</td><td>true</td><td>false</td></tr>
 *   <tr><td>isNeutral</td><td>true</td><td>N/A</td></tr>
 *   <tr><td>用途</td><td>防御工事（可被攻破）</td><td>边界墙/永久掩体</td></tr>
 * </table>
 *
 * <h3>游戏定位</h3>
 * <p>Wallp 常用于守护核心周围，形成可被攻破的防线。敌方需要摧毁 Wallp 才能接近核心，
 * 但 Wallp 也会阻挡玩家移动，需要绕行或承受时间损失。
 * 死亡后通过 {@link Helper#removeFromAll} 从绘制、碰撞、攻击三个集合注销。
 *
 * @see Wall
 * @see CoreTarget
 */
public class Wallp implements CanBeDrawn, CanBeAttacked {

    private static final Logger LOG = Commons.getLogger(Wallp.class);

    private final Collection<Collection<?>> whereIAmIn = new ArrayList<>();
    {
        Helper.addTo(whereIAmIn, this,
                GameEntries.drawingPanelItems,
                GameEntries.overlapItems,
                GameEntries.attackableItems);
    }

    private final int x, y, w, h;
    private int health;
    private final int maxHealth;
    private final Image img = ImgHelper.getImage("img/墙（可破坏）.png");

    public Wallp(int x, int y, int w, int h, int health) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        this.health = health; this.maxHealth = health;
    }

    @Override
    public boolean onAttacked(CanAttack attacker) {
        health -= attacker.getAttackDamage();
        LOG.info("可破坏墙受到 " + attacker.getAttackDamage() + " 伤害，剩余 " + health);
        if (health <= 0) {
            Helper.removeFromAll(whereIAmIn, this);
            return false;
        }
        return true;
    }

    @Override public boolean isNeutral() { return true; }
    @Override public boolean isAttackable() { return true; }

    @Override
    public void drawMyself(Graphics g) {
        if (health <= 0) return;
        if (img != null) {
            g.drawImage(img, x, y, w, h, null);
        } else {
            drawFallback(g, getClass().getSimpleName(), Color.GRAY,
                    "HP:" + health + "/" + maxHealth);
        }
        // 血条
        int barX = x + 2, barY = y + 2, barW = w - 4, barH = 5;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(barX, barY, barW, barH);
        float ratio = Math.max(0, (float) health / maxHealth);
        Color c = ratio > 0.6f ? Color.GREEN : (ratio > 0.3f ? Color.YELLOW : Color.RED);
        g.setColor(c);
        g.fillRect(barX, barY, (int)(barW * ratio), barH);
        g.setColor(Color.BLACK);
        g.drawRect(barX, barY, barW, barH);
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getW() { return w; }
    @Override public int getH() { return h; }
    @Override public int getCx() { return x + w / 2; }
    @Override public int getCy() { return y + h / 2; }
}
