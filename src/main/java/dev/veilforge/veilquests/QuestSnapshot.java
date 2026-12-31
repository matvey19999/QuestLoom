package dev.veilforge.veilquests;
import java.util.*;
public final class QuestSnapshot {
    public List<BranchInfo> branches = new ArrayList<>();
    public List<Entry> entries = new ArrayList<>();
    public long revision;
    public String branch, tracked = "", message = "";
    public int total, completed;
    public boolean editor, show, browse, editorResponse;
    public String editorAction="",editedId="";
    public String trackedTitle="", trackedTitleRu=""; public int trackedAmount,trackedCount;
    public static final class BranchInfo { public QuestCatalog.Branch branch; public int total, completed; }
    public static final class Link { public String id, branch, title, titleRu; public boolean complete; }
    public static final class Entry { public QuestCatalog.Quest quest; public int amount; public boolean complete, available, missingItem, claimed; public List<Link> parents = new ArrayList<>(); public List<ObjectiveInfo> objectives=new ArrayList<>(); }
    public static final class ObjectiveInfo { public QuestCatalog.Objective objective; public int amount; public boolean missing; }
    public boolean valid() {
        if (branches == null || branches.size() > QuestCatalog.BRANCH_LIMIT || entries == null || entries.size() > QuestCatalog.PER_BRANCH_LIMIT
                || !QuestCatalog.validId(branch) || total < 0 || total > QuestCatalog.LIMIT || completed < 0 || completed > total || tracked == null || message == null) return false;
        try {
            Set<String> ids = new HashSet<>();
            for (BranchInfo b : branches) { QuestCatalog.validateBranch(b.branch); if (!ids.add(b.branch.id) || b.completed < 0 || b.total < b.completed || b.total > QuestCatalog.PER_BRANCH_LIMIT) return false; }
            if (!ids.contains(branch)) return false;
            ids.clear();
            for (Entry e : entries) { QuestCatalog.validateQuest(e.quest); if (!ids.add(e.quest.id) || !branch.equals(e.quest.branch) || e.amount < 0 || e.amount > e.quest.count || e.complete && e.amount != e.quest.count || e.parents == null || e.parents.size() > QuestCatalog.PREREQUISITE_LIMIT || e.objectives==null || e.objectives.size()!=e.quest.objectives.size()) return false; }
            return true;
        } catch (RuntimeException e) { return false; }
    }
}

