package dev.jdtprobe;

import dev.jdtgtnh.machine.*;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.gear.*;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.item.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import static dev.jdtgtnh.machine.MachineKind.*;
import static dev.jdtprobe.WorldProbe.*;

final class P1Probe {
    static void save(WorldServer w,EntityPlayerMP p,MachineTile h) {
        ItemStack helm=full("eclipsealloy_helmet");
        Abilities.install(helm,Ability.STUPEFY);Abilities.install(helm,Ability.NOAI);
        Abilities.bind(helm,Ability.NOAI);
        test(Abilities.assign(helm,Ability.STUPEFY,35) && !Abilities.assign(helm,Ability.NOAI,35)
            && Abilities.assign(helm,Ability.NOAI,-96),"P1-15 two shortcuts with collision guard");
        h.setInventorySlotContents(39,helm);
        h.remember(22);
        EntityArrow arrow=new EntityArrow(w);
        arrow.setPosition(h.xCoord+0.5,h.yCoord+1,h.zCoord+0.5);
        ArrowEffects.Clouds.of(w).add(arrow,new ItemStack(Items.potionitem,1,8194),p);
        ItemStack ball=new ItemStack(Content.find("creaturecatcher"));
        EntityPig pig=new EntityPig(w);pig.setPosition(arrow.posX,arrow.posY+2,arrow.posZ);
        w.spawnEntityInWorld(pig);
        test(dev.jdtgtnh.item.Creatures.capture(ball,pig,p) && pig.isDead,"P1-19 save captured pig");
        h.setInventorySlotContents(23,ball);h.markDirty();
    }
    static void reload(WorldServer w,EntityPlayerMP p,MachineTile h) {
        ItemStack helm=h.getStackInSlot(39);
        test(helm!=null && Abilities.shortcut(helm,Ability.STUPEFY)==35 && Abilities.shortcut(helm,Ability.NOAI)==-96
            && Abilities.bound(helm)==Ability.NOAI && Abilities.assign(helm,Ability.NOAI,0) && Abilities.shortcut(helm,Ability.NOAI)==0,"P1-15 legacy + keys after restart");
        test(h.minimum(22)==13,"P1-06 template after restart");
        NBTTagCompound n=new NBTTagCompound();
        ArrowEffects.Clouds.of(w).writeToNBT(n);
        boolean found=false;
        net.minecraft.nbt.NBTTagList list=n.getTagList("clouds",10);
        for(int i=0;i<list.tagCount();i++) {
            NBTTagCompound c=list.getCompoundTagAt(i);
            if(c.getDouble("y")==h.yCoord+1 && c.getInteger("life")>0 && c.getInteger("life")<200
                    && ItemStack.loadItemStackFromNBT(c.getCompoundTag("item")).getMetadata()==8194) found=true;
        }
        test(found,"P1-17 saved potion and remaining ticks");
        ItemStack ball=h.getStackInSlot(23);
        test(ball!=null && dev.jdtgtnh.item.Creatures.release(ball,w,p,h.xCoord+0.5,h.yCoord+3,h.zCoord+0.5)
            && !dev.jdtgtnh.item.Creatures.release(ball,w,p,h.xCoord+0.5,h.yCoord+3,h.zCoord+0.5),"P1-19 one release after restart");
    }
    static void portal(WorldServer w,EntityPlayerMP p,int x,int y,int z) {
        for(net.minecraftforge.common.util.ForgeDirection entry:net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS)
            for(net.minecraftforge.common.util.ForgeDirection exit:net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS) {
                net.minecraft.util.Vec3 v=dev.jdtgtnh.item.Portals.rotate(net.minecraft.util.Vec3.createVectorHelper(
                    -entry.offsetX,-entry.offsetY,-entry.offsetZ),entry,exit);
                test(v.xCoord==exit.offsetX && v.yCoord==exit.offsetY && v.zCoord==exit.offsetZ,"P1-18 "+entry+" to "+exit);
            }
        String key=java.util.UUID.randomUUID().toString();
        dev.jdtgtnh.item.Portals.Hole entrance=dev.jdtgtnh.item.Portals.open(w,x+0.5,y,z+0.5,key,0,net.minecraftforge.common.util.ForgeDirection.NORTH,null,false);
        dev.jdtgtnh.item.Portals.Hole exit=dev.jdtgtnh.item.Portals.open(w,x+4.5,y,z+0.5,key,1,net.minecraftforge.common.util.ForgeDirection.UP,null,false);
        EntityPig pig=new EntityPig(w);pig.setLocationAndAngles(x+0.5,y,z+0.5,0,0);pig.motionZ=0.8;
        w.spawnEntityInWorld(pig);
        w.setBlock(x+4,y,z,Blocks.stone);entrance.onUpdate();
        test(pig.posX==x+0.5 && !pig.isDead,"P1-18 obstructed");
        w.setBlockToAir(x+4,y,z);entrance.onUpdate();exit.onUpdate();
        test(pig.posX==x+4.5 && pig.motionY==0.8 && pig.rotationPitch< -89,"P1-18 upward gaze speed cooldown");
        entrance.setDead();exit.setDead();
        ItemStack wand=full("polymorphic_wand_v2");
        dev.jdtgtnh.item.Creatures.Wand tool=(dev.jdtgtnh.item.Creatures.Wand)wand.getItem();
        tool.fill(wand,new net.minecraftforge.fluids.FluidStack(dev.jdtgtnh.fluid.Fluids.TYPES.get("polymorphic"),500),true);
        pig.getEntityData().setString("unique","kept");
        test(!tool.change(wand,p,pig,Ability.POLYMORPH_RANDOM) && !pig.isDead && tool.amount(wand)==500,"P1-19 reject custom data");
        EntityWolf dog=new EntityWolf(w);dog.setPosition(pig.posX,y,pig.posZ);dog.setTamed(true);
        ItemStack ball=new ItemStack(Content.find("creaturecatcher"));
        test(!dev.jdtgtnh.item.Creatures.capture(ball,dog,p),"P1-19 reject pet");
        net.minecraft.entity.boss.EntityWither boss=new net.minecraft.entity.boss.EntityWither(w);
        boss.setPosition(pig.posX,y,pig.posZ);
        test(!dev.jdtgtnh.item.Creatures.capture(ball,boss,p),"P1-19 reject boss");
        EntityHorse horse=new EntityHorse(w);horse.setPosition(pig.posX,y,pig.posZ);horse.setChested(true);
        test(!dev.jdtgtnh.item.Creatures.capture(ball,horse,p),"P1-19 reject storage horse");
        pig.ridingEntity=dog;
        test(!dev.jdtgtnh.item.Creatures.capture(ball,pig,p),"P1-19 reject mounted");
        pig.ridingEntity=null;pig.setDead();
    }
    static void run(WorldServer w,EntityPlayerMP p) {
        EntityArrow probe=new EntityArrow(w);probe.shootingEntity=p;
        NBTTagCompound homing=new NBTTagCompound();
        EntityWolf pet=new EntityWolf(w);pet.setTamed(true);
        EntityWolf wolf=new EntityWolf(w);
        // The restart fixture can have Mind Fog equipped. A distant mob at (0,0,0)
        // would lose its aggro before the homing policy has a chance to read it.
        wolf.setPosition(p.posX+0.5,p.posY,p.posZ);
        pet.setPosition(p.posX,p.posY,p.posZ+0.5);
        test(!ArrowEffects.eligible(wolf,probe,homing),"P1-17 peaceful neutral");
        wolf.setAttackTarget(p);pet.setAttackTarget(p);
        test(wolf.getAttackTarget()==p && ArrowEffects.eligible(wolf,probe,homing),"P1-17 provoked neutral");
        test(!ArrowEffects.eligible(pet,probe,homing),"P1-17 pet protection");
        homing.setBoolean("hit"+wolf.getUniqueID(),true);
        test(!ArrowEffects.eligible(wolf,probe,homing),"P1-17 hit UUID");
        int x=(int)p.posX,y=195,z=(int)p.posZ;
        for(int i=-1;i<=10;i++) for(int k=-1;k<=5;k++) w.setBlockToAir(x+i,y,z+k);
        portal(w,p,x,y+5,z);
        MachineTile t=machine(w,SENSOR_2,x,y,z,5);
        t.rf=5000;
        t.settings.size=new int[]{4,1,4};
        t.settings.offset=new int[]{1,0,1};
        t.settings.amount=15;t.settings.strong=true;
        for(int count:new int[]{0,1,15,16}) {
            for(int i=0;i<count;i++) w.setBlock(x+1+i%4,y,z+i/4,Blocks.stone);
            for(int op=1;op<=3;op++) {
                t.settings.compare=op;
                MachineActions.run(t);
                int want=(op==1?count>15:op==2?count<15:count==15)?15:0;
                test(t.signal==want && t.kind.block.isProvidingStrongPower(w,x,y,z,1)==want,"P1-08 "+count+" compare "+op);
            }
        }
        t.settings.strong=false;
        test(t.kind.block.isProvidingStrongPower(w,x,y,z,1)==0,"P1-08 weak");
        t.settings.size=new int[]{1,1,1};t.settings.offset=new int[3];
        t.settings.compare=0;t.settings.amount=1;
        w.setBlock(x+1,y,z,Blocks.water,0,2);
        t.settings.mode=6;t.settings.liquid=1;
        MachineActions.run(t);boolean source=t.signal==15;
        t.settings.liquid=2;MachineActions.run(t);
        test(source && t.signal==0,"P1-08 liquid");
        w.setBlock(x+1,y,z,Blocks.wool,4,2);t.settings.mode=0;t.settings.damage=true;
        t.settings.filter[0]=new ItemStack(Blocks.wool,1,5);MachineActions.run(t);
        boolean misses=t.signal==0;
        t.settings.filter[0]=new ItemStack(Blocks.wool,1,4);MachineActions.run(t);
        test(misses && t.signal==15,"P1-08 exact metadata");
        t.rf=0;t.updateEntity();test(t.signal==0,"P1-08 power off");
        w.setBlockToAir(x+1,y,z);
        t.settings.filter[0]=new ItemStack(Items.iron_pickaxe,1,3);
        t.settings.damage=true;
        test(!t.settings.accepts(new ItemStack(Items.iron_pickaxe,1,4)),"P1-20 damage");
        ItemStack seeds=new ItemStack(Items.wheat_seeds);
        seeds.setTagCompound(new NBTTagCompound());seeds.getTagCompound().setInteger("growth",3);
        t.settings.filter[0]=seeds.copy();seeds.getTagCompound().setInteger("growth",4);
        t.settings.matchNBT=true;
        test(!t.settings.accepts(seeds),"P1-20 seed data");
        t.settings.filter[0]=new ItemStack(Content.find("creaturecatcher"));
        EntitySheep sheep=new EntitySheep(w);sheep.setFleeceColor(3);
        NBTTagCompound data=new NBTTagCompound();
        sheep.writeToNBTOptional(data);
        t.settings.filter[0].setTagCompound(new NBTTagCompound());
        t.settings.filter[0].getTagCompound().setTag("JdtCreature",data);
        t.settings.matchNBT=true;
        EntitySheep other=new EntitySheep(w);other.setFleeceColor(3);
        boolean same=t.settings.acceptsMob(other);other.setFleeceColor(2);
        test(same && !t.settings.acceptsMob(other),"P1-20 normalized sheep");
        t.settings.blacklist=true;
        test(t.settings.acceptsMob(other) && !t.settings.acceptsMob(sheep),"P1-20 inverse");
        MachineTile dst=machine(w,SENSOR_2,x+5,y,z,5);
        dst.settings.interval=23;dst.settings.redstone=2;dst.settings.size[0]=2;
        NBTTagCompound profile=new NBTTagCompound();
        profile.setInteger("sections",4);profile.setTag("profile",t.settings.save(true));
        MachineTool.paste(dst,profile);
        test(dst.settings.interval==23 && dst.settings.redstone==2 && dst.settings.size[0]==2 && dst.settings.blacklist && dst.settings.filter[0]!=null,"P1-12 filter alone");
        EntityPig baby=new EntityPig(w);baby.setGrowingAge(-400);baby.setPosition(x+1.5,y,z+0.5);
        w.spawnEntityInWorld(baby);
        t.rf=1000;t.settings.filter[0]=null;t.settings.blacklist=false;
        t.settings.mode=7;MachineActions.run(t);boolean young=t.signal==15;
        t.settings.mode=8;MachineActions.run(t);
        test(young && t.signal==0,"P1-08 child versus adult");
        baby.setDead();
        MachineTile click=machine(w,CLICKER,x,y,z,5);click.owner=p.getUniqueID();
        w.setBlock(x+1,y,z,Blocks.lever,5,2);
        test(MachineActions.run(click),"P1-09 empty hand lever");
        w.setBlockToAir(x+1,y,z);
        click.settings.mode=1;click.settings.hold=40;click.settings.sneaking=true;
        click.setInventorySlotContents(0,new ItemStack(Items.apple,2));
        boolean started=MachineActions.run(click);
        for(int i=0;i<32;i++) click.updateEntity();
        test(started && matches(click.getStackInSlot(0),new ItemStack(Items.apple)) && !click.actor.isUsingItem(),"P1-09 food start="+started+" left="+click.getStackInSlot(0)+" using="+click.actor.isUsingItem());
        click.settings.hold=20;
        click.setInventorySlotContents(0,new ItemStack(Items.bow));
        click.setInventorySlotContents(1,new ItemStack(Items.arrow,2));
        MachineActions.run(click);click.settings.redstone=1;click.updateEntity();
        test(!click.actor.isUsingItem() && click.getStackInSlot(1).stackSize==2,"P1-09 redstone cancel");
        click.settings.redstone=0;MachineActions.run(click);click.onChunkUnload();
        test(!click.actor.isUsingItem() && click.getStackInSlot(1).stackSize==2,"P1-09 unload cancel");
        MachineActions.run(click);
        for(int i=0;i<20;i++) click.updateEntity();
        test(click.getStackInSlot(1)!=null && click.getStackInSlot(1).stackSize==1 && !w.getEntitiesWithinAABB(EntityArrow.class,click.area().expand(2,2,2)).isEmpty(),"P1-09 bow");
        click.setInventorySlotContents(0,null);click.setInventorySlotContents(1,null);
        click.settings.left=true;click.settings.mode=4;click.settings.sneaking=false;
        EntityPig adult=new EntityPig(w);adult.setPosition(x+1.5,y,z+0.5);w.spawnEntityInWorld(adult);
        float hp=adult.getHealth();
        test(MachineActions.run(click) && adult.getHealth()<hp,"P1-09 regular attack");
        adult.setDead();
        MachineTile drop=machine(w,DROPPER,x,y,z,5);
        for (int delay:new int[]{0,20}) {
            drop.settings.delay=delay;
            drop.setInventorySlotContents(0,new ItemStack(Items.apple));
            MachineActions.run(drop);
            boolean found=false;
            for (Object obj:w.getEntitiesWithinAABB(EntityItem.class,drop.area())) {
                EntityItem e=(EntityItem)obj;
                if(!e.isDead && e.delayBeforeCanPickup==delay) {found=true;e.setDead();}
            }
            test(found && drop.getStackInSlot(0)==null,"P1-10 delay "+delay);
        }
        MachineTile collector=machine(w,COLLECTOR,x+4,y,z+4,1);
        w.setBlock(x+4,y-1,z+4,FieldProbe.compressedChest(),0,3);
        collector.settings.particles=false;
        collector.settings.filter[0]=new ItemStack(Items.apple);
        net.minecraft.inventory.IInventory inv=collector.collectorTarget();
        for (int mode=0;mode<=1;mode++) for (int delay:new int[]{0,20}) {
            collector.settings.mode=mode;
            EntityItem sample=new EntityItem(w,x+4.5,y+0.5,z+4.5,new ItemStack(Items.apple,3));
            sample.delayBeforeCanPickup=delay;
            w.spawnEntityInWorld(sample);
            boolean moved=MachineActions.run(collector);
            test(moved==(mode==0 || delay==0) && sample.isDead==moved,"P1-10 delay matrix "+mode+"/"+delay);
            if (!moved) {sample.delayBeforeCanPickup=0;MachineActions.run(collector);}
        }
        test(inv!=null && inv.getStackInSlot(0)!=null && inv.getStackInSlot(0).stackSize==12,"P1-10 particles off 12 apples");
        w.setBlockToAir(x+4,y-1,z+4);
        MachineTile first=machine(w,SWAPPER_2,x,y,z,5),second=machine(w,SWAPPER_2,x+5,y,z,5);
        first.owner=second.owner=p.getUniqueID();first.link(second);
        first.settings.mode=1;first.settings.target=5;first.rf=1000;
        EntityItem item=new EntityItem(w,x+1.5,y+0.4,z+0.5,new ItemStack(Items.apple));
        w.spawnEntityInWorld(item);
        test(MachineActions.run(first) && item.posX==x+6.5,"P1-11 item");
        item.setDead();
        first=machine(w,SWAPPER_2,x,y,z,5);second=machine(w,SWAPPER_2,x+5,y,z,5);
        first.owner=second.owner=p.getUniqueID();first.link(second);
        first.settings.mode=1;first.settings.target=3;first.rf=1000;
        int[] real=first.partner;
        first.partner=new int[]{0,18000000,y,18000000};
        test(!MachineActions.run(first) && !w.blockExists(18000000,y,18000000),"P1-11 unloaded partner stays unloaded");
        first.partner=real;
        second.settings.offset[0]=-5;
        test(!MachineActions.run(first) && first.rf==1000,"P1-11 overlap");
        second.settings.offset[0]=0;
        first.settings.size[2]=2;
        test(!MachineActions.run(first) && first.rf==1000,"P1-11 mismatch");
        second.settings.size[2]=2;first.settings.offset[2]=1;second.settings.offset[2]=2;
        EntityPig youngPig=new EntityPig(w);youngPig.setPosition(x+1.5,y,z+1.5);youngPig.setGrowingAge(-1000);w.spawnEntityInWorld(youngPig);
        EntityPig oldPig=new EntityPig(w);oldPig.setPosition(x+1.5,y,z+2.5);w.spawnEntityInWorld(oldPig);
        test(MachineActions.run(first) && youngPig.posX==x+6.5 && youngPig.posZ==z+2.5 && oldPig.posX==x+1.5,"P1-11 baby only offset even");
        youngPig.setDead();oldPig.setDead();
        MachineTile tx=machine(w,TRANSMITTER,x,y,z,5),peer=machine(w,TRANSMITTER,x+1,y,z,5);
        MachineTile load=machine(w,PLACER_2,x+2,y,z,5);
        tx.settings.size=peer.settings.size=new int[]{3,1,1};
        tx.owner=peer.owner=p.getUniqueID();
        tx.settings.balance=peer.settings.balance=tx.settings.discharge=true;
        ItemStack cell=full("time_wand");
        tx.setInventorySlotContents(0,cell);
        cofh.api.energy.IEnergyContainerItem battery=(cofh.api.energy.IEnergyContainerItem)cell.getItem();
        int energy=battery.getEnergyStored(cell);
        tx.updateEntity();
        test(tx.rf==500 && peer.rf==495 && energy-battery.getEnergyStored(cell)==1000,"P1-13 battery and balance loss");
        peer.updateEntity();tx.updateEntity();
        test(load.rf==490 && peer.rf==0 && tx.rf==500 && energy-battery.getEnergyStored(cell)==1000,"P1-13 load and tick budget");
        MachineTile xp=machine(w,XP,x+4,y,z,1);
        EntityXPOrb orb=new EntityXPOrb(w,x+4.5,y+0.5,z+0.5,7);w.spawnEntityInWorld(orb);
        xp.settings.orbs=false;
        test(!MachineActions.run(xp) && !orb.isDead,"P1-14 orbs disabled");
        xp.settings.orbs=true;xp.settings.particles=false;
        test(MachineActions.run(xp) && orb.isDead && xp.tank.getFluidAmount()==140,"P1-14 orbs alone");
        xp.tank.getFluid().amount=xp.kind.tank-19;
        int saved=Experience.total(p);Experience.set(p,40);
        test(!Experience.transfer(xp,p,1) && Experience.total(p)==40,"P1-14 full tank");
        Experience.set(p,saved);
        for(int i=-1;i<=10;i++) for(int k=-1;k<=5;k++) w.setBlockToAir(x+i,y,z+k);
    }
}
