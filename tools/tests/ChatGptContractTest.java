package io.github.offlineglass.hook.adapters.chatgpt;

import java.util.Arrays;
import java.util.Properties;

/** Run with ChatGPT's base APK and any code splits, without launching the app. */
public final class ChatGptContractTest {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) throw new IllegalArgumentException("Expected base.apk [split_*.apk ...]");
        Properties roles = ChatGptNativeContract.inspect(args);
        var missing = ChatGptNativeContract.Capability.GLASS.missing(roles);
        if (!missing.isEmpty()) throw new AssertionError("Missing glass bindings: " + missing);
        String[] params = roles.getProperty("shape.outline").split("\\|")[3].split(",");
        String density = roles.getProperty("parameters.density").split("\\|")[2];
        String direction = roles.getProperty("parameters.direction").split("\\|")[2];
        if (density.equals(direction) || params.length != 3 || !params[0].equals("J")
                || !Arrays.asList(params).containsAll(java.util.List.of(direction, density))) {
            throw new AssertionError("Unexpected outline arguments: " + Arrays.toString(params));
        }
        System.out.println("PASS GLASS, density argument index " + (params[1].equals(density) ? 1 : 2));
        for (var capability : ChatGptNativeContract.Capability.values()) {
            if (!capability.missing(roles).isEmpty()) System.out.println("Optional unavailable: " + capability);
        }
    }
}
