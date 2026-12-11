package antikristianos.vptempfix;

import java.io.IOException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import net.bytebuddy.jar.asm.*;

/** Independently authored load-time edits; contains no vendor class files. */
public final class Adaptation {
    public static final String ORIGINAL = "8d0d5a73227d3ba0724cab076f621435ebaed8ed2c73bfaf7d32a90b0a249e1f";
    public static final String GAME = "99e9d7c5f055ca66de6bdf8d415734b2dfa9b436fd17762dfd02763f3b5b98fc";
    public static final String GAME_4 = "c01e7275185421bf7f772853fc33024b111f6dac51ff8d5fa7e2dfc02943cb16"; public static final String GAME_3 = "f795b127496e2c5800909a72aecd48f732d5f40cb0ed5246b03d32fdc31a16e7";
    public static final Map<String,String> INPUTS = Map.of(
        "viewpoint/platform/BuildPin", "9d7da3a5f66a7bcc32a095ed8fa3379ed64409e89b4e373959180a459d8a987f",
        "viewpoint/models/Characters", "d6897f27da3e78fd844025cb58331850880159356798883f3708d6d6f7118ec8",
        "viewpoint/world/SnowGrids", "0c4b815dd0b471f730d3efcf375ed18d7585d9333c1f646bd24d3d2a6229c5c2");
    private Adaptation() {}
    public static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception impossible) { throw new IllegalStateException(impossible); }
    }
    public static byte[] apply(String name, byte[] input) throws IOException {
        if (!INPUTS.containsKey(name)) return null;
        if (!INPUTS.get(name).equals(hash(input))) throw new IOException("Unreviewed Viewpoint class: " + name);
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] edits = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override public MethodVisitor visitMethod(int access, String method, String descriptor,
                    String signature, String[] exceptions) {
                MethodVisitor out = super.visitMethod(access, method, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, out) {
                    @Override public void visitCode() {
                        super.visitCode();
                        if (name.equals("viewpoint/platform/BuildPin") && method.equals("supported")
                                && descriptor.equals("()Z")) {
                            Label original = new Label();
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "antikristianos/vptempfix/Bootstrap",
                                "supported", "()Z", false);
                            super.visitJumpInsn(Opcodes.IFEQ, original);
                            super.visitInsn(Opcodes.ICONST_1);
                            super.visitInsn(Opcodes.IRETURN);
                            super.visitLabel(original);
                            super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            edits[0]++;
                        }
                    }
                    @Override public void visitFieldInsn(int opcode, String owner, String field, String type) {
                        if (!name.equals("viewpoint/platform/BuildPin") && opcode == Opcodes.GETSTATIC
                                && owner.equals("zombie/core/PerformanceSettings")
                                && field.equals("fboRenderChunk") && type.equals("Z")) {
                            // The old optional renderer is absent; RC2 always uses cached rendering.
                            super.visitInsn(Opcodes.ICONST_1);
                            edits[0]++;
                        } else super.visitFieldInsn(opcode, owner, field, type);
                    }
                };
            }
        }, 0);
        int expected = name.equals("viewpoint/world/SnowGrids") ? 2 : 1;
        if (edits[0] != expected) throw new IOException("Unexpected Viewpoint edit count: " + name + ": " + edits[0]);
        return writer.toByteArray();
    }
}
