package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Logger;

/**
 * 玩家坦克 —— 游戏核心实体，实现 5 个接口，承担输入控制、移动碰撞、攻击防御、生命恢复四大职责。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   CanBeDrawn          ← 绘制（旋转图片 + 血条）
 *   CanBeControlled     ← 被控制（键盘驱动移动 + 空格开火）
 *       └ CanBeMoved    ← 6方向移动 + 碰撞回退
 *   CanReceiveStrength  ← 接收补给箱恢复生命
 *   CanAttack           ← 攻击力提供 + 反击承受
 *   CanBeAttacked       ← 被攻击（玩家方阵营）
 *       └ OverlapSensitive ← 碰撞几何体
 * </pre>
 *
 * <h3>方向追踪 + 图像旋转</h3>
 * <p>{@code direction} 字段记录当前朝向（弧度制）：
 * 0=右, π/2=下, π=左, -π/2=上, ±π/4=对角线。
 * 绘制时通过 {@code Graphics2D.rotate} 旋转坦克图片，
 * 开火时根据 direction 计算子弹出生坐标，保证子弹朝坦克朝向发射。
 *
 * <h3>碰撞路由（interact 方法）</h3>
 * <p>每次移动后自动遍历三个交互集合：
 * <ol>
 *   <li>{@code toClaimStrengths} — 遍历道具，碰撞重叠则索取生命值</li>
 *   <li>{@code toAttacks} — 遍历可攻击对象，碰撞重叠则执行攻击</li>
 * </ol>
 * 使用收集-后删模式（Collect-Then-Remove）避免 CopyOnWriteArrayList 迭代器不支持 remove 的问题。
 *
 * <h3>多线程协作</h3>
 * <ul>
 *   <li>子弹：每颗子弹独立线程飞行（{@link Bullet} 实现 Runnable）</li>
 *   <li>冷却：开火后启动 500ms 冷却线程，防止连射</li>
 *   <li>集合安全：CopyOnWriteArrayList 保证子弹线程与 EDT 迭代安全</li>
 *   <li>UI 刷新：SwingUtilities.invokeLater 将 repaint 调度回 EDT</li>
 * </ul>
 *
 * <h3>依赖注入</h3>
 * <p>构造器通过参数注入全局集合引用（drawItems、bulletList、overlaps 等），
 * 而非在内部直接访问 {@link GameEntries} 静态字段。
 * 这使得 PlayerTank 可以在单元测试（{@link InteractionTest}）中使用普通 ArrayList。
 * 唯一的例外是开火时的 UI 刷新，直接引用 {@code GameEntries.drawingPanel}。
 *
 * @see Bullet
 * @see EnemyTank
 * @see GameEntries
 */
public class PlayerTank implements CanBeDrawn, CanBeControlled,
        CanReceiveStrength, CanAttack, CanBeAttacked {

    private static final Logger LOG = Commons.getLogger(PlayerTank.class);

    private static final int STEP = 5;

    private int x, y, w, h;
    private int health;
    private int maxHealth;
    private int attackDamage;
    private boolean canFire = true;
    private double direction = 0; // 0=右, π/2=下, π=左, -π/2=上

    private final Collection<Collection<?>> whereIAmIn = new ArrayList<>();
    private final Image img = ImgHelper.getImage("img/坦克1.png");

    // ======================== 交互系统三集合 ========================
    private List<OverlapSensitive> toOverlaps;
    private List<CanOfferStrength> toClaimStrengths;
    private List<CanBeAttacked> toAttacks;
    /** 子弹注册用列表（注入） */
    private List<Bullet> bulletList;
    private Collection<CanBeDrawn> bulletDrawItems;
    /** 全局攻击列表引用——给子弹用 */
    private Collection<CanBeAttacked> globalAttacks;

    // ======================== 构造器（依赖注入） ========================

    public PlayerTank(int x, int y, int w, int h, int health, int attackDamage,
                      Collection<CanBeDrawn> drawItems, List<Bullet> bulletList,
                      List<OverlapSensitive> toOverlaps,
                      List<CanOfferStrength> toClaimStrengths,
                      List<CanBeAttacked> toAttacks) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.health = health;
        this.maxHealth = health;
        this.attackDamage = attackDamage;
        this.toOverlaps = toOverlaps;
        this.toClaimStrengths = toClaimStrengths;
        this.toAttacks = toAttacks;
        this.globalAttacks = toAttacks;
        this.bulletList = bulletList;
        this.bulletDrawItems = drawItems;
        Helper.addTo(whereIAmIn, this, drawItems);
    }

    // ======================== CanBeMoved ========================

    @Override public void moveRight()   { move(STEP, 0, 0); }
    @Override public void moveLeft()    { move(-STEP, 0, Math.PI); }
    @Override public void moveUp()      { move(0, -STEP, -Math.PI / 2); }
    @Override public void moveDown()    { move(0, STEP, Math.PI / 2); }
    @Override public void moveUpRight() { move(STEP, -STEP, -Math.PI / 4); }
    @Override public void moveDownRight(){ move(STEP, STEP, Math.PI / 4); }

    private void move(int dx, int dy, double dir) {
        if (!isAlive()) return;
        direction = dir;
        int px = x, py = y;
        x += dx;
        y += dy;
        interact();
        // 检测阻挡
        for (OverlapSensitive item : toOverlaps) {
            if (item != this && OverlapUtil.checkOverlap(this, item)) {
                x = px; y = py; break;
            }
        }
    }

    /** 移动后与重叠对象交互。CopyOnWriteArrayList 不支持 iterator.remove()，改用收集-后删。 */
    private void interact() {
        java.util.Set<CanOfferStrength> claimed = new java.util.HashSet<>();
        for (CanOfferStrength provider : toClaimStrengths) {
            if (provider.checkOverlapAndOffer(this, this)) {
                claimed.add(provider);
            }
        }
        toClaimStrengths.removeAll(claimed);
        toOverlaps.removeAll(claimed);

        java.util.Set<CanBeAttacked> killed = new java.util.HashSet<>();
        for (CanBeAttacked enemy : toAttacks) {
            if (enemy.checkOverlapWith(this)) {
                if (!enemy.onAttacked(this)) {
                    killed.add(enemy);
                }
            }
        }
        toAttacks.removeAll(killed);
        toOverlaps.removeAll(killed);
    }

    // ======================== CanBeControlled.fire() ========================

    @Override
    public void fire() {
        if (!isAlive() || !canFire) return;
        canFire = false;

        int offset = w / 2 + 5;
        int cx = x + w / 2, cy = y + h / 2;
        int bulletX = cx + (int) Math.round(offset * Math.cos(direction)) - 10;
        int bulletY = cy + (int) Math.round(offset * Math.sin(direction)) - 10;

        Bullet bullet = new Bullet(bulletX, bulletY, 20, 20,
                this.attackDamage, direction, true, 800);
        bullet.setAttackableTargets(globalAttacks);
        bullet.register(bulletList, bulletDrawItems);
        new Thread(bullet, "Bullet-Player-" + System.nanoTime() % 10000).start();

        new Thread(() -> {
            try { Thread.sleep(500); } catch (InterruptedException e) { return; }
            canFire = true;
        }, "Cooldown-Player").start();

        LOG.info("PlayerTank fires! damage=" + attackDamage);
    }

    // ======================== CanBeAttacked ========================

    @Override
    public boolean onAttacked(CanAttack attacker) {
        this.health -= attacker.getAttackDamage();
        LOG.info("PlayerTank 受到 " + attacker.getAttackDamage() + " 伤害，剩余 " + health);
        if (this.health <= 0) {
            LOG.info("PlayerTank 阵亡！游戏失败！");
            Helper.removeFromAll(whereIAmIn, this);
            if (GameEntries.loseCallback != null) GameEntries.loseCallback.run();
            return false;
        }
        return true;
    }

    // ======================== CanReceiveStrength ========================

    @Override
    public void onReceiveStrength(int strength) {
        this.health = Math.min(maxHealth, this.health + strength);
        LOG.info("PlayerTank 恢复 " + strength + " HP → " + health);
    }

    // ======================== CanAttack ========================

    @Override public int getAttackDamage() { return attackDamage; }
    @Override public boolean isFromPlayer() { return true; }

    @Override
    public void onCounterAttacked(int damage) {
        this.health = Math.max(0, this.health - damage);
        LOG.info("PlayerTank 受到 " + damage + " 反击伤害 → health=" + health);
        if (!isAlive()) {
            LOG.info("PlayerTank 阵亡！游戏失败！");
            Helper.removeFromAll(whereIAmIn, this);
            if (GameEntries.loseCallback != null) GameEntries.loseCallback.run();
        }
    }

    @Override public boolean isAlive() { return health > 0; }
    @Override public boolean isPlayerSide() { return true; }
    @Override public boolean isAttackable() { return true; }

    // ======================== 供敌方坦克注册到英雄私有集合 ========================

    public void addToOverlaps(OverlapSensitive item) {
        if (toOverlaps != null && !toOverlaps.contains(item)) toOverlaps.add(item);
    }
    public void addToAttacks(CanBeAttacked item) {
        if (toAttacks != null && !toAttacks.contains(item)) toAttacks.add(item);
    }
    public void addToClaimStrengths(CanOfferStrength item) {
        if (toClaimStrengths != null && !toClaimStrengths.contains(item)) toClaimStrengths.add(item);
    }
    public void removeFromOverlaps(OverlapSensitive item) {
        if (toOverlaps != null) toOverlaps.remove(item);
    }
    public void removeFromAttacks(CanBeAttacked item) {
        if (toAttacks != null) toAttacks.remove(item);
    }

    // ======================== CanBeDrawn ========================

    @Override
    public void drawMyself(Graphics g) {
        if (!isAlive()) return;
        if (img == null) {
            drawFallback(g, getClass().getSimpleName(), Color.BLUE,
                    "HP:" + health + "/" + maxHealth, "ATK:" + attackDamage);
            return;
        }
        Graphics2D g2d = (Graphics2D) g.create();
        int cx = x + w / 2, cy = y + h / 2;
        g2d.rotate(direction, cx, cy);
        g2d.drawImage(img, x, y, w, h, null);
        g2d.dispose();

        // 血条
        drawHealthBar(g);
    }

    private void drawHealthBar(Graphics g) {
        int barX = x + 4, barY = y - 8;
        int barWidth = w - 8, barHeight = 6;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(barX, barY, barWidth, barHeight);
        float ratio = (float) health / maxHealth;
        Color hpColor = ratio > 0.6f ? Color.GREEN : (ratio > 0.3f ? Color.YELLOW : Color.RED);
        g.setColor(hpColor);
        g.fillRect(barX, barY, (int)(barWidth * ratio), barHeight);
        g.setColor(Color.BLACK);
        g.drawRect(barX, barY, barWidth, barHeight);
    }

    // ======================== getters ========================

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getW() { return w; }
    @Override public int getH() { return h; }
    @Override public int getCx() { return x + w / 2; }
    @Override public int getCy() { return y + h / 2; }
    public int getHealth() { return health; }
    public double getDirection() { return direction; }
}
