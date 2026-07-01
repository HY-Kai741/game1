package cn.edu.sdjzu.xg.dove.domain;

import cn.edu.sdjzu.xg.dove.GameEntries;
import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.util.*;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Logger;

/**
 * 子弹 —— 任务类（实现 Runnable），每颗子弹独占一个线程飞行，支持任意方向发射。
 *
 * <h3>接口组合</h3>
 * <pre>
 *   Runnable            ← 多线程飞行（独立线程执行 run() 主循环）
 *   CanBeDrawn          ← 绘制（旋转图片 / 兜底圆形）
 *   OverlapSensitive    ← 碰撞几何体（供命中检测）
 *   CanAttack           ← 攻击力（继承发射者的 attackDamage）
 * </pre>
 *
 * <h3>线程模型</h3>
 * <p>每颗子弹由 {@link PlayerTank#fire()} 或 {@link EnemyTank#fire()} 创建后，
 * 通过 {@code new Thread(bullet).start()} 启动独立飞行线程。
 * run() 主循环：fly() → checkHit() → repaint → sleep(80ms)。
 * 子弹出界或命中目标后，从全局集合注销并退出线程。
 *
 * <h3>阵营判定</h3>
 * <p>{@code fromPlayer} 标记由发射者决定：
 * <ul>
 *   <li>玩家子弹 → 只命中敌方阵营（isPlayerSide=false 且 isNeutral=false）</li>
 *   <li>敌方子弹 → 只命中玩家阵营（isPlayerSide=true）+ 直接检测 PlayerTank</li>
 * </ul>
 * 命中后子弹销毁（alive=false），下次循环退出线程。
 *
 * <h3>依赖注入</h3>
 * <p>子弹的攻击目标列表 ({@code attackableTargets})、注册集合 ({@code bulletList}, {@code bulletDrawItems})
 * 均通过 setter / register 方法注入，而非内部访问 GameEntries 静态字段。
 * 这保证了子弹的测试独立性。
 *
 * @see PlayerTank#fire()
 * @see EnemyTank#fire()
 */
public class Bullet implements Runnable, CanBeDrawn, OverlapSensitive, CanAttack {

    private static final Logger LOG = Commons.getLogger(Bullet.class);
    private static final int STEP = 8;
    private static final int MOVE_INTERVAL_MS = 80;
    private static final Color BULLET_COLOR = new Color(220, 30, 30);

    private int x, y, w, h;
    private final int damage;
    private final double direction; // 飞行方向（弧度）
    private final boolean fromPlayer;
    private final int panelWidth;

    private volatile boolean alive = true;
    private final Collection<Collection<?>> whereIAmIn = new ArrayList<>();
    private Collection<CanBeAttacked> attackableTargets;

    private final Image img = ImgHelper.getImage("img/炮弹.png");

    /** 构造器（无方向，默认向右） */
    public Bullet(int x, int y, int w, int h, int damage, boolean fromPlayer, int panelWidth) {
        this(x, y, w, h, damage, 0, fromPlayer, panelWidth);
    }

    /** 构造器（带方向） */
    public Bullet(int x, int y, int w, int h, int damage, double direction,
                  boolean fromPlayer, int panelWidth) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.damage = damage;
        this.direction = direction;
        this.fromPlayer = fromPlayer;
        this.panelWidth = panelWidth;
    }

    public void setAttackableTargets(Collection<CanBeAttacked> targets) {
        this.attackableTargets = targets;
    }

    @SafeVarargs
    public final void register(Collection<? super Bullet>... targets) {
        Helper.addTo(whereIAmIn, this, targets);
    }

    // ======================== Runnable（多线程飞行） ========================

    @Override
    public void run() {
        LOG.fine("子弹线程启动: " + Thread.currentThread().getName());
        while (alive && !isOffScreen()) {
            fly();
            checkHit();
            SwingUtilities.invokeLater(GameEntries.drawingPanel::repaint);
            if (!alive || isOffScreen()) break;
            try { Thread.sleep(MOVE_INTERVAL_MS); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
        Helper.removeFromAll(whereIAmIn, this);
        SwingUtilities.invokeLater(GameEntries.drawingPanel::repaint);
        LOG.fine("子弹线程退出: " + Thread.currentThread().getName());
    }

    private void fly() {
        int dx = (int) Math.round(STEP * Math.cos(direction));
        int dy = (int) Math.round(STEP * Math.sin(direction));
        x += dx;
        y += dy;
    }

    private void checkHit() {
        if (attackableTargets == null) return;
        for (CanBeAttacked enemy : new ArrayList<>(attackableTargets)) {
            if (!enemy.checkOverlapWith(this)) continue;

            // 阵营过滤
            if (fromPlayer && enemy.isPlayerSide() && !enemy.isNeutral()) continue;
            if (!fromPlayer && !enemy.isPlayerSide() && !enemy.isNeutral()) continue;

            enemy.onAttacked(this);
            alive = false;
            LOG.info("子弹命中 " + enemy.getClass().getSimpleName());
            break;
        }
        if (!fromPlayer && alive) {
            PlayerTank hero = GameEntries.myHero;
            if (hero != null && hero.isAlive()
                    && hero.checkOverlapWith(this)) {
                hero.onAttacked(this);
                alive = false;
            }
        }
    }

    private boolean isOffScreen() {
        return x > panelWidth || x < -w || y < -h || y > 600;
    }

    // ======================== CanBeDrawn ========================

    @Override
    public void drawMyself(Graphics g) {
        if (!alive) return;
        if (img == null) {
            g.setColor(BULLET_COLOR);
            g.fillOval(x, y, w, h);
            return;
        }
        Graphics2D g2d = (Graphics2D) g.create();
        int cx = x + w / 2, cy = y + h / 2;
        g2d.rotate(direction, cx, cy);
        g2d.drawImage(img, x, y, w, h, null);
        g2d.dispose();
    }

    @Override public int getX() { return x; }
    @Override public int getY() { return y; }
    @Override public int getW() { return w; }
    @Override public int getH() { return h; }
    @Override public int getCx() { return x + w / 2; }
    @Override public int getCy() { return y + h / 2; }
    @Override public boolean isFromPlayer() { return fromPlayer; }
    @Override public boolean isAttackable() { return false; }

    // ======================== CanAttack ========================

    @Override public int getAttackDamage() { return damage; }
    @Override public void onCounterAttacked(int damage) {
        alive = false;
        LOG.fine("子弹被反击销毁");
    }
}
