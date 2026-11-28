package com.alien.dimension.block;

import com.alien.dimension.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Stores the decoded alien dimension target, book metadata, and signature portal color
 * for each Alien Rift Portal block.
 */
public class AlienRiftPortalBlockEntity extends BlockEntity {
    private ResourceLocation targetDimension = ResourceLocation.withDefaultNamespace("overworld");
    private String sourceTitle = "";
    private String sourceCode = "";
    private String planetName = "Unknown World";
    private int portalColor = 0x77EEFF;
    private boolean returnPortal = false;

    public AlienRiftPortalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALIEN_RIFT_PORTAL.get(), pos, state);
    }

    public void configureForAlien(ResourceLocation targetDim, String title, String code, String planetName, int portalColor) {
        this.targetDimension = targetDim;
        this.sourceTitle = title;
        this.sourceCode = code;
        this.planetName = planetName;
        this.portalColor = portalColor;
        this.returnPortal = false;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void configureAsReturn(ResourceLocation fromAlienDim, int portalColor) {
        this.targetDimension = fromAlienDim;
        this.planetName = "Overworld";
        this.portalColor = portalColor;
        this.returnPortal = true;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public ResourceLocation getTargetDimension() { return targetDimension; }
    public String getSourceTitle() { return sourceTitle; }
    public String getSourceCode() { return sourceCode; }
    public String getPlanetName() { return planetName; }
    public int getPortalColor() { return portalColor; }
    public boolean isReturnPortal() { return returnPortal; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("targetDim", targetDimension.toString());
        tag.putString("srcTitle", sourceTitle);
        tag.putString("srcCode", sourceCode);
        tag.putString("planet", planetName);
        tag.putInt("color", portalColor);
        tag.putBoolean("ret", returnPortal);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("targetDim")) {
            targetDimension = ResourceLocation.parse(tag.getString("targetDim"));
        }
        sourceTitle = tag.getString("srcTitle");
        sourceCode = tag.getString("srcCode");
        planetName = tag.getString("planet");
        portalColor = tag.contains("color") ? tag.getInt("color") : 0x77EEFF;
        returnPortal = tag.getBoolean("ret");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
