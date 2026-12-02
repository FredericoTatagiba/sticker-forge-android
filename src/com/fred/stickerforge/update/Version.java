package com.fred.stickerforge.update;

/** Versão semântica "v1.2.3" / "1.2.3". */
final class Version implements Comparable<Version> {
    final int major, minor, patch;

    private Version(int a, int b, int c) { major = a; minor = b; patch = c; }

    static Version parse(String s) {
        if (s == null) return null;
        String[] p = s.trim().replaceFirst("^[vV]", "").split("[.\\-+]");
        try {
            return new Version(Integer.parseInt(p[0]), p.length > 1 ? Integer.parseInt(p[1]) : 0,
                               p.length > 2 ? Integer.parseInt(p[2]) : 0);
        } catch (NumberFormatException e) { return null; }
    }

    @Override public int compareTo(Version o) {
        if (major != o.major) return major - o.major;
        if (minor != o.minor) return minor - o.minor;
        return patch - o.patch;
    }

    @Override public String toString() { return major + "." + minor + "." + patch; }
}
