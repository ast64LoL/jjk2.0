package com.jjk;

public enum Technique {
    SUKUNA("sukuna", "Сукуна — Святилище злобы", Ability.DISMANTLE, Ability.CLEAVE, Ability.FUGA),
    GOJO("gojo", "Годжо — Безграничность", Ability.BLUE, Ability.RED, Ability.PURPLE, Ability.INFINITY),
    MEGUMI("megumi", "Мегуми — Десять теней", Ability.DOGS, Ability.NUE, Ability.SHADOW),
    INUMAKI("inumaki", "Инумаки — Проклятая речь", Ability.STOP, Ability.EXPLODE, Ability.GETLOST),
    TODO("todo", "Тодо — Буги-вуги", Ability.BOOGIE, Ability.BLACKFLASH),
    NANAMI("nanami", "Нанами — Соотношение 7:3", Ability.RATIO, Ability.OVERTIME);

    public final String id;
    public final String title;
    public final Ability[] abilities;

    Technique(String id, String title, Ability... abilities) {
        this.id = id;
        this.title = title;
        this.abilities = abilities;
    }

    public static Technique byId(String id) {
        for (Technique t : values()) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }
}
