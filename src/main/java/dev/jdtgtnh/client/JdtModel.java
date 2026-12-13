package dev.jdtgtnh.client;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.google.gson.Gson;
import dev.jdtgtnh.JustDireThings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Small reader for the upstream Blockbench files. All JSON and texture coordinates are original. */
final class JdtModel {
    private static final String[] FACES={"down","up","north","south","west","east"};
    // Outward normal, local right and local up, each encoded as a signed axis.
    private static final int[][] BASIS={{-2,1,3},{2,1,-3},{-3,-1,2},{3,1,2},{-1,3,2},{1,-3,2}};
    private static final float[] SHADE={0.5F,1,0.8F,0.8F,0.6F,0.6F};
    private static final class JsonModel {
        Map<String,String> textures;
        List<Element> elements;
        Map<String,Display> display;
    }
    private static final class Display { float[] translation,rotation,scale; }
    private static final class Element {float[] from,to; Rotation rotation; Map<String,Face> faces;}
    private static final class Face {float[] uv; int rotation;String texture;}
    private static final class Rotation {
        float[] origin;
        String axis;
        float angle;
        void rotate(double[] p,boolean normal) {
            if (angle==0) return;
            int a=("xyz".indexOf(axis)+1)%3,b=(a+1)%3;
            double u=normal?0:origin[a], v=normal?0:origin[b];
            double x=p[a]-u,y=p[b]-v,r=Math.toRadians(angle);
            p[a]=u+x*Math.cos(r)-y*Math.sin(r);
            p[b]=v+x*Math.sin(r)+y*Math.cos(r);
        }
    }
    private static final class Quad {
        final IIcon icon;
        final float shade;
        final double[] normal=new double[3];
        final double[][] pos=new double[4][3];
        final float[] u=new float[4],v=new float[4];
        Quad(Element box,int face,Face f,IIcon icon) {
            this.icon=icon;
            shade=SHADE[face];
            int[] dir=BASIS[face];
            normal[Math.abs(dir[0])-1]=Integer.signum(dir[0]);
            if (box.rotation!=null)box.rotation.rotate(normal,true);
            for(int corner=0;corner<4;corner++) {
                for(int k=0;k<3;k++){
                    boolean upper=k==0 || (k==1 ? corner==1 || corner==2 : corner>=2);
                    if (dir[k]<0) upper=!upper;
                    int axis=Math.abs(dir[k])-1;
                    pos[corner][axis]=upper?box.to[axis]:box.from[axis];
                }
                if (box.rotation!=null) box.rotation.rotate(pos[corner],false);
                for (int k=0;k<3;k++) pos[corner][k]/=16;
                int idx=(corner+f.rotation/90)&3;
                float x=f.uv[idx==1||idx==2?2:0],y=f.uv[idx<2?3:1];
                // Inset by one thousandth of the face to avoid atlas bleeding.
                u[corner]=x*0.999F+(f.uv[0]+f.uv[2])*0.0005F;
                v[corner]=y*0.999F+(f.uv[1]+f.uv[3])*0.0005F;
            }
        }
        void draw(Tessellator t,double x,double y,double z,boolean world) {
            if (world) t.setColorOpaque_F(shade,shade,shade);
            else t.setNormal((float)normal[0],(float)normal[1],(float)normal[2]);
            for (int i=0;i<4;i++)t.addVertexWithUV(x+pos[i][0],y+pos[i][1],z+pos[i][2],
                icon.getInterpolatedU(u[i]),icon.getInterpolatedV(v[i]));
        }
    }
    private final List<Quad> quads=new ArrayList<>();
    private final Map<String,Display> display;
    JdtModel(String path,IIconRegister atlas,String palette) throws Exception {
        ResourceLocation id=new ResourceLocation(JustDireThings.ID,"models/"+path+".json");
        JsonModel model;
        try(InputStreamReader reader=new InputStreamReader(
            Minecraft.getMinecraft().getResourceManager().getResource(id).getInputStream(),StandardCharsets.UTF_8)) {
            model=new Gson().fromJson(reader,JsonModel.class);
        }
        display=model.display;
        Map<String,IIcon> icons=new HashMap<>();
        if(palette!=null)icons.put("#palette",atlas.registerIcon(JustDireThings.PREFIX+palette));
        for(Map.Entry<String,String> entry:model.textures.entrySet()) {
            String src=entry.getValue();
            if(!src.startsWith("#"))icons.put("#"+entry.getKey(),atlas.registerIcon(
                src.replace(":block/",":").replace(":item/",":")));
        }
        for(Element box:model.elements) for(int i=0;i<FACES.length;i++) {
            Face f=box.faces.get(FACES[i]);
            // Blockbench exports deliberately untextured interior/cull faces as #missing.
            if (f==null || "#missing".equals(f.texture))continue;
            IIcon icon=icons.get(f.texture);
            if (icon==null || f.uv==null) throw new IllegalArgumentException(path+" missing "+f.texture);
            quads.add(new Quad(box,i,f,icon));
        }
    }
    void transform(String context) {
        Display d=display==null?null:display.get(context);
        if (d==null)return;
        if (d.translation!=null)GL11.glTranslatef(d.translation[0]/16,d.translation[1]/16,d.translation[2]/16);
        if (d.rotation!=null) {
            GL11.glRotatef(d.rotation[0],1,0,0);
            GL11.glRotatef(d.rotation[1],0,1,0);
            GL11.glRotatef(d.rotation[2],0,0,1);
        }
        if (d.scale!=null)GL11.glScalef(d.scale[0],d.scale[1],d.scale[2]);
    }
    void world(Tessellator t,double x,double y,double z) {
        for (Quad q:quads)q.draw(t,x,y,z,true);
    }
    // The collector JSON rests on its bottom face. Rotate around the block centre
    // without reflecting UVs or changing winding when mounted sideways/upside down.
    void attached(Tessellator t,double x,double y,double z,int face) {
        if (face==1 || face>5) {world(t,x,y,z);return;}
        for (Quad q:quads) {
            double[] n=q.normal;
            double up=face==0?-n[1]:face==2?n[2]:face==3?-n[2]:face==4?n[0]:-n[0];
            float light=up>0.5?1F:up<-.5?0.5F:Math.abs(face<4?n[0]:n[1])>0.5?0.6F:0.8F;
            t.setColorOpaque_F(light,light,light);
            for (int i=0;i<4;i++) {
                double a=q.pos[i][0], b=q.pos[i][1], c=q.pos[i][2];
                double dx=face==4?1-b:face==5?b:a;
                double dy=face==0?1-b:face==2?c:face==3?1-c:face==4?a:1-a;
                double dz=face==0?1-c:face==2?1-b:face==3?b:c;
                t.addVertexWithUV(x+dx,y+dy,z+dz,q.icon.getInterpolatedU(q.u[i]),q.icon.getInterpolatedV(q.v[i]));
            }
        }
    }
    void inventory() {
        Tessellator t=Tessellator.instance;
        t.startDrawingQuads();
        for(Quad q:quads)q.draw(t,-0.5,-0.5,-0.5,false);
        t.draw();
    }
}
