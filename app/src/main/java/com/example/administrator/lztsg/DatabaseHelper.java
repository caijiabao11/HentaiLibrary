package com.example.administrator.lztsg;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class DatabaseHelper extends SQLiteOpenHelper {
    /**
     * @ context  上下文
     * @ name     数据库名称
     * @ factory  游标工厂
     * @ version  版本号
     */
    public DatabaseHelper(Context context) {
        super(context, Constants.DATABASE_NAME, null, Constants.VERSION_CODE);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        //创建库时回调
        Log.e("创建成果", "创建成果");
        ensureSchema(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        //更新库时回调：旧库里可能缺表/缺列，补齐就好，不动已有数据
        ensureSchema(db);
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        ensureSchema(db);
    }

    /**
     * 保证三张表和总表里的两列都在。
     *
     * <p>库文件是启动时整份下载下来的，老版本、下载中断、或者被 onCreate 建过一份只有总表的库，
     * 都会出现「查 itemmass 说没有这张表」这种崩溃。这里全部用 if not exists / 缺列才加，
     * 不会动已有数据，所以补完用户原来追的番还在。
     */
    public static void ensureSchema(SQLiteDatabase db) {
        try {
            db.execSQL("create table if not exists " + Constants.TABLE_NAME_MIAN
                    + "(_id varchar,name varchar,Introduction varchar,preferences char(1),"
                    + "imgurl varchar,itemmassid integer,itemtag varchar)");
            db.execSQL("create table if not exists " + Constants.TABLE_NAME_MASS
                    + "(mass_id varchar,massname varchar,massimgurl varchar)");
            db.execSQL("create table if not exists " + Constants.TABLE_NAME_TAG
                    + "(tag_id varchar,tagname varchar)");
            // 早期版本建的 HentaiItems 没有这两列，Dao 读它们时会下标越界
            addColumnIfMissing(db, Constants.TABLE_NAME_MIAN, "itemmassid", "integer");
            addColumnIfMissing(db, Constants.TABLE_NAME_MIAN, "itemtag", "varchar");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void addColumnIfMissing(SQLiteDatabase db, String table, String column, String type) {
        Cursor cursor = null;
        boolean exists = false;
        try {
            cursor = db.rawQuery("pragma table_info(" + table + ")", null);
            int nameIndex = cursor.getColumnIndex("name");
            while (cursor.moveToNext()) {
                if (column.equalsIgnoreCase(cursor.getString(nameIndex))) {
                    exists = true;
                    break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        if (!exists) {
            db.execSQL("alter table " + table + " add column " + column + " " + type);
        }
    }
}