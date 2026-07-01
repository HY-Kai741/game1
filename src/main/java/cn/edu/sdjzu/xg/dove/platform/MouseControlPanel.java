package cn.edu.sdjzu.xg.dove.platform;

import cn.edu.sdjzu.xg.dove.base.CanBeControlled;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 鼠标控制面板 —— 通过 6 个方向按钮控制目标移动，是 {@link ControlPanel} 的备选实现。
 *
 * <h3>设计定位</h3>
 * <p>本类与 {@link KeyboardControlPanel} 并列，提供鼠标驱动的控制方式。
 * 主要用于演示抽象基类 + 多子类实现的面向对象设计模式。
 * 当前游戏默认使用键盘控制面板。
 *
 * <h3>按钮布局</h3>
 * <p>6 个方向按钮（右移、左移、下移、上移、右上移、右下移），
 * 每个按钮点击后调用 {@link CanBeControlled} 对应的移动方法并刷新画面。
 * 不支持开火功能（键盘面板的空格键专属）。
 *
 * <h3>函数式接口</h3>
 * <p>内部定义 {@code MoveAction} 函数式接口，将按钮创建逻辑抽取为
 * {@link #addButton(String, MoveAction)} 通用方法，避免 6 次重复代码。
 *
 * @see ControlPanel
 * @see KeyboardControlPanel
 */
public final class MouseControlPanel extends ControlPanel {

    public MouseControlPanel(CanBeControlled target) {
        super(target);
        addButtons();
    }

    private void addButtons() {
        addButton("右移",   t -> t.moveRight());
        addButton("左移",   t -> t.moveLeft());
        addButton("下移",   t -> t.moveDown());
        addButton("上移",   t -> t.moveUp());
        addButton("右上移", t -> t.moveUpRight());
        addButton("右下移", t -> t.moveDownRight());
    }

    @FunctionalInterface
    private interface MoveAction { void move(CanBeControlled t); }

    private void addButton(String label, MoveAction action) {
        JButton btn = new JButton(label);
        this.add(btn);
        btn.addActionListener(e -> {
            action.move(target);
            repaintDrawingPanel();
        });
    }
}
