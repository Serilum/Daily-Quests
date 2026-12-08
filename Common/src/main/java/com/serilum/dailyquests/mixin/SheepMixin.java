package com.serilum.dailyquests.mixin;

import com.serilum.dailyquests.events.DailyQuestTrackEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Sheep.class, priority = 1001)
public class SheepMixin {
	@Inject(method = "mobInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", at = @At(value = "HEAD"))
	public void mobInteract(Player player, InteractionHand interactionHand, CallbackInfoReturnable<InteractionResult> cir) {
		if (player == null) {
			return;
		}

		Sheep sheep = (Sheep)(Object)this;
		if (!player.getItemInHand(interactionHand).is(Items.SHEARS) || !sheep.readyForShearing()) {
			return;
		}

		DailyQuestTrackEvents.onSheepShear(player.level(), player, sheep);
	}
}
