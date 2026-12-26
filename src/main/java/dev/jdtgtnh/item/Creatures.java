package dev.jdtgtnh.item;

import dev.jdtgtnh.Balance;

import java.util.List;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.PortConfig;
import dev.jdtgtnh.world.Claims;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.JdtSounds;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.world.Travel;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

public final class Creatures {
    private static final String CAPTURE="JdtCreature";
    private Creatures() {}
    public static void register() {
        Content.item("creaturecatcher",new Catcher());
        Wand first=Content.item("polymorphic_wand",new Wand(false));
        Wand second=Content.item("polymorphic_wand_v2",new Wand(true));
        Abilities.support(first,Ability.POLYMORPH_RANDOM);
        Abilities.support(first,Ability.LAVAREPAIR);
        Abilities.support(second,Ability.POLYMORPH_TARGET);
        Abilities.support(second,Ability.POLYMORPH_RANDOM);
        EntityRegistry.registerModEntity(Ball.class,"jdt_creature_catcher",2,JustDireThings.instance,64,2,true);
    }
    private static boolean valid(EntityLiving mob,EntityPlayer p) {
        if (p==null || p instanceof FakePlayer || mob instanceof IBossDisplayData || mob instanceof IInventory
            || !mob.isEntityAlive() || mob.getParts()!=null || mob.getLeashed() || mob.ridingEntity!=null || mob.riddenByEntity!=null
            || mob instanceof net.minecraft.entity.passive.EntityHorse
            || mob instanceof EntityTameable && ((EntityTameable)mob).isTamed()) return false;
        int x=MathHelper.floor_double(mob.posX), y=MathHelper.floor_double(mob.posY), z=MathHelper.floor_double(mob.posZ);
        return mob.worldObj==p.worldObj && Claims.permits(p.worldObj,x,y,z,p.getUniqueID()) && WorldAccess.loaded(p.worldObj,x,y,z) && p.worldObj.canMineBlock(p,x,y,z)
            && p.canPlayerEdit(x,y,z,1,p.getHeldItem()) && EntityList.getEntityString(mob)!=null;
    }
    public static boolean capture(ItemStack stack,EntityLiving mob,EntityPlayer p) {
        if (!PortConfig.capturable.contains("*") && !PortConfig.capturable.contains(EntityList.getEntityString(mob))) return false;
        if (mob.worldObj.isRemote || !valid(mob,p) || stack.stackSize!=1 || stack.hasTagCompound() && stack.getTagCompound().hasKey(CAPTURE)) return false;
        NBTTagCompound data=new NBTTagCompound();
        if (!mob.writeToNBTOptional(data) || !data.hasKey("id")) return false;
        // Bound the data that travels through the legacy ItemStack packet.
        if (data.toString().length()>26000) return false;
        Abilities.tag(stack).setTag(CAPTURE,data);
        mob.setDead();
        return true;
    }
    public static boolean release(ItemStack s,World w,EntityPlayer p,double x,double y,double z) {
        if (w.isRemote || p==null || p instanceof FakePlayer || p.worldObj!=w || !s.hasTagCompound() || !s.getTagCompound().hasKey(CAPTURE,10)) return false;
        int bx=MathHelper.floor_double(x),by=MathHelper.floor_double(y),bz=MathHelper.floor_double(z);
        if (!Claims.permits(w,bx,by,bz,p.getUniqueID()) || !WorldAccess.loaded(w,bx,by,bz) || !w.canMineBlock(p,bx,by,bz) || !p.canPlayerEdit(bx,by,bz,1,s)) return false;
        NBTTagCompound data=(NBTTagCompound)s.getTagCompound().getCompoundTag(CAPTURE).copy();
        if (data.hasKey("Riding") || data.hasKey("Passengers")) return false;
        Entity mob=EntityList.createEntityFromNBT(data,w);
        if (!(mob instanceof EntityLiving) || mob instanceof IBossDisplayData || mob instanceof IInventory || !mob.isEntityAlive()) return false;
        mob.dimension=w.provider.dimensionId;
        mob.setLocationAndAngles(x,y,z,mob.rotationYaw,mob.rotationPitch);
        mob.motionX=mob.motionY=mob.motionZ=0;
        mob.fallDistance=0;
        if (!Travel.fits(w,mob,x,y,z) || !w.checkNoEntityCollision(mob.boundingBox) || !w.spawnEntityInWorld(mob)) return false;
        s.getTagCompound().removeTag(CAPTURE);
        return true;
    }
    public static final class Catcher extends Portable {
        public Catcher(){ super("catch_hint"); }
        @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
            if (w.isRemote || p instanceof FakePlayer || s.stackSize!=1) return s;
            if (w.spawnEntityInWorld(new Ball(w,p,s))) {
                w.playSoundAtEntity(p,"random.bow",0.5F,1.2F);
                // Even a creative player must not retain a second copy of a captured mob.
                s.stackSize=0;
                return null;
            }
            return s;
        }
        @Override @SideOnly(Side.CLIENT) public boolean hasEffect(ItemStack s,int pass){return s.hasTagCompound() && s.getTagCompound().hasKey(CAPTURE);}
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
        public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean more) {
            if (s.hasTagCompound() && s.getTagCompound().hasKey(CAPTURE)) lines.add("§a"+s.getTagCompound().getCompoundTag(CAPTURE).getString("id"));
            super.addInformation(s,p,lines,more);
        }
    }
    public static final class Ball extends EntityThrowable {
        private ItemStack carried;
        public Ball(World w){super(w);}
        public Ball(World w,EntityPlayer p,ItemStack s){super(w,p);carried=s.copy();}
        @Override public void onUpdate() {
            super.onUpdate();
            if (!worldObj.isRemote && !isDead && (ticksExisted>160 || posY<1)) finish();
        }
        @Override protected void onImpact(MovingObjectPosition hit) {
            if (worldObj.isRemote || carried==null || isDead) return;
            if (getThrower() instanceof EntityPlayer) {
                EntityPlayer p=(EntityPlayer)getThrower();
                if (carried.hasTagCompound() && carried.getTagCompound().hasKey(CAPTURE)) {
                    net.minecraftforge.common.util.ForgeDirection d=net.minecraftforge.common.util.ForgeDirection.getOrientation(hit.sideHit);
                    if (hit.entityHit==null) release(carried,worldObj,p,hit.blockX+d.offsetX+0.5,hit.blockY+d.offsetY,hit.blockZ+d.offsetZ+0.5);
                } else if (hit.entityHit instanceof EntityLiving) capture(carried,(EntityLiving)hit.entityHit,p);
            }
            finish();
        }
        private void finish() {
            if (carried!=null) {
                if (getThrower() instanceof EntityPlayer && getThrower().isEntityAlive() && getThrower().worldObj==worldObj
                    && ((EntityPlayer)getThrower()).inventory.addItemStackToInventory(carried)) {
                    ((EntityPlayer)getThrower()).inventory.markDirty();
                } else if (carried.stackSize>0) entityDropItem(carried,0.2F);
                carried=null;
            }
            setDead();
        }
        @Override public void writeEntityToNBT(NBTTagCompound n) {
            super.writeEntityToNBT(n);
            if (carried!=null) n.setTag("stack",carried.writeToNBT(new NBTTagCompound()));
        }
        @Override public void readEntityFromNBT(NBTTagCompound n) {
            super.readEntityFromNBT(n);
            carried=ItemStack.loadItemStackFromNBT(n.getCompoundTag("stack"));
            if (carried==null || !(carried.getItem() instanceof Catcher)) setDead();
        }
    }
    private static boolean fragile(EntityLiving mob) {
        if (mob instanceof EntitySheep && ((EntitySheep)mob).getSheared()) return true;
        if (mob instanceof net.minecraft.entity.passive.EntityPig && ((net.minecraft.entity.passive.EntityPig)mob).getSaddled()) return true;
        // Witchery records original dimensions on ordinary GTNH mobs at spawn.
        // Never erase other Forge data or copy the old species' dimensions.
        for (Object key:mob.getEntityData().getKeySet())
            if (!"WITCInitialHeight".equals(key) && !"WITCInitialWidth".equals(key)) return true;
        if (!mob.getActivePotionEffects().isEmpty()) return true;
        for (int i=0;i<5;i++) if (mob.getEquipmentInSlot(i)!=null) return true;
        return false;
    }
    public static final class Wand extends Vessel implements Chargeable {
        private final boolean advanced;
        public Wand(boolean high) {
            super(high?"poly2_hint":"poly_hint",high?8000:2000,"polymorphic");
            advanced=high;
            setFull3D();
            if (!high) setMaxDurability(200);
        }
        @Override public int capacity(){return advanced?1000000:0;}
        @Override public boolean hasCustomEntity(ItemStack s){return Abilities.active(s,Ability.LAVAREPAIR);}
        @Override public Entity createEntity(World w,Entity old,ItemStack s){
            return new dev.jdtgtnh.gear.LavaRepair(w,old,s);
        }
        @Override public boolean onLeftClickEntity(ItemStack s,EntityPlayer p,Entity target) {
            if (target instanceof EntityLiving) itemInteractionForEntity(s,p,(EntityLiving)target);
            return true;
        }
        @Override public boolean itemInteractionForEntity(ItemStack s,EntityPlayer p,EntityLivingBase target) {
            return change(s,p,target,null);
        }
        /** Direct interactions use the recorded form. The equipment menu requests a specific ability. */
        public boolean change(ItemStack s,EntityPlayer p,EntityLivingBase target,Ability requested) {
            if (p.worldObj.isRemote) return true;
            if (!(target instanceof EntityLiving) || !valid((EntityLiving)target,p)) return false;
            EntityLiving mob=(EntityLiving)target;
            World w=p.worldObj;
            String original=EntityList.getEntityString(mob);
            java.util.Set<String> pool=mob instanceof IMob?PortConfig.hostileForms:PortConfig.friendlyForms;
            if ((!pool.contains(original) && !PortConfig.directedForms.contains(original)) || mob.isChild()) {message(p,"invalid_mob");return requested==null;}
            if (advanced && p.isSneaking() && requested==null) {
                if (!PortConfig.directedForms.contains(original)) {message(p,"invalid_mob");return true;}
                Abilities.tag(s).setString("JdtForm",original);
                if (target instanceof EntitySheep) Abilities.tag(s).setInteger("JdtWool",((EntitySheep)target).getFleeceColor());
                message(p,"form",original);
                return true;
            }
            String type=advanced && s.hasTagCompound()?s.getTagCompound().getString("JdtForm"):"";
            boolean known=requested!=Ability.POLYMORPH_RANDOM && PortConfig.directedForms.contains(type);
            if (!known && (requested==Ability.POLYMORPH_TARGET || requested==null && !type.isEmpty())) {
                message(p,"poly2_hint");
                return false;
            }
            Ability ability=known?Ability.POLYMORPH_TARGET:Ability.POLYMORPH_RANDOM;
            int cost=known?Balance.TARGET_MB.get():Balance.RANDOM_MB.get();
            if (!Abilities.use(s,p,ability,true) || !p.capabilities.isCreativeMode && amount(s)<cost) {
                message(p,"poly_need",cost);
                return requested==null;
            }
            if (!known) {
                if (!pool.contains(original)) return false;
                java.util.List<String> options=new java.util.ArrayList<>(pool);
                options.remove(original);
                if (options.isEmpty()) return false;
                type=options.get(w.rand.nextInt(options.size()));
            }
            if (fragile(mob)) {message(p,"invalid_mob");return false;}
            Entity replacement=EntityList.createEntityByName(type,w);
            if (!(replacement instanceof EntityLiving)) return false;
            EntityLiving changed=(EntityLiving)replacement;
            if (changed instanceof IBossDisplayData || changed instanceof IInventory || changed.getParts()!=null
                    || changed instanceof net.minecraft.entity.passive.EntityHorse || changed instanceof EntityTameable && ((EntityTameable)changed).isTamed()
                    || !known && (mob instanceof IMob)!=(changed instanceof IMob)) return false;
            changed.setLocationAndAngles(mob.posX,mob.posY,mob.posZ,mob.rotationYaw,mob.rotationPitch);
            if (known && changed instanceof EntitySheep) ((EntitySheep)changed).setFleeceColor(number(s,"JdtWool")&15);
            if (mob.hasCustomNameTag()) changed.setCustomNameTag(mob.getCustomNameTag());
            changed.setHealth(Math.max(1,changed.getMaxHealth()*mob.getHealth()/Math.max(1,mob.getMaxHealth())));
            if (Travel.fits(w,changed,mob.posX,mob.posY,mob.posZ) && w.spawnEntityInWorld(changed)) {
                if (!mob.isEntityAlive() || !changed.isEntityAlive() || !p.capabilities.isCreativeMode && amount(s)<cost
                        || !Abilities.use(s,p,ability,false)) {
                    changed.setDead();return false;
                }
                if (!p.capabilities.isCreativeMode) drain(s,cost,true);
                mob.setDead();
                dev.jdtgtnh.gear.GearEffects.spark(changed,s,ability);
                w.playSoundAtEntity(changed,JdtSounds.FORGET,0.5F,0.75F);
                return true;
            }
            return requested==null;
        }
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings("unchecked")
        public void addInformation(ItemStack s,EntityPlayer p,List list,boolean more) {
            if (s.hasTagCompound() && s.getTagCompound().hasKey("JdtForm")) list.add("§d"+tr("form",s.getTagCompound().getString("JdtForm")));
            super.addInformation(s,p,list,more);
        }
    }
}
