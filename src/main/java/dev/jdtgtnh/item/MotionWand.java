package dev.jdtgtnh.item;

import cpw.mods.fml.common.registry.GameRegistry;
import dev.jdtgtnh.Content;
import dev.jdtgtnh.JdtSounds;
import dev.jdtgtnh.energy.Chargeable;
import dev.jdtgtnh.gear.Abilities;
import dev.jdtgtnh.gear.Ability;
import dev.jdtgtnh.world.BlockBatch;
import dev.jdtgtnh.world.Travel;
import dev.jdtgtnh.world.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

public final class MotionWand extends Portable implements Chargeable {
    private static Gate gate;
    public final int type;
    public static void register() {
        for(int i=0;i<3;i++){
            String name=new String[]{"blazejet","voidshift","eclipsegate"}[i];
            MotionWand wand=Content.item(name+"_wand",new MotionWand(i,name));
            Abilities.support(wand,Ability.AIRBURST);
            if (i==0) Abilities.support(wand,Ability.LAVAREPAIR);
            if (i>=1) Abilities.support(wand,Ability.VOIDSHIFT);
            if (i==2) Abilities.support(wand,Ability.ECLIPSEGATE);
        }
        gate=Content.block("eclipsegateblock",new Gate());
        gate.setCreativeTab(null);
        GameRegistry.registerTileEntity(GateTile.class,"justdirethings:eclipse_gate");
    }
    private MotionWand(int tier,String id) {
        super(id+"_hint");
        type=tier;
        setFull3D();
        if(tier==0)setMaxDurability(200);
    }
    @Override public boolean hasCustomEntity(ItemStack s) {return Abilities.active(s,Ability.LAVAREPAIR);}
    @Override public Entity createEntity(World w,Entity old,ItemStack s) {return new dev.jdtgtnh.gear.LavaRepair(w,old,s);}
    @Override public int capacity(){return type==2?100000:type==1?10000:0;}
    public int max(Ability a) {
        return a==Ability.AIRBURST?2<<type:a==Ability.VOIDSHIFT?type*30:a==Ability.ECLIPSEGATE?20:1;
    }
    @Override public ItemStack onItemRightClick(ItemStack s,World w,EntityPlayer p) {
        if (w.isRemote || p instanceof FakePlayer) return s;
        if (type==0 || p.isSneaking()) burst(p,s);
        else blink(p,s);
        return s;
    }
    @Override public boolean onItemUse(ItemStack s,EntityPlayer p,World w,int x,int y,int z,int side,float a,float b,float c) {
        if (type!=2 || p.isSneaking() || !Abilities.active(s,Ability.ECLIPSEGATE) || p instanceof FakePlayer) return false;
        return w.isRemote || open(p,s,x,y,z,side);
    }
    public static boolean burst(EntityPlayer p,ItemStack s) {
        int power=Abilities.level(s,Ability.AIRBURST);
        if (p.worldObj.isRemote || power<=0 || !Abilities.pay(s,p,power,250*power,false)) return false;
        Vec3 look=p.getLookVec();
        double speed=1.5+power*0.5;
        p.motionX=look.xCoord*speed;
        p.motionY=look.yCoord*speed;
        p.motionZ=look.zCoord*speed;
        p.velocityChanged=true;
        p.fallDistance=0;
        p.worldObj.playSoundAtEntity(p,JdtSounds.BURST,0.5F,0.125F);
        return true;
    }
    public static MovingObjectPosition trace(EntityPlayer p,double length) {
        Vec3 dir=p.getLookVec();
        Vec3 start=Vec3.createVectorHelper(p.posX,p.posY+p.getEyeHeight(),p.posZ);
        Vec3 end=start.addVector(dir.xCoord*length,dir.yCoord*length,dir.zCoord*length);
        return p.worldObj.rayTraceBlocks(start,end,false,true,false);
    }
    public static boolean blink(EntityPlayer p,ItemStack s) {
        int limit=Abilities.level(s,Ability.VOIDSHIFT);
        if (limit<1 || p.worldObj.isRemote) return false;
        MovingObjectPosition hit=trace(p,limit);
        Vec3 look=p.getLookVec();
        double x=p.posX+limit*look.xCoord,y=p.posY+limit*look.yCoord,z=p.posZ+limit*look.zCoord;
        if (hit!=null) {
            ForgeDirection face=ForgeDirection.getOrientation(hit.sideHit);
            x=hit.blockX+face.offsetX+0.5;
            y=hit.blockY+face.offsetY-(face==ForgeDirection.DOWN?1:0);
            z=hit.blockZ+face.offsetZ+0.5;
        }
        int n=Math.max(1,(int)Math.ceil(Math.sqrt(p.getDistanceSq(x,y,z))));
        if (n>limit+3 || !Abilities.pay(s,p,n,n*50,true)) return false;
        if (!Travel.move(p,Travel.position(p.worldObj,x,y,z),false)) return false;
        p.worldObj.playSoundAtEntity(p,JdtSounds.BLINK,1F,1F);
        return Abilities.pay(s,p,n,n*50,false);
    }
    public static boolean open(EntityPlayer p,ItemStack s,int x,int y,int z,int side) {
        World w=p.worldObj;
        int range=Abilities.level(s,Ability.ECLIPSEGATE);
        if (w.isRemote || side<0 || side>5 || range<1 || p instanceof FakePlayer) return false;
        ForgeDirection d=ForgeDirection.getOrientation(side).getOpposite();
        boolean worked=false;
        for (int i=0;i<range;i++,x+=d.offsetX,y+=d.offsetY,z+=d.offsetZ) {
            if (!WorldAccess.loaded(w,x,y,z) || w.isAirBlock(x,y,z) && i>0) break;
            int height=d.offsetY==0?2:1;
            for(int h=0;h<height;h++) {
                if (!WorldAccess.loaded(w,x,y+h,z) || !p.canPlayerEdit(x,y+h,z,side,s) || !w.canMineBlock(p,x,y+h,z)) return worked;
                BlockBatch.Cell cell=new BlockBatch.Cell(w,x,y+h,z);
                if (cell.block==Blocks.air) continue;
                if (!cell.movable() || !cell.block.isNormalCube() || !Abilities.use(s,p,Ability.ECLIPSEGATE,true)) return worked;
                if (!WorldAccess.replace(w,x,y+h,z,cell.block,cell.meta,gate,0)) return worked;
                TileEntity tile=w.getTileEntity(x,y+h,z);
                if (!(tile instanceof GateTile)) { w.setBlock(x,y+h,z,cell.block,cell.meta,3); return worked; }
                GateTile t=(GateTile)tile;
                t.source=cell.block;
                t.meta=cell.meta;
                t.markDirty();
                Abilities.use(s,p,Ability.ECLIPSEGATE,false);
                if (!worked) w.playSoundEffect(x+0.5,y+0.5,z+0.5,JdtSounds.GATE,1F,1F);
                worked=true;
            }
        }
        return worked;
    }
    public static final class Gate extends Block {
        public Gate(){super(Material.glass);setBlockUnbreakable();setResistance(6000000);setLightLevel(0.4F);}
        @Override public boolean hasTileEntity(int meta){return true;}
        @Override public TileEntity createTileEntity(World w,int meta){return new GateTile();}
        @Override public boolean isOpaqueCube(){return false;}
        @Override public boolean renderAsNormalBlock(){return false;}
        @Override public int getRenderBlockPass(){return 1;}
        @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w,int x,int y,int z){return null;}
        @Override public int quantityDropped(java.util.Random r){return 0;}
        @Override public boolean isCollidable(){return false;}
    }
    public static final class GateTile extends TileEntity {
        private Block source;
        private int meta,age;
        @Override public void updateEntity(){
            if(worldObj.isRemote || ++age<100)return;
            AxisAlignedBB box=AxisAlignedBB.getBoundingBox(xCoord,yCoord,zCoord,xCoord+1,yCoord+1,zCoord+1);
            if (!worldObj.getEntitiesWithinAABB(EntityLivingBase.class,box).isEmpty()) {age=95;return;}
            if (worldObj.getBlock(xCoord,yCoord,zCoord)!=gate)return;
            if (source==null || !BlockBatch.allowed(source,meta)) worldObj.setBlockToAir(xCoord,yCoord,zCoord);
            else worldObj.setBlock(xCoord,yCoord,zCoord,source,meta,3);
        }
        @Override public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            if (source!=null) n.setString("source",Block.blockRegistry.getNameForObject(source));
            n.setInteger("age",age);
            n.setInteger("meta",meta);
        }
        @Override public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            source=(Block)Block.blockRegistry.getObject(n.getString("source"));
            age=Math.max(0,Math.min(100,n.getInteger("age")));
            meta=n.getInteger("meta");
        }
    }
}
