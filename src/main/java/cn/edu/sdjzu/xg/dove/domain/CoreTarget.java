package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.logging.Logger;

/**
 * 守护核心 —— 玩家需保护的目标，被摧毁则游戏立即失败（触发 loseCallback）。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   CanBeDrawn          ← 绘制（核心图片 + 血条）
 *   CanBeAttacked       ← 被攻击（玩家方阵营 isPlayerSide=true）
 *       └ OverlapSensitive ← 碰撞几何体
 * </pre>
 *
 * <h3>游戏定位</h3>
 * <p>CoreTarget 是游戏失败条件之一：若敌方子弹或敌方坦克碰撞摧毁核心，
 * 则触发 {@link GameEntries#loseCallback}，游戏结束。
 * 核心通常被不可破坏墙和可破坏墙围住，形成防御工事。
 *
 * <h3>自注册机制</h3>
 * <p>通过实例初始化块自动注册到 drawingPanelItems、overlapItems、attackableItems。
 * 死亡时通过 {@link Helper#removeFromAll} 从所有集合注销。
 *
 * @see Wallp
 * @see Wall
 * @see GameEntries#loseCallback
 */
public class CoreTarget implements CanBeDrawn, CanBeAttacked {

    private static final Logger LOG = Commons.getLogger(CoreTarget.class);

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
    private final Image img = ImgHelper.getImage("img/核心.png");

    public CoreTarget(int x, int y, int w, int h, int health) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.health = health;
        this.maxHealth = health;
    }

    @Override
    public boolean onAttacked(CanAttack attacker) {
        this.health -= attacker.getAttackDamage();
        LOG.info("核心受到 " + attacker.getAttackDamage() + " 伤害，剩余 " + health);
        if (this.health <= 0) {
            LOG.info("核心被摧毁！游戏失败！");
            Helper.removeFromAll(whereIAmIn, this);
            if (GameEntries.loseCallback != null) {
                GameEntries.loseCallback.run();
            }
            return false;
        }
        return true;
    }

    @Override
    public void drawMyself(Graphics g) {
        if (health <= 0) return;
        if (img != null) {
            g.drawImage(img, x, y, w, h, null);
        } else {
            drawFallback(g, getClass().getSimpleName(), Color.CYAN,
                    "HP:" + health + "/" + maxHealth);
        }
        // 血条
        int barX = x + 2, barY = y - 10;
        int barW = w - 4, barH = 5;
        g.setColor(new Color(0, 0, 0, 180));
        g.fillRect(barX, barY, barW, barH);
        float ratio = Math.max(0, (float) health / maxHealth);
        g.setColor(ratio > 0.6f ? Color.GREEN : (ratio > 0.3f ? Color.YELLOW : Color.RED));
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

    @Override public boolean isPlayerSide() { return true; }
    @Override public boolean isAttackable() { return true; }
    public boolean isAlive() { return health > 0; }
}
