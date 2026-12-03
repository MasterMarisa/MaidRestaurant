package com.mastermarisa.maid_restaurant.item.bauble;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.data.task_data.ChefInformation;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.data.zone.ZoneStorage;
import com.mastermarisa.maid_restaurant.init.ModTaskDataKeys;
import net.minecraft.world.item.ItemStack;

public class ChefLicenseBauble implements UniqueMaidBauble {
    @Override
    public void onPutOn(EntityMaid maid, ItemStack baubleItem) {
        UniqueMaidBauble.super.onPutOn(maid, baubleItem);
        ChefInformation chefInfo = new ChefInformation(
                ZoneStorage.get(baubleItem, ZoneSlot.WORK),
                ZoneStorage.get(baubleItem, ZoneSlot.STORAGE),
                ZoneStorage.get(baubleItem, ZoneSlot.PREP));
        maid.setData(ModTaskDataKeys.CHEF_INFO, chefInfo);
    }

    @Override
    public boolean syncClient(EntityMaid maid, ItemStack baubleItem) {
        return true;
    }
}
