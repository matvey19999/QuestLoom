package dev.veilforge.veilquests;
public class CommonProxy {
    public boolean russian(){return false;}
    public void register() {}
    public void open(QuestSnapshot snapshot) {}
    public String questBookName() {
        String key = "item.veilquests.quest_book.name";
        String name = net.minecraft.util.text.translation.I18n.translateToLocal(key);
        return key.equals(name) ? "Quest Book" : name;
    }
}
