package moxvisual;

public class Module {
    public final String id;
    public final String name;
    public final String desc;
    public boolean enabled;
    public float anim; // 0..1 для анимации переключателя

    public Module(String id, String name, String desc, boolean enabled) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.enabled = enabled;
        this.anim = enabled ? 1f : 0f;
    }
}
