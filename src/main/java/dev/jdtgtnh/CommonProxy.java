package dev.jdtgtnh;

import cpw.mods.fml.common.network.IGuiHandler;
import dev.jdtgtnh.machine.MachineBlock;
import dev.jdtgtnh.machine.MachineContainer;
import dev.jdtgtnh.machine.MachineTile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public class CommonProxy implements IGuiHandler {
    public int modelId;
    @Override public Object getServerGuiElement(int id,EntityPlayer p,World w,int x,int y,int z) {
        if (id==2) return dev.jdtgtnh.item.PortableContainer.create(p,x);
        if (id==1) return dev.jdtgtnh.gear.EquipmentContainer.create(p,x);
        if (id!=0) return null;
        MachineTile m=MachineBlock.at(w,x,y,z);
        return m!=null && m.canConfigure(p) ? new MachineContainer(p,m) : null;
    }
    @Override public Object getClientGuiElement(int id,EntityPlayer p,World w,int x,int y,int z) { return null; }
    public void openGuide(EntityPlayer player) {}
    public void preInit() {}
    public void init() {}
    public void postInit() {}
}
