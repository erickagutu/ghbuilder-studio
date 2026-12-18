package com.ghbuilder.tembeza_speedy;

import android.content.Context;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class GHVault {
    private static final byte[] KA = new byte[]{-88,-39,-44,73,-74,45,70,47,-89,-58,-32,126,-17,-104,-40,-111,-24,14,109,-42,-89,-117,84,11,10,16,22,97,-94,-108,82,70};
    private static final byte[] KB = new byte[]{63,-111,-24,-49,-102,-94,-111,41,-38,90,80,87,105,-12,74,-92,-52,-27,57,57,-12,91,96,77,-81,121,-87,-4,-88,-97,-102,-8};
    private static final byte[] SA = new byte[]{-61,-66,92,19,61,-101,-2,57,-52,-63,-56,-96,123,-123,22,-89};
    private static final byte[] SB = new byte[]{126,106,2,114,93,-4,-62,-114,39,120,-42,-20,7,64,-36,-57};
    private static final byte[][] ST = new byte[][]{
        new byte[]{-103,-52,-104,105,-110,28,9,-99,3,39,94,-25,88,-99},
        new byte[]{-99,-118,57,-102,84,95,-33,47,-82,12,-80,-24,97,-90,29,77,11,62,108,-119,-100,-39,-97,-63,-14,-33,105,89,10,-42,-58,127,112,123,13,71,-85,-113},
        new byte[]{6,-109,-89,111,-84,79,-107,29,-68,-125,7,83,-127,-34,5,-120,-16,83,90},
        new byte[]{-121,9,91,83,-44,-104,114},
        new byte[]{-42,111,-49,49,-23,91,83},
        new byte[]{-121,98,14,0,19,-26,-22,-83,-80,75,-29,-49,-17,-63,-104,-22,-17,-96,-76,-74,-107,95,-124,7,61,-117,97,-128,93,40,112,-36,19,68,37,-72,-55,80,-38,-73,22,2,-29,-80,82,-31,124,-11,-58,-3,18,21}
    };

    static final class AssetHit {
        final InputStream stream;
        final String path;
        AssetHit(InputStream stream, String path) {
            this.stream = stream;
            this.path = path;
        }
    }

    private static byte[] k() {
        byte[] out = new byte[32];
        for (int i = 0; i < 32; i++) {
            out[i] = (byte) ((KA[i] & 0xff) ^ (KB[i] & 0xff) ^ ((i * 37 + 96) & 0xff));
        }
        return out;
    }

    private static byte[] pSalt() {
        byte[] out = new byte[16];
        for (int i = 0; i < 16; i++) {
            out[i] = (byte) ((SA[i] & 0xff) ^ (SB[i] & 0xff) ^ ((i * 53 + 132) & 0xff));
        }
        return out;
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte value : b) {
            int v = value & 0xff;
            if (v < 16) sb.append('0');
            sb.append(Integer.toHexString(v));
        }
        return sb.toString();
    }

    static String s(int idx) {
        if (idx < 0 || idx >= ST.length) return "";
        byte[] enc = ST[idx];
        if (enc.length == 0) return "";
        try {
            byte[] key = k();
            byte[] salt = pSalt();
            byte[] header = new byte[key.length + salt.length + 8];
            System.arraycopy(key, 0, header, 0, key.length);
            System.arraycopy(salt, 0, header, key.length, salt.length);
            int idxOff = key.length + salt.length;
            header[idxOff] = (byte) ((idx >>> 24) & 0xff);
            header[idxOff + 1] = (byte) ((idx >>> 16) & 0xff);
            header[idxOff + 2] = (byte) ((idx >>> 8) & 0xff);
            header[idxOff + 3] = (byte) (idx & 0xff);

            byte[] plain = new byte[enc.length];
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            int pos = 0;
            int blk = 0;
            while (pos < enc.length) {
                header[idxOff + 4] = (byte) ((blk >>> 24) & 0xff);
                header[idxOff + 5] = (byte) ((blk >>> 16) & 0xff);
                header[idxOff + 6] = (byte) ((blk >>> 8) & 0xff);
                header[idxOff + 7] = (byte) (blk & 0xff);
                md.reset();
                byte[] pad = md.digest(header);
                int take = Math.min(32, enc.length - pos);
                for (int i = 0; i < take; i++) {
                    plain[pos + i] = (byte) ((enc[pos + i] & 0xff) ^ (pad[i] & 0xff));
                }
                pos += take;
                blk++;
            }
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static InputStream openExact(Context ctx, String relPath) {
        try {
            String saltHex = hex(pSalt());
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((saltHex + ":" + relPath).getBytes(StandardCharsets.UTF_8));
            String entry = "v/" + hex(digest) + ".bin";
            try (InputStream is = ctx.getAssets().open(entry)) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) > 0) baos.write(buf, 0, n);
                byte[] blob = baos.toByteArray();
                if (blob.length <= 12) return null;
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(k(), "AES"), new GCMParameterSpec(128, blob, 0, 12));
                byte[] plain = cipher.doFinal(blob, 12, blob.length - 12);
                return new ByteArrayInputStream(plain);
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    static AssetHit openAsset(Context ctx, String rawPath) {
        String p = rawPath == null ? "" : rawPath.replace('\\', '/');
        while (p.startsWith("/")) p = p.substring(1);
        if (p.contains("..")) return null;
        if (p.isEmpty() || p.endsWith("/")) p = p + "index.html";

        InputStream exact = openExact(ctx, p);
        if (exact != null) return new AssetHit(exact, p);

        if (!p.contains(".")) {
            String nested = p + "/index.html";
            InputStream sub = openExact(ctx, nested);
            if (sub != null) return new AssetHit(sub, nested);
            InputStream spa = openExact(ctx, "index.html");
            if (spa != null) return new AssetHit(spa, "index.html");
        }
        return null;
    }

    static String mime(String path) {
        String low = path == null ? "" : path.toLowerCase(Locale.US);
        if (low.endsWith(".html") || low.endsWith(".htm")) return "text/html";
        if (low.endsWith(".js") || low.endsWith(".mjs")) return "application/javascript";
        if (low.endsWith(".css")) return "text/css";
        if (low.endsWith(".json") || low.endsWith(".map")) return "application/json";
        if (low.endsWith(".svg")) return "image/svg+xml";
        if (low.endsWith(".png")) return "image/png";
        if (low.endsWith(".jpg") || low.endsWith(".jpeg")) return "image/jpeg";
        if (low.endsWith(".webp")) return "image/webp";
        if (low.endsWith(".gif")) return "image/gif";
        if (low.endsWith(".ico")) return "image/x-icon";
        if (low.endsWith(".woff2")) return "font/woff2";
        if (low.endsWith(".woff")) return "font/woff";
        if (low.endsWith(".ttf")) return "font/ttf";
        if (low.endsWith(".mp3")) return "audio/mpeg";
        if (low.endsWith(".ogg")) return "audio/ogg";
        if (low.endsWith(".wav")) return "audio/wav";
        if (low.endsWith(".mp4")) return "video/mp4";
        if (low.endsWith(".webm")) return "video/webm";
        if (low.endsWith(".wasm")) return "application/wasm";
        if (low.endsWith(".xml")) return "application/xml";
        if (low.endsWith(".txt") || low.endsWith(".md")) return "text/plain";
        return "application/octet-stream";
    }

    static String encoding(String mime) {
        if (mime != null && (mime.startsWith("text/") || "application/javascript".equals(mime)
                || "application/json".equals(mime) || "image/svg+xml".equals(mime) || "application/xml".equals(mime))) {
            return "UTF-8";
        }
        return null;
    }
}
