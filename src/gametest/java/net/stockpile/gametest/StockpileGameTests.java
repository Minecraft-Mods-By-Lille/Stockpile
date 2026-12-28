package net.stockpile.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.stockpile.StockpileMod;
import net.stockpile.init.ModItems;
import net.stockpile.item.DyeableToySword;
import net.stockpile.item.PaxelItem;
import net.stockpile.item.SpearItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// Namespace "minecraft" so the vanilla structure can be used; the run enables it next to "stockpile"
@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class StockpileGameTests {
    private static final String TEMPLATE = "igloo/top";
    private static final BlockPos POS = new BlockPos(3, 2, 3);

    // ===== recipes =====

    @GameTest(template = TEMPLATE)
    public static void everyItemCanBeCrafted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Set<Item> craftable = new HashSet<>();
        level.getRecipeManager().getRecipes()
                .forEach(recipe -> craftable.add(recipe.value().getResultItem(level.registryAccess()).getItem()));
        List<String> failures = new ArrayList<>();
        for (Item item : items()) {
            if (!craftable.contains(item)) {
                failures.add(name(item));
            }
        }
        report(helper, "No loaded recipe makes", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void toySwordInSixteenColours(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<String> failures = new ArrayList<>();
        Set<Integer> colours = new HashSet<>();
        for (DyeColor dye : DyeColor.values()) {
            ResourceLocation id = id("toy_sword_" + dye.getName());
            Optional<RecipeHolder<?>> holder = level.getRecipeManager().byKey(id);
            if (holder.isEmpty() || !(holder.get().value() instanceof ShapedRecipe recipe)) {
                failures.add(id + " is missing or not shaped");
                continue;
            }
            Item wool = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(dye.getName() + "_wool"));
            if (recipe.getIngredients().stream().noneMatch(i -> i.test(new ItemStack(wool)))) {
                failures.add(id + " does not take " + dye.getName() + " wool");
            }
            ItemStack result = recipe.getResultItem(level.registryAccess());
            DyedItemColor colour = result.get(DataComponents.DYED_COLOR);
            if (colour == null) {
                failures.add(id + " result has no dyed_color");
                continue;
            }
            colours.add(colour.rgb());
            List<RecipeHolder<CraftingRecipe>> matches = matches(level, input(recipe, 0));
            if (matches.size() != 1 || !matches.get(0).id().equals(id)) {
                failures.add(id + " ingredients match " + matches.stream().map(m -> m.id().toString()).toList());
            }
        }
        if (failures.isEmpty() && colours.size() != DyeColor.values().length) {
            failures.add("only " + colours.size() + " different colours for 16 recipes");
        }
        report(helper, "Toy sword", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void shapedRecipesDoNotClash(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!holder.id().getNamespace().equals(StockpileMod.MODID)
                    || !(holder.value() instanceof ShapedRecipe recipe)) {
                continue;
            }
            checked++;
            int alternatives = recipe.getIngredients().stream().mapToInt(i -> i.getItems().length).max().orElse(1);
            ItemStack own = recipe.getResultItem(level.registryAccess());
            for (int n = 0; n < alternatives; n++) {
                List<RecipeHolder<CraftingRecipe>> matches = matches(level, input(recipe, n));
                boolean onlyOwn = !matches.isEmpty() && matches.stream().allMatch(m ->
                        ItemStack.isSameItemSameComponents(own, m.value().getResultItem(level.registryAccess())));
                if (!onlyOwn) {
                    failures.add(holder.id() + " also matches " + matches.stream().map(m -> m.id().toString()).toList());
                    break;
                }
            }
        }
        if (checked == 0) {
            failures.add("no stockpile shaped recipe is loaded");
        }

        // Vanilla fishing rod must still give the vanilla rod
        ItemStack e = ItemStack.EMPTY;
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack string = new ItemStack(Items.STRING);
        List<RecipeHolder<CraftingRecipe>> rod = matches(level,
                CraftingInput.of(3, 3, List.of(e, e, stick, e, stick, string, stick, e, string)));
        if (rod.isEmpty() || !rod.stream().allMatch(m ->
                m.value().getResultItem(level.registryAccess()).is(Items.FISHING_ROD))) {
            failures.add("vanilla fishing rod pattern matches " + rod.stream().map(m -> m.id().toString()).toList());
        }
        report(helper, "Recipe clash", failures);
    }

    // ===== loot =====

    @GameTest(template = TEMPLATE)
    public static void lootTablesLoad(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        for (String table : List.of("end_city_treasure", "nether_bridge", "simple_dungeon", "stronghold_library",
                "village_toolsmith", "village_weaponsmith")) {
            if (table(helper.getLevel(), id("chest/" + table)) == LootTable.EMPTY) {
                failures.add("stockpile:chest/" + table);
            }
        }
        report(helper, "Loot table did not load", failures);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void chestsGetRareStockpileLoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.atCenterOf(POS)))
                .create(LootContextParamSets.CHEST);
        List<Item> endgame = items().stream().filter(item -> name(item).startsWith("voidsteel_")
                || name(item).startsWith("starlight_steel_") || name(item).startsWith("dragonsteel_")).toList();
        int rolls = 4000;
        List<String> failures = new ArrayList<>();
        for (String chest : List.of("end_city_treasure", "nether_bridge", "simple_dungeon", "stronghold_library",
                "village/village_toolsmith", "village/village_weaponsmith")) {
            LootTable loot = table(level, ResourceLocation.withDefaultNamespace("chests/" + chest));
            int hits = 0;
            Set<String> forbidden = new HashSet<>();
            boolean vanillaChanged = false;
            for (long seed = 1; seed <= rolls; seed++) {
                Map<Item, Integer> vanilla = new HashMap<>();
                LootContext context = new LootContext.Builder(params).withOptionalRandomSeed(seed).create(Optional.empty());
                rawRoll(loot, context, stack -> vanilla.merge(stack.getItem(), stack.getCount(), Integer::sum));
                boolean hit = false;
                for (ItemStack stack : loot.getRandomItems(params, seed)) {
                    if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(StockpileMod.MODID)) {
                        vanilla.merge(stack.getItem(), -stack.getCount(), Integer::sum);
                        continue;
                    }
                    hit = true;
                    if (endgame.contains(stack.getItem())) {
                        forbidden.add(name(stack.getItem()));
                    }
                }
                vanillaChanged |= vanilla.values().stream().anyMatch(count -> count != 0);
                if (hit) {
                    hits++;
                }
            }
            if (hits == 0) {
                failures.add(chest + " never gives a stockpile item");
            } else if (hits > rolls / 4) {
                failures.add(chest + " gives stockpile items too often: " + hits + "/" + rolls);
            }
            if (!forbidden.isEmpty()) {
                failures.add(chest + " gives tier 5/6 " + forbidden);
            }
            if (vanillaChanged) {
                failures.add(chest + " vanilla loot differs from the table without modifiers");
            }
        }
        report(helper, "Chest loot", failures);
    }

    @SuppressWarnings("deprecation") // the raw roll is the one without loot modifiers, which is the point
    private static void rawRoll(LootTable table, LootContext context, java.util.function.Consumer<ItemStack> output) {
        table.getRandomItemsRaw(context, output);
    }

    // ===== enchantments =====

    @GameTest(template = TEMPLATE)
    public static void toolsTakeTheirEnchantments(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        for (Item item : items()) {
            List<ResourceKey<Enchantment>> wanted;
            if (item instanceof DyeableToySword) {
                continue;
            } else if (item instanceof SpearItem || name(item).endsWith("_sword")) {
                wanted = List.of(Enchantments.SHARPNESS, Enchantments.LOOTING, Enchantments.UNBREAKING);
            } else if (item instanceof AxeItem) {
                wanted = List.of(Enchantments.EFFICIENCY, Enchantments.SHARPNESS, Enchantments.UNBREAKING);
            } else if (item instanceof PaxelItem || item instanceof PickaxeItem || item instanceof ShovelItem
                    || item instanceof HoeItem) {
                wanted = List.of(Enchantments.EFFICIENCY, Enchantments.FORTUNE, Enchantments.UNBREAKING);
            } else if (item instanceof ShearsItem) {
                wanted = List.of(Enchantments.EFFICIENCY, Enchantments.UNBREAKING, Enchantments.MENDING);
            } else if (item instanceof FishingRodItem) {
                wanted = List.of(Enchantments.LURE, Enchantments.LUCK_OF_THE_SEA, Enchantments.UNBREAKING);
            } else {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            for (ResourceKey<Enchantment> key : wanted) {
                Holder<Enchantment> enchantment = helper.getLevel().registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
                if (!stack.supportsEnchantment(enchantment)) {
                    failures.add(name(item) + " refuses " + key.location().getPath());
                }
            }
        }
        report(helper, "Enchantments", failures);
    }

    // ===== paxel and mining levels =====

    @GameTest(template = TEMPLATE)
    public static void paxelKeepsTierLimits(GameTestHelper helper) {
        ItemStack bone = new ItemStack(ModItems.BONE_PAXEL.get());
        ItemStack adamantine = new ItemStack(ModItems.ADAMANTINE_PAXEL.get());
        List<String> failures = new ArrayList<>();
        check(failures, !harvests(bone, Blocks.IRON_ORE), "bone paxel harvests iron ore");
        check(failures, !harvests(bone, Blocks.OBSIDIAN), "bone paxel harvests obsidian");
        check(failures, harvests(bone, Blocks.STONE), "bone paxel does not harvest stone");
        check(failures, harvests(adamantine, Blocks.OBSIDIAN), "adamantine paxel does not harvest obsidian");
        for (Block block : List.of(Blocks.STONE, Blocks.OAK_LOG, Blocks.DIRT)) {
            check(failures, bone.getDestroySpeed(block.defaultBlockState()) > 1.0F,
                    "bone paxel is not faster on " + block.getDescriptionId());
        }
        report(helper, "Paxel (stockpile:mineable/paxel)", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void paxelRightClickActions(GameTestHelper helper) {
        TestPlayer player = player(helper);
        ItemStack paxel = new ItemStack(ModItems.BONE_PAXEL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, paxel);
        helper.setBlock(POS.above(), Blocks.AIR);
        List<String> failures = new ArrayList<>();
        Map<Block, Block> actions = Map.of(
                Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG,
                Blocks.EXPOSED_COPPER, Blocks.COPPER_BLOCK,
                Blocks.WAXED_COPPER_BLOCK, Blocks.COPPER_BLOCK,
                Blocks.GRASS_BLOCK, Blocks.DIRT_PATH);
        actions.forEach((from, to) -> {
            helper.setBlock(POS, from);
            helper.useBlock(POS, player);
            check(failures, helper.getBlockState(POS).is(to), from.getDescriptionId() + " was not changed");
        });
        helper.setBlock(POS, Blocks.CAMPFIRE);
        helper.useBlock(POS, player);
        check(failures, !helper.getBlockState(POS).getValue(net.minecraft.world.level.block.CampfireBlock.LIT),
                "campfire was not put out");
        check(failures, paxel.getDamageValue() == actions.size() + 1,
                "expected " + (actions.size() + 1) + " durability used, got " + paxel.getDamageValue());
        report(helper, "Paxel right click", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void bonePickaxeIsWoodLevel(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(ModItems.BONE_PICKAXE.get());
        List<String> failures = new ArrayList<>();
        check(failures, harvests(pickaxe, Blocks.STONE), "does not harvest stone");
        check(failures, harvests(pickaxe, Blocks.COAL_ORE), "does not harvest coal ore");
        check(failures, !harvests(pickaxe, Blocks.IRON_ORE), "harvests iron ore");
        report(helper, "Bone pickaxe", failures);
    }

    // ===== toy sword =====

    @GameTest(template = TEMPLATE)
    public static void toySwordKnocksBackWithoutDamage(GameTestHelper helper) {
        TestPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOY_SWORD.get()));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 4));
        List<String> failures = new ArrayList<>();

        double weak = bonk(helper, player, 0.0F, target(helper), failures);
        double full = bonk(helper, player, 1.0F, target(helper), failures);
        check(failures, weak > 0.0, "no knockback on an uncharged hit");
        check(failures, full > weak * 2, "a charged hit (" + full + ") is not much stronger than spam (" + weak + ")");

        TestPlayer victim = player(helper);
        victim.moveTo(player.getX() + 1, player.getY(), player.getZ());
        check(failures, bonk(helper, player, 1.0F, victim, failures) > 0.0, "no knockback on a player");
        victim.setDeltaMovement(Vec3.ZERO);
        victim.getAbilities().invulnerable = true;
        check(failures, bonk(helper, player, 1.0F, victim, failures) == 0.0, "pushes an invulnerable player");

        check(failures, attribute(new ItemStack(ModItems.TOY_SWORD.get()), Attributes.ATTACK_DAMAGE) == -1.0,
                "tooltip attack damage is not 0");
        report(helper, "Toy sword", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void toySwordLeavesOtherHitsToVanilla(GameTestHelper helper) {
        TestPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOY_SWORD.get()));
        List<String> failures = new ArrayList<>();

        LivingEntity stand = helper.spawn(EntityType.ARMOR_STAND, POS);
        stand.setDeltaMovement(Vec3.ZERO);
        check(failures, bonk(helper, player, 1.0F, stand, failures) == 0.0, "pushes an armour stand");

        var fireball = helper.spawn(EntityType.FIREBALL, POS);
        fireball.setDeltaMovement(Vec3.ZERO);
        player.attack(fireball);
        check(failures, fireball.getDeltaMovement().x > 0.0, "does not send a fireball back");
        fireball.discard();

        var interaction = helper.spawn(EntityType.INTERACTION, POS);
        player.attack(interaction);
        check(failures, interaction.saveWithoutId(new CompoundTag()).contains("attack"),
                "left click on an interaction entity is not recorded");
        report(helper, "Toy sword on other entities", failures);
    }

    /** Attacks through the vanilla path and returns how far east the target was pushed. */
    private static double bonk(GameTestHelper helper, TestPlayer player, float charge, LivingEntity target,
            List<String> failures) {
        player.charge = charge;
        float health = target.getHealth();
        player.attack(target);
        check(failures, target.getHealth() == health, "damaged " + target.getType().toShortString());
        return target.getDeltaMovement().x;
    }

    private static LivingEntity target(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, POS);
        cow.setDeltaMovement(Vec3.ZERO);
        return cow;
    }

    // ===== spear, shears, advancements =====

    @GameTest(template = TEMPLATE)
    public static void spearsReachFurther(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        int spears = 0;
        for (Item item : items()) {
            if (name(item).endsWith("_spear")) {
                spears++;
                double reach = attribute(new ItemStack(item), Attributes.ENTITY_INTERACTION_RANGE);
                check(failures, reach == 1.0, name(item) + " reach bonus is " + reach);
            }
        }
        check(failures, spears == 9, "expected 9 spears, found " + spears);
        report(helper, "Spear reach", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void shearsCutLikeShears(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        for (Item item : items()) {
            if (item instanceof ShearsItem) {
                ItemStack stack = new ItemStack(item);
                check(failures, stack.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState()) == 15.0F,
                        name(item) + " is slow on leaves");
                check(failures, stack.getDestroySpeed(Blocks.WHITE_WOOL.defaultBlockState()) == 5.0F,
                        name(item) + " is slow on wool");
            }
        }
        report(helper, "Shears", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void questlineIsOneTree(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        AdvancementTree tree = helper.getLevel().getServer().getAdvancements().tree();
        List<AdvancementNode> ours = tree.nodes().stream()
                .filter(n -> n.holder().id().getNamespace().equals(StockpileMod.MODID)).toList();
        check(failures, ours.size() == 92, ours.size() + " of 92 loaded");
        for (AdvancementNode node : ours) {
            check(failures, node.root().holder().id().equals(id("root")), node.holder().id() + " is outside the tab");
        }
        AdvancementNode step = tree.get(id("path/dragonsteel"));
        int steps = 0;
        while (step != null && step.parent() != null) {
            steps++;
            step = step.parent();
        }
        check(failures, steps == 9, "the path has " + steps + " of 9 steps");
        report(helper, "Questline", failures);
    }

    @GameTest(template = TEMPLATE)
    public static void questlineRewards(GameTestHelper helper) {
        List<String> failures = new ArrayList<>();
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
                .withParameter(LootContextParams.THIS_ENTITY, helper.makeMockPlayer(GameType.SURVIVAL))
                .create(LootContextParamSets.ADVANCEMENT_REWARD);
        int paxels = 0;
        for (AdvancementHolder holder : level.getServer().getAdvancements().getAllAdvancements()) {
            if (!holder.id().getNamespace().equals(StockpileMod.MODID)) {
                continue;
            }
            boolean paxel = holder.id().getPath().endsWith("_paxel");
            boolean path = holder.id().getPath().startsWith("path/");
            check(failures, (holder.value().rewards().experience() > 0) == (paxel || path), holder.id() + " experience");
            check(failures, holder.value().rewards().loot().size() == (paxel ? 1 : 0), holder.id() + " loot reward");
            for (var key : holder.value().rewards().loot()) {
                paxels++;
                var stacks = level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params);
                check(failures, stacks.size() == 1 && !stacks.get(0).isEmpty(), key.location() + " gives " + stacks);
            }
        }
        check(failures, paxels == 9, paxels + " of 9 item rewards");
        report(helper, "Questline rewards", failures);
    }

    // ===== helpers =====

    /** A survival player that is not in the world, with a settable attack charge. */
    private static final class TestPlayer extends Player {
        float charge = 1.0F;

        TestPlayer(ServerLevel level) {
            super(level, BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "stockpile-test"));
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }

        @Override
        public float getAttackStrengthScale(float adjustTicks) {
            return charge;
        }
    }

    /** One block west of POS, so a hit pushes a target on POS to the east. */
    private static TestPlayer player(GameTestHelper helper) {
        TestPlayer player = new TestPlayer(helper.getLevel());
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(POS.west()));
        player.moveTo(pos.x, pos.y, pos.z, -90.0F, 0.0F);
        return player;
    }

    private static List<Item> items() {
        return ModItems.ITEMS.getEntries().stream().<Item>map(entry -> entry.get()).toList();
    }

    private static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(StockpileMod.MODID, path);
    }

    private static LootTable table(ServerLevel level, ResourceLocation id) {
        return level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
    }

    /** The recipe laid out in its own shape, taking alternative n of every ingredient. */
    private static CraftingInput input(ShapedRecipe recipe, int n) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            stacks.add(options.length == 0 ? ItemStack.EMPTY : options[n % options.length].copy());
        }
        return CraftingInput.of(recipe.getWidth(), recipe.getHeight(), stacks);
    }

    private static List<RecipeHolder<CraftingRecipe>> matches(ServerLevel level, CraftingInput input) {
        return level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, level);
    }

    private static boolean harvests(ItemStack tool, Block block) {
        return tool.isCorrectToolForDrops(block.defaultBlockState());
    }

    private static double attribute(ItemStack stack, Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
        double[] sum = {0.0};
        stack.getAttributeModifiers().forEach(EquipmentSlotGroup.MAINHAND, (holder, modifier) -> {
            if (holder.equals(attribute)) {
                sum[0] += modifier.amount();
            }
        });
        return sum[0];
    }

    private static void check(List<String> failures, boolean ok, String message) {
        if (!ok) {
            failures.add(message);
        }
    }

    private static void report(GameTestHelper helper, String what, List<String> failures) {
        if (failures.isEmpty()) {
            helper.succeed();
        } else {
            helper.fail(what + ": " + failures.size() + " problem(s): " + String.join("; ", failures));
        }
    }
}
