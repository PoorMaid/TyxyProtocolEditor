package com.tyxy.ga;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class Docs {

    public static final int REQ = 7109;

    public static void ask(Activity a) {
        if (a == null) {
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
            a.startActivityForResult(i, REQ);
        } catch (Throwable t) {
        }
    }

    public static String onResult(Activity a, int req, int res, Intent data) {
        if (req != REQ) {
            return "";
        }
        if (res != Activity.RESULT_OK || data == null || data.getData() == null) {
            return "没选目录";
        }
        Uri u = data.getData();
        try {
            a.getContentResolver().takePersistableUriPermission(u,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Throwable t) {
        }
        Cfg.put("saf_tree", u.toString());
        return "已授权目录：" + u;
    }

    public static String tree() {
        return Cfg.get("saf_tree", "");
    }

    public static boolean ok() {
        return tree().length() > 0;
    }

    public static String name() {
        String t = tree();
        if (t.length() == 0) {
            return "还没授权目录";
        }
        try {
            return Uri.decode(t.substring(t.lastIndexOf('/') + 1));
        } catch (Throwable e) {
            return t;
        }
    }

    public static String list() {
        return list(tree());
    }

    public static String list(String treeUri) {
        if (treeUri == null || treeUri.length() == 0) {
            return "还没授权目录：先去「授权一个目录」";
        }
        Context c = Res.ctx();
        if (c == null) {
            return "没有上下文";
        }
        Cursor cur = null;
        try {
            Uri tree = Uri.parse(treeUri);
            String rootId = DocumentsContract.getTreeDocumentId(tree);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId);
            cur = c.getContentResolver().query(children,
                    new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE,
                            DocumentsContract.Document.COLUMN_SIZE}, null, null, null);
            if (cur == null) {
                return "读不到目录（授权可能失效了，重新授权一次）";
            }
            StringBuilder sb = new StringBuilder();
            int n = 0;
            while (cur.moveToNext() && n < 500) {
                String id = cur.getString(0);
                String nm = cur.getString(1);
                String mt = cur.getString(2);
                long sz = cur.getLong(3);
                boolean dir = "vnd.android.document/directory".equals(mt);
                sb.append(dir ? "d " : "- ").append(nm);
                if (!dir) {
                    sb.append("  ").append(sz);
                }
                sb.append("\n");
                n++;
            }
            if (n == 0) {
                sb.append("（空目录）");
            }
            return sb.toString();
        } catch (Throwable t) {
            return "读目录失败：" + t;
        } finally {
            try {
                if (cur != null) {
                    cur.close();
                }
            } catch (Throwable t2) {
            }
        }
    }

    static String docId(String treeUri, String nm) {
        Context c = Res.ctx();
        if (c == null) {
            return "";
        }
        Cursor cur = null;
        try {
            Uri tree = Uri.parse(treeUri);
            String rootId = DocumentsContract.getTreeDocumentId(tree);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId);
            cur = c.getContentResolver().query(children,
                    new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null);
            if (cur == null) {
                return "";
            }
            while (cur.moveToNext()) {
                if (nm.equals(cur.getString(1))) {
                    return cur.getString(0);
                }
            }
            return "";
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                if (cur != null) {
                    cur.close();
                }
            } catch (Throwable t2) {
            }
        }
    }

    public static String read(String nm) {
        Context c = Res.ctx();
        if (c == null) {
            return null;
        }
        String t = tree();
        if (t.length() == 0) {
            return null;
        }
        String id = docId(t, nm);
        if (id.length() == 0) {
            return null;
        }
        InputStream in = null;
        try {
            Uri d = DocumentsContract.buildDocumentUriUsingTree(Uri.parse(t), id);
            in = c.getContentResolver().openInputStream(d);
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            int total = 0;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
                total += n;
                if (total > 8 * 1024 * 1024) {
                    break;
                }
            }
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable e) {
            return null;
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable t2) {
            }
        }
    }

    public static boolean write(String nm, String text) {
        Context c = Res.ctx();
        if (c == null) {
            return false;
        }
        String t = tree();
        if (t.length() == 0) {
            return false;
        }
        try {
            Uri tree = Uri.parse(t);
            String rootId = DocumentsContract.getTreeDocumentId(tree);
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, rootId);
            String id = docId(t, nm);
            Uri target;
            if (id.length() == 0) {
                target = DocumentsContract.createDocument(c.getContentResolver(), parent, "text/plain", nm);
                if (target == null) {
                    return false;
                }
            } else {
                target = DocumentsContract.buildDocumentUriUsingTree(tree, id);
            }
            OutputStream os = c.getContentResolver().openOutputStream(target, "wt");
            if (os == null) {
                return false;
            }
            os.write((text == null ? "" : text).getBytes("UTF-8"));
            os.flush();
            os.close();
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean rm(String nm) {
        Context c = Res.ctx();
        if (c == null) {
            return false;
        }
        String t = tree();
        if (t.length() == 0) {
            return false;
        }
        String id = docId(t, nm);
        if (id.length() == 0) {
            return false;
        }
        try {
            return DocumentsContract.deleteDocument(c.getContentResolver(),
                    DocumentsContract.buildDocumentUriUsingTree(Uri.parse(t), id));
        } catch (Throwable e) {
            return false;
        }
    }

    public static String status() {
        if (!ok()) {
            return "SAF 目录：没授权";
        }
        return "SAF 目录：已授权 " + name();
    }

    public static String hint() {
        return "「授权一个目录」用的是系统的文件选择器，选完那个目录就长期归本应用读写（重装才会失效）。适合放配置、脚本、备份，不需要任何特权。要和别的应用抢同一个目录时才需要「所有文件访问」。";
    }
}