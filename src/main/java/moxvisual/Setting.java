package moxvisual;

public final class Setting {
    public enum Type { BOOL, INT, TEXT }

    public final Type type;
    public final String id, name;
    public boolean b;
    public int i, min, max, step;
    public String s = "";
    public boolean numeric;

    private Setting(Type type, String id, String name) {
        this.type = type;
        this.id = id;
        this.name = name;
    }

    public static Setting bool(String id, String name, boolean def) {
        Setting s = new Setting(Type.BOOL, id, name);
        s.b = def;
        return s;
    }

    public static Setting integer(String id, String name, int def, int min, int max, int step) {
        Setting s = new Setting(Type.INT, id, name);
        s.i = def;
        s.min = min;
        s.max = max;
        s.step = step;
        return s;
    }

    public static Setting text(String id, String name, String def, boolean numeric) {
        Setting s = new Setting(Type.TEXT, id, name);
        s.s = def;
        s.numeric = numeric;
        return s;
    }
}
