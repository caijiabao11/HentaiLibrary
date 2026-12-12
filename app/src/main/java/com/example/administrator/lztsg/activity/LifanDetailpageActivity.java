package com.example.administrator.lztsg.activity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.airbnb.lottie.LottieAnimationView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.example.administrator.lztsg.Dao;
import com.example.administrator.lztsg.DatabaseHelper;
import com.example.administrator.lztsg.MyApplication;
import com.example.administrator.lztsg.MyToast;
import com.example.administrator.lztsg.R;
import com.example.administrator.lztsg.items.Item;
import com.example.administrator.lztsg.items.MultipleItem;
import com.example.administrator.lztsg.utils.RightHalfCoverTransform;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.transition.platform.MaterialContainerTransform;
import com.makeramen.roundedimageview.RoundedImageView;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.List;

import jp.wasabeef.glide.transformations.BlurTransformation;

public class LifanDetailpageActivity extends AppCompatActivity {

    private static final String[] TAB_TITLES = {"概览", "吐槽", "角色", "评论", "制作人员"};

    private ImageView mImageView, mBgCover;
    private TextView mItemTitView, mItemIntroductionView;
    private TextView mItemIdView, mItemMass;
    private TextView mFollowText, mBtnMore;
    private LottieAnimationView mLottie;
    private View mBtnLikeArea;
    private ChipGroup mTagGrid;
    private Toolbar mToolbar;
    private AppBarLayout mAppBar;
    private MaterialButton mBtnWatch;
    private TabLayout mTabs;
    private FrameLayout mHeroLayer;
    private CollapsingToolbarLayout mCollapsing;

    /** 列表里被点的那张封面在屏幕上的位置，用来做飞入动画 */
    private Rect mHeroRect;
    private View mFlyingCover;
    private ValueAnimator mHeroAnimator;
    private int mHeroRetry = 0;
    private boolean mCoverLoaded = false;
    private boolean mHeroStarted = false;

    private Dao dao = LifanMoreFragment.dao;
    private static int preferences;
    private static int position, position1;
    public static List<MultipleItem> mData = LifanMoreFragment.mData;
    public static List<MultipleItem> mData1 = LifanLiveFragment.mData;
    private Item item, item1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupContainerTransform();
        setContentView(R.layout.activity_lifan_detailpage);
        mHeroLayer = findViewById(R.id.hero_layer);
        init();
        initData();
    }

    /**
     * Material Motion 的容器变换：整张卡片就地撑开成详情页，
     * 尺寸、圆角、内容都是库在插值，不用自己算坐标。
     */
    private void setupContainerTransform() {
        Window window = getWindow();

        MaterialContainerTransform enter = new MaterialContainerTransform(this, true);
        enter.setDuration(400);
        enter.setDrawingViewId(R.id.transition_root);
        enter.setScrimColor(Color.TRANSPARENT);
        enter.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
        window.setSharedElementEnterTransition(enter);

        MaterialContainerTransform exit = new MaterialContainerTransform(this, false);
        exit.setDuration(350);
        exit.setDrawingViewId(R.id.transition_root);
        exit.setScrimColor(Color.TRANSPARENT);
        exit.setInterpolator(new PathInterpolator(0.4f, 0f, 1f, 1f));
        window.setSharedElementReturnTransition(exit);
    }

    private void init() {
        mImageView = findViewById(R.id.item_img);
        mBgCover = findViewById(R.id.bg_cover);
        mItemTitView = findViewById(R.id.item_tit);
        mItemIntroductionView = findViewById(R.id.item_introduction);
        mItemIdView = findViewById(R.id.item_id);
        mItemMass = findViewById(R.id.item_mass);
        mTagGrid = findViewById(R.id.tag_grid);
        mLottie = findViewById(R.id.like_lottie);
        mBtnLikeArea = findViewById(R.id.like_area);
        mFollowText = findViewById(R.id.follow_text);
        mBtnWatch = findViewById(R.id.btn_watch);
        mBtnMore = findViewById(R.id.btn_more);
        mTabs = findViewById(R.id.tabs);
        mToolbar = findViewById(R.id.toolbar);
        mAppBar = findViewById(R.id.app_bar);
        mCollapsing = findViewById(R.id.collapsing);

        setSupportActionBar(mToolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setDisplayShowTitleEnabled(false);
        }

        // 头部整体加高一个状态栏，背景图一起铺上去，状态栏和头图就是一整块
        int statusBarHeight = getStatusBarHeight();
        ViewGroup.LayoutParams headerParams = mCollapsing.getLayoutParams();
        headerParams.height = dp(400) + statusBarHeight;
        mCollapsing.setLayoutParams(headerParams);

        ViewGroup.LayoutParams toolbarParams = mToolbar.getLayoutParams();
        int toolbarHeight = toolbarParams.height > 0 ? toolbarParams.height : dp(56);
        toolbarParams.height = toolbarHeight + statusBarHeight;
        mToolbar.setLayoutParams(toolbarParams);
        mToolbar.setPadding(0, statusBarHeight, 0, 0);

        // Tab：先做视觉，切过去没有内容的给个提示
        for (String title : TAB_TITLES) {
            mTabs.addTab(mTabs.newTab().setText(title));
        }
        mTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() != 0) {
                    toast("「" + TAB_TITLES[tab.getPosition()] + "」还没接数据");
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        mBtnLikeArea.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startLottie();
            }
        });

        mBtnWatch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toast("还没有可播放的源");
            }
        });

        mBtnMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mItemIntroductionView.setMaxLines(60);
                mBtnMore.setVisibility(View.GONE);
            }
        });

        // 折叠到只剩工具栏时，把标题交给 actionBar
        mAppBar.addOnOffsetChangedListener(new AppBarLayout.OnOffsetChangedListener() {
            @Override
            public void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
                int range = appBarLayout.getTotalScrollRange();
                boolean collapsed = range > 0 && Math.abs(verticalOffset) >= range - 2;
                ActionBar bar = getSupportActionBar();
                if (bar != null) {
                    bar.setDisplayShowTitleEnabled(collapsed);
                    if (collapsed) {
                        bar.setTitle(mItemTitView.getText());
                    }
                }
            }
        });
    }

    private void initData() {
        Intent intent = getIntent();
        Bundle bundle = intent.getExtras();
        String coverUrl = bundle == null ? null : bundle.getString("itemImgurl");

        // 记录列表封面的位置
        if (bundle != null) {
            int l = bundle.getInt("heroLeft", -1);
            int t = bundle.getInt("heroTop", -1);
            int w = bundle.getInt("heroWidth", 0);
            int h = bundle.getInt("heroHeight", 0);
            if (l >= 0 && t >= 0 && w > 0 && h > 0) {
                mHeroRect = new Rect(l, t, l + w, t + h);
            }
        }

        // 背景：整张封面（平摊封面也完整保留），缩小后模糊，省内存
        Glide.with(this)
                .load(coverUrl)
                .override(420, 760)
                .transform(new BlurTransformation(25, 3))
                .into(mBgCover);

        // 封面：平摊封面自动只取右半页
        Glide.with(this)
                .load(coverUrl)
                .placeholder(R.drawable.none)
                .transform(new RightHalfCoverTransform())
                .into(mImageView);

        mItemTitView.setText(bundle.getString("itemTitle"));
        mItemIntroductionView.setText(bundle.getString("itemIntroduction"));
        mItemIdView.setText(bundle.getString("itemId"));
        mItemMass.setText(bundle.getString("itemMasstit"));
        preferences = bundle.getInt("itemPreferences");
        position = bundle.getInt("itemPosition");
        position1 = bundle.getInt("item1Position");

        try {
            JSONArray tagarr = new JSONArray(bundle.getString("itemTag"));
            addTags(mTagGrid, tagarr);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        // 进场动画
        mLottie.setVisibility(View.VISIBLE);
        Animation livefabon = AnimationUtils.loadAnimation(this, R.anim.scale);
        mLottie.setAnimation(livefabon);
        if (preferences != 0) {
            mLottie.setMinAndMaxProgress(0f, 0.5f);
        } else {
            mLottie.setMinAndMaxProgress(0.5f, 1f);
        }
        mLottie.playAnimation();
        updateFollowText();

        // 标题长按复制
        mItemTitView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                ClipboardManager cmb = (ClipboardManager) MyApplication.getContext()
                        .getSystemService(Context.CLIPBOARD_SERVICE);
                cmb.setText(mItemTitView.getText());
                toast("复制成功啦，快去粘贴吧:)");
                return false;
            }
        });

        // 点简介切换展开/收起
        mItemIntroductionView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mItemIntroductionView.getMaxLines() == 6) {
                    mItemIntroductionView.setMaxLines(60);
                    mBtnMore.setVisibility(View.GONE);
                } else {
                    mItemIntroductionView.setMaxLines(6);
                    mBtnMore.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    /** 标签用流式排布，宽度跟着文字走，不做等宽格子 */
    private void addTags(ChipGroup group, JSONArray tagarr) {
        if (group == null || tagarr == null) {
            return;
        }
        for (int i = 0; i < tagarr.length(); i++) {
            String raw = tagarr.optString(i);
            String name = getTagname(raw);
            if (TextUtils.isEmpty(name)) {
                name = raw;
            }
            if (TextUtils.isEmpty(name)) {
                continue;
            }
            group.addView(createTagChip(name));
        }
    }

    private Chip createTagChip(String name) {
        Chip chip = new Chip(this);
        chip.setText(name);
        chip.setTextSize(14);
        chip.setTextColor(getResources().getColor(R.color.colorTextTitle));
        chip.setChipBackgroundColor(ColorStateList.valueOf(Color.WHITE));
        chip.setChipStrokeWidth(dp(1));
        chip.setChipStrokeColor(ColorStateList.valueOf(Color.parseColor("#E6E6E6")));
        chip.setChipCornerRadius(dp(12));
        chip.setChipIconVisible(false);
        chip.setCloseIconVisible(false);
        chip.setCheckable(false);
        chip.setClickable(false);
        chip.setEnsureMinTouchTargetSize(false);
        chip.setChipStartPadding(dp(14));
        chip.setChipEndPadding(dp(14));
        chip.setChipMinHeight(dp(40));
        chip.setMinimumHeight(dp(40));
        return chip;
    }

    private String getTagname(String id) {
        if (dao == null || dao.detaTaglist == null) {
            return null;
        }
        for (MultipleItem item : dao.detaTaglist) {
            final Item value = (Item) item;
            if (value.getId().startsWith(id)) {
                return value.getTitle();
            }
        }
        return null;
    }

    private void startLottie() {
        DatabaseHelper helper = new DatabaseHelper(this);
        helper.getWritableDatabase();

        dao = new Dao(this);
        String name = (String) mItemTitView.getText();

        if (mData != null) {
            item = (Item) mData.get(position);
        }
        if (mData1 != null) {
            item1 = (Item) mData1.get(position1);
        }
        if (preferences != 0) {
            preferences = 0;
            dao.update(0, name);
            if (item != null) {
                item.setPreferences(0);
            }
            if (item1 != null) {
                item1.setPreferences(0);
            }
            mLottie.setMinAndMaxProgress(0.5f, 1f);
            mLottie.playAnimation();
        } else {
            preferences = 1;
            dao.update(1, name);
            if (item != null) {
                item.setPreferences(1);
            }
            if (item1 != null) {
                item1.setPreferences(1);
            }
            mLottie.setMinAndMaxProgress(0f, 0.5f);
            mLottie.playAnimation();
        }
        updateFollowText();
    }

    private void updateFollowText() {
        if (mFollowText != null) {
            mFollowText.setText(preferences != 0 ? "已追" : "追番");
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_lifan_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        if (item.getItemId() == R.id.action_share) {
            share();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void share() {
        String text = mItemTitView.getText() + " " + mItemIdView.getText();
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, "分享到"));
    }

    private void toast(String msg) {
        MyToast.makeText(this, msg, 1000,
                Gravity.FILL_HORIZONTAL | Gravity.BOTTOM).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int getStatusBarHeight() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) {
            return getResources().getDimensionPixelSize(resId);
        }
        return dp(24);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // 返回键时先把心形收起来
        mLottie.setVisibility(View.INVISIBLE);
        return super.onKeyDown(keyCode, event);
    }
}