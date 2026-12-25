package com.tyxy.ga;

import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class Seed {

    static boolean tried;

    public static void installIfNeeded() {
        if (tried) {
            return;
        }
        tried = true;
        if ("1".equals(Cfg.get("seed_done", "0"))) {
            return;
        }
        byte[] c = null;
        try {
            c = Packer.readAsset("seed.cfg");
        } catch (Throwable t) {
            c = null;
        }
        if (c == null || c.length == 0) {
            readSeedFromZip();
            return;
        }
        try {
            JSONObject o = new JSONObject(new String(c, "UTF-8"));
            String packId = o.optString("pack", "");
            int hide = o.optInt("hide", 1);
            if (packId.length() == 0) {
                readSeedFromZip();
                return;
            }
            lay(packId, hide, "独立包首启");
        } catch (Throwable t) {
            Rec.add("独立包 seed.cfg 读不懂：" + t.getMessage() + "，改用 seed_pack.zip 里的清单");
            readSeedFromZip();
        }
    }

    static void readSeedFromZip() {
        byte[] zp = null;
        try {
            zp = Packer.readAsset("seed_pack.zip");
        } catch (Throwable t) {
            zp = null;
        }
        if (zp == null || zp.length == 0) {
            return;
        }
        String id = "";
        try {
            java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(new ByteArrayInputStream(zp));
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                if (!"manifest.json".equals(e.getName())) {
                    continue;
                }
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] b = new byte[4096];
                int k;
                while ((k = zin.read(b)) > 0) {
                    bo.write(b, 0, k);
                }
                JSONObject mf = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
                id = mf.optString("id", mf.optString("name", ""));
                break;
            }
            zin.close();
        } catch (Throwable t) {
            id = "";
        }
        if (id.length() == 0) {
            id = "seed";
        }
        layWithData(id, 1, zp, "独立包首启（按包内清单）");
    }

    static void lay(String packId, int hide, String why) {
        byte[] zp = null;
        try {
            zp = Packer.readAsset("seed_pack.zip");
        } catch (Throwable t) {
            zp = null;
        }
        layWithData(packId, hide, zp, why);
    }

    static void layWithData(String packId, int hide, byte[] zp, String why) {
        try {
            File dir = new File(Pack.root(), packId);
            if (zp != null && zp.length > 0 && !new File(dir, "manifest.json").isFile()) {
                unzip(zp, dir);
            }
            Cfg.put("seed_done", "1");
            Cfg.put("pack_on_" + packId, "1");
            Cfg.put("packauto", "1");
            if (hide == 1) {
                Cfg.put("hidehost", "1");
            }
            Rec.add(why + "：铺好脚本集 " + packId + (hide == 1 ? "，原悬浮球已收" : ""));
        } catch (Throwable t) {
            Rec.add("铺脚本集失败 " + packId + "：" + t.getMessage() + "（目录 " + Pack.root() + "）");
        }
    }

    static void unzip(byte[] data, File dst) throws Throwable {
        if (!dst.exists()) {
            dst.mkdirs();
        }
        String rootCanon = dst.getCanonicalPath();
        ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(data));
        ZipEntry e;
        while ((e = zin.getNextEntry()) != null) {
            String nm = e.getName();
            if (nm.indexOf("..") >= 0) {
                continue;
            }
            File out = new File(dst, nm);
            String cp = out.getCanonicalPath();
            if (!cp.equals(rootCanon) && !cp.startsWith(rootCanon + File.separator)) {
                continue;
            }
            if (e.isDirectory()) {
                out.mkdirs();
            } else {
                File p = out.getParentFile();
                if (p != null && !p.exists()) {
                    p.mkdirs();
                }
                FileOutputStream fo = new FileOutputStream(out);
                byte[] b = new byte[8192];
                int k;
                while ((k = zin.read(b)) > 0) {
                    fo.write(b, 0, k);
                }
                fo.close();
            }
            zin.closeEntry();
        }
        zin.close();
    }

    public static boolean hidden() {
        return "1".equals(Cfg.get("hidehost", "0"));
    }

    public static void showHost() {
        Cfg.put("hidehost", "0");
    }
}