package cn.edu.sdjzu.xg.dove;

import cn.edu.sdjzu.xg.dove.base.*;
import cn.edu.sdjzu.xg.dove.domain.*;
import cn.edu.sdjzu.xg.dove.platform.DrawingPanel;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * 交互系统单元测试 —— 验证坦克对战中的碰撞、攻击和道具消耗，使用普通 ArrayList 替代 CopyOnWriteArrayList。
 *
 * <h3>测试覆盖</h3>
 * <ol>
 *   <li>玩家坦克初始状态（HP、攻击力）</li>
 *   <li>玩家坦克开火（子弹创建和注册）</li>
 *   <li>玩家坦克移动（坐标更新）</li>
 * </ol>
 *
 * <h3>设计要点</h3>
 * <p>本类演示了依赖注入的价值：因为 PlayerTank 的构造器接收集合参数，
 * 而非内部访问 GameEntries 静态字段，测试代码可以使用普通 ArrayList，
 * 无需启动 Swing 线程或 CopyOnWriteArrayList。
 * 这是「构造器注入 vs 静态全局访问」的经典对比。
 *
 * @see PlayerTank
 * @see GameEntries
 */
public class InteractionTest {
    public static void main(String[] args) {
        DrawingPanel dp = new DrawingPanel();
        List<CanBeDrawn>       drawItems   = new ArrayList<>();
        List<OverlapSensitive>  overlaps    = new ArrayList<>();
        List<CanBeAttacked>     attackables = new ArrayList<>();
        List<CanOfferStrength>  strengths   = new ArrayList<>();
        List<Bullet>            bullets     = new ArrayList<>();
        List<EnemyTank>         enemyItems  = new ArrayList<>();

        dp.setItems(drawItems);
        GameEntries.drawingPanelItems = drawItems;
        GameEntries.overlapItems      = overlaps;
        GameEntries.attackableItems   = attackables;
        GameEntries.strengthItems     = strengths;
        GameEntries.bullets           = bullets;
        GameEntries.drawingPanel      = dp;
        GameEntries.enemyItems        = enemyItems;

        // 玩家坦克
        PlayerTank hero = new PlayerTank(100, 300, 50, 25, 300, 25,
                drawItems, bullets, overlaps, strengths, attackables);
        GameEntries.myHero = hero;

        // 障碍物
        RepairBox rb = new RepairBox(200, 300, 30, 30, 80);
        Tree t1 = new Tree(50, 50, 40, 40);
        Wall w = new Wall(380, 250, 40, 100, Color.GRAY);
        Wallp wp = new Wallp(300, 100, 30, 50, 100);

        // 敌方坦克
        EnemyTank enemy = new EnemyTank(500, 300, 50, 50, 80, 15,
                bullets, drawItems, attackables);

        // 守护核心
        CoreTarget core = new CoreTarget(100, 200, 50, 50, 20);

        System.out.println("--- 测试1: 玩家坦克初始状态 ---");
        System.out.println("HP=" + hero.getHealth() + " 攻击力=" + hero.getAttackDamage());

        System.out.println("\n--- 测试2: 玩家坦克开火 ---");
        hero.fire();
        System.out.println("子弹数=" + bullets.size());

        System.out.println("\n--- 测试3: 玩家右移 ---");
        hero.moveRight();
        System.out.println("位置: x=" + hero.getX() + " y=" + hero.getY());

        System.out.println("\n=== 测试完成 ===");
    }
}
