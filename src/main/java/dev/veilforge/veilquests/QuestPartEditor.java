package dev.veilforge.veilquests;
import com.google.gson.Gson;
import net.minecraft.block.Block;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.init.Blocks;
import org.lwjgl.input.Keyboard;
import java.io.IOException;
import java.util.*;

/** Edits all conditions or all rewards of one quest without committing until Apply. */
final class QuestPartEditor extends UiScreen {
    private static final Gson GSON=new Gson();private final EditScreen parent;private final QuestCatalog.Quest quest;private final boolean rewardMode;
    private final List<QuestCatalog.Objective> objectives=new ArrayList<>();private final List<QuestCatalog.Reward> rewards=new ArrayList<>();
    private int selected=0;private GuiTextField target,meta,count;private String error="";
    QuestPartEditor(EditScreen parent,QuestCatalog.Quest quest,boolean rewardMode){this.parent=parent;this.quest=quest;this.rewardMode=rewardMode;for(QuestCatalog.Objective o:quest.objectives)objectives.add(GSON.fromJson(GSON.toJson(o),QuestCatalog.Objective.class));for(QuestCatalog.Reward r:quest.rewards)rewards.add(GSON.fromJson(GSON.toJson(r),QuestCatalog.Reward.class));}
    private int size(){return rewardMode?rewards.size():objectives.size();}
    private QuestCatalog.Objective objective(){return objectives.get(selected);}
    private QuestCatalog.Reward reward(){return rewards.get(selected);}
    @Override public void initGui(){super.initGui();Keyboard.enableRepeatEvents(true);target=new CrispField(this,1,fontRenderer,337,198,294,19);target.setMaxStringLength(100);meta=new CrispField(this,2,fontRenderer,337,251,130,19);meta.setMaxStringLength(5);count=new CrispField(this,3,fontRenderer,490,251,141,19);count.setMaxStringLength(5);populate();}
    private void populate(){if(size()==0){target.setText("");meta.setText("");count.setText("");return;}if(rewardMode){target.setText(reward().stack.item);meta.setText(Integer.toString(reward().stack.meta));count.setText(Integer.toString(reward().count));}else{target.setText(objective().target);meta.setText(Integer.toString(objective().meta));count.setText(Integer.toString(objective().count));}target.setEnabled(!rewardMode);meta.setEnabled(!rewardMode);}
    private boolean sync(){if(size()==0)return true;try{int n=Integer.parseInt(count.getText().trim());if(n<1||n>4096)throw new IllegalArgumentException(l("Count: 1–4096","Количество: 1–4096"));if(rewardMode)reward().count=n;else{QuestCatalog.Objective o=objective();String id=target.getText().trim();int variant=Integer.parseInt(meta.getText().trim());if(variant< -1||variant>32767||!("collect".equals(o.type)?QuestCatalog.validObjective(id):QuestCatalog.validItem(id)))throw new IllegalArgumentException(l("Invalid item/block ID or variant","Некорректный ID или метаданные"));if(!o.target.equals(id)||o.meta!=variant)o.id=newId();o.target=id;o.meta=variant;o.count=n;}error="";return true;}catch(RuntimeException e){error=e.getMessage()==null?l("Invalid values","Некорректные данные"):e.getMessage();return false;}}
    private static String newId(){return "o_"+UUID.randomUUID().toString().replace("-","").substring(0,12);}
    private String type(String t){return "craft".equals(t)?l("Craft at workbench","Создать в верстаке"):"break".equals(t)?l("Break block","Сломать блок"):l("Have item","Иметь предмет");}
    @Override public void drawScreen(int rawX,int rawY,float partial){begin();panel(43,27,634,394,0xF5263540,0xFF698590);title(rewardMode?l("Quest rewards","Награды квеста"):l("Quest objectives","Условия квеста"),63,42,TEXT);txt(rewardMode?l("Items are granted once after completion","Предметы выдаются один раз после выполнения"):l("All conditions must be completed","Необходимо выполнить все условия"),63,58,MUTED);if(rewardMode)button(480,42,170,25,l("+ Loot chest","+ Сундук наград"),true);panel(64,80,252,282,0xFF1F303A,0xFF4F6A78);int visible=Math.min(size(),8);int start=Math.max(0,Math.min(selected-4,size()-visible));
        for(int i=start;i<start+visible;i++){int y=87+(i-start)*33;panel(71,y,238,30,i==selected?0xFF34535B:0xFF293C47,i==selected?TEAL|0xFF000000:0xFF4A6370);if(rewardMode){QuestCatalog.Reward r=rewards.get(i);item(r.stack,77,y+4,22);String name=StackUtil.displayName(StackUtil.resolve(r.stack),r.stack.item);float fit=Math.min(1f,198f/Math.max(1,UiFont.width(name)));UiFont.draw(name,104,y+4,TEXT,false,fit);txt("× "+r.count,104,y+17,MUTED);}else{QuestCatalog.Objective o=objectives.get(i);item(StackUtil.objective(o),77,y+4,22);txt(trim(type(o.type),178),104,y+3,TEXT);txt(trim(o.target+" × "+o.count,179),104,y+17,MUTED);}}
        button(64,369,121,22,l("+ Add","+ Добавить"),true);button(194,369,122,22,l("Remove","Удалить"),false);panel(325,80,326,282,0xFF233640,0xFF516D77);
        if(size()>0){if(!rewardMode){button(337,90,94,23,l("Have","Иметь"),"collect".equals(objective().type));button(437,90,94,23,l("Craft","Скрафтить"),"craft".equals(objective().type));button(537,90,94,23,l("Break","Сломать"),"break".equals(objective().type));txt(type(objective().type),337,122,TEAL);}else txt(l("Item reward","Предметная награда"),337,96,TEAL);panel(337,143,50,45,0xFF21323C,0xFF62828E);if(rewardMode)item(reward().stack,347,150,30);else item(StackUtil.objective(objective()),347,150,30);button(400,151,231,25,l("Choose from item catalogue","Выбрать предмет из каталога"),true);txt(l("Registry ID","Идентификатор"),337,184,MUTED);target.drawTextBox();txt(l("Meta or -1","Мета или -1"),337,237,MUTED);txt(l("Count","Количество"),490,237,MUTED);meta.drawTextBox();count.drawTextBox();if(rewardMode)wrap(StackUtil.displayName(StackUtil.resolve(reward().stack),reward().stack.item),337,286,290,TEXT,5);if(!rewardMode&&"craft".equals(objective().type))wrap(l("Only items actually taken from a 3×3 crafting table count.","Учитываются предметы, полученные из обычного верстака 3×3."),337,286,290,MUTED,3);if(!rewardMode&&"break".equals(objective().type))wrap(l("Choose a block item. Only confirmed block breaks count.","Выберите блок. Учитывается фактическое разрушение блока игроком."),337,286,290,MUTED,3);}else center(l("Add an item reward","Добавьте награду"),328,211,319,MUTED);
        if(!error.isEmpty())txt(trim(error,585),65,397,GOLD);button(390,370,120,23,l("Cancel","Отмена"),false);button(520,370,131,23,l("Apply","Применить"),true);end();}
    private void add(){if(!sync())return;if(rewardMode){if(rewards.size()>=12)return;rewards.add(new QuestCatalog.Reward());}else{if(objectives.size()>=16)return;QuestCatalog.Objective o=new QuestCatalog.Objective();o.id=newId();objectives.add(o);}selected=size()-1;populate();}
    private void remove(){if(size()==0||!rewardMode&&size()==1){error=l("At least one condition is required","Требуется хотя бы одно условие");return;}if(rewardMode)rewards.remove(selected);else objectives.remove(selected);selected=Math.max(0,Math.min(selected,size()-1));populate();}
    private void changeType(String type){if(!sync())return;QuestCatalog.Objective o=objective();if(!o.type.equals(type)){o.type=type;o.id=newId();if(o.target.startsWith("ore:")&&!"collect".equals(type))o.target="minecraft:log";if("break".equals(type))o.meta=-1;populate();}}
    private void pick(){if(!sync())return;mc.displayGuiScreen(new ItemPicker(this,stack->{try{QuestCatalog.StackRef ref=StackUtil.reference(stack);if(rewardMode)reward().stack=ref;else{QuestCatalog.Objective o=objective();if("break".equals(o.type)){Block b=Block.getBlockFromItem(stack.getItem());if(b==null||b==Blocks.AIR||b.getRegistryName()==null)throw new IllegalArgumentException(l("Choose a block","Выберите блок"));o.target=b.getRegistryName().toString();o.meta=-1;}else{o.target=ref.item;o.meta=ref.meta;}o.id=newId();}error="";}catch(IllegalArgumentException e){error=e.getMessage();}}));}
    @Override protected void mouseClicked(int mx,int my,int b)throws IOException{int x=vx(mx),y=vy(my);target.mouseClicked(x,y,b);meta.mouseClicked(x,y,b);count.mouseClicked(x,y,b);if(b!=0)return;
        if(rewardMode&&hit(x,y,480,42,170,25)){
            if(!sync())return;
            if(rewards.size()>=12){error=l("Up to 12 rewards","Не более 12 наград");return;}
            mc.displayGuiScreen(new ChestPicker(this,stack->{
                QuestCatalog.Reward prize=new QuestCatalog.Reward();
                prize.stack=StackUtil.reference(stack);
                rewards.add(prize);
                selected=rewards.size()-1;
            }));
            return;
        }
        if(hit(x,y,64,369,121,22)){add();return;}if(hit(x,y,194,369,122,22)){remove();return;}if(hit(x,y,390,370,120,23)){mc.displayGuiScreen(parent);return;}if(hit(x,y,520,370,131,23)){if(sync()){quest.objectives=objectives;quest.rewards=rewards;mc.displayGuiScreen(parent);}return;}if(hit(x,y,71,87,238,264)){int visible=Math.min(size(),8),start=Math.max(0,Math.min(selected-4,size()-visible)),i=start+(y-87)/33;if(i<size()&&sync()){selected=i;populate();}return;}if(size()==0)return;if(!rewardMode){if(hit(x,y,337,90,94,23))changeType("collect");else if(hit(x,y,437,90,94,23))changeType("craft");else if(hit(x,y,537,90,94,23))changeType("break");}if(hit(x,y,400,151,231,25))pick();}
    @Override protected void keyTyped(char c,int key)throws IOException{if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}if(target.isFocused()&&target.textboxKeyTyped(c,key)||meta.isFocused()&&meta.textboxKeyTyped(c,key)||count.isFocused()&&count.textboxKeyTyped(c,key))return;super.keyTyped(c,key);}
    @Override public void updateScreen(){target.updateCursorCounter();meta.updateCursorCounter();count.updateCursorCounter();}
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);super.onGuiClosed();}
}
