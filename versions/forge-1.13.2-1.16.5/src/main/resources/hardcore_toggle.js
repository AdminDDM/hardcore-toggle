function initializeCoreMod() {
    var Opcodes = Java.type("org.objectweb.asm.Opcodes");
    var MethodInsnNode = Java.type("org.objectweb.asm.tree.MethodInsnNode");
    return {
        "hardcore_toggle_heart_style": {
            "target": { "type": "CLASS", "name": "HUDCLASS" },
            "transformer": function (node) {
                var methods = node.methods.iterator();
                while (methods.hasNext()) {
                    var method = methods.next();
                    if (String(method.name) !== "HUDMETHOD" || String(method.desc) !== "HUDDESC") continue;
                    var entries = method.instructions.toArray();
                    for (var i = 0; i < entries.length; i++) {
                        var call = entries[i];
                        if ((call.getOpcode() === Opcodes.INVOKEVIRTUAL || call.getOpcode() === Opcodes.INVOKEINTERFACE)
                                && String(call.name) === "func_76093_s" && String(call.desc) === "()Z") {
                            method.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKESTATIC,
                                "io/github/rolano/hardcoretoggle/HardcoreClient", "heartStyle", "(Z)Z", false));
                        }
                    }
                }
                return node;
            }
        }
    };
}
