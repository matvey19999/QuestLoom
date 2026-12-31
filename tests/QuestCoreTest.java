package dev.veilforge.veilquests;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
public final class QuestCoreTest {
    private static int checked;
    private static void check(boolean ok) { if(!ok)throw new AssertionError("Check "+(checked+1));checked++; }
    private static QuestCatalog.Branch branch(String id){QuestCatalog.Branch b=new QuestCatalog.Branch();b.id=id;b.title=b.titleRu=id;return b;}
    private static QuestCatalog.Quest quest(String id,String branch,int count,String...parents){QuestCatalog.Quest q=new QuestCatalog.Quest();q.id=id;q.branch=branch;q.title=q.titleRu=id;q.description=q.descriptionRu=id;q.item="minecraft:log";q.count=count;q.requires=parents;return q;}
    private static QuestCatalog.Document create(){QuestCatalog.Document d=new QuestCatalog.Document();d.branches.add(branch("start"));d.quests.add(quest("tools","start",2,"wood"));d.quests.add(quest("wood","start",4));return d;}
    private static void reject(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException ex){checked++;}}
    private static void edit(CatalogStore store,CatalogStore.Edit e){try{store.edit(e);}catch(IOException ex){throw new AssertionError(ex);}}
    public static void main(String[] args)throws Exception{
        QuestCatalog catalog=new QuestCatalog(create());QuestProgress progress=new QuestProgress();
        check(catalog.ordered().get(0).id.equals("wood"));check(progress.update(catalog,q->q.id.equals("wood")?2:99));check(progress.amount("wood")==2&&!progress.completed("tools"));check(!progress.update(catalog,q->1));check(progress.update(catalog,q->9));check(progress.completed("wood")&&progress.completed("tools"));check(!progress.update(catalog,q->9));check(progress.track("wood")&&!progress.track("wood"));
        QuestProgress restored=new QuestProgress();for(String id:progress.ids())restored.restore(id,progress.amount(id),progress.completed(id));check(restored.completed("wood")&&restored.completed("tools"));check(!restored.update(catalog,q->99));
        QuestCatalog.Document bad=create();bad.quests.get(1).requires=new String[]{"tools"};reject(()->new QuestCatalog(bad));QuestCatalog.Document missing=create();missing.quests.get(0).requires=new String[]{"unknown"};reject(()->new QuestCatalog(missing));
                QuestCatalog.Document multi=new QuestCatalog.Document();multi.branches.add(branch("actions"));QuestCatalog.Quest a=quest("a","actions",1),secondEvent=quest("b","actions",1,"a");
        QuestCatalog.Objective craft=new QuestCatalog.Objective();craft.id="main";craft.type="craft";craft.target="minecraft:stick";craft.count=2;QuestCatalog.Objective mined=new QuestCatalog.Objective();mined.id="mine";mined.type="break";mined.target="minecraft:stone";mined.count=1;a.objectives=Arrays.asList(craft,mined);QuestCatalog.Objective next=new QuestCatalog.Objective();next.id="main";next.type="break";next.target="minecraft:stone";secondEvent.objectives=Collections.singletonList(next);multi.quests.add(a);multi.quests.add(secondEvent);QuestCatalog mixed=new QuestCatalog(multi);QuestProgress events=new QuestProgress();
        check(!events.observe(mixed,(q,o)->99));check(events.event(mixed,"craft","minecraft:stick",0,2));check(!events.completed("a"));check(!events.event(mixed,"break","minecraft:dirt",0,1));check(events.event(mixed,"break","minecraft:stone",0,1)&&events.completed("a")&&!events.completed("b"));check(events.event(mixed,"break","minecraft:stone",0,1)&&events.completed("b"));check(!events.event(mixed,"break","minecraft:stone",0,1));
        QuestProgress recovered=new QuestProgress();for(String id:events.ids())recovered.restore(id,events.amount(id),events.completed(id));check(recovered.completed("a")&&recovered.amount("a","mine")==1&&recovered.completed("b"));
        Path folder=Files.createTempDirectory("veilquests-core-");Path path=folder.resolve("quests.json");CatalogStore store=new CatalogStore(path,catalog);
        CatalogStore.Edit move=new CatalogStore.Edit();move.revision=1;move.action="move";move.id="wood";move.x=-817;move.y=625;edit(store,move);check(store.revision()==2&&store.catalog().find("wood").x==-817);reject(()->edit(store,move));
        try(Reader reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)){check(QuestCatalog.read(reader).find("wood").y==625);}
        CatalogStore.Edit delete=new CatalogStore.Edit();delete.revision=2;delete.action="quest_delete";delete.id="wood";reject(()->edit(store,delete));check(store.revision()==2&&store.catalog().find("wood")!=null);
        QuestCatalog.Document large=new QuestCatalog.Document();for(int b=0;b<48;b++){String branch="branch_"+b;large.branches.add(branch(branch));for(int q=0;q<100;q++){String id="q_"+b+"_"+q;QuestCatalog.Quest task=quest(id,branch,1,q>0?new String[]{"q_"+b+"_"+(q-1)}:b>0?new String[]{"q_"+(b-1)+"_99"}:new String[]{});task.x=q%10*110-500;task.y=q/10*85-350;large.quests.add(task);}}
        long start=System.nanoTime();QuestCatalog big=new QuestCatalog(large);check(big.branches().size()==48&&big.ordered().size()==4800);check(big.quests("branch_9").size()==100);QuestProgress bigProgress=new QuestProgress();check(bigProgress.update(big,q->1));check(bigProgress.completed("q_47_99"));check(!bigProgress.update(big,q->1));System.out.println("Large catalogue validation and progression: "+((System.nanoTime()-start)/1000000)+" ms");
        QuestCatalog.Document clone=big.copy();check(clone.quests.size()==4800);Files.deleteIfExists(path);Files.deleteIfExists(folder);System.out.println("QUEST CORE PASS "+checked+" checks");
    }
}
