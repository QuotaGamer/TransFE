package me.quota73.transfe.blocks.tfmg;

import com.drmangotea.tfmg.content.electricity.base.ElectricBlockEntity;
import me.quota73.transfe.TransFE;
import me.quota73.transfe.registry.TransFEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

public class TFMGToFEConverterBlockEntity extends ElectricBlockEntity implements IEnergyStorage {
    public TFMGToFEConverterBlockEntity(BlockPos pos, BlockState state) { super(TransFEBlockEntities.TFMG_FE_CONVERTER.get(), pos, state); }
    public final TFMGEnergyStorage energy = new TFMGEnergyStorage(16_384,  Integer.MAX_VALUE) { @Override public void onEnergyChanged(int amount, int idk) { sendStuff(); }};
    private int redstonePower = 0;
    @Override public float resistance() { return redstonePower == 0 ? 0 : getData().voltage / 32f; }
    @Override public int receiveEnergy(int amount, boolean simulated) { return energy.receiveEnergy(amount, simulated); }
    @Override public int extractEnergy(int amount, boolean simulated) { return energy.extractEnergy(amount, simulated); }
    @Override public int getEnergyStored() { return energy.getEnergyStored(); }
    @Override public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }
    @Override public boolean canExtract() { return this.redstonePower != 0; }
    @Override public boolean canReceive() { return this.redstonePower == 0; }
    @Override public int powerGeneration() { return redstonePower == 0 ? energy.getEnergyStored() : 0; }

    @Override public int voltageGeneration()
    { return redstonePower == 0 ? Math.round(TransFE.calculateVoltage(energy.getEnergyStored(), 1_000, energy.getMaxEnergyStored(), 0)) : 0; }

    @Override
    public void tick() {
        super.tick();
        if (this.level != null && this.level.isClientSide) return;
        if (this.level != null) redstonePower = this.level.getBestNeighborSignal(this.worldPosition);

        if (redstonePower != 0) {
            int usage = getPowerUsage();
            if (getNetworkPowerGeneration() > getNetworkPowerUsage()) {
                energy.setCapacity(Math.max(256_000, usage * 2));

                energy.setEnergy(Math.min(energy.getEnergyStored(), usage * 2));
                receiveEnergy(usage, false);
            }
        } else {
            int newCapacity = getNetworkPowerUsage() * 2;
            if (energy.getMaxEnergyStored() < newCapacity) energy.setCapacity(newCapacity);

            double consumptionMulti = (double) powerGeneration() / getNetworkPowerGeneration();
            TransFE.LOGGER.info("Multi: " + consumptionMulti);
            energy.extractEnergy((int) Math.round(getNetworkPowerUsage() * consumptionMulti), false);
        }
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.putInt("forge_energy", energy.getEnergyStored());
        compound.putInt("redstone_power", redstonePower);
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        energy.setEnergy(compound.getInt("forge_energy"));
        redstonePower = compound.getInt("redstone_power");
    }
}
