package com.canvascraft.recipe;

import com.google.gson.JsonObject;
import com.canvascraft.platform.CanvasPlatform;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

public class ShapedWithSettingsRecipe extends ShapedRecipe {
    private final boolean lit;
    private final boolean shadowless;

    public ShapedWithSettingsRecipe(ResourceLocation id, String group, CraftingBookCategory category,
                                    int width, int height, NonNullList<Ingredient> ingredients,
                                    ItemStack result, boolean lit, boolean shadowless) {
        super(id, group, category, width, height, ingredients, withSettings(result, lit, shadowless));
        this.lit = lit;
        this.shadowless = shadowless;
    }

    private static ItemStack withSettings(ItemStack stack, boolean lit, boolean shadowless) {
        ItemStack copy = stack.copy();
        CanvasPlatform.CanvasSettings.writeToStack(copy,
                CanvasPlatform.CanvasSettings.uniform("preset_brick", lit, shadowless));
        return copy;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CanvasPlatform.shapedWithSettingsSerializer();
    }

    public static class Serializer implements RecipeSerializer<ShapedWithSettingsRecipe> {
        @Override
        public ShapedWithSettingsRecipe fromJson(ResourceLocation id, JsonObject json) {
            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
            boolean lit = GsonHelper.getAsBoolean(json, "canvas_lit", true);
            boolean shadowless = GsonHelper.getAsBoolean(json, "canvas_shadowless", true);
            return new ShapedWithSettingsRecipe(id, base.getGroup(), base.category(),
                    base.getWidth(), base.getHeight(), base.getIngredients(),
                    base.getResultItem(null), lit, shadowless);
        }

        @Override
        public ShapedWithSettingsRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
            boolean lit = buf.readBoolean();
            boolean shadowless = buf.readBoolean();
            return new ShapedWithSettingsRecipe(id, base.getGroup(), base.category(),
                    base.getWidth(), base.getHeight(), base.getIngredients(),
                    base.getResultItem(null), lit, shadowless);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ShapedWithSettingsRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
            buf.writeBoolean(recipe.lit);
            buf.writeBoolean(recipe.shadowless);
        }
    }
}
