package com.example.administrator.lztsg.activity;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.administrator.lztsg.MyApplication;
import com.example.administrator.lztsg.R;
import com.example.administrator.lztsg.utils.DbUpdater;

import java.util.Timer;
import java.util.TimerTask;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;


public class WelcomeActivity extends AppCompatActivity {
    private static final int WRITE_PERMISSION = 0x01;
    private static final String TAG = "a";
    private ImageView mImageView;
    private WebView mWebView;

    private int REQUEST_CODE_CONTACT = 101;
    /** 保证只进一次主页：更新回调、超时保险丝谁先到就用谁 */
    private boolean mStarted = false;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);
        init();
        initData();
    }

    private void init() {
        mImageView = findViewById(R.id.welcom_bg);
        mWebView = findViewById(R.id.web_gethtml);
    }

    private void initData() {
        Glide.with(MyApplication.getContext())
                .load(R.drawable.video_bgimg_1)
                .centerCrop()
                .into(mImageView);

        // 联网检查数据库：仓库 db/version.json 里的 version 比本地大才下载
        DbUpdater.checkAndUpdate(this, new DbUpdater.Callback() {
            @Override
            public void onFinish(boolean updated, String message) {
                if (!message.isEmpty()) {
                    Log.d("a", "db: " + message);
                }
                // 拿到结果后仍留一点启动页动画时间
                startOnce(1500);
            }
        });

        // 保险丝：网络卡住也不能把用户困在启动页
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                startOnce(0);
            }
        }, 7000);

        askPermissions();
    }

    private void askPermissions() {
        if (Build.VERSION.SDK_INT < 23) {
            return;
        }
        String[] permissions = {Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};
        if (checkSelfPermission(permissions[0]) != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(permissions[1]) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(permissions, REQUEST_CODE_CONTACT);
        }
    }

    // 权限请求结果回调：给不给都继续，数据库更新那边已经拿到结果才进主页
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        Log.d(TAG, "onRequestPermissionsResult: " + requestCode);
    }

    /**
     * 进主页，只生效一次。
     *
     * <p>更新回调、超时保险丝、权限回调谁先到谁算数，避免连开两个 MainActivity。
     */
    private void startOnce(long delayMs) {
        if (mStarted) {
            return;
        }
        mStarted = true;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(WelcomeActivity.this, MainActivity.class));
                finish();
            }
        }, delayMs);
    }
}
