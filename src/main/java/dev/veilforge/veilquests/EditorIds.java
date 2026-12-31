package dev.veilforge.veilquests;

import java.util.UUID;

final class EditorIds {
    private EditorIds() {}
    static String quest(){return "quest_"+UUID.randomUUID().toString().replace("-","");}
    static String branch(){return "branch_"+UUID.randomUUID().toString().replace("-","");}
}
