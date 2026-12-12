package dev.jdtgtnh.client;

import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import com.google.common.io.ByteStreams;
import dev.jdtgtnh.JustDireThings;
import dev.jdtgtnh.item.Portals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** JDT PortalEntityRender and PortalProjectileModel, with the legacy fixed-function vertex inputs. */
public final class PortalRenderer extends Render {
    private static final ResourceLocation PORTAL=new ResourceLocation("justdirethings","textures/blocks/portal_shader.png");
    private static final ResourceLocation PROJECTILE=new ResourceLocation("justdirethings","textures/entity/portal_projectile.png");
    private static final ResourceLocation FALLBACK=new ResourceLocation("minecraft","textures/environment/end_sky.png");
    private static int program=-1,timeLocation;
    private final ModelRenderer projectile;
    public PortalRenderer() {
        ModelBase model=new ModelBase(){};
        projectile=new ModelRenderer(model,0,0);
        projectile.setTextureSize(64,32);
        projectile.addBox(-4,-4,-1,8,8,2);
        projectile.setTextureOffset(0,10).addBox(-1,-4,-4,2,8,8);
        projectile.setTextureOffset(20,0).addBox(-4,-1,-4,8,2,8);
    }
    @Override protected ResourceLocation getEntityTexture(Entity e) {return e instanceof Portals.Hole?PORTAL:PROJECTILE;}
    private static int compile(String path,int type) throws IOException {
        ResourceLocation resource=new ResourceLocation("justdirethings","shaders/core/portal_entity."+path);
        String code;
        try (InputStream in=Minecraft.getMinecraft().getResourceManager().getResource(resource).getInputStream()) {
            code=new String(ByteStreams.toByteArray(in),StandardCharsets.UTF_8);
        }
        // MC 1.7 has no moj_import preprocessor. The color and noise functions are upstream's.
        code=code.replace("#version 330","#version 330 compatibility")
            .replaceAll("(?m)^#moj_import[^\\r\\n]*","")
            .replace("in vec3 Position;","uniform float jdtTime;").replace("in vec2 UV0;","")
            .replace("ProjMat * ModelViewMat * vec4(Position, 1.0)","gl_ModelViewProjectionMatrix * gl_Vertex")
            .replace("(TextureMat * vec4(UV0, 0.0, 1.0)).xy","gl_MultiTexCoord0.xy")
            .replace("TextureMat[3][2]","jdtTime");
        int id=GL20.glCreateShader(type);
        GL20.glShaderSource(id,code);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id,GL20.GL_COMPILE_STATUS)==0) {
            String error=GL20.glGetShaderInfoLog(id,1024);
            GL20.glDeleteShader(id);
            throw new IOException(error);
        }
        return id;
    }
    private static void init() {
        program=0;
        int vert=0,frag=0,id=0;
        try {
            vert=compile("vsh",GL20.GL_VERTEX_SHADER);
            frag=compile("fsh",GL20.GL_FRAGMENT_SHADER);
            id=GL20.glCreateProgram();
            GL20.glAttachShader(id,vert);
            GL20.glAttachShader(id,frag);
            GL20.glLinkProgram(id);
            if (GL20.glGetProgrami(id,GL20.GL_LINK_STATUS)==0) throw new IOException(GL20.glGetProgramInfoLog(id,1024));
            timeLocation=GL20.glGetUniformLocation(id,"jdtTime");
            program=id;
        } catch (IOException | RuntimeException ex) {
            JustDireThings.log.warn("[JDT] Portal shader unavailable, using the installed End sky texture.",ex);
        } finally {
            if (vert!=0)GL20.glDeleteShader(vert);
            if (frag!=0)GL20.glDeleteShader(frag);
            if (id!=0 && program==0)GL20.glDeleteProgram(id);
        }
    }
    private static void face(double x1,double y1,double x2,double y2) {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0,0);GL11.glVertex3d(x1,y1,0);
        GL11.glTexCoord2f(1,0);GL11.glVertex3d(x2,y1,0);
        GL11.glTexCoord2f(1,1);GL11.glVertex3d(x2,y2,0);
        GL11.glTexCoord2f(0,1);GL11.glVertex3d(x1,y2,0);
        GL11.glEnd();
    }
    @Override public void doRender(Entity e,double x,double y,double z,float yaw,float partial) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1,1,1,1);
            if (e instanceof Portals.Hole) {
                Portals.Hole h=(Portals.Hole)e;
                int face=h.face();
                GL11.glTranslated(x,y+(face==1?0.045:face==0?1.95:1.0),z);
                if (face<2) GL11.glRotatef(90,1,0,0);
                else if (face>=4) GL11.glRotatef(90,0,1,0);
                double height=face<2?0.5:1;
                int previous=GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
                if (program<0) init();
                boolean custom=program!=0 && previous==0;
                bindTexture(custom?PORTAL:FALLBACK);
                if (custom) {
                    GL20.glUseProgram(program);
                    GL20.glUniform1f(timeLocation,e.ticksExisted+partial);
                }
                try {face(-0.5,-height,0.5,height);}
                finally {if (custom)GL20.glUseProgram(previous);}
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glColor4f(h.side()==0?0:1,h.side()==0?0.6F:0.647F,h.side()==0?1:0,1);
                face(-0.525,-height-0.025,-0.5,height+0.025);
                face(0.5,-height-0.025,0.525,height+0.025);
                face(-0.5,-height-0.025,0.5,-height);
                face(-0.5,height,0.5,height+0.025);
            } else {
                GL11.glTranslated(x,y,z);
                bindTexture(PROJECTILE);
                projectile.rotateAngleX=e.rotationPitch*0.017453292F;
                projectile.rotateAngleY=e.rotationYaw*0.017453292F;
                projectile.render(1/16F);
            }
        } finally { GL11.glPopMatrix();GL11.glPopAttrib(); }
    }
}
