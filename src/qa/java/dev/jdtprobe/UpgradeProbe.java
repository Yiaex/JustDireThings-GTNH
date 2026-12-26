// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtprobe;

import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.fluid.Fluids;
import dev.jdtgtnh.gear.*;
import dev.jdtgtnh.item.Creatures;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.Action;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.FluidStack;

import static dev.jdtgtnh.gear.Ability.*;
import static dev.jdtprobe.WorldProbe.*;

/** In-world ability checks on a survival player. Exercise consumers of installed upgrades as well as their tags. */
public final class UpgradeProbe {
    private final WorldServer w;
    private final EntityPlayerMP p;
    private final int x,y,z;
    private final List<Entity> spawned=new ArrayList<>();
    private int mining;
    UpgradeProbe(WorldServer w,EntityPlayerMP p) {
        this.w=w;this.p=p;
        x=MathHelper.floor_double(p.posX);y=MathHelper.floor_double(p.posY);z=MathHelper.floor_double(p.posZ);
    }
    private static int rf(ItemStack s){return ((Chargeable)s.getItem()).getEnergyStored(s);}
    private ItemStack equip(int slot,String part) {
        ItemStack s=full("eclipsealloy_"+part);
        p.inventory.armorInventory[slot]=s;
        return s;
    }
    private ItemStack hold(String id){
        ItemStack s=full(id);
        p.inventory.setInventorySlotContents(p.inventory.currentItem,s);
        return s;
    }
    private <T extends Entity> T spawn(T mob,double dx,double dz){
        mob.setPosition(p.posX+dx,p.posY,p.posZ+dz);
        if (!w.spawnEntityInWorld(mob)) throw new AssertionError("Failed spawn "+mob.getClass());
        spawned.add(mob);
        return mob;
    }
    void run(){
        float hp=p.getHealth();
        double motion=p.motionY;
        try {
            p.rotationPitch=p.rotationYaw=0;
            ActiveProbe.guards(p);
            wands();
            helmet();
            bootsAndLegs();
            tools();
            arrows();
            otherArmor();
            fieldTools();
        } finally {
            for(Entity e:spawned)e.setDead();
            for (Object e:w.getEntitiesWithinAABB(EntityArrow.class,p.boundingBox.expand(7,7,7)))
                ((EntityArrow)e).setDead();
            p.setHealth(hp);p.motionY=motion;p.setSneaking(false);
            w.setBlockToAir(x,y+1,z+1);
            w.setBlockToAir(x-2,y,z);
        }
    }
    private void wands() {
        double px=p.posX,py=p.posY,pz=p.posZ,vx=p.motionX,vy=p.motionY,vz=p.motionZ;
        boolean changed=p.velocityChanged;
        try {
            ItemStack moving=hold("eclipsegate_wand");
            test(Abilities.assign(moving,AIRBURST,35) && Abilities.assign(moving,VOIDSHIFT,-96)
                && !dev.jdtgtnh.gear.Controls.shortcut(p,36,true) && rf(moving)==100000,"P1-15 two active keys and unrelated key");
            Abilities.tag(moving).setInteger("JdtLevel.voidshift",3);
            // Travel accepts three higher landing positions. Block all four without
            // obstructing the horizontal eye ray, otherwise the target moves closer.
            for (int h:new int[]{0,2,3,4}) w.setBlock(x,y+h,z+3,Blocks.stone);
            ActiveProbe.denied(p,moving,VOIDSHIFT,"no collision-free landing");
            for (int h:new int[]{0,2,3,4}) w.setBlockToAir(x,y+h,z+3);
            w.setBlock(x,y+1,z+2,Blocks.bedrock);
            ActiveProbe.denied(p,moving,ECLIPSEGATE,"bedrock");
            w.setBlockToAir(x,y+1,z+2);
            Abilities.tag(moving).setInteger("JdtLevel.airburst",2);
            test(dev.jdtgtnh.gear.Controls.shortcut(p,35,true) && Math.abs(p.motionZ-2.5)<0.001 && rf(moving)==99500,
                "Air Burst level 2 changes velocity and costs 500 RF");
            Abilities.tag(moving).setInteger("JdtLevel.voidshift",3);
            test(dev.jdtgtnh.gear.Controls.shortcut(p,-96,true) && Math.abs(p.posZ-pz-3)<0.01 && rf(moving)==99350,
                "Void Shift travels three clear blocks for 150 RF");
        } finally {
            p.playerNetServerHandler.setPlayerLocation(px,py,pz,0F,0F);
            p.motionX=vx;p.motionY=vy;p.motionZ=vz;p.velocityChanged=changed;
        }
        ItemStack basic=hold("polymorphic_wand");
        Creatures.Wand first=(Creatures.Wand)basic.getItem();
        test(first.hasCustomEntity(basic) && first.createEntity(w,p,basic.copy()) instanceof LavaRepair,
            "Basic polymorphic wand uses the Lava Repair item entity");
        ItemStack stack=hold("polymorphic_wand_v2");
        Creatures.Wand wand=(Creatures.Wand)stack.getItem();
        wand.fill(stack,new FluidStack(Fluids.TYPES.get("polymorphic"),500),true);
        ActiveProbe.denied(p,stack,POLYMORPH_RANDOM,"no living target");
        p.rotationPitch=24;
        EntityPig pig=spawn(new EntityPig(w),0,2.5);
        test(!GearEffects.invoke(p,stack,POLYMORPH_TARGET) && !pig.isDead && rf(stack)==1000000 && wand.amount(stack)==500,
            "No sampled form prevents targeted polymorph without using fluid or RF");
        p.setSneaking(true);
        wand.itemInteractionForEntity(stack,p,pig);
        p.setSneaking(false);
        WorldProbe.out.println("P1-19 pig Forge keys "+pig.getEntityData().getKeySet());
        boolean random=GearEffects.invoke(p,stack,POLYMORPH_RANDOM);
        EntityLiving replacement=changedMob(pig);
        test(random && pig.isDead && replacement!=null && !(replacement instanceof EntityPig)
            && rf(stack)==999000 && wand.amount(stack)==400,
            "Random polymorph ignores recorded pig and charges 100 mB and 1000 RF");
        if(replacement!=null)replacement.setDead();
        EntitySheep sheep=spawn(new EntitySheep(w),0,2.5);
        boolean targeted=GearEffects.invoke(p,stack,POLYMORPH_TARGET);
        replacement=changedMob(sheep);
        test(targeted && sheep.isDead && replacement instanceof EntityPig && rf(stack)==949000 && wand.amount(stack)==150,
            "Targeted polymorph retains sampled pig and charges 250 mB and 50000 RF");
        if(replacement!=null)replacement.setDead();
        pig.setDead();sheep.setDead();
        p.rotationPitch=0;
    }
    private EntityLiving changedMob(EntityLiving original) {
        for(Object obj:w.getEntitiesWithinAABB(EntityLiving.class,original.boundingBox.expand(.1,.1,.1))) {
            EntityLiving mob=(EntityLiving)obj;
            if(mob!=original && mob.isEntityAlive() && mob.getDistanceSqToEntity(original)<.01) {
                spawned.add(mob);
                return mob;
            }
        }
        return null;
    }
    private void otherArmor() {
        int ticks=p.ticksExisted,air=p.getAir();
        boolean wet=p.isInWater(),ground=p.onGround;
        double px=p.posX,py=p.posY,pz=p.posZ;
        ItemStack helmet=equip(3,"helmet"),chest=equip(2,"chestplate"),legs=equip(1,"leggings");
        Abilities.toggle(chest,FLIGHT,false);
        ArmorEffects effects=new ArmorEffects();
        TickEvent.PlayerTickEvent event=new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p);
        try {
            p.ticksExisted-=ticks%10;
            p.setFire(2);
            p.setAir(90);
            ReflectionHelper.setPrivateValue(Entity.class,p,true,"inWater","field_70171_ac");
            effects.tick(event);
            test(!p.isBurning() && rf(chest)==495000,"Extinguish puts out fire and charges once");
            test(p.getAir()==300 && rf(helmet)==499500,"Water breathing replenishes air for 500 RF");
            test(p.isPotionActive(Potion.nightVision),"Night vision starts on a charged helmet");
            Abilities.toggle(helmet,NIGHTVISION,false);
            ReflectionHelper.setPrivateValue(Entity.class,p,false,"inWater","field_70171_ac");
            p.setSneaking(true);
            p.setPosition(x+0.5,y,z+0.68);
            p.onGround=true;
            w.setBlock(x,y,z+1,Blocks.stone);
            w.setBlock(x,y+1,z+1,Blocks.stone);
            effects.tick(event);
            test(!p.isPotionActive(Potion.nightVision),"Night vision ends when disabled");
            test(Math.abs(p.posZ-z-2.5)<0.01 && rf(legs)==450000 && !p.noClip,
                "Phase reaches clear landing beyond wall without leaving noclip enabled");
        } finally {
            w.setBlockToAir(x,y,z+1);w.setBlockToAir(x,y+1,z+1);
            p.ticksExisted=ticks;p.setAir(air);p.onGround=ground;p.setSneaking(false);
            ReflectionHelper.setPrivateValue(Entity.class,p,wet,"inWater","field_70171_ac");
            p.playerNetServerHandler.setPlayerLocation(px,py,pz,0F,0F);
            p.inventory.armorInventory[2]=null;
        }
    }
    private boolean denyPlace;
    @SubscribeEvent public void denyTill(PlayerInteractEvent e) {
        if(e.action==Action.RIGHT_CLICK_BLOCK && e.world==w && e.x==x-1 && e.y==y-1 && e.z==z-1)e.setCanceled(true);
    }
    @SubscribeEvent public void denySoil(BlockEvent.MultiPlaceEvent e) {
        if(denyPlace && e.world==w && e.player==p)e.setCanceled(true);
    }
    private void fieldTools(){
        w.setBlockToAir(x-2,y,z);
        MinecraftForge.EVENT_BUS.register(this);
        try {
            for (int radius=0;radius<=3;radius++) {
                ItemStack hoe=hold("eclipsealloy_hoe");
                Abilities.tag(hoe).setInteger("JdtLevel.hammer",radius);
                if(radius==0) Abilities.toggle(hoe,HAMMER,false);
                for(int i=-3;i<=3;i++)for(int k=-3;k<=3;k++) w.setBlock(x+i,y-1,z+k,Blocks.dirt,0,2);
                w.setBlock(x+1,y,z+1,Blocks.stone);
                if(radius==1) {
                    denyPlace=true;
                    boolean attempted=p.theItemInWorldManager.activateBlockOrUseItem(p,w,hoe,x,y-1,z,1,.5F,1,.5F);
                    denyPlace=false;
                    int rolledBack=0;
                    for(int i=-1;i<=1;i++)for(int k=-1;k<=1;k++)
                        if(w.getBlock(x+i,y-1,z+k)==Blocks.dirt && w.getTileEntity(x+i,y-1,z+k)==null)rolledBack++;
                    test(!attempted && rolledBack==9 && rf(hoe)==500000,"Denied 3x3 soil placement rolls back blocks, tiles and charge");
                }
                w.setBlock(x,y-1,z,radius==0?Blocks.grass:Blocks.farmland);
                boolean used=p.theItemInWorldManager.activateBlockOrUseItem(p,w,hoe,x,y-1,z,1,.5F,1,.5F);
                int tilled=0;
                for(int i=-3;i<=3;i++)for(int k=-3;k<=3;k++) if(w.getBlock(x+i,y-1,z+k)==Gear.SOIL[3])tilled++;
                test(used && tilled==(2*radius+1)*(2*radius+1)-(radius==0?0:2) && rf(hoe)==500000-50*tilled
                    && w.getBlock(x-1,y-1,z-1)==Blocks.dirt && w.getBlock(x+1,y-1,z+1)==Blocks.dirt,
                    "Hoe width "+(2*radius+1)+" skips protected and obstructed cells, tilled="+tilled+" RF="+rf(hoe));
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(this);
            w.setBlockToAir(x+1,y,z+1);
            for(int i=-3;i<=3;i++)for(int k=-3;k<=3;k++) w.setBlock(x+i,y-1,z+k,Blocks.quartz_block,0,2);
        }
        ItemStack paxel=hold("eclipsealloy_paxel");
        w.setBlock(x+1,y-1,z,Blocks.grass);
        w.setBlock(x+1,y,z,Blocks.tallgrass,1,3);
        test(GearEffects.invoke(p,paxel,LAWNMOWER) && w.isAirBlock(x+1,y,z),"Lawn Mower removes tall grass");
        w.setBlock(x+1,y-1,z,Blocks.quartz_block);
        ActiveProbe.denied(p,paxel,LAWNMOWER,"no grass");
        ActiveProbe.denied(p,paxel,LEAFBREAKER,"no leaves");
        w.setBlock(x,y+1,z+1,Blocks.leaves,4,3);
        w.setBlock(x+1,y+1,z+1,Blocks.leaves,4,3);
        test(GearEffects.invoke(p,paxel,LEAFBREAKER) && w.isAirBlock(x,y+1,z+1) && w.isAirBlock(x+1,y+1,z+1),
            "Leaf Breaker removes connected leaves in line of sight");
    }
    boolean mineNext(){
        // Each scenario breaks the first block through the GTNH item manager.
        // Check the extra blocks after the normal server end-tick handler has run.
        int tx=x+2,tz=z+1;
        switch(mining++) {
            case 0: {
                ItemStack pick=hold("eclipsealloy_pickaxe");
                Abilities.tag(pick).setInteger("JdtLevel.hammer",1);
                p.rotationPitch=90;
                for(int i=-1;i<=2;i++)for(int k=-1;k<=1;k++)w.setBlock(tx+i,y,tz+k,Blocks.stone);
                float speed=Blocks.stone.getPlayerRelativeBlockHardness(p,w,tx,y,tz);
                test(speed>=1,"Instant Break reaches one-tick speed: "+speed);
                test(mine(p,w,tx,y,tz),"Hammer starting block");
                break;
            }
            case 1: {
                int holes=0;
                for(int i=-1;i<=2;i++)for(int k=-1;k<=1;k++) {
                    if(w.isAirBlock(tx+i,y,tz+k))holes++;
                    w.setBlockToAir(tx+i,y,tz+k);
                }
                test(holes==9,"Hammer breaks just 3x3 cells: "+holes);
                hold("eclipsealloy_axe");
                for(int i=0;i<3;i++)w.setBlock(tx,y+i,tz,Blocks.log,0,3);
                w.setBlock(tx+1,y,tz,Blocks.log,1,3);
                test(mine(p,w,tx,y,tz),"Tree Feller starting log");
                break;
            }
            case 2: {
                test(w.isAirBlock(tx,y+1,tz) && w.isAirBlock(tx,y+2,tz) && w.getBlock(tx+1,y,tz)==Blocks.log,
                    "Tree Feller removes connected logs of the same type");
                w.setBlockToAir(tx+1,y,tz);
                ItemStack shovel=hold("eclipsealloy_shovel");
                Abilities.toggle(shovel,HAMMER,false);
                for(int i=0;i<3;i++)w.setBlock(tx,y+i,tz,Blocks.sand,0,3);
                w.setBlock(tx,y+3,tz,Blocks.stone);
                test(mine(p,w,tx,y,tz),"Sky Sweeper starting sand");
                break;
            }
            default:
                test(w.isAirBlock(tx,y+1,tz) && w.isAirBlock(tx,y+2,tz) && w.getBlock(tx,y+3,tz)==Blocks.stone,
                    "Sky Sweeper removes falling blocks only");
                return true;
        }
        return false;
    }
    private void helmet(){
        ItemStack s=equip(3,"helmet");
        test(!GearEffects.invoke(p,s,NOAI) && rf(s)==500000 && Abilities.remaining(s,NOAI,w.getTotalWorldTime())==0,
            "NOAI empty area leaves charge and cooldown untouched");
        EntityZombie mob=spawn(new EntityZombie(w),0,2.2);
        mob.setAttackTarget(p);
        w.setBlock(x,y+1,z+1,Blocks.stone);
        test(!GearEffects.invoke(p,s,STUPEFY) && rf(s)==500000,"Stupefy cannot see through a wall");
        w.setBlockToAir(x,y+1,z+1);
        boolean used=GearEffects.invoke(p,s,STUPEFY);
        mob.setAttackTarget(p);
        test(used && mob.getAttackTarget()==null && rf(s)==495000,"Stupefy forgets only the aimed mob at close range");
        ActiveProbe.recast(p,s,STUPEFY);
        Abilities.tag(s).setLong("JdtForgetUntil",w.getTotalWorldTime());
        mob.setAttackTarget(p);
        test(mob.getAttackTarget()==p,"Stupefy target can return after expiry");
        mob.setDead();
    }
    private void bootsAndLegs(){
        EntityZombie mob=spawn(new EntityZombie(w),2,0);
        mob.onGround=false;
        ItemStack boots=equip(0,"boots");
        ActiveProbe.denied(p,boots,EARTHQUAKE,"airborne target");
        mob.onGround=true;
        test(GearEffects.invoke(p,boots,EARTHQUAKE) && mob.isPotionActive(Potion.moveSlowdown)
            && mob.getActivePotionEffect(Potion.moveSlowdown).getAmplifier()==3 && rf(boots)==450000,
            "Earthquake slows grounded mob at 50000 RF");
        test(GearEffects.invoke(p,boots,GROUNDSTOMP) && mob.motionX>0 && mob.motionY>0 && rf(boots)==445000,
            "Ground Stomp moves mob away");
        ActiveProbe.recast(p,boots,EARTHQUAKE);
        ActiveProbe.recast(p,boots,GROUNDSTOMP);
        p.motionY=0;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(p));
        test(p.motionY>0.6,"Jump Boost changes actual vertical velocity");
        // GTNH reduces the distance before our handler. Compare the same fall without boots.
        p.inventory.armorInventory[0]=null;
        LivingFallEvent baseline=new LivingFallEvent(p,10);
        MinecraftForge.EVENT_BUS.post(baseline);
        p.inventory.armorInventory[0]=boots;
        LivingFallEvent fall=new LivingFallEvent(p,10);
        MinecraftForge.EVENT_BUS.post(fall);
        test(!baseline.isCanceled() && fall.isCanceled() && rf(boots)==445000-50*(int)baseline.distance,
            "Fall protection charges for actual distance: "+fall.isCanceled()+" RF="+rf(boots)+" baseline="+baseline.distance);
        ItemStack legs=equip(1,"leggings");
        test(GearEffects.invoke(p,legs,DECOY) && rf(legs)==495000,"Decoy starts and spends RF");
        ActiveProbe.recast(p,legs,DECOY);
        GearEffects.Decoy decoy=null;
        for(Object d:w.getEntitiesWithinAABB(GearEffects.Decoy.class,p.boundingBox.expand(1,1,1)))decoy=(GearEffects.Decoy)d;
        if(decoy!=null) {
            spawned.add(decoy);
            decoy.ticksExisted=1;
            decoy.onLivingUpdate();
        }
        test(decoy!=null && mob.getAttackTarget()==decoy,"Decoy redirects hostile AI");
        if (decoy!=null)decoy.setDead();
        mob.setDead();
        ItemStack chest=equip(2,"chestplate");
        test(ArmorEffects.timeProtected(p) && rf(chest)==495000,"Time protection paid by worn chest");
        int before=rf(chest);
        test(!p.attackEntityFrom(DamageSource.lava,4F) && rf(chest)==before-1000,"Lava immunity cancels fire damage");
        p.inventory.armorInventory[2]=null;
    }
    private void tools(){
        for(String id:new String[]{"celestigem_paxel","eclipsealloy_paxel","celestigem_sword","eclipsealloy_sword"}) {
            ItemStack s=hold(id);
            Ability a=id.endsWith("_paxel")?(id.startsWith("c")?ORESCANNER:OREXRAY):(id.startsWith("c")?MOBSCANNER:GLOWING);
            Abilities.bind(s,a);
            int old=rf(s);
            ForgeEventFactory.onPlayerInteract(p,Action.RIGHT_CLICK_AIR,0,0,0,-1,w);
            test(Scans.current(p,s)==a && rf(s)==old-a.energy,"Air interaction selects "+a+" on fully upgraded "+id);
            ActiveProbe.denied(p,s,a,"second scan in ten-tick lock");
        }
        ItemStack sword=p.getHeldItem();
        p.setHealth(p.getMaxHealth());
        ActiveProbe.denied(p,sword,CAUTERIZEWOUNDS,"full health");
        p.setHealth(p.getMaxHealth()-7);
        float before=p.getHealth();
        test(GearEffects.invoke(p,sword,CAUTERIZEWOUNDS) && p.getHealth()==before+6,"Cauterize Wounds heals six points");
        ActiveProbe.recast(p,sword,CAUTERIZEWOUNDS);
        EntityPig victim=new EntityPig(w);
        ArrayList<EntityItem> drops=new ArrayList<>();
        drops.add(new EntityItem(w,p.posX,p.posY,p.posZ,new ItemStack(Items.porkchop,2)));
        MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(victim,DamageSource.causePlayerDamage(p),drops,0,true,0));
        test(!drops.isEmpty() && drops.get(0).getEntityItem().getItem()==Items.cooked_porkchop &&
             drops.get(0).getEntityItem().stackSize==2,"Smoker processes mob drop stack");

        ItemStack pick=hold("eclipsealloy_pickaxe");
        w.setBlock(x-2,y,z,Blocks.chest);
        IInventory dest=(IInventory)w.getTileEntity(x-2,y,z);
        p.setSneaking(true);
        ForgeEventFactory.onPlayerInteract(p,Action.RIGHT_CLICK_BLOCK,x-2,y,z,1,w);
        p.setSneaking(false);
        ArrayList<ItemStack> ore=new ArrayList<>();
        ore.add(new ItemStack(Content.raw[0],3));
        ItemStack metal=FurnaceRecipes.instance().getSmeltingResult(ore.get(0));
        MinecraftForge.EVENT_BUS.post(new BlockEvent.HarvestDropsEvent(x,y,z-1,w,Content.ores[0],0,0,1,ore,p,false));
        ItemStack received=dest.getStackInSlot(0);
        test(metal!=null && received!=null && received.isItemEqual(metal) && received.stackSize==metal.stackSize*3 &&
             ore.isEmpty() && rf(pick)==499850,"Smelter then Drop Teleport delivers three cooked drops exactly once: recipe="
             +metal+" linked="+Abilities.tag(pick).hasKey("JdtDestination")+" chest="+received+" left="+ore+" RF="+rf(pick));
        w.setBlockToAir(x-2,y,z);
        for(net.minecraft.block.Block block:new net.minecraft.block.Block[]{FieldProbe.compressedChest(),Blocks.furnace}) {
            w.setBlock(x-2,y,z,block);
            IInventory box=(IInventory)w.getTileEntity(x-2,y,z);
            p.setSneaking(true);
            ForgeEventFactory.onPlayerInteract(p,Action.RIGHT_CLICK_BLOCK,x-2,y,z,1,w);
            p.setSneaking(false);
            ore.clear();ore.add(new ItemStack(Items.stick,3));
            int power=rf(pick);
            MinecraftForge.EVENT_BUS.post(new BlockEvent.HarvestDropsEvent(x,y,z-1,w,Blocks.stone,0,0,1,ore,p,false));
            test(ore.isEmpty() && box.getStackInSlot(0)!=null && box.getStackInSlot(0).stackSize==3 && rf(pick)==power-100,
                "P1-16 bind top and deliver "+block.getClass().getSimpleName());
            if (block==Blocks.furnace) {
                box.getStackInSlot(0).stackSize=64;
                ore.add(new ItemStack(Items.stick));power=rf(pick);
                MinecraftForge.EVENT_BUS.post(new BlockEvent.HarvestDropsEvent(x,y,z-1,w,Blocks.stone,0,0,1,ore,p,false));
                test(ore.size()==1 && rf(pick)==power,"P1-16 full slot free");
                ore.clear();
                p.setSneaking(true);
                ForgeEventFactory.onPlayerInteract(p,Action.RIGHT_CLICK_BLOCK,x-2,y,z,0,w);
                p.setSneaking(false);
                power=rf(pick);
                ore.add(new ItemStack(Items.apple));
                MinecraftForge.EVENT_BUS.post(new BlockEvent.HarvestDropsEvent(x,y,z-1,w,Blocks.stone,0,0,1,ore,p,false));
                test(ore.size()==1 && rf(pick)==power,"P1-16 denied face free");
            }
            w.setBlockToAir(x-2,y,z);
        }
    }
    private void arrows(){
        ItemStack bow=hold("bow_eclipsealloy");
        ItemStack can=full("potion_canister");
        Abilities.tag(can).setTag("JdtPotion",new ItemStack(Items.potionitem,1,8194).writeToNBT(new NBTTagCompound()));
        Abilities.tag(can).setInteger("JdtPotionMB",250);
        BowSlots slots=new BowSlots(bow);
        slots.setInventorySlotContents(0,can);slots.save(bow);
        test(GearEffects.invoke(p,bow,EPICARROW) && rf(bow)==400000
             && !GearEffects.invoke(p,bow,EPICARROW),"Epic Arrow arms one shot only");
        EntityPig target=spawn(new EntityPig(w),0,-2);
        EntityPig nearby=spawn(new EntityPig(w),1,-2);
        EntityArrow a=new EntityArrow(w,p,1F);
        a.setPosition(target.posX,target.posY+0.4,target.posZ);
        w.spawnEntityInWorld(a);spawned.add(a);
        NBTTagCompound n=a.getEntityData().getCompoundTag("JdtArrow");
        test(n.getBoolean("phase") && n.getBoolean("home") && a.getDamage()==20 && n.getInteger("chain")==10
             && Abilities.remaining(bow,EPICARROW,w.getTotalWorldTime())==2400,"Epic, homing and phasing arrow launch");
        ActiveProbe.recast(p,bow,EPICARROW);
        test(n.getBoolean("direct") && n.getBoolean("splash") && n.getBoolean("linger")
            && new BowSlots(bow).getStackInSlot(0).getTagCompound().getInteger("JdtPotionMB")==150 && rf(bow)==346700,
            "Potion arrow, Splash and Lingering consume 100 mB per canister and correct RF");
        target.attackEntityFrom(DamageSource.causeArrowDamage(a,p),1);
        test(target.isPotionActive(Potion.moveSpeed) && nearby.isPotionActive(Potion.moveSpeed),
            "Real arrow damage applies direct and splash effects");
    }
}
