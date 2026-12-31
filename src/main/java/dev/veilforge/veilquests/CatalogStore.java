package dev.veilforge.veilquests;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Apply one validated editor transaction with optimistic revision control. */
public final class CatalogStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final class Edit {
        public long revision;
        public String action, id;
        public QuestCatalog.Branch branch;
        public QuestCatalog.Quest quest;
        public int x, y;
    }
    private final Path path;
    private QuestCatalog catalog;
    private long revision = 1;
    CatalogStore(Path path, QuestCatalog catalog) { this.path = path; this.catalog = catalog; }
    public QuestCatalog catalog() { return catalog; }
    public long revision() { return revision; }
    public void edit(Edit edit) throws IOException {
        if (edit == null || edit.revision != revision) throw new IllegalArgumentException("Catalogue changed; refresh and try again");
        if (edit.action == null) throw new IllegalArgumentException("Missing action");
        QuestCatalog.Document document = catalog.copy();
        switch (edit.action) {
            case "branch_add":
                if (edit.branch == null || catalog.branch(edit.branch.id) != null) throw new IllegalArgumentException("Branch already exists");
                document.branches.add(edit.branch); break;
            case "branch_edit":
                if (edit.branch == null || catalog.branch(edit.branch.id) == null) throw new IllegalArgumentException("Branch not found");
                for (int i=0;i<document.branches.size();i++) if (document.branches.get(i).id.equals(edit.branch.id)) { document.branches.set(i, edit.branch); break; } break;
            case "branch_delete":
                if (catalog.branch(edit.id) == null || !catalog.quests(edit.id).isEmpty()) throw new IllegalArgumentException("Delete branch quests first");
                document.branches.removeIf(b -> b.id.equals(edit.id)); break;
            case "quest_add":
                if (edit.quest == null || catalog.find(edit.quest.id) != null) throw new IllegalArgumentException("Quest already exists");
                placeOnFreePosition(edit.quest);
                document.quests.add(edit.quest); break;
            case "quest_edit":
                if (edit.quest == null || catalog.find(edit.quest.id) == null) throw new IllegalArgumentException("Quest not found");
                if(!catalog.find(edit.quest.id).branch.equals(edit.quest.branch))placeOnFreePosition(edit.quest);
                for (int i=0;i<document.quests.size();i++) if(document.quests.get(i).id.equals(edit.quest.id)) {document.quests.set(i,edit.quest);break;} break;
            case "quest_delete":
                if (catalog.find(edit.id) == null) throw new IllegalArgumentException("Quest not found");
                document.quests.removeIf(q -> q.id.equals(edit.id)); break;
            case "move":
                if (catalog.find(edit.id) == null) throw new IllegalArgumentException("Quest not found");
                for(QuestCatalog.Quest q:document.quests) if(q.id.equals(edit.id)){q.x=edit.x;q.y=edit.y;break;} break;
            default: throw new IllegalArgumentException("Unknown editor action");
        }
        QuestCatalog replacement = new QuestCatalog(document);
        Path temporary = Files.createTempFile(path.getParent(), "veilquests-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) { GSON.toJson(document, writer); }
            try { Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException unavailable) { Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
        catalog = replacement; revision++;
    }
    private void placeOnFreePosition(QuestCatalog.Quest quest){
        QuestCatalog.validateQuest(quest);
        if(catalog.branch(quest.branch)==null)throw new IllegalArgumentException("Branch not found");
        QuestLayout.Position position=QuestLayout.freePosition(catalog.quests(quest.branch),quest.x,quest.y);
        quest.x=position.x;quest.y=position.y;
    }
}
