package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

/**
 * 敌方坦克 —— AI 自主移动 + 自动开火，实现 3 个接口（CanBeDrawn, CanBeAttacked, CanAttack）。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   CanBeDrawn          ← 绘制（旋转图片 + 血条 + HP 文字）
 *   CanBeAttacked       ← 被攻击（敌方阵营，拒绝同阵营碰撞伤害）
 *       └ OverlapSensitive ← 碰撞几何体
 *   CanAttack           ← 攻击力 15 + 反击伤害 counterDamage
 * </pre>
 *
 * <h3>自注册机制</h3>
 * <p>通过实例初始化块在构造时自动注册到 4 个全局集合：
 * drawingPanelItems、overlapItems、attackableItems、enemyItems。
 * 同时注册到玩家坦克的私有集合（toOverlaps、toAttacks），
 * 使得玩家坦克移动后能检测到敌方碰撞并触发攻击。
 *
 * <h3>AI 行为</h3>
 * <ul>
 *   <li>每帧有 15% 概率随机变换方向（上/下/左/右）</li>
 *   <li>碰撞到障碍物或其他对象时强制变向</li>
 *   <li>每 10 帧有 40% 概率自动开火，子弹朝当前朝向发射</li>
 *   <li>边界检测防止越界</li>
 * </ul>
 *
 * <h3>碰撞攻击</h3>
 * <p>移动时若碰到其他 OverlapSensitive 对象，先回退到旧位置，
 * 再调用 {@link OverlapSensitive#tryOverlapAttack} 尝试碰撞攻击。
 * 通过 {@link #acceptsAttackFrom} 实现阵营过滤：拒绝同阵营碰撞伤害，
 * 但接受玩家子弹攻击和中立目标碰撞。
 *
 * <h3>死亡清理</h3>
 * <p>被玩家击杀时，{@link ScoreManager#addScore} 加 10 分。
 * 死亡后由 {@link EnemyAITask} 在下一帧调用 {@link #cleanUp()} 
 * 从全局集合注销，并从 enemyItems 列表移除。
 *
 * @see EnemyAITask
 * @see EnemySpawnTask
 * @see PlayerTank
 */
public class EnemyTank implements CanBeDrawn, CanBeAttacked, CanAttack {

    private static final Logger LOG = Commons.getLogger(EnemyTank.class);

    private static final int STEP = 5;
    private static final double DIR_CHANGE_PROB = 0.15;
    private static final int FIRE_COOLDOWN = 10;
    private static final double FIRE_PROB = 0.4;

    private int x, y;
    private final int w, h;
    private int health;
    private final int maxHealth;
    private final int counterDamage;
    private boolean alive = true;
    private double directionAngle = Math.PI; // 默认朝左

    /** 子弹注册用列表 */
    private List<Bullet> bulletList;
    private Collection<CanBeDrawn> bulletDrawItems;
    /** 全局攻击列表 */
    private Collection<CanBeAttacked> attackableTargets;

    private final Collection<Collection<?>> whereIAmIn = new ArrayList<>();
    private final Image img = ImgHelper.getImage("img/坦克2.png");

    // AI move
    private int dx = -1, dy = 0;
    private int fireTicks = 0;
    private final Random random = new Random();


    { // 实例初始化块：创建对象时自动注册到全局集合
        Helper.addTo(whereIAmIn, this,
                GameEntries.drawingPanelItems,
                GameEntries.overlapItems,
                GameEntries.attackableItems);
        if (GameEntries.enemyItems != null) {
            GameEntries.enemyItems.add(this);
        }
    }

    public EnemyTank(int x, int y, int w, int h, int health, int counterDamage,
                     List<Bullet> bulletList, Collection<CanBeDrawn> bulletDrawItems,
                     Collection<CanBeAttacked> attackableTargets) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.health = health;
        this.maxHealth = health;
        this.counterDamage = counterDamage;
        this.bulletList = bulletList;
        this.bulletDrawItems = bulletDrawItems;
        this.attackableTargets = attackableTargets;
        // 也注册到英雄的私有集合
        PlayerTank hero = GameEntries.myHero;
        if (hero != null) {
            hero.addToOverlaps(this);
            hero.addToAttacks(this);
        }
    }

    // ======================== AI 自动移动 ========================

    private void randomDirection() {
        int dir = random.nextInt(4);
        switch (dir) {
            case 0: dx = 1;  dy = 0; directionAngle = 0;  break;
            case 1: dx = -1; dy = 0; directionAngle = Math.PI;  break;
            case 2: dx = 0;  dy = 1; directionAngle = Math.PI / 2;  break;
            case 3: dx = 0;  dy = -1; directionAngle = -Math.PI / 2; break;
        }
    }

    /** 由外部 Timer 每帧调用 */
    public void move() {
        if (!alive) return;

        if (random.nextDouble() < DIR_CHANGE_PROB) randomDirection();

        int oldX = x, oldY = y;
        int newX = x + dx * STEP;
        int newY = y + dy * STEP;

        // 边界检测
        int maxX = 780 - w, maxY = 580 - h;
        newX = Math.max(0, Math.min(newX, maxX));
        newY = Math.max(0, Math.min(newY, maxY));

        x = newX; y = newY;

        // 碰撞检测
        for (OverlapSensitive item : GameEntries.overlapItems) {
            if (item == this) continue;
            if (OverlapUtil.checkOverlap(this, item)) {
                x = oldX; y = oldY;
                Boolean result = item.tryOverlapAttack(this);
                if (result != null) {
                    // 碰撞攻击成功（result=true 存活 / false 死亡）
                }
                randomDirection();
                break;
            }
        }

        // 开火
        if (++fireTicks >= FIRE_COOLDOWN) {
            fireTicks = 0;
            if (random.nextDouble() < FIRE_PROB) fire();
        }
    }

    private void fire() {
        if (!alive) return;
        int offset = w / 2 + 10;
        int cx = x + w / 2, cy = y + h / 2;
        int startX = cx + (int)(offset * Math.cos(directionAngle)) - 10;
        int startY = cy + (int)(offset * Math.sin(directionAngle)) - 10;

        Bullet bullet = new Bullet(startX, startY, 20, 20, 20, directionAngle, false, 800);
        bullet.setAttackableTargets(attackableTargets);
        bullet.register(bulletList, bulletDrawItems);
        new Thread(bullet, "Bullet-Enemy-" + System.nanoTime() % 10000).start();
    }

    public boolean isAlive() { return alive; }

    // ======================== CanBeAttacked ========================

    @Override public boolean isPlayerSide() { return false; }
    @Override public boolean isAttackable() { return true; }

    /**
     * 敌方坦克不接受同阵营碰撞攻击（敌方之间不互相伤害），
     * 但接受玩家子弹攻击（子弹通过 isFromPlayer 判定）。
     * 中立目标（可破坏墙等）可以被任何人攻击。
     */
    @Override
    public boolean acceptsAttackFrom(CanAttack attacker) {
        // 来自玩家的攻击 → 接受
        if (attacker.isFromPlayer()) return true;
        // 中立攻击 → 接受
        if (isNeutral()) return true;
        // 同阵营碰撞攻击 → 拒绝
        return false;
    }

    @Override
    public boolean onAttacked(CanAttack attacker) {
        health -= attacker.getAttackDamage();
        LOG.info("敌方坦克受到 " + attacker.getAttackDamage() + " 伤害，剩余 " + health);
        if (health > 0) {
            attacker.onCounterAttacked(counterDamage);
            return true;
        }
        // 死亡
        if (attacker.isFromPlayer()) ScoreManager.addScore(10);
        alive = false;
        LOG.info("敌方坦克被摧毁");
        return false;
    }

    // ======================== CanAttack ========================

    @Override public int getAttackDamage() { return 15; }

    @Override
    public void onCounterAttacked(int damage) {
        health -= damage;
        if (health <= 0) {
            alive = false;
            Helper.removeFromAll(whereIAmIn, this);
            GameEntries.enemyItems.remove(this);
        }
    }

    /** 由外部 Timer 在迭代器安全上下文中调用 */
    public void cleanUp() {
        if (!alive) {
            Helper.removeFromAll(whereIAmIn, this);
        }
    }

    // ======================== CanBeDrawn ========================

    @Override
    public void drawMyself(Graphics g) {
        if (!alive) return;
        if (img == null) {
            drawFallback(g, getClass().getSimpleName(), Color.RED,
                    "HP:" + health + "/" + maxHealth);
            return;
        }
        Graphics2D g2d = (Graphics2D) g.create();
        int cx = x + w / 2, cy = y + h / 2;
        g2d.rotate(directionAngle, cx, cy);
        g2d.drawImage(img, x, y, w, h, null);
        g2d.dispose();

        // 血条
        int barX = x + 2, barY = y + 2, barW = w - 4, barH = 5;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(barX, barY, barW, barH);
        float ratio = (float) health / maxHealth;
        Color hpColor = ratio > 0.6f ? Color.GREEN : (ratio > 0.3f ? Color.YELLOW : Color.RED);
        g.setColor(hpColor);
        g.fillRect(barX, barY, (int)(barW * ratio), barH);
        g.setColor(Color.BLACK);
        g.drawRect(barX, barY, barW, barH);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g.drawString(health + "/" + maxHealth, barX, barY + barH + 12);
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getW() { return w; }
    @Override public int getH() { return h; }
    @Override public int getCx() { return x + w / 2; }
    @Override public int getCy() { return y + h / 2; }
    public int getHealth() { return health; }
}
