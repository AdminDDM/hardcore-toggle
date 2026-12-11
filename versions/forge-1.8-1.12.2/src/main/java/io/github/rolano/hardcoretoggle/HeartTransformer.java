package io.github.rolano.hardcoretoggle;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public final class HeartTransformer implements IClassTransformer {
    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null || !("net.minecraft.client.gui.GuiIngame".equals(mapped)
            || "net.minecraftforge.client.GuiIngameForge".equals(mapped))) return bytes;
        ClassWriter writer = new ClassWriter(0);
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM5, writer) {
            @Override public MethodVisitor visitMethod(int access,String method,String desc,String signature,String[] exceptions) {
                MethodVisitor visitor=super.visitMethod(access,method,desc,signature,exceptions);
                if (!("renderHealth".equals(method) || "renderPlayerStats".equals(method)
                    || "func_180477_d".equals(method))) return visitor;
                return new MethodVisitor(Opcodes.ASM5,visitor) {
                    @Override public void visitMethodInsn(int opcode,String owner,String target,String descriptor,boolean itf) {
                        super.visitMethodInsn(opcode,owner,target,descriptor,itf);
                        if ("()Z".equals(descriptor) && ("isHardcoreModeEnabled".equals(target)||"func_76093_s".equals(target)))
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,"io/github/rolano/hardcoretoggle/Toggle","hearts","(Z)Z",false);
                    }
                };
            }
        },0);
        return writer.toByteArray();
    }
}
