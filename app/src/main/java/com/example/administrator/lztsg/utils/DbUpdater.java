package com.example.administrator.lztsg.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.administrator.lztsg.Constants;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据库联网更新。
 *
 * <p>仓库（GitHub）里的 db/ 目录放两个文件：
 * <pre>
 *   db/HentaiDB.db    整份数据库
 *   db/version.json   {"version":3,"md5":"...","note":"..."}
 * </pre>
 * 想发新数据就：传新 db → version 数字 +1。app 起来时比对版本号，只有变大了才下载，
 * 不再像以前那样用「17*1000 字节」猜，也不会每次启动都白下一遍。
 *
 * <p>下载到临时文件，校验 SQLite 头和表结构，通过后才替换；替换前后会把用户的追番状态搬过去。
 */
public class DbUpdater {

    private static final String TAG = "DbUpdater";
    private static final String PREFS = "db_meta";
    private static final String KEY_VERSION = "version";

    /** 仓库里的目录，换仓库/换分支只改这几行 */
    private static final String RAW =
            "https://raw.githubusercontent.com/caijiabao11/HentaiLibrary/master/db/";
    private static final String JSD =
            "https://cdn.jsdelivr.net/gh/caijiabao11/HentaiLibrary@master/db/";
    private static final String STATIC =
            "https://cdn.statically.io/gh/caijiabao11/HentaiLibrary/master/db/";
    private static final String GHACK =
            "https://raw.githack.com/caijiabao11/HentaiLibrary/master/db/";
    private static final String PROXY = "https://ghfast.top/" + RAW;

    /** 按顺序尝试，前面挂了自动切下一个 */
    private static final String[] BASES = {RAW, JSD, STATIC, PROXY, GHACK};

    private static final int CONNECT_TIMEOUT = 4000;
    private static final int READ_TIMEOUT = 8000;

    public interface Callback {
        /**
         * @param updated 是否真的换了库
         * @param message 给用户看的一句话
         */
        void onFinish(boolean updated, String message);
    }

    public static void checkAndUpdate(final Context context, final Callback callback) {
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean updated = false;
                String message = "";
                try {
                    Result r = doUpdate(app);
                    updated = r.updated;
                    message = r.message;
                } catch (Throwable t) {
                    Log.e(TAG, "update failed", t);
                    message = "数据库更新失败";
                }
                final boolean u = updated;
                final String m = message;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        if (callback != null) {
                            callback.onFinish(u, m);
                        }
                    }
                });
            }
        }, "db-updater").start();
    }

    private static class Result {
        boolean updated;
        String message;

        Result(boolean updated, String message) {
            this.updated = updated;
            this.message = message;
        }
    }

    private static Result doUpdate(Context context) {
        File dbFile = context.getDatabasePath(Constants.DATABASE_NAME);
        File dir = dbFile.getParentFile();
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }

        long localVersion = localVersion(context);
        boolean localOk = dbFile.exists() && dbFile.length() > 20480 && hasTables(dbFile);

        // 换库前先记下用户追的番，内置兜底和联网更新两条路都要搬回去
        final List<String> followed = followedNames(dbFile);

        // 0. 本地不可用先用安装包里的那份（断网也能开张）
        if (!localOk) {
            if (seedFromAssets(context, dbFile)) {
                Log.d(TAG, "seeded from assets");
                localVersion = 1;
                saveLocalVersion(context, localVersion);
                localOk = true;
                restoreFollow(dbFile, followed);
            }
        }

        // 1. 再取版本号文件；全部镜像都拿不到就只在本地库不可用时硬下
        JSONObject meta = fetchVersion();
        long remoteVersion = meta == null ? -1 : meta.optLong("version", -1);
        String remoteMd5 = meta == null ? null : meta.optString("md5", null);

        boolean need = !localOk || (remoteVersion > localVersion);
        if (!need) {
            Log.d(TAG, "db up to date, local=" + localVersion + " remote=" + remoteVersion);
            return new Result(false, "");
        }
        Log.d(TAG, "db need update: localOk=" + localOk + " local=" + localVersion + " remote=" + remoteVersion);

        // 2. 下载到临时文件
        File tmp = new File(dir, Constants.DATABASE_NAME + ".tmp");
        boolean downloaded = false;
        for (String base : BASES) {
            if (downloadTo(base + Constants.DATABASE_NAME, tmp)) {
                if (!looksLikeSqlite(tmp)) {
                    Log.w(TAG, "not a sqlite file from " + base);
                    tmp.delete();
                    continue;
                }
                if (remoteMd5 != null && remoteMd5.length() == 32 && !remoteMd5.equalsIgnoreCase(md5(tmp))) {
                    Log.w(TAG, "md5 mismatch from " + base);
                    tmp.delete();
                    continue;
                }
                if (!hasTables(tmp)) {
                    Log.w(TAG, "missing tables in download from " + base);
                    tmp.delete();
                    continue;
                }
                downloaded = true;
                Log.d(TAG, "downloaded from " + base);
                break;
            }
        }
        if (!downloaded) {
            tmp.delete();
            return new Result(false, localOk ? "" : "数据库下载失败，请检查网络");
        }

        // 3. 替换
        deleteSidecars(dbFile);
        if (dbFile.exists() && !dbFile.delete()) {
            tmp.delete();
            return new Result(false, "数据库替换失败");
        }
        if (!tmp.renameTo(dbFile)) {
            // 某些机型 rename 跨目录失败，退化成拷贝
            if (!copy(tmp, dbFile)) {
                tmp.delete();
                return new Result(false, "数据库替换失败");
            }
            tmp.delete();
        }

        // 5. 追番状态回填
        if (!followed.isEmpty()) {
            restoreFollow(dbFile, followed);
        }

        long saveVersion = remoteVersion > 0 ? remoteVersion : localVersion + 1;
        saveLocalVersion(context, saveVersion);
        return new Result(true, "数据库已更新到 v" + saveVersion);
    }

    // ---------------------------------------------------------------- 网络

    /** 安装包里 assets/HentaiDB.db 是随包发的完整库，首次启动或本地库损坏时铺一份出去 */
    private static boolean seedFromAssets(Context context, File dest) {
        InputStream in = null;
        FileOutputStream out = null;
        File tmp = new File(dest.getParentFile(), dest.getName() + ".seed");
        try {
            in = context.getAssets().open(Constants.DATABASE_NAME);
            out = new FileOutputStream(tmp);
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            out.close();
            out = null;
            if (!looksLikeSqlite(tmp) || !hasTables(tmp)) {
                Log.w(TAG, "bad seed in assets");
                tmp.delete();
                return false;
            }
            deleteSidecars(dest);
            dest.delete();
            if (!tmp.renameTo(dest) && !copy(tmp, dest)) {
                tmp.delete();
                return false;
            }
            tmp.delete();
            return true;
        } catch (Exception e) {
            Log.w(TAG, "seedFromAssets -> " + e);
            tmp.delete();
            return false;
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    private static JSONObject fetchVersion() {
        for (String base : BASES) {
            String text = readText(base + "version.json");
            if (text == null || text.trim().isEmpty()) {
                continue;
            }
            try {
                return new JSONObject(text.trim());
            } catch (Exception e) {
                Log.w(TAG, "bad version.json from " + base);
            }
        }
        return null;
    }

    private static String readText(String url) {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Cache-Control", "no-cache");
            if (conn.getResponseCode() != 200) {
                return null;
            }
            in = conn.getInputStream();
            byte[] buf = new byte[4096];
            StringBuilder sb = new StringBuilder();
            int n;
            while ((n = in.read(buf)) > 0) {
                sb.append(new String(buf, 0, n, "UTF-8"));
                if (sb.length() > 64 * 1024) {
                    break;
                }
            }
            return sb.toString();
        } catch (Exception e) {
            Log.w(TAG, "read " + url + " -> " + e);
            return null;
        } finally {
            closeQuietly(in);
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static boolean downloadTo(String url, File dest) {
        HttpURLConnection conn = null;
        InputStream in = null;
        FileOutputStream out = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Cache-Control", "no-cache");
            if (conn.getResponseCode() != 200) {
                Log.w(TAG, "http " + conn.getResponseCode() + " " + url);
                return false;
            }
            in = conn.getInputStream();
            out = new FileOutputStream(dest);
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            return dest.length() > 0;
        } catch (Exception e) {
            Log.w(TAG, "download " + url + " -> " + e);
            return false;
        } finally {
            closeQuietly(in);
            closeQuietly(out);
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ---------------------------------------------------------------- 校验

    private static boolean looksLikeSqlite(File f) {
        RandomAccessFile raf = null;
        try {
            if (!f.exists() || f.length() < 100) {
                return false;
            }
            raf = new RandomAccessFile(f, "r");
            byte[] head = new byte[16];
            raf.readFully(head);
            return "SQLite format 3\u0000".equals(new String(head, "ISO-8859-1"));
        } catch (Exception e) {
            return false;
        } finally {
            closeQuietly(raf);
        }
    }

    private static boolean hasTables(File f) {
        SQLiteDatabase db = null;
        Cursor c = null;
        try {
            db = SQLiteDatabase.openDatabase(f.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            c = db.rawQuery("select count(*) from sqlite_master where type='table' and name in (?,?,?)",
                    new String[]{Constants.TABLE_NAME_MIAN, Constants.TABLE_NAME_MASS, Constants.TABLE_NAME_TAG});
            return c.moveToFirst() && c.getInt(0) == 3;
        } catch (Exception e) {
            Log.w(TAG, "hasTables -> " + e);
            return false;
        } finally {
            closeQuietly(c);
            closeQuietly(db);
        }
    }

    // ---------------------------------------------------------------- 追番状态

    private static List<String> followedNames(File dbFile) {
        List<String> names = new ArrayList<String>();
        SQLiteDatabase db = null;
        Cursor c = null;
        try {
            db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            c = db.rawQuery("select name from " + Constants.TABLE_NAME_MIAN + " where preferences = '1'", null);
            while (c.moveToNext()) {
                String name = c.getString(0);
                if (name != null && !name.isEmpty()) {
                    names.add(name);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "followedNames -> " + e);
        } finally {
            closeQuietly(c);
            closeQuietly(db);
        }
        return names;
    }

    private static void restoreFollow(File dbFile, List<String> names) {
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READWRITE);
            db.beginTransaction();
            try {
                db.execSQL("update " + Constants.TABLE_NAME_MIAN + " set preferences = '0'");
                for (String name : names) {
                    db.execSQL("update " + Constants.TABLE_NAME_MIAN + " set preferences = '1' where name = ?",
                            new Object[]{name});
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (Exception e) {
            Log.w(TAG, "restoreFollow -> " + e);
        } finally {
            closeQuietly(db);
        }
    }

    // ---------------------------------------------------------------- 版本号

    private static long localVersion(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getLong(KEY_VERSION, 0L);
    }

    private static void saveLocalVersion(Context context, long version) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong(KEY_VERSION, version).apply();
    }

    // ---------------------------------------------------------------- 杂项

    private static String md5(File f) {
        FileInputStream in = null;
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            in = new FileInputStream(f);
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            closeQuietly(in);
        }
    }

    private static boolean copy(File src, File dst) {
        FileInputStream in = null;
        FileOutputStream out = null;
        try {
            in = new FileInputStream(src);
            out = new FileOutputStream(dst);
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    private static void deleteSidecars(File dbFile) {
        String base = dbFile.getAbsolutePath();
        new File(base + "-journal").delete();
        new File(base + "-wal").delete();
        new File(base + "-shm").delete();
    }

    private static void closeQuietly(Object c) {
        try {
            if (c instanceof Cursor) {
                ((Cursor) c).close();
            } else if (c instanceof SQLiteDatabase) {
                ((SQLiteDatabase) c).close();
            } else if (c instanceof InputStream) {
                ((InputStream) c).close();
            } else if (c instanceof FileOutputStream) {
                ((FileOutputStream) c).close();
            } else if (c instanceof RandomAccessFile) {
                ((RandomAccessFile) c).close();
            } else if (c instanceof FileInputStream) {
                ((FileInputStream) c).close();
            }
        } catch (Exception ignored) {
        }
    }
}