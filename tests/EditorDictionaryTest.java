package dev.veilforge.veilquests;

import java.util.HashSet;
import java.util.Set;

public final class EditorDictionaryTest {
    private static int checked;
    private static void check(boolean value){if(!value)throw new AssertionError("Check "+(checked+1));checked++;}
    public static void main(String[] args){
        Set<String> ids=new HashSet<>();
        for(int i=0;i<1000;i++){
            String quest=EditorIds.quest(),branch=EditorIds.branch();
            if(!QuestCatalog.validId(quest)||!QuestCatalog.validId(branch)||!ids.add(quest)||!ids.add(branch))throw new AssertionError("Invalid or duplicated ID");
        }
        check(ids.size()==2000);
        LocalQuestDictionary dictionary=new LocalQuestDictionary();
        dictionary.add("Atomic Alloy","Атомный сплав");
        dictionary.add("Mystical Light Blue Flower","Мистический голубой цветок");
        dictionary.add("Book","Книга");
        dictionary.add("Object","Объект");dictionary.add("Object","Предмет");
        dictionary.addCommonQuestPhrases();
        check(dictionary.translate("Атомный сплав",true).text.equals("Atomic Alloy"));
        check(dictionary.translate("Atomic Alloy",false).text.equals("Атомный сплав"));
        check(dictionary.translate("Скрафтить Атомный сплав",true).text.equals("Craft Atomic Alloy"));
        check(dictionary.translate("Craft Atomic Alloy",false).text.equals("Скрафтить Атомный сплав"));
        check(dictionary.translate("Соберите 2 Атомный сплав!",true).text.equals("Collect 2 Atomic Alloy!"));
        check(dictionary.translate("Соберите 2 Атомный сплав!",true).complete);
        LocalQuestDictionary.Result partial=dictionary.translate("Craft unknownthing",false);
        check(partial.text.equals("Скрафтить unknownthing")&&!partial.complete);
        check(dictionary.translate("Object",false).text.equals("Object"));
        check(dictionary.translate("",true).complete);
        System.out.println("EDITOR DICTIONARY PASS "+checked+" checks (2000 unique IDs)");
    }
}
