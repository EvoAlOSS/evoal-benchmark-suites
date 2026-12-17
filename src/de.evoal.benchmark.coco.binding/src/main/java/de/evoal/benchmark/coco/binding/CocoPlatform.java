package de.evoal.benchmark.coco.binding;

import java.util.Locale;

/**
 * Names the platform of the running JVM as the folder of its native library in the jar, e.g.
 *   {@code linux-x86_64}. Unlike a call of {@link CocoJNI}, it does not load the library, so the
 *   tests can check for the library first.
 */
final class CocoPlatform {
    private CocoPlatform() {
    }

    /**
     * @return the architecture as in the folder names, {@code x86_64} or {@code aarch64} for their
     *   aliases, otherwise in lower case.
     */
    private static String architecture(final String osArch) {
        final String architecture = osArch.toLowerCase(Locale.ROOT);

        return switch(architecture) {
            case "amd64", "x86_64" -> "x86_64";
            case "aarch64", "arm64" -> "aarch64";
            default -> architecture;
        };
    }

    /**
     * @return the platform of the running JVM as the folder name of its library, e.g.
     *   {@code linux-x86_64}, {@code linux-aarch64} or {@code macos-aarch64}.
     */
    static String name() {
        final String osName = System.getProperty("os.name");
        final String osArch = System.getProperty("os.arch");

        return name(osName, osArch);
    }

    /**
     * @param osName the operating system as in the system property {@code os.name}.
     * @param osArch the architecture as in the system property {@code os.arch}.
     *
     * @return the platform as the folder name of its library, e.g. {@code linux-x86_64}.
     */
    static String name(final String osName, final String osArch) {
        final String operatingSystem = operatingSystem(osName);
        final String architecture = architecture(osArch);

        return operatingSystem + "-" + architecture;
    }

    /**
     * @return the operating system as in the folder names, {@code linux} or {@code macos},
     *   otherwise in lower case with {@code -} for spaces.
     */
    private static String operatingSystem(final String osName) {
        final String operatingSystem = osName.toLowerCase(Locale.ROOT);

        if(operatingSystem.startsWith("linux")) {
            return "linux";
        }
        if(operatingSystem.startsWith("mac")) {
            return "macos";
        }

        return operatingSystem.replace(' ', '-');
    }
}
