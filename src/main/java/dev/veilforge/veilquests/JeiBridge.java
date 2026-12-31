package dev.veilforge.veilquests;

import net.minecraft.item.ItemStack;

/** Client-side entry point that is safe to use when JEI is absent. */
final class JeiBridge {
    interface RecipeViewer {
        boolean open(ItemStack stack, boolean usages);
    }

    private static RecipeViewer viewer;

    private JeiBridge() {}

    static void install(RecipeViewer recipeViewer) {
        viewer = recipeViewer;
    }

    static boolean available() {
        return viewer != null;
    }

    static boolean open(ItemStack stack, boolean usages) {
        return viewer != null && !stack.isEmpty() && viewer.open(stack, usages);
    }
}
