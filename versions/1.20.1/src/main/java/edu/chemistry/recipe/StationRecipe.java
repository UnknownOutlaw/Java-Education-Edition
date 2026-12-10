package edu.chemistry.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A compound creator or lab table recipe, only used for the recipe books of those two tables (and for unlocking them):
 * the tables themselves still work out what you made from what's in them. Ingredients carry their amounts.
 */
public class StationRecipe implements Recipe<Container> {
    /** One of the two chemistry tables with a recipe book. */
    public static final class Station {
        public final String name;
        public final Supplier<Item> block;
        public RecipeType<StationRecipe> type;
        public RecipeSerializer<StationRecipe> serializer;

        public Station(String name, Supplier<Item> block) {
            this.name = name;
            this.block = block;
        }
    }

    private final ResourceLocation id;
    private final Station station;
    private final List<ItemStack> ingredients;
    private final ItemStack result;

    public StationRecipe(ResourceLocation id, Station station, List<ItemStack> ingredients, ItemStack result) {
        this.id = id;
        this.station = station;
        this.ingredients = List.copyOf(ingredients);
        this.result = result;
    }

    /** reads a recipe file: "ingredients" is a list of {"id", "count"}, "result" is one */
    public static StationRecipe fromJson(ResourceLocation id, Station station, JsonObject json) {
        List<ItemStack> ingredients = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "ingredients")) ingredients.add(stack(e.getAsJsonObject()));
        return new StationRecipe(id, station, ingredients, stack(GsonHelper.getAsJsonObject(json, "result")));
    }

    private static ItemStack stack(JsonObject json) {
        ResourceLocation item = new ResourceLocation(GsonHelper.getAsString(json, "id"));
        Item it = BuiltInRegistries.ITEM.getOptional(item).orElseThrow(() -> new IllegalArgumentException("Unknown item: " + item));
        ItemStack stack = new ItemStack(it, GsonHelper.getAsInt(json, "count", 1));
        // the newer versions' potion component ({"components": {"minecraft:potion_contents": {"potion": ...}}})
        JsonObject components = GsonHelper.getAsJsonObject(json, "components", null);
        if (components != null && components.has("minecraft:potion_contents")) {
            String potion = GsonHelper.getAsString(components.getAsJsonObject("minecraft:potion_contents"), "potion", "");
            BuiltInRegistries.POTION.getOptional(new ResourceLocation(potion))
                .ifPresent(p -> net.minecraft.world.item.alchemy.PotionUtils.setPotion(stack, p));
        }
        return stack;
    }

    public static StationRecipe fromNetwork(ResourceLocation id, Station station, FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<ItemStack> ingredients = new ArrayList<>(n);
        for (int i = 0; i < n; i++) ingredients.add(buf.readItem());
        return new StationRecipe(id, station, ingredients, buf.readItem());
    }

    public void toNetwork(FriendlyByteBuf buf) {
        buf.writeVarInt(this.ingredients.size());
        for (ItemStack s : this.ingredients) buf.writeItem(s);
        buf.writeItem(this.result);
    }

    /**
     * This table's recipes in a fixed order (by recipe id), the same on the server and the client: the recipe book asks
     * for a recipe by its place in this list.
     */
    public static List<StationRecipe> all(RecipeManager manager, Station station) {
        List<StationRecipe> list = new ArrayList<>(manager.getAllRecipesFor(station.type));
        list.sort(Comparator.comparing(r -> r.getId().toString()));
        return list;
    }

    public Station station() {
        return this.station;
    }

    /** each ingredient once, with its amount as the stack size */
    public List<ItemStack> ingredients() {
        return this.ingredients;
    }

    public ItemStack result() {
        return this.result;
    }

    @Override
    public boolean matches(Container input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return this.result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return this.result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (ItemStack s : this.ingredients) list.add(Ingredient.of(s.getItem()));
        return list;
    }

    /** kept out of the vanilla crafting book (the tables have their own) */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    @Override
    public String getGroup() {
        return "";
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(this.station.block.get());
    }

    @Override
    public ResourceLocation getId() {
        return this.id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return this.station.serializer;
    }

    @Override
    public RecipeType<?> getType() {
        return this.station.type;
    }
}
