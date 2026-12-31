package dev.veilforge.veilquests;

import com.google.gson.Gson;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import java.io.IOException;
import java.util.*;

final class EditScreen extends UiScreen {
    private static final Gson GSON=new Gson();
    private final QuestScreen parent;
    private final boolean isBranch,creating;
    private final QuestCatalog.Branch branch;
    private final QuestCatalog.Quest quest;
    private final Map<String,Field> fields=new LinkedHashMap<>();
    private final Set<String> automaticTranslations=new HashSet<>();
    private QuestCatalog.StackRef icon;
    private String[] dependencies;
    private String translationNotice="",error="";
    private boolean confirmDelete,saving;
    private int saveTicks;

    private static final class Field {
        final GuiTextField input; final String label; final int x,y;
        Field(GuiTextField input,String label,int x,int y){this.input=input;this.label=label;this.x=x;this.y=y;}
    }

    private EditScreen(QuestScreen parent,QuestCatalog.Branch branch,QuestCatalog.Quest quest,boolean isBranch,boolean creating){
        this.parent=parent;this.branch=branch;this.quest=quest;this.isBranch=isBranch;this.creating=creating;
        icon=isBranch?branch.icon:quest.displayIcon(); dependencies=isBranch?new String[0]:quest.requires.clone();
    }
    static EditScreen branch(QuestScreen parent,QuestCatalog.Branch source){
        boolean creating=source==null;QuestCatalog.Branch b=creating?new QuestCatalog.Branch():GSON.fromJson(GSON.toJson(source),QuestCatalog.Branch.class);
        if(creating){b.id=EditorIds.branch();b.title=b.titleRu="";QuestSnapshot.BranchInfo current=parent.snapshot.branches.stream().filter(info->info.branch.id.equals(parent.snapshot.branch)).findFirst().orElse(null);if(current!=null){b.group=current.branch.group;b.groupName=current.branch.groupName;b.groupNameRu=current.branch.groupNameRu;}}
        return new EditScreen(parent,b,null,true,creating);
    }
    static EditScreen quest(QuestScreen parent,QuestCatalog.Quest source){
        boolean creating=source==null;QuestCatalog.Quest q=creating?new QuestCatalog.Quest():GSON.fromJson(GSON.toJson(source),QuestCatalog.Quest.class);
        if(creating){q.id=EditorIds.quest();q.branch=parent.snapshot.branch;q.title=q.titleRu="";q.description=q.descriptionRu="";q.item="minecraft:log";q.objectives.add(new QuestCatalog.Objective());QuestLayout.Position position=parent.newQuestPosition();q.x=position.x;q.y=position.y;}
        return new EditScreen(parent,null,q,false,creating);
    }
    private void field(String key,String label,int x,int y,int w,int max,String value,boolean editable){
        Field old=fields.get(key);GuiTextField f=new CrispField(this,fields.size()+1,fontRenderer,x,y,w,18);f.setMaxStringLength(max);f.setText(old==null?(value==null?"":value):old.input.getText());f.setEnabled(editable);fields.put(key,new Field(f,label,x,y));
    }
    @Override public void initGui(){
        super.initGui();Keyboard.enableRepeatEvents(true);
        if(isBranch){
            field("id",l("ID (automatic)","ID (авто)"),64,83,275,40,branch.id,false);
            field("group",l("Group ID","ID группы"),375,83,275,40,branch.group,true);
            field("title","Name (EN)",64,129,275,64,branch.title,true);field("titleRu","Название (RU)",375,129,275,64,branch.titleRu,true);
            field("groupName","Group (EN)",64,175,275,48,branch.groupName,true);field("groupNameRu","Группа (RU)",375,175,275,48,branch.groupNameRu,true);
        }else{
            field("id",l("ID (automatic)","ID (авто)"),64,79,275,40,quest.id,false);field("branch",l("Branch ID","ID ветки"),375,79,275,40,quest.branch,true);
            field("title","Name (EN)",64,120,275,64,quest.title,true);field("titleRu","Название (RU)",375,120,275,64,quest.titleRu,true);
            field("description",l("Description (EN, optional)","Описание (EN, необязательно)"),64,161,586,240,quest.description,true);
            field("descriptionRu",l("Description (RU, optional)","Описание (RU, необязательно)"),64,202,586,240,quest.descriptionRu,true);
        }
    }
    @Override public void updateScreen(){
        for(Field f:fields.values())f.input.updateCursorCounter();
        if(saving&&++saveTicks>200){saving=false;error=l("No response from server. Reopen the editor to verify the result.","Нет ответа сервера. Откройте редактор повторно для проверки результата.");}
    }
    @Override public void drawScreen(int mx,int my,float partial){
        begin();panel(43,17,634,407,0xF5263540,0xFF698590);title(isBranch?l("Branch editor","Редактор ветки"):l("Quest editor","Редактор квеста"),63,29,TEXT);txt(creating?l("New record","Новая запись"):l("Edit existing record","Изменение записи"),63,47,MUTED);
        for(Field f:fields.values()){txt(f.label,f.x,f.y-12,MUTED);f.input.drawTextBox();}
        if(isBranch){panel(64,222,586,110,0xFF23333E,0xFF4F6A78);item(icon,76,237,53);txt(l("Section icon","Иконка раздела"),146,238,TEXT);txt(trim(icon.item,300),146,255,MUTED);button(146,278,170,22,l("Choose item","Выбрать предмет"),true);}
        else{
            button(64,239,280,26,l("Objectives","Условия")+" ("+quest.objectives.size()+")",true);button(375,239,275,26,l("Rewards","Награды")+" ("+quest.rewards.size()+")",true);
            txt(l("Prerequisites","Зависимости"),64,272,MUTED);button(64,284,586,23,l("Choose prerequisite quests","Выбрать квесты по иконкам")+" ("+dependencies.length+" / 12)",true);
            panel(64,317,280,38,0xFF23333E,0xFF4F6A78);wrap(l("Move the quest by dragging its card in the tree.","Положение задания меняется перетаскиванием карточки на дереве."),73,324,262,MUTED,2);
            panel(375,317,275,38,0xFF23333E,0xFF4F6A78);item(icon,382,322,27);button(415,325,225,22,l("Choose quest icon","Выбрать иконку квеста"),true);
        }
        if(!error.isEmpty())wrap(error,65,363,585,GOLD,2);
        else small(trim(translationNotice.isEmpty()?l("Local dictionary · Ctrl+T translates the focused field","Словарь RU/EN · Ctrl+T переводит выбранное поле"):translationNotice,585),65,367,MUTED);
        if(!creating)button(64,388,150,24,confirmDelete?l("Confirm deletion","Подтвердить удаление"):l("Delete","Удалить"),confirmDelete);
        button(389,388,120,24,l("Cancel","Отмена"),false);button(520,388,130,24,saving?l("Saving...","Сохранение..."):l("Save","Сохранить"),!saving);end();
    }
    private void translateField(String key,boolean force){
        String base=key.endsWith("Ru")?key.substring(0,key.length()-2):key;
        if(!Arrays.asList("title","description","groupName").contains(base))return;
        boolean fromRussian=key.endsWith("Ru");String other=fromRussian?base:base+"Ru";
        Field source=fields.get(key),target=fields.get(other);if(source==null||target==null)return;
        if(!force&&!target.input.getText().isEmpty()&&!automaticTranslations.contains(other))return;
        LocalQuestDictionary.Result result=QuestLocalization.dictionary().translate(source.input.getText(),fromRussian);
        target.input.setText(result.text);automaticTranslations.add(other);
        translationNotice=result.complete?l("Dictionary translation · editable","Перевод по словарю · можно править"):l("Partial dictionary translation · review the text","Частичный перевод по словарю · проверьте текст");
    }
    private String value(String id){return fields.get(id).input.getText().trim();}
    private void completeTranslation(String field){
        if(value(field).isEmpty()&&!value(field+"Ru").isEmpty())translateField(field+"Ru",false);
        else if(value(field+"Ru").isEmpty()&&!value(field).isEmpty())translateField(field,false);
    }
    private void save(){
        try{
            completeTranslation("title");if(isBranch)completeTranslation("groupName");else completeTranslation("description");
            CatalogStore.Edit edit=new CatalogStore.Edit();edit.revision=parent.snapshot.revision;String target;
            if(isBranch){branch.id=value("id");branch.group=value("group");branch.title=value("title");branch.titleRu=value("titleRu");branch.groupName=value("groupName");branch.groupNameRu=value("groupNameRu");branch.icon=icon;QuestCatalog.validateBranch(branch);edit.action=creating?"branch_add":"branch_edit";edit.branch=branch;target=branch.id;}
            else{quest.id=value("id");quest.branch=value("branch");quest.title=value("title");quest.titleRu=value("titleRu");quest.description=value("description");quest.descriptionRu=value("descriptionRu");quest.requires=dependencies.clone();quest.icon=icon;QuestCatalog.validateQuest(quest);edit.action=creating?"quest_add":"quest_edit";edit.quest=quest;target=quest.branch;}
            error="";saving=true;saveTicks=0;QuestNetwork.edit(target,edit);
        }catch(RuntimeException e){error=EditorMessages.display(e.getMessage(),ru());saving=false;}
    }
    void accept(QuestSnapshot snapshot){
        if(!saving||!snapshot.editorResponse||snapshot.message.isEmpty())return;
        saving=false;
        if("Saved".equals(snapshot.message)){parent.accept(snapshot);if(!isBranch){if(creating)parent.focusQuest(quest.id);else parent.selectDetail(quest.id);}mc.displayGuiScreen(parent);}
        else{parent.accept(snapshot);error=EditorMessages.display(snapshot.message,ru());}
    }
    void setDependencies(Collection<String> ids){dependencies=ids.toArray(new String[0]);error="";}
    private void pickDependencies(){mc.displayGuiScreen(new DependencyPicker(this,parent.snapshot,quest.id,Arrays.asList(dependencies)));}
    private void remove(){if(!confirmDelete){confirmDelete=true;return;}CatalogStore.Edit edit=new CatalogStore.Edit();edit.revision=parent.snapshot.revision;edit.action=isBranch?"branch_delete":"quest_delete";edit.id=isBranch?branch.id:quest.id;parent.submit(edit,parent.snapshot.branch);}
    private void pick(){mc.displayGuiScreen(new ItemPicker(this,stack->{try{icon=StackUtil.reference(stack);error="";}catch(IllegalArgumentException ex){error=EditorMessages.display(ex.getMessage(),ru());}}));}
    @Override protected void mouseClicked(int mx,int my,int button)throws IOException{
        if(saving)return;int x=vx(mx),y=vy(my);for(Field f:fields.values())f.input.mouseClicked(x,y,button);if(button!=0)return;
        if(hit(x,y,520,388,130,24)){save();return;}if(hit(x,y,389,388,120,24)){mc.displayGuiScreen(parent);return;}if(!creating&&hit(x,y,64,388,150,24)){remove();return;}
        if((!isBranch&&hit(x,y,415,325,225,22))||(isBranch&&hit(x,y,146,278,170,22))){pick();return;}
        if(!isBranch&&hit(x,y,64,284,586,23)){pickDependencies();return;}
        if(!isBranch&&hit(x,y,64,239,280,26)){mc.displayGuiScreen(new QuestPartEditor(this,quest,false));return;}
        if(!isBranch&&hit(x,y,375,239,275,26))mc.displayGuiScreen(new QuestPartEditor(this,quest,true));
    }
    @Override protected void keyTyped(char c,int key)throws IOException{
        if(saving)return;if(key==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(parent);return;}
        for(Map.Entry<String,Field> entry:fields.entrySet()){
            GuiTextField input=entry.getValue().input;if(!input.isFocused())continue;
            if(isCtrlKeyDown()&&key==Keyboard.KEY_T){translateField(entry.getKey(),true);return;}
            String previous=input.getText();if(input.textboxKeyTyped(c,key)){if(!previous.equals(input.getText())){error="";automaticTranslations.remove(entry.getKey());translateField(entry.getKey(),false);}return;}
        }super.keyTyped(c,key);
    }
    @Override public void onGuiClosed(){Keyboard.enableRepeatEvents(false);super.onGuiClosed();}
}
