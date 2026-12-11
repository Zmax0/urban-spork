package com.urbanspork.jni;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class NativeLibrary {

    /**
     * match with [lib].name in Cargo.toml
     */
    private static final String LIB_NAME = "ciphers";
    /**
     * match with <rust-maven-plugin.copyTo> in pom.xml
     */
    private static final String RESOURCE_ROOT = "/native";

    private NativeLibrary() {}

    static {
        String osName = System.getProperty("os.name", "");
        String osArch = System.getProperty("os.arch", "");
        String resource = RESOURCE_ROOT + "/" + resourceDir(osName, osArch) + "/" + libraryFileName(osName);
        Path lib;
        try (InputStream in = NativeLibrary.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("native library not found in jar: " + resource);
            }
            // prefix must be a plain file name, createTempFile rejects prefixes carrying a parent path
            lib = Files.createTempFile("urban-spork-" + LIB_NAME + "-", librarySuffix(osName));
            Files.copy(in, lib, StandardCopyOption.REPLACE_EXISTING);
            lib.toFile().deleteOnExit();
        } catch (IOException e) {
            throw new IllegalStateException("failed to extract native library: " + resource, e);
        }
        System.load(lib.toAbsolutePath().toString());
    }

    public static void load() {/*no-op*/}

    static String resourceDir(String osName, String osArch) {
        String os = osName.toLowerCase(Locale.ROOT);
        String arch = canonicalArch(osArch);
        if (os.startsWith("windows")) {
            return "win32-" + arch;
        }
        if (os.startsWith("mac") || os.startsWith("darwin")) {
            return "darwin-" + arch;
        }
        if (os.startsWith("linux")) {
            return "linux-" + arch;
        }
        throw new IllegalStateException("unsupported platform: " + osName + "/" + osArch);
    }

    static String canonicalArch(String osArch) {
        String arch = osArch.toLowerCase(Locale.ROOT).trim();
        return switch (arch) {
            case "x86_64", "amd64" -> "x86-64";
            case "i386", "i686", "x86" -> "x86";
            case "arm64" -> "aarch64";
            default -> arch;
        };
    }

    static String libraryFileName(String osName) {
        if (osName.toLowerCase(Locale.ROOT).startsWith("windows")) {
            return LIB_NAME + librarySuffix(osName);
        }
        return "lib" + LIB_NAME + librarySuffix(osName);
    }

    static String librarySuffix(String osName) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            return ".dll";
        }
        if (os.startsWith("mac") || os.startsWith("darwin")) {
            return ".dylib";
        }
        return ".so";
    }
}
