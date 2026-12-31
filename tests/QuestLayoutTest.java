package dev.veilforge.veilquests;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class QuestLayoutTest {
    private static int checked;
    private static void check(boolean value){if(!value)throw new AssertionError("Check "+(checked+1));checked++;}
    private static QuestCatalog.Branch branch(String id){QuestCatalog.Branch b=new QuestCatalog.Branch();b.id=id;b.title=b.titleRu=id;return b;}
    private static QuestCatalog.Quest quest(String id,String branch,int x,int y){QuestCatalog.Quest q=new QuestCatalog.Quest();q.id=id;q.branch=branch;q.title=q.titleRu=id;q.x=x;q.y=y;q.objectives.add(new QuestCatalog.Objective());return q;}
    private static boolean clear(QuestLayout.Position p,Collection<QuestCatalog.Quest> quests){for(QuestCatalog.Quest q:quests)if(Math.abs(p.x-q.x)<QuestLayout.CARD_WIDTH+18&&Math.abs(p.y-q.y)<QuestLayout.CARD_HEIGHT+18)return false;return true;}
    public static void main(String[] args)throws Exception{
        QuestLayout.Position empty=QuestLayout.freePosition(Collections.emptyList(),-247,116);check(empty.x==-247&&empty.y==116);
        QuestCatalog.Quest old=quest("old","one",0,0);QuestLayout.Position adjacent=QuestLayout.freePosition(Collections.singletonList(old),0,0);check(clear(adjacent,Collections.singletonList(old)));
        check(QuestLayout.dragCoordinate(120,100,150,.5f)==220);
        check(QuestLayout.dragCoordinate(-40,100,80,.5f)==-80);
        check(QuestLayout.dragCoordinate(0,0,9,2.5f)==4);
        check(QuestLayout.dragCoordinate(0,0,0,.025f)==0);
        check(QuestLayout.dragCoordinate(32767,0,100,.025f)==32768);
        check(QuestLayout.dragCoordinate(-32767,0,-100,.025f)==-32768);
        List<QuestCatalog.Quest> dense=new ArrayList<>();for(int i=0;i<256;i++)dense.add(quest("q_"+i,"one",32768-(i%16)*100,32768-(i/16)*78));
        QuestLayout.Position corner=QuestLayout.freePosition(dense,32768,32768);check(clear(corner,dense));check(Math.abs(corner.x)<=32768&&Math.abs(corner.y)<=32768);
        QuestCatalog.Document document=new QuestCatalog.Document();document.branches.add(branch("one"));document.branches.add(branch("two"));document.quests.add(old);document.quests.add(quest("other","two",0,0));
        Path folder=Files.createTempDirectory("veilquests-layout-");Path path=folder.resolve("quests.json");CatalogStore store=new CatalogStore(path,new QuestCatalog(document));
        try{
            CatalogStore.Edit add=new CatalogStore.Edit();add.action="quest_add";add.revision=store.revision();add.quest=quest("new_quest","one",0,0);add.quest.requires=new String[]{"old"};store.edit(add);
            QuestCatalog.Quest created=store.catalog().find("new_quest");check(created.x!=0||created.y!=0);check(store.catalog().find("old").x==0&&store.catalog().find("old").y==0);
            CatalogStore.Edit move=new CatalogStore.Edit();move.action="move";move.revision=store.revision();move.id=created.id;move.x=-247;move.y=133;store.edit(move);
            check(store.catalog().find(created.id).x==-247&&store.catalog().find(created.id).y==133);check(Arrays.equals(store.catalog().find(created.id).requires,new String[]{"old"}));
            try(Reader reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)){QuestCatalog saved=QuestCatalog.read(reader);check(saved.find(created.id).x==-247&&saved.find(created.id).y==133);check(saved.find("old").x==0);}
            try{store.edit(move);throw new AssertionError("Stale edit accepted");}catch(IllegalArgumentException ex){check(ex.getMessage().contains("Catalogue changed"));}
            CatalogStore.Edit invalid=new CatalogStore.Edit();invalid.action="move";invalid.revision=store.revision();invalid.id=created.id;invalid.x=40000;invalid.y=0;
            try{store.edit(invalid);throw new AssertionError("Invalid position accepted");}catch(IllegalArgumentException ex){check(store.catalog().find(created.id).x==-247);}
            CatalogStore.Edit change=new CatalogStore.Edit();change.action="quest_edit";change.revision=store.revision();change.quest=quest(created.id,"two",0,0);store.edit(change);
            QuestCatalog.Quest moved=store.catalog().find(created.id);check(moved.x!=0||moved.y!=0);check(store.catalog().find("other").x==0&&store.catalog().find("other").y==0);
        }finally{Files.deleteIfExists(path);Files.deleteIfExists(folder);}
        System.out.println("QUEST LAYOUT PASS "+checked+" checks (free placement, drag scaling, bounds, server persistence and stale edit rejection)");
    }
}
