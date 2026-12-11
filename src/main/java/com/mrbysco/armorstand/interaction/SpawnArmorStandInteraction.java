package com.mrbysco.armorstand.interaction;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.blockhitbox.BlockBoundingBoxes;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.PropComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.client.SimpleBlockInteraction;
import com.hypixel.hytale.server.core.prefab.PrefabCopyableComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.npc.INonPlayerCharacter;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkGrid;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import it.unimi.dsi.fastutil.Pair;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;
import org.joml.Vector3d;
import org.joml.Vector3i;

import javax.annotation.Nonnull;

public class SpawnArmorStandInteraction extends SimpleBlockInteraction {
	public static final BuilderCodec<SpawnArmorStandInteraction> CODEC = BuilderCodec.builder(
					SpawnArmorStandInteraction.class, SpawnArmorStandInteraction::new, SimpleBlockInteraction.CODEC
			)
			.documentation("Spawns an Armor Stand when right-clicked on a block")
			.append(new KeyedCodec<>("Light", Codec.BOOLEAN), (interaction, isLight) ->
							interaction.isLight = isLight,
					interaction -> interaction.isLight).add()
			.build();

	public boolean isLight = false;

	@Override
	protected void interactWithBlock(@NonNullDecl World world, @NonNullDecl CommandBuffer<EntityStore> commandBuffer,
	                                 @NonNullDecl InteractionType type, @NonNullDecl InteractionContext context,
	                                 @NullableDecl ItemStack itemInHand, @NonNullDecl ChunkGrid chunkGrid,
	                                 @NonNullDecl Vector3i targetBlock, @NonNullDecl CooldownHandler cooldownHandler) {
		if (itemInHand == null) return;

		Ref<EntityStore> ref = context.getEntity();
		Vector3d targetPosition = new Vector3d(targetBlock);
		targetPosition.add(0.5, 0.5, 0.5);

		Rotation3f rotation = new Rotation3f();
		HeadRotation headRotation = commandBuffer.getComponent(ref, HeadRotation.getComponentType());
		if (headRotation != null) {
			//Invert the yaw by 180 degrees to make the armor stand face the player
			rotation.setYaw(headRotation.getRotation().yaw() + (float) (Math.PI / 180.0) * 180.0F);
		}

		ChunkStore chunkStore = world.getChunkStore();
		int x = targetBlock.x();
		int y = targetBlock.y();
		int z = targetBlock.z();
		Ref<ChunkStore> sectionRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
		if (sectionRef != null && sectionRef.isValid()) {
			BlockSection blockSection = chunkStore.getStore().getComponent(sectionRef, BlockSection.getComponentType());
			if (blockSection != null) {
				BlockType blockType = BlockType.getAssetMap().getAsset(blockSection.get(x, y, z));
				int blockRotation = blockSection.getRotationIndex(x, y, z);
				BlockBoundingBoxes.RotatedVariantBoxes variantBoxes = BlockBoundingBoxes.getAssetMap()
						.getAsset(blockType.getHitboxTypeIndex())
						.get(blockRotation);
				targetPosition.add(0.0, variantBoxes.getBoundingBox().max.y - 0.5, 0.0);

				commandBuffer.run(_ -> this.spawnArmorStand(world.getEntityStore().getStore(), targetPosition, rotation));
			}
		}
	}

	private void spawnArmorStand(@Nonnull Store<EntityStore> store, @Nonnull Vector3d position, @Nonnull Rotation3f rotation) {
		String npcType = this.isLight ? "Armor_Stand_Light" : "Armor_Stand";
		Pair<Ref<EntityStore>, INonPlayerCharacter> pair = NPCPlugin.get().spawnNPC(store, npcType, null, position, rotation);
		if (pair != null) {
			Ref<EntityStore> ref = pair.first();
			store.ensureComponent(ref, UUIDComponent.getComponentType());
			store.ensureComponent(ref, NetworkId.getComponentType());
			store.ensureComponent(ref, PropComponent.getComponentType());
			store.ensureComponent(ref, PrefabCopyableComponent.getComponentType());
		}
	}

	@Override
	protected void simulateInteractWithBlock(@NonNullDecl InteractionType type,
	                                         @NonNullDecl InteractionContext context,
	                                         @NullableDecl ItemStack itemInHand, @NonNullDecl World world,
	                                         @NonNullDecl ChunkGrid chunkGrid, @NonNullDecl Vector3i targetBlock) {

	}
}
