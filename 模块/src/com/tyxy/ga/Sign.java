package com.tyxy.ga;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public class Sign {

    static final String B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

    public static String b64(byte[] b) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i + 2 < b.length) {
            int n = ((b[i] & 0xff) << 16) | ((b[i + 1] & 0xff) << 8) | (b[i + 2] & 0xff);
            sb.append(B64.charAt((n >> 18) & 63)).append(B64.charAt((n >> 12) & 63)).append(B64.charAt((n >> 6) & 63)).append(B64.charAt(n & 63));
            i += 3;
        }
        int rest = b.length - i;
        if (rest == 1) {
            int n = (b[i] & 0xff) << 16;
            sb.append(B64.charAt((n >> 18) & 63)).append(B64.charAt((n >> 12) & 63)).append("==");
        } else if (rest == 2) {
            int n = ((b[i] & 0xff) << 16) | ((b[i + 1] & 0xff) << 8);
            sb.append(B64.charAt((n >> 18) & 63)).append(B64.charAt((n >> 12) & 63)).append(B64.charAt((n >> 6) & 63)).append('=');
        }
        return sb.toString();
    }

    static void wr(OutputStream o, String s) throws Throwable {
        o.write(s.getBytes("UTF-8"));
    }

    static String wrap(String key, String val) {
        String line = key + ": " + val;
        StringBuilder sb = new StringBuilder();
        while (line.length() > 70) {
            sb.append(line.substring(0, 70)).append("\r\n ");
            line = line.substring(70);
        }
        sb.append(line).append("\r\n");
        return sb.toString();
    }

    static byte[] sha256(byte[] b) throws Throwable {
        return MessageDigest.getInstance("SHA-256").digest(b);
    }

    static void digest(MessageDigest md, InputStream in) throws Throwable {
        byte[] buf = new byte[65536];
        int k;
        while ((k = in.read(buf)) > 0) {
            md.update(buf, 0, k);
        }
    }

    static boolean skip(String n) {
        String u = n.toUpperCase();
        if (!u.startsWith("META-INF/")) {
            return false;
        }
        return u.endsWith(".SF") || u.endsWith(".RSA") || u.endsWith(".DSA") || u.endsWith(".EC")
                || u.equals("META-INF/MANIFEST.MF");
    }

    public static class Key {
        public PrivateKey pk;
        public X509Certificate cert;
    }

    public static Key loadKey(byte[] p12, String alias, String pass) throws Throwable {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(new java.io.ByteArrayInputStream(p12), pass.toCharArray());
        Key k = new Key();
        k.pk = (PrivateKey) ks.getKey(alias, pass.toCharArray());
        Certificate c = ks.getCertificate(alias);
        if (c == null) {
            Enumeration<String> en = ks.aliases();
            while (en.hasMoreElements()) {
                String a = en.nextElement();
                if (ks.isKeyEntry(a)) {
                    k.pk = (PrivateKey) ks.getKey(a, pass.toCharArray());
                    c = ks.getCertificate(a);
                    break;
                }
            }
        }
        if (k.pk == null || c == null) {
            throw new RuntimeException("密钥读不出来");
        }
        k.cert = (X509Certificate) c;
        return k;
    }

    public static Key loadKeyDer(byte[] pk8, byte[] cer) throws Throwable {
        if (pk8 == null || pk8.length == 0 || cer == null || cer.length == 0) {
            throw new RuntimeException("DER 密钥或证书为空");
        }
        KeyFactory kf = KeyFactory.getInstance("RSA");
        PrivateKey pk = kf.generatePrivate(new PKCS8EncodedKeySpec(pk8));
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        X509Certificate x = (X509Certificate) cf.generateCertificate(new ByteArrayInputStream(cer));
        Key k = new Key();
        k.pk = pk;
        k.cert = x;
        return k;
    }

    public static Key loadKeyFileDer(File keyFile, File cerFile) throws Throwable {
        byte[] pk8 = readFile(keyFile);
        byte[] cer = readFile(cerFile);
        return loadKeyDer(pk8, cer);
    }

    static byte[] readFile(File f) throws Throwable {
        byte[] b = new byte[(int) f.length()];
        FileInputStream in = new FileInputStream(f);
        int r = 0;
        while (r < b.length) {
            int k = in.read(b, r, b.length - r);
            if (k <= 0) {
                break;
            }
            r += k;
        }
        in.close();
        return b;
    }

    public static Key loadKeyFile(File f, String alias, String pass) throws Throwable {
        byte[] b = new byte[(int) f.length()];
        FileInputStream in = new FileInputStream(f);
        int r = 0;
        while (r < b.length) {
            int k = in.read(b, r, b.length - r);
            if (k <= 0) {
                break;
            }
            r += k;
        }
        in.close();
        return loadKey(b, alias, pass);
    }

    static byte[] tlv(int tag, byte[] content) throws Throwable {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(tag);
        int n = content.length;
        if (n < 0x80) {
            o.write(n);
        } else {
            byte[] len = new byte[4];
            int c = 0;
            int v = n;
            while (v > 0) {
                len[3 - c] = (byte) (v & 0xff);
                v >>= 8;
                c++;
            }
            o.write(0x80 | c);
            o.write(len, 4 - c, c);
        }
        o.write(content);
        return o.toByteArray();
    }

    static byte[] cat(byte[]... parts) throws Throwable {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int i = 0; i < parts.length; i++) {
            o.write(parts[i]);
        }
        return o.toByteArray();
    }

    static byte[] seq(byte[]... p) throws Throwable {
        return tlv(0x30, cat(p));
    }

    static byte[] set(byte[]... p) throws Throwable {
        return tlv(0x31, cat(p));
    }

    static byte[] oct(byte[] p) throws Throwable {
        return tlv(0x04, p);
    }

    static byte[] integer(int v) throws Throwable {
        return tlv(0x02, new BigInteger(String.valueOf(v)).toByteArray());
    }

    static byte[] integer(BigInteger v) throws Throwable {
        return tlv(0x02, v.toByteArray());
    }

    static byte[] oid(String s) throws Throwable {
        String[] sp = s.split("\\.");
        ArrayList<Integer> vals = new ArrayList<Integer>();
        for (int i = 0; i < sp.length; i++) {
            vals.add(Integer.valueOf(Integer.parseInt(sp[i])));
        }
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(vals.get(0).intValue() * 40 + vals.get(1).intValue());
        for (int i = 2; i < vals.size(); i++) {
            int v = vals.get(i).intValue();
            ArrayList<Integer> g = new ArrayList<Integer>();
            do {
                g.add(0, Integer.valueOf(v & 0x7f));
                v >>= 7;
            } while (v > 0);
            for (int j = 0; j < g.size(); j++) {
                int b = g.get(j).intValue();
                if (j < g.size() - 1) {
                    b |= 0x80;
                }
                o.write(b);
            }
        }
        return tlv(0x06, o.toByteArray());
    }

    static byte[] algId(String o) throws Throwable {
        return seq(oid(o), tlv(0x05, new byte[0]));
    }

    static final String OID_DATA = "1.2.840.113549.1.7.1";
    static final String OID_SIGNED = "1.2.840.113549.1.7.2";
    static final String OID_SHA256 = "2.16.840.1.101.3.4.2.1";
    static final String OID_RSA = "1.2.840.113549.1.1.1";

    public static byte[] pkcs7(byte[] content, Key k) throws Throwable {
        Signature sg = Signature.getInstance("SHA256withRSA");
        sg.initSign(k.pk);
        sg.update(content);
        byte[] sig = sg.sign();
        byte[] certDer = k.cert.getEncoded();
        byte[] issuer = k.cert.getSubjectX500Principal().getEncoded();
        byte[] ias = seq(issuer, integer(k.cert.getSerialNumber()));
        byte[] signerInfo = seq(integer(1), ias, algId(OID_SHA256), algId(OID_RSA), oct(sig));
        byte[] signedData = seq(
                integer(1),
                set(algId(OID_SHA256)),
                seq(oid(OID_DATA)),
                tlv(0xA0, certDer),
                set(signerInfo));
        return seq(oid(OID_SIGNED), tlv(0xA0, signedData));
    }

    public static void build(File in, File out, Key k, byte[] axmlNew, java.util.HashMap<String, byte[]> extra) throws Throwable {
        ZipFile zf = new ZipFile(in);
        ArrayList<String> names = new ArrayList<String>();
        ArrayList<byte[]> digs = new ArrayList<byte[]>();
        Enumeration<? extends ZipEntry> en = zf.entries();
        while (en.hasMoreElements()) {
            ZipEntry e = en.nextElement();
            if (e.isDirectory() || skip(e.getName())) {
                continue;
            }
            if (axmlNew != null && "AndroidManifest.xml".equals(e.getName())) {
                digs.add(sha256(axmlNew));
                names.add(e.getName());
                continue;
            }
            if (extra != null && extra.containsKey(e.getName())) {
                digs.add(sha256(extra.get(e.getName())));
                names.add(e.getName());
                continue;
            }
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            InputStream is = zf.getInputStream(e);
            digest(md, is);
            is.close();
            digs.add(md.digest());
            names.add(e.getName());
        }
        if (extra != null) {
            for (String key : extra.keySet()) {
                if (!names.contains(key)) {
                    names.add(key);
                    digs.add(sha256(extra.get(key)));
                }
            }
        }

        ByteArrayOutputStream mf = new ByteArrayOutputStream();
        wr(mf, "Manifest-Version: 1.0\r\n");
        wr(mf, "Created-By: 1.0 (Android)\r\n\r\n");
        for (int i = 0; i < names.size(); i++) {
            wr(mf, wrap("Name", names.get(i)));
            wr(mf, wrap("SHA-256-Digest", b64(digs.get(i))));
            wr(mf, "\r\n");
        }
        byte[] mfb = mf.toByteArray();

        ByteArrayOutputStream sf = new ByteArrayOutputStream();
        wr(sf, "Signature-Version: 1.0\r\n");
        wr(sf, "Created-By: 1.0 (Android)\r\n");
        wr(sf, wrap("SHA-256-Digest-Manifest", b64(sha256(mfb))));
        wr(sf, "\r\n");
        for (int i = 0; i < names.size(); i++) {
            byte[] sec = (wrap("Name", names.get(i)) + wrap("SHA-256-Digest", b64(digs.get(i))) + "\r\n").getBytes("UTF-8");
            ByteArrayOutputStream one = new ByteArrayOutputStream();
            wr(one, wrap("Name", names.get(i)));
            wr(one, wrap("SHA-256-Digest", b64(sha256(sec))));
            wr(one, "\r\n");
            sf.write(one.toByteArray());
        }
        byte[] sfb = sf.toByteArray();
        byte[] p7 = pkcs7(sfb, k);

        FileOutputStream fo = new FileOutputStream(out);
        ZipOutputStream zo = new ZipOutputStream(fo);
        zo.setMethod(ZipOutputStream.DEFLATED);
        en = zf.entries();
        while (en.hasMoreElements()) {
            ZipEntry e = en.nextElement();
            String nm = e.getName();
            if (e.isDirectory()) {
                ZipEntry ne = new ZipEntry(nm);
                zo.putNextEntry(ne);
                zo.closeEntry();
                continue;
            }
            if (skip(nm)) {
                continue;
            }
            ZipEntry ne = new ZipEntry(nm);
            ne.setTime(e.getTime());
            zo.putNextEntry(ne);
            if (axmlNew != null && "AndroidManifest.xml".equals(nm)) {
                zo.write(axmlNew);
            } else if (extra != null && extra.containsKey(nm)) {
                zo.write(extra.get(nm));
            } else {
                InputStream is = zf.getInputStream(e);
                byte[] buf = new byte[65536];
                int kk;
                while ((kk = is.read(buf)) > 0) {
                    zo.write(buf, 0, kk);
                }
                is.close();
            }
            zo.closeEntry();
        }
        if (extra != null) {
            for (String key : extra.keySet()) {
                if (inHasEntry(zf, key)) {
                    continue;
                }
                ZipEntry ne = new ZipEntry(key);
                zo.putNextEntry(ne);
                zo.write(extra.get(key));
                zo.closeEntry();
            }
        }
        ZipEntry m1 = new ZipEntry("META-INF/MANIFEST.MF");
        zo.putNextEntry(m1);
        zo.write(mfb);
        zo.closeEntry();
        ZipEntry m2 = new ZipEntry("META-INF/CERT.SF");
        zo.putNextEntry(m2);
        zo.write(sfb);
        zo.closeEntry();
        ZipEntry m3 = new ZipEntry("META-INF/CERT.RSA");
        zo.putNextEntry(m3);
        zo.write(p7);
        zo.closeEntry();
        zo.flush();
        zo.close();
        fo.close();
        zf.close();
    }

    static boolean inHasEntry(ZipFile zf, String name) {
        Enumeration<? extends ZipEntry> en = zf.entries();
        while (en.hasMoreElements()) {
            if (en.nextElement().getName().equals(name)) {
                return true;
            }
        }
        return false;
    }
}