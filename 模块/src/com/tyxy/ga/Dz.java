package com.tyxy.ga;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Parcelable;

import java.io.ByteArrayOutputStream;
import java.util.List;

public class Dz {

    public static final String PKG = "com.rosan.dhizuku";

    public static volatile IBinder remote;
    public static volatile String owner = "";
    public static volatile int lastResult = -1;
    public static volatile String last = "";
    public static volatile int serverVer = -1;

    static final int T_VER = 0;
    static final int T_VERNAME = 1;
    static final int T_GRANTED = 2;

    public static String ownerPkg(Context c) {
        if (owner != null && owner.length() > 0) {
            return owner;
        }
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
            if (dpm == null) {
                return "";
            }
            List<ComponentName> admins = dpm.getActiveAdmins();
            if (admins == null) {
                return "";
            }
            String po = "";
            for (int i = 0; i < admins.size(); i++) {
                String p = admins.get(i).getPackageName();
                if (dpm.isDeviceOwnerApp(p)) {
                    owner = p;
                    return owner;
                }
                if (dpm.isProfileOwnerApp(p)) {
                    po = p;
                }
            }
            if (po.length() > 0) {
                owner = po;
            }
        } catch (Throwable t) {
        }
        return owner == null ? "" : owner;
    }

    public static boolean installed(Context c) {
        try {
            c.getPackageManager().getPackageInfo(PKG, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static IBinder clientBinder() {
        return new android.os.Binder() {
            protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
                if (code == 0) {
                    try {
                        data.enforceInterface("com.rosan.dhizuku.aidl.IDhizukuClient");
                    } catch (Throwable t) {
                    }
                    if (reply != null) {
                        reply.writeNoException();
                        reply.writeInt(1);
                    }
                    return true;
                }
                try {
                    return super.onTransact(code, data, reply, flags);
                } catch (Throwable t) {
                    return false;
                }
            }
        };
    }

    public static boolean init(Context c) {
        if (c == null) {
            return false;
        }
        IBinder b = remote;
        if (b != null && b.isBinderAlive()) {
            return true;
        }
        String ow = ownerPkg(c);
        if (ow.length() == 0) {
            last = "没找到设备所有者：Dhizuku 还没激活";
            return false;
        }
        try {
            String auth = PKG.equals(ow) ? (PKG + ".server.provider") : (ow + ".dhizuku_server.provider");
            Uri uri = new Uri.Builder().scheme("content").authority(auth).build();
            Bundle ex = new Bundle();
            ex.putBinder("client", clientBinder());
            Bundle r = c.getContentResolver().call(uri, "client", null, ex);
            if (r == null) {
                last = "Dhizuku 没回 binder";
                return false;
            }
            IBinder got = r.getBinder("dhizuku_binder");
            if (got == null) {
                last = "Dhizuku 回了空 binder";
                return false;
            }
            remote = got;
            last = "已连上 Dhizuku（所有者 " + ow + "）";
            return true;
        } catch (Throwable t) {
            last = "连 Dhizuku 失败：" + t;
            return false;
        }
    }

    static Parcel call(IBinder b, int code, Parcel data) {
        Parcel reply = Parcel.obtain();
        try {
            b.transact(code, data, reply, 0);
            reply.readException();
            return reply;
        } catch (Throwable t) {
            try {
                reply.recycle();
            } catch (Throwable t2) {
            }
            last = "调用失败：" + t;
            return null;
        }
    }

    public static int version(Context c) {
        if (!init(c)) {
            return -1;
        }
        Parcel d = Parcel.obtain();
        try {
            d.writeInterfaceToken("com.rosan.dhizuku.aidl.IDhizuku");
        } catch (Throwable t) {
        }
        Parcel r = call(remote, T_VER, d);
        if (r == null) {
            return -1;
        }
        try {
            serverVer = r.readInt();
            return serverVer;
        } catch (Throwable t) {
            return -1;
        } finally {
            try {
                r.recycle();
                d.recycle();
            } catch (Throwable t2) {
            }
        }
    }

    public static boolean granted(Context c) {
        if (!init(c)) {
            return false;
        }
        Parcel d = Parcel.obtain();
        try {
            d.writeInterfaceToken("com.rosan.dhizuku.aidl.IDhizuku");
        } catch (Throwable t) {
        }
        Parcel r = call(remote, T_GRANTED, d);
        if (r == null) {
            return false;
        }
        try {
            return r.readInt() != 0;
        } catch (Throwable t) {
            return false;
        } finally {
            try {
                r.recycle();
                d.recycle();
            } catch (Throwable t2) {
            }
        }
    }

    static IBinder permListener() {
        return new android.os.Binder() {
            protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
                if (code == 1) {
                    try {
                        data.enforceInterface("com.rosan.dhizuku.aidl.IDhizukuRequestPermissionListener");
                        lastResult = data.readInt();
                        last = lastResult == PackageManager.PERMISSION_GRANTED ? "已允许" : ("被拒（" + lastResult + "）");
                    } catch (Throwable t) {
                        last = "读授权结果出错：" + t;
                    }
                    return true;
                }
                try {
                    return super.onTransact(code, data, reply, flags);
                } catch (Throwable t) {
                    return false;
                }
            }
        };
    }

    public static boolean request(Activity a) {
        Context c = a == null ? Res.ctx() : a;
        if (c == null) {
            last = "没有上下文";
            return false;
        }
        if (!init(c)) {
            if (!installed(c)) {
                last = "没装 Dhizuku";
            }
            return false;
        }
        if (granted(c)) {
            last = "已经授权过了";
            return true;
        }
        try {
            Bundle b = new Bundle();
            b.putInt("client_uid", c.getApplicationInfo().uid);
            b.putBinder("client_request_permission_binder", permListener());
            String ow = ownerPkg(c);
            String action = PKG.equals(ow) || ow.length() == 0 ? (PKG + ".action.request.permission") : (ow + ".action.REQUEST_DHIZUKU_PERMISSION");
            Intent i = new Intent(action);
            if (ow.length() > 0) {
                i.setPackage(ow);
            } else {
                i.setPackage(PKG);
            }
            i.putExtras(b);
            i.putExtra("bundle", b);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            c.startActivity(i);
            last = "已拉起 Dhizuku 授权页，点允许就行";
            return true;
        } catch (Throwable t) {
            last = "拉不起来：" + t;
            return false;
        }
    }

    public static String exec(String cmd) {
        Context c = Res.ctx();
        if (c == null) {
            return "没有上下文";
        }
        if (!init(c)) {
            return "Dhizuku 没连上：" + last;
        }
        if (!granted(c)) {
            return "没给授权：先点「申请 Dhizuku」，在它弹出来的页面点允许";
        }
        if (cmd == null || cmd.trim().length() == 0) {
            return "命令是空的";
        }
        Parcel d = Parcel.obtain();
        Parcel r = null;
        try {
            d.writeInterfaceToken("com.rosan.dhizuku.aidl.IDhizuku");
            d.writeStringArray(new String[]{"sh", "-c", cmd});
            d.writeStringArray(null);
            d.writeString("");
            r = call(remote, 11, d);
            if (r == null) {
                return "起进程失败：" + last;
            }
            IBinder pb = r.readStrongBinder();
            if (pb == null) {
                return "Dhizuku 没回进程句柄";
            }
            StringBuilder sb = new StringBuilder();
            sb.append(read(pb, 2));
            String err = read(pb, 3);
            if (err.length() > 0) {
                sb.append("\n[stderr] ").append(err);
            }
            return sb.toString();
        } catch (Throwable t) {
            return "执行失败：" + t;
        } finally {
            try {
                if (r != null) {
                    r.recycle();
                }
                d.recycle();
            } catch (Throwable t2) {
            }
        }
    }

    static String read(IBinder proc, int code) {
        Parcel d = Parcel.obtain();
        Parcel r = Parcel.obtain();
        try {
            d.writeInterfaceToken("com.rosan.dhizuku.aidl.IDhizukuRemoteProcess");
            proc.transact(code, d, r, 0);
            r.readException();
            android.os.ParcelFileDescriptor pfd = r.readFileDescriptor();
            if (pfd == null) {
                return "";
            }
            java.io.InputStream is = new android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            long end = System.currentTimeMillis() + 12000;
            int n;
            while (System.currentTimeMillis() < end && (n = is.read(b)) > 0) {
                bo.write(b, 0, n);
                if (bo.size() > 262144) {
                    break;
                }
            }
            try {
                is.close();
            } catch (Throwable t) {
            }
            return bo.toString("UTF-8");
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                d.recycle();
                r.recycle();
            } catch (Throwable t2) {
            }
        }
    }

    public static String scopes(Context c, String pkg) {
        if (!init(c)) {
            return "Dhizuku 没连上：" + last;
        }
        if (!granted(c)) {
            return "没给授权：先点「申请 Dhizuku」";
        }
        if (pkg == null || pkg.trim().length() == 0) {
            return "包名是空的";
        }
        Parcel d = Parcel.obtain();
        Parcel r = null;
        try {
            d.writeInterfaceToken("com.rosan.dhizuku.aidl.IDhizuku");
            d.writeString(pkg.trim());
            r = call(remote, 15, d);
            if (r == null) {
                return "读失败：" + last;
            }
            String[] arr = r.createStringArray();
            if (arr == null || arr.length == 0) {
                return "（空）";
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < arr.length; i++) {
                if (i > 0) {
                    sb.append(",");
                }
                sb.append(arr[i]);
            }
            return sb.toString();
        } catch (Throwable t) {
            return "读失败：" + t;
        } finally {
            try {
                if (r != null) {
                    r.recycle();
                }
                d.recycle();
            } catch (Throwable t2) {
            }
        }
    }

    public static boolean setScopes(Context c, String pkg, String[] scopes) {
        if (!init(c) || !granted(c)) {
            last = "没连上或没授权";
            return false;
        }
        Parcel d = Parcel.obtain();
        Parcel r = null;
        try {
            d.writeInterfaceToken("com.rosan.dhizuku.aidl.IDhizuku");
            d.writeString(pkg);
            d.writeStringArray(scopes == null ? new String[0] : scopes);
            r = call(remote, 16, d);
            return r != null;
        } catch (Throwable t) {
            last = "写失败：" + t;
            return false;
        } finally {
            try {
                if (r != null) {
                    r.recycle();
                }
                d.recycle();
            } catch (Throwable t2) {
            }
        }
    }

    public static String status(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append("Dhizuku：");
        if (!installed(c)) {
            sb.append("没装");
        } else {
            String ow = ownerPkg(c);
            if (ow.length() == 0) {
                sb.append("装了，但还没被激活成设备所有者（去 Dhizuku 里先激活）");
            } else {
                int v = version(c);
                sb.append("已连上（所有者 ").append(ow).append("，服务端 ").append(v < 0 ? "版本读不到" : ("v" + v)).append("）");
                sb.append(" · 授权 ").append(granted(c) ? "已给" : "没给");
            }
        }
        if (last.length() > 0) {
            sb.append(" · 最近：").append(last);
        }
        return sb.toString();
    }

    public static String hint() {
        return "Dhizuku 是让本应用以「设备所有者」身份干活的另一套通道。要点：手机里先装 Dhizuku 并把它激活成设备所有者，然后在这里点申请，会直接弹它的授权页，点允许即可。授权之后能用它的特权接口（静默装应用、改权限这类），但改的是系统设置层面的东西，不是内存。";
    }
}