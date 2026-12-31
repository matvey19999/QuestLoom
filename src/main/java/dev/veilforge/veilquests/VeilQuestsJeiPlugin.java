package dev.veilforge.veilquests;

import java.awt.Rectangle;
import java.util.Collection;
import java.util.Collections;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IGlobalGuiHandler;
import mezz.jei.api.recipe.IFocus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;

/** Loaded through JEI's plugin discovery when JEI is installed. */
@JEIPlugin
public final class VeilQuestsJeiPlugin implements IModPlugin {
    @Override
    public void register(IModRegistry registry) {
        registry.addGlobalGuiHandlers(new IGlobalGuiHandler() {
            @Override
            public Collection<Rectangle> getGuiExtraAreas() {
                return Collections.emptyList();
            }

            @Override
            public Object getIngredientUnderMouse(int mouseX, int mouseY) {
                GuiScreen screen = Minecraft.getMinecraft().currentScreen;
                if (screen instanceof UiScreen) {
                    ItemStack stack = ((UiScreen) screen).ingredientAt(mouseX, mouseY);
                    if (!stack.isEmpty()) return stack;
                }
                return null;
            }
        });
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JeiBridge.install((stack, usages) -> {
            IFocus<ItemStack> focus = runtime.getRecipeRegistry().createFocus(
                    usages ? IFocus.Mode.INPUT : IFocus.Mode.OUTPUT, stack.copy());
            if (runtime.getRecipeRegistry().getRecipeCategories(focus).isEmpty()) return false;
            runtime.getRecipesGui().show(focus);
            return true;
        });
        VeilQuests.LOG.info("Optional JEI recipe integration ready");
    }
}
