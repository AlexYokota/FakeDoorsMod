package FakeDoors.modclass.recipe;

import java.util.ArrayList;
import FakeDoors.modclass.object.FakeDoorRegistrar;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;

public class FakeDoorRecipeSetup {

    public static void registerAll() {
        ArrayList<Recipe> defaultRecipes = Recipes.getDefaultRecipes();
        for (FakeDoorRegistrar.FakeDoorEntry entry : FakeDoorRegistrar.REGISTERED) {
            for (Recipe recipe : defaultRecipes) {
                if (!recipe.resultStringID.equals(entry.vanillaClosedStringID)) {
                    continue;
                }
                Recipes.registerModRecipe(new Recipe(entry.fakeClosedStringID, recipe.resultAmount, recipe.tech, recipe.ingredients));
            }
        }
    }
}