package com.mastermarisa.maid_restaurant.blockentity;

import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.init.ModBlocks;
import com.mastermarisa.maid_restaurant.init.ModSounds;
import com.mastermarisa.maid_restaurant.utils.CodecUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OrderBellBlockEntity extends BaseBlockEntity {
    private static final String TAG_TARGETS = "targets";

    private final List<ServingRequest.Target> targets;
    public AnimationState shakingState;

    public OrderBellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.ORDER_BELL_BE.get(), pos, state);
        this.shakingState = new AnimationState();
        this.targets = new ArrayList<>();
    }

    public void animate(Level level) {
        this.shakingState.start((int) level.getGameTime());
        if (!level.isClientSide()) {
            level.playSound(null, this.worldPosition, ModSounds.ORDER_BELL.get(), SoundSource.BLOCKS, 1, 1);
        }
    }

    public void setTargets(List<ServingRequest.Target> targets) {
        this.targets.clear();
        this.targets.addAll(targets);
        this.setChanged();
    }

    public List<ServingRequest.Target> getTargets() {
        return Collections.unmodifiableList(this.targets);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.targets.isEmpty()) {
            ListTag listTag = new ListTag();
            for (ServingRequest.Target target : targets) {
                listTag.add(CodecUtil.serialize(target, ServingRequest.Target.CODEC));
            }
            tag.put(TAG_TARGETS, listTag);
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_TARGETS)) {
            this.targets.clear();
            ListTag listTag = tag.getList(TAG_TARGETS, Tag.TAG_COMPOUND);
            for (int i = 0; i < listTag.size(); i++) {
                this.targets.add(CodecUtil.deserialize(listTag.getCompound(i), ServingRequest.Target.CODEC));
            }
        }
    }
}
