package com.example.administrator.lztsg;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.util.Log;

import com.example.administrator.lztsg.items.Item;
import com.example.administrator.lztsg.items.MultipleItem;

import java.util.ArrayList;

public class Dao {
    public ArrayList<MultipleItem> detalist = new ArrayList<>();
    public ArrayList<MultipleItem> detaMasslist = new ArrayList<>();
    public ArrayList<MultipleItem> detaTaglist = new ArrayList<>();
    private final DatabaseHelper mHelper;

    public Dao(Context context) {
        //创建数据库
        mHelper = new DatabaseHelper(context);
    }

    public void insert(String str) {
        //增加
        SQLiteDatabase db = mHelper.getWritableDatabase();
        String sql = "insert into " + Constants.TABLE_NAME_MIAN + "(_id,name,Introduction,preferences,imgurl) values(?,?,?,?,?)";
        db.execSQL(sql, new Object[]{"", "", "", 0, str});
        Log.d("id:", "" + str);
        db.close();
    }

    public void delete() {
        //刪除
        SQLiteDatabase db = mHelper.getWritableDatabase();
        String sql = "delete from " + Constants.TABLE_NAME_MIAN + " where preferences = 0";
        db.execSQL(sql);
        db.close();
    }

    public void update(int live) {
        //更改
        SQLiteDatabase db = mHelper.getWritableDatabase();
        String sql = "update " + Constants.TABLE_NAME_MIAN + " set preferences = " + live;
        db.execSQL(sql);
        db.close();
    }

    public void update(int live, String wherestr) {
        //更改
        SQLiteDatabase db = mHelper.getWritableDatabase();
        String sql = "update " + Constants.TABLE_NAME_MIAN + " set preferences = '" + live + "'" + " where name = '" + wherestr + "'";
        db.execSQL(sql);
        db.close();
    }

    /**
     * 按番剧名读它现在的追番状态。
     *
     * <p>各页列表里那份 Item 是启动时从库里拷出来的副本，详情页改的是库和详情页自己那份，
     * 所以进详情时不能信外面传进来的值，直接问库最稳。
     *
     * @return 0 未追 / 1 已追；库里没有这条时返回 -1
     */
    public int queryPreferences(String name) {
        SQLiteDatabase db = mHelper.getWritableDatabase();
        Cursor cursor = db.rawQuery("select preferences from " + Constants.TABLE_NAME_MIAN
                + " where name = ?", new String[]{name});
        int result = -1;
        if (cursor.moveToFirst()) {
            result = cursor.getInt(0);
        }
        cursor.close();
        db.close();
        return result;
    }

    public void query(String table, String wherestr, String obj,String orsql) {
        int index, index1, index2, index3, index4, index5, index6 = 0;
        int preferences, mass;
        String id, name, Introduction, imgurl, tag = null;
        //查詢
        String sql = "select * from " + table + " where " + wherestr + " like "+ obj;
        SQLiteDatabase db = mHelper.getWritableDatabase();
        Cursor cursor = queryOrRepair(db, sql);
        if (cursor == null) {
            db.close();
            return;
        }
        while (cursor.moveToNext()) {
            switch (table) {
                case Constants.TABLE_NAME_MIAN:
                    index = cursor.getColumnIndex("_id");
                    index1 = cursor.getColumnIndex("name");
                    index2 = cursor.getColumnIndex("Introduction");
                    index3 = cursor.getColumnIndex("preferences");
                    index4 = cursor.getColumnIndex("imgurl");
                    index5 = cursor.getColumnIndex("itemmassid");
                    index6 = cursor.getColumnIndex("itemtag");

                    id = cursor.getString(index);
                    name = cursor.getString(index1);
                    Introduction = cursor.getString(index2);
                    preferences = cursor.getInt(index3);
                    imgurl = cursor.getString(index4);
                    mass = cursor.getInt(index5);
                    tag = cursor.getString(index6);
                    detalist.add(new Item(id, name, Introduction, preferences, imgurl, mass, tag));
                    break;
                case Constants.TABLE_NAME_MASS:
                    index = cursor.getColumnIndex("mass_id");
                    index1 = cursor.getColumnIndex("massname");
                    index2 = cursor.getColumnIndex("massimgurl");
                    id = cursor.getString(index);
                    name = cursor.getString(index1);
                    imgurl = cursor.getString(index2);

                    detaMasslist.add(new Item(id, name,imgurl));
                    break;
                case Constants.TABLE_NAME_TAG:
                    index = cursor.getColumnIndex("tag_id");
                    index1 = cursor.getColumnIndex("tagname");

                    id = cursor.getString(index);
                    name = cursor.getString(index1);

                    detaTaglist.add(new Item(id, name));
                    break;
            }
        }
        cursor.close();
        db.close();
    }

    public void query(String table, String obj) {
        int index, index1, index2, index3, index4, index5, index6 = 0;
        int preferences, mass;
        String id, name, Introduction, imgurl, tag = null;
        //查詢
        SQLiteDatabase db = mHelper.getWritableDatabase();
        String sql = "select * from " + table + " order by " + obj;
        Cursor cursor = queryOrRepair(db, sql);
        if (cursor == null) {
            db.close();
            return;
        }
        while (cursor.moveToNext()) {
            switch (table) {
                case Constants.TABLE_NAME_MIAN:
                    index = cursor.getColumnIndex("_id");
                    index1 = cursor.getColumnIndex("name");
                    index2 = cursor.getColumnIndex("Introduction");
                    index3 = cursor.getColumnIndex("preferences");
                    index4 = cursor.getColumnIndex("imgurl");
                    index5 = cursor.getColumnIndex("itemmassid");
                    index6 = cursor.getColumnIndex("itemtag");

                    id = cursor.getString(index);
                    name = cursor.getString(index1);
                    Introduction = cursor.getString(index2);
                    preferences = cursor.getInt(index3);
                    imgurl = cursor.getString(index4);
                    mass = cursor.getInt(index5);
                    tag = cursor.getString(index6);
                    detalist.add(new Item(id, name, Introduction, preferences, imgurl, mass, tag));
                    break;
                case Constants.TABLE_NAME_MASS:
                    index = cursor.getColumnIndex("mass_id");
                    index1 = cursor.getColumnIndex("massname");
                    index2 = cursor.getColumnIndex("massimgurl");
                    id = cursor.getString(index);
                    name = cursor.getString(index1);
                    imgurl = cursor.getString(index2);

                    detaMasslist.add(new Item(id, name,imgurl));
                    break;
                case Constants.TABLE_NAME_TAG:
                    index = cursor.getColumnIndex("tag_id");
                    index1 = cursor.getColumnIndex("tagname");

                    id = cursor.getString(index);
                    name = cursor.getString(index1);

                    detaTaglist.add(new Item(id, name));
                    break;
            }
        }
        cursor.close();
        db.close();
    }

    public void query(String table, String wherestr, String obj) {
        int index, index1, index2, index3, index4, index5, index6 = 0;
        int preferences, mass;
        String id, name, Introduction, imgurl, tag = null;
        //查詢+条件
        SQLiteDatabase db = mHelper.getWritableDatabase();
        String sql = "select * from " + table + " where " + wherestr + " = '" + obj + "'";
        Cursor cursor = queryOrRepair(db, sql);
        if (cursor == null) {
            db.close();
            return;
        }
        while (cursor.moveToNext()) {
            switch (table) {
                case Constants.TABLE_NAME_MIAN:
                    index = cursor.getColumnIndex("_id");
                    index1 = cursor.getColumnIndex("name");
                    index2 = cursor.getColumnIndex("Introduction");
                    index3 = cursor.getColumnIndex("preferences");
                    index4 = cursor.getColumnIndex("imgurl");
                    index5 = cursor.getColumnIndex("itemmassid");
                    index6 = cursor.getColumnIndex("itemtag");

                    id = cursor.getString(index);
                    name = cursor.getString(index1);
                    Introduction = cursor.getString(index2);
                    preferences = cursor.getInt(index3);
                    imgurl = cursor.getString(index4);
                    mass = cursor.getInt(index5);
                    tag = cursor.getString(index6);
                    detalist.add(new Item(id, name, Introduction, preferences, imgurl, mass, tag));
                    break;
                case Constants.TABLE_NAME_MASS:
                    index = cursor.getColumnIndex("mass_id");
                    index1 = cursor.getColumnIndex("massname");
                    index2 = cursor.getColumnIndex("massimgurl");
                    id = cursor.getString(index);
                    name = cursor.getString(index1);
                    imgurl = cursor.getString(index2);

                    detaMasslist.add(new Item(id, name,imgurl));
                    break;
                case Constants.TABLE_NAME_TAG:
                    index = cursor.getColumnIndex("tag_id");
                    index1 = cursor.getColumnIndex("tagname");

                    id = cursor.getString(index);
                    name = cursor.getString(index1);

                    detaTaglist.add(new Item(id, name));
                    break;
            }

        }
        cursor.close();
        db.close();
    }

    /**
     * 查一次；碰上「表不存在 / 库文件不完整」先补结构再重试一次。
     *
     * <p>库是启动时整份下载的，中途中断或者版本太旧都会缺表，缺表不该让整个页面崩掉：
     * 补完表最多是分类、标签这类数据为空，主列表照常能用。
     *
     * @return 查不到时返回 null，调用方直接跳过
     */
    private Cursor queryOrRepair(SQLiteDatabase db, String sql) {
        try {
            return db.rawQuery(sql, null);
        } catch (SQLiteException e) {
            e.printStackTrace();
        }
        try {
            DatabaseHelper.ensureSchema(db);
            return db.rawQuery(sql, null);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
