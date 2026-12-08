package com.serilum.dailyquests.util;

import com.mojang.datafixers.util.Pair;
import com.natamus.collective.implementations.networking.api.Dispatcher;
import com.serilum.dailyquests.data.Constants;
import com.serilum.dailyquests.data.Variables;
import com.serilum.dailyquests.networking.packets.ToClientSendQuestsPacket;
import com.serilum.dailyquests.quests.functions.GenerateQuests;
import com.serilum.dailyquests.quests.object.PlayerDataObject;
import com.serilum.dailyquests.quests.object.QuestObject;
import com.serilum.dailyquests.quests.types.main.AbstractQuest;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import oshi.util.tuples.Triplet;

import java.util.*;
import java.util.stream.Collectors;

public class Util {
	@SuppressWarnings("deprecation")
	public static void generateIdentifierLists(Level level) {
		if (level.isClientSide()) {
			return;
		}

		ServerLevel serverLevel = (ServerLevel)level;
		RegistryAccess registryAccess = level.registryAccess();

		RecipeManager recipeManager = level.getServer().getRecipeManager();

		Registry<Item> itemRegistry = registryAccess.lookupOrThrow(Registries.ITEM);
		Registry<Block> blockRegistry = registryAccess.lookupOrThrow(Registries.BLOCK);
		Registry<Biome> biomeRegistry = registryAccess.lookupOrThrow(Registries.BIOME);
		Registry<EntityType<?>> entityTypeRegistry = registryAccess.lookupOrThrow(Registries.ENTITY_TYPE);
		Registry<Potion> potionRegistry = registryAccess.lookupOrThrow(Registries.POTION);

		CraftingInput craftingInput = CraftingInput.ofPositioned(0, 0, Arrays.asList()).input();
		SingleRecipeInput singleRecipeInput = new SingleRecipeInput(ItemStack.EMPTY);
		for (RecipeHolder<?> recipeHolder : recipeManager.getRecipes()) {
			try {
				if (recipeHolder.value() instanceof CraftingRecipe craftingRecipe) {
					ItemStack craftedStack = craftingRecipe.assemble(craftingInput);
					Identifier identifier = itemRegistry.getKey(craftedStack.getItem());
					if (identifier != null && !craftedStack.isEmpty()) {
						if (!Variables.craftableItems.contains(identifier)) {
							Variables.craftableItems.add(identifier);
						}
					}
				} else if (recipeHolder.value() instanceof SmeltingRecipe smeltingRecipe) {
					ItemStack resultStack = smeltingRecipe.assemble(singleRecipeInput);
					Identifier resultIdentifier = itemRegistry.getKey(resultStack.getItem());

					for (Ingredient ingredient : smeltingRecipe.placementInfo().ingredients()) {
						for (Holder<Item> itemHolder : ingredient.items().toList()) {
							ItemStack itemStack = new ItemStack(itemHolder.value());
							Identifier ingredientIdentifier = itemRegistry.getKey(itemStack.getItem());
							if (ingredientIdentifier.toString().contains("terracotta")) {
								continue;
							}

							if (!Variables.smeltableItems.containsKey(resultIdentifier)) {
								Variables.smeltableItems.put(resultIdentifier, new ArrayList<>());
							}

							Variables.smeltableItems.get(resultIdentifier).add(ingredientIdentifier);
						}
					}
				}
			}
			catch (Exception ignored) { }
		}

		for (Biome biome : biomeRegistry.stream().toList()) {
			BiomeGenerationSettings biomeGenerationSettings = biome.getGenerationSettings();
			for (HolderSet<PlacedFeature> placedFeatureHolderSet : biomeGenerationSettings.features()) {
				for (Holder<PlacedFeature> placedFeatureHolder : placedFeatureHolderSet.stream().toList()) {
					PlacedFeature placedFeature = placedFeatureHolder.value();
					for (Holder<ConfiguredFeature<?, ?>> configuredFeatureHolder : placedFeature.getFeatures().toList()) {
						ConfiguredFeature<?, ?> configuredFeature = configuredFeatureHolder.value();
						FeatureConfiguration config = configuredFeature.config();
						if (config instanceof OreConfiguration oreConfig) {
							for (OreConfiguration.TargetBlockState targetBlockState : oreConfig.targetStates) {
								Identifier targetBlockIdentifier = blockRegistry.getKey(targetBlockState.state.getBlock());
								if (targetBlockIdentifier.toString().contains("infested_")) {
									continue;
								}

								if (!Variables.naturallyGeneratedOres.contains(targetBlockIdentifier)) {
									Variables.naturallyGeneratedOres.add(targetBlockIdentifier);
								}
							}
						}
					}
				}
			}
		}


		for (Item item : itemRegistry.stream().toList()) {
			try {
				int useDuration = item.getUseDuration(new ItemStack(item), null);
				if (useDuration > 0) {
					Variables.usableItems.add(itemRegistry.getKey(item));
				}
			}
			catch (Exception ignored) { }
		}


		for (Block block : blockRegistry.stream().toList()) {
			if (block instanceof CropBlock) {
				Variables.cropBlocks.add(blockRegistry.getKey(block));
			}
		}


		for (EntityType<?> entityType : entityTypeRegistry) {
			try {
				Entity entity = entityType.create(level, EntitySpawnReason.COMMAND);
				if (entity instanceof Animal) {
					Variables.breedableMobs.add(entityTypeRegistry.getKey(entityType));
				}

				if (entity instanceof TamableAnimal) {
					Variables.tamableMobs.add(entityTypeRegistry.getKey(entityType));
				}
			}
			catch (Exception ignored) { }
		}


		Variables.generatedIdentifierLists = true;
	}

	public static void saveQuestDataPlayer(Player player) {
		saveQuestDataPlayer(player, Variables.playerQuestDataMap.get(player.getUUID()));
	}
	public static void saveQuestDataPlayer(Player player, LinkedHashMap<AbstractQuest, QuestObject> quests) {
		UUID playerUUID = player.getUUID();
		if (!Variables.playerDataMap.containsKey(playerUUID)) {
			Variables.playerDataMap.put(playerUUID, new PlayerDataObject(playerUUID, false));
		}

		player.entityTags().removeIf(currentTag -> currentTag.startsWith(Constants.tagPrefix));

		StringBuilder tag = new StringBuilder(Constants.tagPrefix);

		tag.append(Constants.tagMainDelimiter).append(Variables.playerDataMap.get(playerUUID).getRawDataTag());

		for (QuestObject quest : quests.values()) {
			if (quest == null) {
				continue;
			}

			tag.append(Constants.tagMainDelimiter).append(quest.getRawDataTag());
		}

		player.addTag(tag.toString().replace(":", "+"));
	}

	public static void loadQuestDataPlayer(ServerPlayer serverPlayer) {
		Pair<PlayerDataObject, LinkedHashMap<AbstractQuest, QuestObject>> questData;

		UUID playerUUID = serverPlayer.getUUID();
		if (Variables.playerDataMap.containsKey(playerUUID) && Variables.playerQuestDataMap.containsKey(playerUUID)) {
			questData = Pair.of(Variables.playerDataMap.get(playerUUID), Variables.playerQuestDataMap.get(playerUUID));
		}
		else {
			boolean isOnIntroduction = false;

			questData = getQuestDataOfPlayer(serverPlayer);
			if (questData.getFirst() != null) {
				isOnIntroduction = questData.getFirst().isShowingIntroduction();
			}

			if (questData.getFirst() == null || (questData.getSecond().isEmpty() && !isOnIntroduction)) {
				if (hasQuestData(serverPlayer)) {
					Constants.logger.warn("[" + Reference.NAME + "] Unable to load quest data for player {}. (loadQuestDataPlayer)", serverPlayer.getName().getString());
				}

				return;
			}

			if (isOnIntroduction && questData.getSecond().isEmpty()) {
				questData = Pair.of(questData.getFirst(), GenerateQuests.getIntroductionQuests());
			}

			Variables.playerDataMap.put(playerUUID, questData.getFirst());
			Variables.playerQuestDataMap.put(playerUUID, questData.getSecond());

			Util.saveQuestDataPlayer(serverPlayer);
		}

		Util.sendQuestDataToClient(serverPlayer, questData);
	}

	public static Pair<PlayerDataObject, LinkedHashMap<AbstractQuest, QuestObject>> getQuestDataOfPlayer(Player player) {
		PlayerDataObject playerDataObject = null;
		LinkedHashMap<AbstractQuest, QuestObject> quests = new LinkedHashMap<>();

		UUID playerUUID = player.getUUID();

		for (String tag : player.entityTags()) {
			if (tag.startsWith(Constants.tagPrefix)) {
				for (String rawDataTag : tag.split(Constants.tagMainDelimiter)) {
					if (rawDataTag.equals(Constants.tagPrefix)) {
						continue;
					}

					if (rawDataTag.startsWith("Q" + Constants.tagSubDelimiter)) {
						QuestObject quest = new QuestObject(rawDataTag);
						if (!quest.wasCorrectlyCreated()) {
							continue;
						}

						quests.put(quest.getType(), quest);
					}
					else if (rawDataTag.startsWith("D" + Constants.tagSubDelimiter)) {
						playerDataObject = new PlayerDataObject(player.getUUID(), rawDataTag);
					}
				}
			}
		}

		if (playerDataObject == null) {
			playerDataObject = new PlayerDataObject(playerUUID, false);
		}

		return Pair.of(playerDataObject, quests);
	}

	public static void sendQuestDataToClient(ServerPlayer serverPlayer) {
		UUID playerUUID = serverPlayer.getUUID();
		sendQuestDataToClient(serverPlayer, Pair.of(Variables.playerDataMap.get(playerUUID), Variables.playerQuestDataMap.get(playerUUID)));
	}
	public static void sendQuestDataToClient(ServerPlayer serverPlayer, Pair<PlayerDataObject, LinkedHashMap<AbstractQuest, QuestObject>> questData) {
		ServerLevel serverLevel = serverPlayer.level();

		List<Integer> dataEntries = questData.getFirst().getDataEntries();
		List<String> questTitles = new ArrayList<>();
		List<String> questDescriptions = new ArrayList<>();
		List<Pair<Integer, Integer>> questProgress = new ArrayList<>();
		List<String> questTypes = new ArrayList<>();
		List<String> questIdentifiers = new ArrayList<>();

		for (QuestObject quest : questData.getSecond().values()) {
			if (quest == null) {
				questTitles.add("");
				questDescriptions.add("");
				questProgress.add(Pair.of(0, 0));
				questTypes.add("");
				questIdentifiers.add("");
				continue;
			}

			Triplet<String, String, Pair<Integer, Integer>> clientQuestData = quest.getClientQuestData(serverLevel);
			if (clientQuestData == null) {
				continue;
			}

			questTitles.add(clientQuestData.getA());
			questDescriptions.add(clientQuestData.getB());
			questProgress.add(clientQuestData.getC());
			questTypes.add(quest.getType().getName());
			questIdentifiers.add(quest.getIdentifier().toString());
		}

		Dispatcher.sendToClient(new ToClientSendQuestsPacket(dataEntries, questTitles, questDescriptions, questProgress, questTypes, questIdentifiers), serverPlayer);
	}

	public static boolean hasQuestData(Player player) {
		for (String tag : player.entityTags()) {
			if (tag.startsWith(Constants.tagPrefix)) {
				return true;
			}
		}
		return false;
	}

	public static List<ItemStack> mergeItemStacks(List<ItemStack> itemStacks) {
		List<ItemStack> mergedStacks = new ArrayList<>();

		for (ItemStack stack : itemStacks) {
			if (stack.isEmpty()) {
				continue;
			}

			ItemStack remainingStack = stack.copy();
			for (ItemStack mergedStack : mergedStacks) {
				if (!ItemStack.isSameItemSameComponents(mergedStack, remainingStack)) {
					continue;
				}

				int transferCount = Math.min(remainingStack.getCount(), mergedStack.getMaxStackSize() - mergedStack.getCount());
				if (transferCount <= 0) {
					continue;
				}

				mergedStack.grow(transferCount);
				remainingStack.shrink(transferCount);

				if (remainingStack.isEmpty()) {
					break;
				}
			}

			while (!remainingStack.isEmpty()) {
				mergedStacks.add(remainingStack.split(remainingStack.getMaxStackSize()));
			}
		}

		return mergedStacks;
	}

	public static String formatItemStacks(List<ItemStack> itemStacks) {
		return itemStacks.stream()
			.filter(stack -> !stack.isEmpty())
			.map(stack -> formatItemStack(stack))
			.collect(Collectors.joining(", "));
	}

	private static String formatItemStack(ItemStack stack) {
		String itemName = stack.getItem().getName(stack).getString();
		int count = stack.getCount();
		return itemName + " " + count + "×";
	}
}
