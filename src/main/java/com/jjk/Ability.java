package com.jjk;

public enum Ability {
    // Сукуна
    DISMANTLE("Рассечение", 15, 20),
    CLEAVE("Разрез", 30, 60),
    FUGA("Открытие: Огненная стрела", 60, 200),
    // Годжо
    BLUE("Синий", 20, 60),
    RED("Красный", 30, 80),
    PURPLE("Пурпурный", 70, 300),
    INFINITY("Бесконечность", 40, 300),
    // Мегуми
    DOGS("Божественные псы", 40, 400),
    NUE("Нуэ", 25, 120),
    SHADOW("Теневые путы", 20, 100),
    // Инумаки
    STOP("Замри!", 25, 100),
    EXPLODE("Взорвись!", 30, 100),
    GETLOST("Прочь!", 20, 80),
    // Тодо
    BOOGIE("Буги-вуги", 15, 40),
    BLACKFLASH("Чёрная вспышка", 35, 100),
    // Нанами
    RATIO("Соотношение 7:3", 20, 60),
    OVERTIME("Сверхурочная работа", 40, 400);

    public final String title;
    public final float cost;      // стоимость в проклятой энергии
    public final int cooldown;    // перезарядка в тиках (20 тиков = 1 сек)

    Ability(String title, float cost, int cooldown) {
        this.title = title;
        this.cost = cost;
        this.cooldown = cooldown;
    }
}
