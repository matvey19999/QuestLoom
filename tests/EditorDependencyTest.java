package dev.veilforge.veilquests;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class EditorDependencyTest {
    private static int checked;
    private static void check(boolean value){if(!value)throw new AssertionError("Check "+(checked+1));checked++;}
    private static QuestCatalog.Branch branch(String id){QuestCatalog.Branch b=new QuestCatalog.Branch();b.id=id;b.title=b.titleRu=id;return b;}
    private static QuestCatalog.Quest quest(String id,String branch){QuestCatalog.Quest q=new QuestCatalog.Quest();q.id=id;q.branch=branch;q.title="New quest";q.titleRu="Новый квест";q.description=q.descriptionRu="";q.objectives.add(new QuestCatalog.Objective());return q;}
    private static void reject(Runnable action,String expected){try{action.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException ex){check(ex.getMessage().contains(expected));}}
    public static void main(String[] args)throws Exception{
        String id="quest_80ffac4138c84368899637ea428a96490";
        check(QuestCatalog.validId(id));
        QuestCatalog.Quest newQuest=quest(id,"tech");QuestCatalog.validateQuest(newQuest);check(newQuest.description.isEmpty()&&newQuest.descriptionRu.isEmpty());
        newQuest.description=null;newQuest.descriptionRu=null;QuestCatalog.validateQuest(newQuest);check(newQuest.description.isEmpty()&&newQuest.descriptionRu.isEmpty());
        newQuest.title="";reject(()->QuestCatalog.validateQuest(newQuest),"English quest name");newQuest.title="New quest";
        newQuest.description=String.join("",Collections.nCopies(241,"x"));reject(()->QuestCatalog.validateQuest(newQuest),"240 characters");newQuest.description="";
        DependencySelection selection=new DependencySelection(id,Collections.emptyList());
        check(selection.toggle(id)==DependencySelection.Result.INVALID);
        check(selection.toggle("forest") == DependencySelection.Result.SELECTED);
        check(selection.toggle("metal") == DependencySelection.Result.SELECTED);
        check(selection.contains("forest")&&selection.contains("metal")&&selection.size()==2);
        check(selection.toggle("forest")==DependencySelection.Result.REMOVED&&!selection.contains("forest"));
        check(selection.toggle("forest")==DependencySelection.Result.SELECTED);
        newQuest.requires=selection.ids().toArray(new String[0]);
        QuestCatalog.Document document=new QuestCatalog.Document();document.branches.add(branch("world"));document.branches.add(branch("tech"));document.quests.add(quest("forest","world"));document.quests.add(quest("metal","tech"));
        Path folder=Files.createTempDirectory("veilquests-editor-");Path path=folder.resolve("quests.json");CatalogStore store=new CatalogStore(path,new QuestCatalog(document));
        try{
            CatalogStore.Edit add=new CatalogStore.Edit();add.action="quest_add";add.revision=store.revision();add.quest=newQuest;store.edit(add);
            check(store.catalog().find(id)!=null&&store.catalog().find(id).requires.length==2);
            try(Reader reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)){QuestCatalog saved=QuestCatalog.read(reader);check(saved.find(id).description.isEmpty()&&Arrays.asList(saved.find(id).requires).containsAll(Arrays.asList("forest","metal")));}
            QuestCatalog.Document cycle=store.catalog().copy();for(QuestCatalog.Quest q:cycle.quests)if(q.id.equals("forest"))q.requires=new String[]{id};reject(()->new QuestCatalog(cycle),"Circular quest dependency");
            QuestProgress progress=new QuestProgress();check(!progress.available(store.catalog().find(id)));progress.update(store.catalog(),q->1);check(progress.completed(id));
        }finally{Files.deleteIfExists(path);Files.deleteIfExists(folder);}
        selection.clear();for(int i=0;i<DependencySelection.LIMIT;i++)check(selection.toggle("req_"+i)==DependencySelection.Result.SELECTED);
        check(selection.toggle("extra")==DependencySelection.Result.LIMIT&&selection.size()==12);check(selection.toggle("req_0")==DependencySelection.Result.REMOVED&&selection.toggle("extra")==DependencySelection.Result.SELECTED);
        check(EditorMessages.display("Enter an English quest name (1–64 characters)",true).contains("название"));
        System.out.println("EDITOR DEPENDENCIES PASS "+checked+" checks (blank description, auto ID, cross-branch selection, persistence, cycles and limit)");
    }
}
