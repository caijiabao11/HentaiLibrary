package com.example.administrator.lztsg.activity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;

import com.makeramen.roundedimageview.RoundedImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.example.administrator.lztsg.R;
import com.example.administrator.lztsg.items.Item;
import com.example.administrator.lztsg.items.MultipleItem;
import com.example.administrator.lztsg.utils.DensityUtils;
import com.example.administrator.lztsg.utils.HideUtils;
import com.example.administrator.lztsg.utils.RightHalfCoverTransform;
import com.google.android.material.transition.MaterialSharedAxis;
import com.bumptech.glide.Glide;

import java.util.List;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

public class LifanActivity extends AppCompatActivity implements View.OnClickListener {
    private static final String TAG = "LifanActivity";
    private LinearAdapter mLinearAdaoter;
    private LinearAdapter.ItemHolder mItemHolder;
    private ImageButton mImgButton, mSearchButton;
    public static Button mBut_more, mBut_live, mBut_mass, mBut_label,mBut_random;
    public static EditText mSearch;
    private WebView mWebView;
    private RecyclerView mRecyclerView;
    private StaggeredGridLayoutManager mStaggeredGridLayoutManager;
    private RelativeLayout mRelativeLayoutSearch;
    private LifanMoreFragment mLifanMoreFragment = new LifanMoreFragment();
    private LifanLiveFragment mLifanLiveFragment = new LifanLiveFragment();
    private LifanMassFragment mLifanMassFragment = new LifanMassFragment();
    private LifanTagFragment mLifanTagFragment = new LifanTagFragment();
    private LifanRandomFragment mLifanRandomFragment = new LifanRandomFragment();
    private LifanMass_putFragment mLifanMass_putFragment;
    private LifanTag_putFragment mLifanTag_putFragment;
    public static Fragment currentFragment;
    private LinearLayout mTab_main;
    private View mFabTop;
    private Rect mFabRect;
    private View mWatchOverlay;
    /** 飞行层里「开始观看」这段文字的自然宽度（px），缩宽度时按它算比例 */
    private int mWatchLabelWidth = -1;
    private Toolbar mToolbar;
    private List<MultipleItem> mData, mAllData;
    public static Fragment mFrag1;
    private static Fragment mFrag2;
    private static Fragment mFrag3;
    private static Fragment mFrag4;
    private static Fragment mFrag5;
    public static int nowselecttab;
    public int[] firstStaggeredGridPosition = {0, 0};
    public int[] lastStaggeredGridPosition = {0, 0};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lifan);
        setSupportActionBar(mToolbar);
        init();
        onSearch();
        initEvents();

//        mImgButton.setOnClickListener(this);

        //默认选第一个Tab
        selectTab(0);
    }

    private void initEvents() {
        mBut_more.setOnClickListener(this);
        mBut_live.setOnClickListener(this);
        mBut_mass.setOnClickListener(this);
        mBut_label.setOnClickListener(this);
        mBut_random.setOnClickListener(this);
    }

    private void init() {
        mRecyclerView = findViewById(R.id.run_main);
        mSearch = findViewById(R.id.edt_search);
        mImgButton = findViewById(R.id.imgbutton);
        mToolbar = findViewById(R.id.toolbar);
        mTab_main = findViewById(R.id.tab_main);

        mBut_more = findViewById(R.id.but_more);
        mBut_live = findViewById(R.id.but_live);
        mBut_mass = findViewById(R.id.but_mass);
        mBut_label = findViewById(R.id.but_label);
        mBut_random = findViewById(R.id.but_random);

        // 回顶：列表页右下角那个方块，进详情时会「长成」开始观看
        mFabTop = findViewById(R.id.fab_top);
        if (mFabTop != null) {
            mFabTop.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Fragment f = getSupportFragmentManager().findFragmentById(R.id.fragmentLayout);
                    if (f == null || f.getView() == null) {
                        return;
                    }
                    View list = f.getView().findViewById(R.id.run_main);
                    if (list instanceof RecyclerView) {
                        ((RecyclerView) list).smoothScrollToPosition(0);
                    }
                }
            });
        }
    }

    //载入图片+标题
    private void initData() {
        this.mData = mLifanMoreFragment.mData;
        this.mAllData = mLifanMoreFragment.mAllData;
    }

    @Override
    protected void onPause() {
        super.onPause();

    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        //监听点击空白处关闭软键盘
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            View v = getCurrentFocus();

            if (HideUtils.ggetInstance().isShouldHideInput(v, ev)) {
                HideUtils.ggetInstance().hideSoftInput(v.getWindowToken(), this);
                mSearch.setCursorVisible(false);
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    //搜索框
    public void onSearch() {
//        mSearch.setWidth(885);

        mSearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            //监听搜索按钮
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    // 当按了搜索之后关闭软键盘
                    ((InputMethodManager) mSearch.getContext().getSystemService(
                            Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(
                            LifanActivity.this.getCurrentFocus().getWindowToken(),
                            InputMethodManager.HIDE_NOT_ALWAYS);
                    mSearch.setCursorVisible(false);
                    return true;
                }
                return false;
            }
        });
        mSearch.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    //点击编辑框的时候显示光标
                    mSearch.setCursorVisible(true);
                }
                return false;
            }
        });
        mSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                //这是文本框改变之前会执行的动作
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                //这个应该是在改变的时候会做的动作吧，具体还没用到过。
            }

            @Override
            public void afterTextChanged(Editable s) {
                //这是文本框改变之后 会执行的动作
                if (!(currentFragment instanceof LifanTagFragment)){
                    doChangeColor(mSearch.toString().trim());
                }
            }

            private void doChangeColor(String text) {
                String data = mSearch.getText().toString();
                switch (nowselecttab) {
                    case 0:
                        mData = LifanMoreFragment.mData;
                        mAllData = LifanMoreFragment.mAllData;
                        break;
                    case 1:
                        mData = LifanLiveFragment.mData;
                        mAllData = LifanLiveFragment.mAllData;
                        break;
                    case 2:
                        if (currentFragment instanceof LifanMassFragment){
                            mData = LifanMassFragment.mData;
                            mAllData = LifanMassFragment.mAllData;
                        } else{
                            mData = LifanMass_putFragment.mData;
                            mAllData = LifanMass_putFragment.mAllData;
                        }
                        break;
                    case 3:
                        if (currentFragment instanceof LifanTagFragment){
                            mData = LifanTagFragment.mData;
                            mAllData = LifanTagFragment.mAllData;
                        } else{
                            mData = LifanTag_putFragment.mData;
                            mAllData = LifanTag_putFragment.mAllData;
                        }
                        break;
                }
                if (mData != null){
                    mData.clear();
                }
                // 判断当前展示的Fragment是哪个Fragment的实例
                if (currentFragment instanceof LifanMoreFragment ||
                        currentFragment instanceof LifanLiveFragment ||
                        currentFragment instanceof LifanMassFragment ||
                        currentFragment instanceof LifanMass_putFragment) {

                    querySelectArrTit(data,mAllData);

                } else if (currentFragment instanceof LifanMass_putFragment){
                    querySelectArrTit(data,mAllData);
                }

                //刷新
                if (mLifanMoreFragment.mLinearAdaoter != null) {
                    mLifanMoreFragment.mLinearAdaoter.notifyDataSetChanged();
                }
                if (mLifanLiveFragment.mLinearAdaoter != null) {
                    mLifanLiveFragment.mLinearAdaoter.notifyDataSetChanged();
                }
                if (mLifanMassFragment.mLinearAdaoter != null) {
                    mLifanMassFragment.mLinearAdaoter.notifyDataSetChanged();
                }
                if (mLifanMass_putFragment.mLinearAdaoter != null){
                    mLifanMass_putFragment.mLinearAdaoter.notifyDataSetChanged();
                }
                if (mLifanTagFragment.mLinearAdaoter != null) {
                    mLifanTagFragment.mLinearAdaoter.notifyDataSetChanged();
                }
                if (mLifanTag_putFragment.mLinearAdaoter != null) {
                    mLifanTag_putFragment.mLinearAdaoter.notifyDataSetChanged();
                }
            }

            private void querySelectArrTit(String data, List<MultipleItem> mAllData) {
                //搜索title
                for (MultipleItem item : mAllData) {
                    final Item value = (Item) item;
                    //.startsWith   以指定字符串开头筛选（精准搜索）
                    //.contains     以字符串中是否存在筛选（模糊搜索）
                    if (value.getTitle().contains(data)) {
                        mData.add(value);
                    }
                }
            }

            private void querySelectArrTag(String data, List<MultipleItem> mAllData) {
                //搜索mass
                for (MultipleItem item : mAllData) {
                    final Item value = (Item) item;
                    //.startsWith   以指定字符串开头筛选（精准搜索）
                    //.contains     以字符串中是否存在筛选（模糊搜索）
                    if (value.getmTag().contains(data)) {
                        mData.add(value);
                    }
                }
            }


        });

    }

    @Override
    public void onClick(View v) {
        resetImgs();//按钮全变成灰色
        switch (v.getId()) {
//            case R.id.imgbutton:
//                if (LifanMoreFragment.mQieHuan) {
////                    LifanMoreFragment.mQieHuan = false;
//                    mTab_main.setVisibility(View.GONE);
//                } else if (LifanMoreFragment.mQieHuan == false) {
////                    LifanMoreFragment.mQieHuan = true;
//                    mTab_main.setVisibility(View.VISIBLE);
//                }
////                mLifanMoreFragment.LinearRecyclerView(LifanMoreFragment.mQieHuan);
//                break;
            case R.id.but_more:
                selectTab(0);
                nowselecttab = 0;
                break;
            case R.id.but_live:
                selectTab(1);
                nowselecttab = 1;
                break;
            case R.id.but_mass:
                selectTab(2);
                nowselecttab = 2;
                break;
            case R.id.but_label:
                selectTab(3);
                nowselecttab = 3;
                break;
            case R.id.but_random:
                selectTab(4);
                nowselecttab = 4;
                break;
        }
    }

    //进行选中Tab的处理
    private void selectTab(int index) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
//        hideFragments(fragmentTransaction);
        switch (index) {
            case 0:
                mBut_more.setBackground(getResources().getDrawable(R.drawable.but_more_radius_bg_black));
                if (mFrag1 == null) {
                    mFrag1 = new LifanMoreFragment();
                    currentFragment = mFrag1;
                }
                fragmentTransaction.replace(R.id.fragmentLayout, mFrag1);
                break;
            case 1:
                mBut_live.setBackground(getResources().getDrawable(R.drawable.but_like_radius_bg_black));
                if (mFrag2 == null) {
                    mFrag2 = new LifanLiveFragment();
                    currentFragment = mFrag2;
                }
                fragmentTransaction.replace(R.id.fragmentLayout, mFrag2);
                break;
            case 2:
                mBut_mass.setBackground(getResources().getDrawable(R.drawable.but_mass_radius_bg_black));
                if (mFrag3 == null) {
                    mFrag3 = new LifanMassFragment();
                    currentFragment = mFrag3;
                }
                fragmentTransaction.replace(R.id.fragmentLayout, mFrag3);
                break;
            case 3:
                mBut_label.setBackground(getResources().getDrawable(R.drawable.but_label_radius_bg_black));
                if (mFrag4 == null) {
                    mFrag4 = new LifanTagFragment();
                    currentFragment = mFrag4;
                }
                fragmentTransaction.replace(R.id.fragmentLayout, mFrag4);
                break;
            case 4:
                mBut_random.setBackground(getResources().getDrawable(R.drawable.but_random_radius_bg_black));
                if (mFrag5 == null) {
                    mFrag5 = new LifanRandomFragment();
                    currentFragment = mFrag5;
                }
                fragmentTransaction.replace(R.id.fragmentLayout, mFrag5);
                break;
        }
        fragmentTransaction.commit();
        if (!(currentFragment instanceof LifanTagFragment)){
            if (LifanTagFragment.butcode == 1){
                LifanTagFragment.butcode = 0;
                LifanTagFragment.OnAnimButonTag(-DensityUtils.dip2px(this,150),0);
            }
            mSearch.getText().clear();//清空输入框
        }

    }

    //将全部的Fragment隐藏
    private void hideFragments(FragmentTransaction fragmentTransaction) {
        if (mFrag1 != null) {
            fragmentTransaction.hide(mFrag1);
        }
        if (mFrag2 != null) {
            fragmentTransaction.hide(mFrag2);
        }
        if (mFrag3 != null) {
            fragmentTransaction.hide(mFrag3);
        }
        if (mFrag4 != null) {
            fragmentTransaction.hide(mFrag4);
        }
        if (mFrag5 != null) {
            fragmentTransaction.hide(mFrag5);
        }
    }

    //将全部Button置为灰色
    private void resetImgs() {
        mBut_more.setBackground(getResources().getDrawable(R.drawable.but_more_radius_bg_white));
        mBut_live.setBackground(getResources().getDrawable(R.drawable.but_like_radius_bg_white));
        mBut_mass.setBackground(getResources().getDrawable(R.drawable.but_mass_radius_bg_white));
        mBut_label.setBackground(getResources().getDrawable(R.drawable.but_label_radius_bg_white));
        mBut_random.setBackground(getResources().getDrawable(R.drawable.but_random_radius_bg_white));
    }



    /** 进入 / 退出的转场时长，调这两个数就能整体加减速 */
    // 与封面飞行时长对齐：整页滑入和封面落地同时结束，
    // 相对运动才会一直持续到落点，那道“弧”才不会被最后一段静止拉直
    public static final long ENTER_DURATION = 510L;
    public static final long EXIT_DURATION = 440L;

    /** 封面横向领先指数：位移取 (1-t)^k，k 越大，起步那一下横向走得越多 */
    public static final float HERO_X_POW = 1.8f;
    /** 封面纵向滞后指数：位移取 t^k，k 越大，前半程越不动、收尾才升到位 */
    public static final float HERO_Y_POW = 1.8f;

    /** 打开里番详情页：整页从右侧插入，列表同时往左让位 */
    public void openDetail(View sharedView, Bundle args) {
        if (getSupportFragmentManager().findFragmentByTag(LifanDetailFragment.TAG_NAME) != null) {
            return;
        }
        LifanDetailFragment fragment = new LifanDetailFragment();
        fragment.setArguments(args);

        // 不用 Fragment 自带的进入/返回动画：MaterialSharedAxis 除了位移还会叠加 alpha 淡入，
        // 表现就是「刚移一点就开始变淡」。整页滑动改由 Fragment 自己用平移动画驱动。
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .add(android.R.id.content, fragment, LifanDetailFragment.TAG_NAME)
                .addToBackStack(LifanDetailFragment.TAG_NAME)
                .commit();

        // 飞行层先接管列表那颗（量位置 + 顶上去 + 藏掉原按钮，同一帧完成），再让列表开始让位，
        // 否则中间会有一个右下角空着的瞬间，那就是「一开始闪一下」
        attachWatchOverlay();
        pushListAside(ENTER_DURATION);
    }

    /**
     * 列表让位幅度：占屏幕宽度的比例。
     *
     * <p>这是控制“弧感”强弱的唯一旋钮。封面走的是直线，相对背景看起来有多弯，
     * 完全取决于列表在这段时间里横向挪了多远——挪得越多，封面的相对轨迹越弯。
     *
     * <p>上限是 1：列表左移量一旦超过详情页此时已经盖住的部分，右边就会露出空白。
     * 两者用的是同一条缓动曲线，所以只要比例小于 1 就不会穿帮。
     */
    private static final float LIST_ASIDE_RATIO = 0.55f;

    /** 列表整页往左挪一点，看起来像被详情页推着让开 */
    private void pushListAside(long duration) {
        View root = findViewById(R.id.transition_root);
        if (root == null) {
            return;
        }
        float aside = getResources().getDisplayMetrics().widthPixels * LIST_ASIDE_RATIO;
        root.animate().cancel();
        root.animate()
                .translationX(-aside)
                .setDuration(duration)
                .setInterpolator(new PathInterpolator(0.55f, 0f, 0.45f, 1f))
                .start();
    }

    /** 详情页退场时把列表挪回原位 */
    public void restoreList(long duration) {
        View root = findViewById(R.id.transition_root);
        if (root == null) {
            return;
        }
        root.animate().cancel();
        root.animate()
                .translationX(0f)
                .setDuration(duration)
                .setInterpolator(new PathInterpolator(0.55f, 0f, 0.45f, 1f))
                .start();
        // 详情页那颗按钮这会儿还在屏幕上收尾，列表这颗等它缩回原样再露出来（见 showTopFab）
    }

    /** 详情页退场收尾时把回顶按钮接回来：两者同位置、同尺寸，看不出换手 */
    public void showTopFab() {
        if (mFabTop != null) {
            mFabTop.setAlpha(1f);
        }
    }

    /** 列表那颗回顶按钮的屏幕矩形，进详情时量一次，返回时按同一份几何飞回来 */
    public Rect getTopFabRect() {
        return mFabRect;
    }

    /**
     * 详情页关掉之后，让「追番」那一页按数据库重建一次。
     *
     * <p>要延后一点再刷：返回时封面是飞回卡片位置的，如果这条刚被取消追番、
     * 列表先把它删掉，封面就会飞到一个已经不存在的格子上。
     */
    public void refreshFollowList(final long delayMs) {
        final View anchor = findViewById(android.R.id.content);
        if (anchor == null) {
            return;
        }
        anchor.postDelayed(new Runnable() {
            @Override
            public void run() {
                // 真正被 add 进 fragmentLayout 的是 mFrag2；mLifanLiveFragment 那个字段
                // 只是查询用的壳，从没被 add 过，isAdded() 永远是 false
                if (mFrag2 instanceof LifanLiveFragment) {
                    ((LifanLiveFragment) mFrag2).reloadFollowList();
                } else if (mLifanLiveFragment != null) {
                    // 切走过之后 mFrag2 已经被 replace 掉了，数据是静态的，直接刷也一样
                    mLifanLiveFragment.reloadFollowList();
                }
            }
        }, delayMs);
    }

    private void measureTopFabRect() {
        if (mFabTop == null || mFabTop.getWidth() <= 0) {
            mFabRect = null;
            return;
        }
        int[] loc = new int[2];
        mFabTop.getLocationOnScreen(loc);
        mFabRect = new Rect(loc[0], loc[1],
                loc[0] + mFabTop.getWidth(), loc[1] + mFabTop.getHeight());
    }

    /**
     * 开始观看按钮的穿梭：跟封面完全一样的性质——挂在内容层上的一层浮层，
     * 两个页面各把自己的那一份藏起来，中间这段由这一层接手。
     *
     * <p>两端都是 56dp 高、16dp 圆角、贴右边的同一个角，差别只有宽度和文字，
     * 所以看起来是「原地长成 / 缩回」，这也正是 Kazumi 那个 FAB Hero 的真实行为。
     */
    public void flyWatchButton(final Rect from, final Rect to, long duration,
            final boolean expand, final Runnable onEnd) {
        if (from == null || to == null) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }

        final Rect startRect = toContentRect(from);
        final Rect endRect = toContentRect(to);

        ensureWatchOverlay();
        if (mWatchOverlay == null) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }
        final View box = mWatchOverlay;
        box.bringToFront();
        box.setVisibility(View.VISIBLE);

        // 第一帧的几何先同步写上，否则动画第一个回调来之前会按上一轮的旧尺寸露一帧，
        // 那一帧就是肉眼看到的「闪一下」
        applyWatchFrame(box, startRect, endRect, 0f, 0f, expand);

        final PathInterpolator curve = new PathInterpolator(0.55f, 0f, 0.45f, 1f);
        final PathInterpolator spring = new PathInterpolator(0.24f, 1.32f, 0.38f, 1f);
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(duration);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float t = (float) animation.getAnimatedValue();
                float p = curve.getInterpolation(t);
                // 撑开那一路掺过冲，收回去那一路老实收，回缩时抖一下会显得很假
                float sizeP = expand ? spring.getInterpolation(t) : p;
                applyWatchFrame(box, startRect, endRect, p, sizeP, expand);
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;
            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }
            @Override
            public void onAnimationEnd(Animator animation) {
                if (cancelled) {
                    return;
                }
                box.setVisibility(View.GONE);
                if (onEnd != null) {
                    onEnd.run();
                }
            }
        });
        animator.start();
    }

    /**
     * 把飞行层摆到「方块 ⇄ 横条」之间的某一帧。
     *
     * @param p     整体进度，用来走位置和高度
     * @param sizeP 宽度用的进度，撑开时可以过冲（>1）
     */
    private void applyWatchFrame(View box, Rect startRect, Rect endRect, float p, float sizeP,
            boolean expand) {
        float width = startRect.width() + (endRect.width() - startRect.width()) * sizeP;
        float height = startRect.height() + (endRect.height() - startRect.height()) * p;
        // 右边贴死：宽度怎么变，右侧那条边都不动，才是「从右边长出来」
        float right = startRect.right + (endRect.right - startRect.right) * p;
        if (right <= 0) {
            right = endRect.right;
        }
        float top = startRect.top + (endRect.top - startRect.top) * p;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) box.getLayoutParams();
        lp.width = Math.round(width);
        lp.height = Math.round(height);
        lp.leftMargin = Math.round(right - width);
        lp.topMargin = Math.round(top);
        box.setLayoutParams(lp);

        // 图标：起手是向上箭头，飞起来才换成播放（两个图标交叉一下，时间很短）
        float swap = Math.min(1f, Math.max(0f, (p - 0.08f) / 0.30f));
        View iconPlay = box.findViewById(R.id.fly_icon);
        View iconUp = box.findViewById(R.id.fly_icon_up);
        if (iconPlay != null) {
            iconPlay.setAlpha(expand ? swap : 1f - swap);
        }
        if (iconUp != null) {
            iconUp.setAlpha(expand ? 1f - swap : swap);
        }

        // 文字不动 alpha，也不许它「慢慢减没」：跟 TextView 自己缩宽度一样，
        // 字被右边一点一点切掉。它贴着图标一起往左走，长度再跟着整颗收放
        TextView text = (TextView) box.findViewById(R.id.fly_text);
        if (text != null) {
            float labelP = expand
                    ? Math.min(1f, Math.max(0f, (p - 0.15f) / 0.55f))
                    : Math.min(1f, Math.max(0f, 1f - p));
            if (mWatchLabelWidth <= 0) {
                mWatchLabelWidth = Math.round(
                        text.getPaint().measureText(text.getText().toString()));
            }
            FrameLayout.LayoutParams tlp = (FrameLayout.LayoutParams) text.getLayoutParams();
            int w = Math.round(mWatchLabelWidth * labelP);
            if (tlp.width != w) {
                tlp.width = w;
                text.setLayoutParams(tlp);
            }
            text.setAlpha(1f);
        }
    }

    private Rect toContentRect(Rect screen) {
        ViewGroup content = findViewById(android.R.id.content);
        if (content == null) {
            return new Rect(screen);
        }
        int[] loc = new int[2];
        content.getLocationOnScreen(loc);
        Rect r = new Rect(screen);
        r.offset(-loc[0] + content.getPaddingLeft(), -loc[1] + content.getPaddingTop());
        return r;
    }

    private void ensureWatchOverlay() {
        if (mWatchOverlay != null) {
            return;
        }
        ViewGroup content = findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        View v = getLayoutInflater().inflate(R.layout.view_watch_fly, content, false);
        content.addView(v, new FrameLayout.LayoutParams(1, 1));
        mWatchOverlay = v;
    }

    /**
     * 进详情的第一帧就把飞行层放到列表回顶按钮的位置上，并在同一帧藏掉列表那颗。
     *
     * <p>两件事必须一起做：先去后补会露出一个右下角空着的瞬间，就是「一开始闪一下」。
     */
    public void attachWatchOverlay() {
        measureTopFabRect();
        if (mFabRect == null) {
            return;
        }
        ensureWatchOverlay();
        if (mWatchOverlay == null) {
            return;
        }
        Rect r = toContentRect(mFabRect);
        applyWatchFrame(mWatchOverlay, r, r, 0f, 0f, true);
        mWatchOverlay.bringToFront();
        mWatchOverlay.setVisibility(View.VISIBLE);
        if (mFabTop != null) {
            mFabTop.setAlpha(0f);
        }
    }

    private ImageView mHeroOverlay;
    private ValueAnimator mHeroAnimator;
    /** 飞行层当前装的是哪张图，用来判断能不能跳过 Glide 重新绑定 */
    private String mHeroUrl;
    /** 飞行层圆角（像素），Outline 剪裁每帧读它 */
    private int mHeroRadiusPx;

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * 封面在屏幕上的“飞行”：从卡片位置移到详情页封面位。
     *
     * <p>放在 Activity 的 overlay 上，不放进 Fragment，否则它会跟着整页的滑入动画一起平移。
     * 起止都用屏幕坐标。
     *
     * <p>路径不是圆弧，而是横竖分开推进：横向用领先的曲线先走、纵向用滞后的曲线后走。
     * 读起来就是先横向贴到详情页的边界，再慢慢升上去，中间自然形成弯，且没有圆弧那种“绕圈”。
     */
    public void flyHero(Rect from, Rect to, String coverUrl, long duration, float startAlpha,
            boolean expand, final Runnable onEnd) {
        final ViewGroup content = findViewById(android.R.id.content);
        if (content == null || from == null || to == null) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }

        // 换算成内容视图内的坐标。
        // 注意要加回内容视图的 padding：LayoutParams 的 margin 是从 padding 内侧量起的，
        // 少了这一步整体会往下/右偏一个状态栏高度
        int[] contentLoc = new int[2];
        content.getLocationOnScreen(contentLoc);
        final int padLeft = content.getPaddingLeft();
        final int padTop = content.getPaddingTop();
        final Rect startRect = new Rect(from);
        startRect.offset(-contentLoc[0] + padLeft, -contentLoc[1] + padTop);
        final Rect endRect = new Rect(to);
        endRect.offset(-contentLoc[0] + padLeft, -contentLoc[1] + padTop);

        if (mHeroOverlay == null) {
            // 飞行层用最朴素的 ImageView + 圆形 Outline 剪裁。
            // 不用 RoundedImageView：它是把位图包成 BitmapShader 画出来的，shader 的缩放矩阵
            // 依赖「上一次」的 bounds，切换尺寸的那一趟会沿用旧比例，画面就会在框里被放大/缩小一下
            // （返回时封面里的字被切掉一半，就是被放大了约 1.2 倍）。
            // Outline 剪裁是渲染层做的，永远按当前 bounds 走，跟 centerCrop 完全对齐
            AppCompatImageView hero = new AppCompatImageView(this);
            hero.setScaleType(ImageView.ScaleType.CENTER_CROP);
            hero.setClipToOutline(true);
            hero.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), mHeroRadiusPx);
                }
            });
            mHeroOverlay = hero;
            content.addView(mHeroOverlay, new FrameLayout.LayoutParams(1, 1));
        }
        mHeroOverlay.setVisibility(View.VISIBLE);
        mHeroOverlay.animate().cancel();
        mHeroOverlay.setAlpha(startAlpha);
        mHeroOverlay.setElevation(dp(8));

        // 关键：视图尺寸一次性固定成「终点尺寸」，全程只改变换（scale + translation）。
        // 之前是每帧改 LayoutParams 的宽高，尺寸靠重新 measure/layout 生效，
        // 一旦布局跟不上动画帧，就会出现「先飞到位、落地后才放大」的错位观感。
        FrameLayout.LayoutParams fixed = new FrameLayout.LayoutParams(
                Math.max(1, endRect.width()), Math.max(1, endRect.height()));
        fixed.leftMargin = endRect.left;
        fixed.topMargin = endRect.top;
        mHeroOverlay.setLayoutParams(fixed);
        mHeroOverlay.setPivotX(endRect.width() / 2f);
        mHeroOverlay.setPivotY(endRect.height() / 2f);

        final float startScaleX = startRect.width() / (float) Math.max(1, endRect.width());
        final float startScaleY = startRect.height() / (float) Math.max(1, endRect.height());
        final float startDx = startRect.centerX() - endRect.centerX();
        final float startDy = startRect.centerY() - endRect.centerY();

        mHeroOverlay.setScaleX(startScaleX);
        mHeroOverlay.setScaleY(startScaleY);
        mHeroOverlay.setTranslationX(startDx);
        mHeroOverlay.setTranslationY(startDy);

        // 立刻按新尺寸走一遍 measure/layout。
        // setLayoutParams 只是「排一次布局」，真正生效要等下一趟遍历；而动画的第一帧已经在排队的路上了，
        // 于是起飞那一帧往往是「新缩放 × 旧尺寸」——画面先鼓了一下再被拉正，看起来就是图片在控件里动
        mHeroOverlay.measure(
                View.MeasureSpec.makeMeasureSpec(endRect.width(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(endRect.height(), View.MeasureSpec.EXACTLY));
        mHeroOverlay.layout(endRect.left, endRect.top,
                endRect.left + endRect.width(), endRect.top + endRect.height());

        // 圆角按飞行方向来：进详情是 卡片 10dp → 封面 12dp，返回正好相反
        final float radiusFrom = expand ? dp(10) : dp(12);
        final float radiusTo = expand ? dp(12) : dp(10);
        // 整层被 scale 过，剪裁半径要除以当前缩放，视觉半径才是想要的那个值
        mHeroRadiusPx = Math.round(radiusFrom / Math.max(0.01f, startScaleX));
        mHeroOverlay.invalidateOutline();

        // 同一张图就直接沿用飞行层里现有的 drawable，不重新走 Glide。
        // 重新绑定会先把 drawable 清成 placeholder，那一帧画的就是空的（露出底下的白色），
        // 返回时特别明显：封面会「闪白」一下再出现
        if (coverUrl != null && (!coverUrl.equals(mHeroUrl) || mHeroOverlay.getDrawable() == null)) {
            mHeroUrl = coverUrl;
            Glide.with(this)
                    .load(coverUrl)
                    .placeholder(R.drawable.none)
                    .dontAnimate()
                    .override(640, 960)
                    .transform(new RightHalfCoverTransform())
                    .into(mHeroOverlay);
        }

        // 横竖分轴推进：横向领先、纵向滞后，轨迹自然弯，且是“贴边再升”的形状
        final float startCx = startRect.centerX();
        final float startCy = startRect.centerY();
        final float endCx = endRect.centerX();
        final float endCy = endRect.centerY();

        if (mHeroAnimator != null) {
            mHeroAnimator.cancel();
        }
        mHeroAnimator = ValueAnimator.ofFloat(0f, 1f);
        mHeroAnimator.setDuration(duration);
        mHeroAnimator.setInterpolator(new PathInterpolator(0.55f, 0f, 0.45f, 1f));
        mHeroAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float t = (float) animation.getAnimatedValue();
                float px;
                float py;
                if (expand) {
                    // 进详情：先横向贴边、纵向后走，纵向末端带一点“抬进去”的劲
                    px = 1f - (float) Math.pow(1f - t, HERO_X_POW);
                    py = (float) Math.pow(t, HERO_Y_POW);
                } else {
                    // 返回：方向反过来，两轴都改成「落地减速」。
                    // 之前纵向是 t^1.8，末端最陡——最后 10% 的时间里还要再走 17% 的路，
                    // 看着就是「已经到位了又往里怼一下」。改成越接近落点越慢，最后 10% 只走 2%
                    px = 1f - (float) Math.pow(1f - t, HERO_X_POW + 0.4f);
                    py = 1f - (float) Math.pow(1f - t, HERO_Y_POW - 0.4f);
                }
                float cx = startCx + (endCx - startCx) * px;
                float cy = startCy + (endCy - startCy) * py;
                if (t >= 1f) {
                    cx = endCx;
                    cy = endCy;
                }

                // 缩放跟着「时间进度」走，也就是全程同一条慢-快-慢的节奏：
                // 起手几乎不变尺寸（不会一出发就在原地缩一下），中段跟着位移一起推，
                // 最后一帧正好等于终点尺寸。位置和尺寸在这里被绑成同一个 t，不存在谁先到
                float tp = t;

                float sx = startScaleX + (1f - startScaleX) * tp;
                mHeroOverlay.setScaleX(sx);
                mHeroOverlay.setScaleY(startScaleY + (1f - startScaleY) * tp);
                // 圆角也是按方向走的：进详情 10dp→12dp，返回 12dp→10dp。
                // 之前返回也走 10→12，落地后卡片是 10dp，最后一眼就是「圆角又缩一下」
                float visualRadius = radiusFrom + (radiusTo - radiusFrom) * tp;
                int radiusPx = Math.round(visualRadius / Math.max(0.01f, sx));
                if (radiusPx != mHeroRadiusPx) {
                    mHeroRadiusPx = radiusPx;
                    mHeroOverlay.invalidateOutline();
                }
                mHeroOverlay.setTranslationX(cx - endCx);
                mHeroOverlay.setTranslationY(cy - endCy);
                // 快落地时把投影收掉，否则阴影在换手那一帧整块消失，看着像缩了一下
                if (t > 0.75f) {
                    mHeroOverlay.setElevation(dp(8) * (1f - (t - 0.75f) / 0.25f));
                } else {
                    mHeroOverlay.setElevation(dp(8));
                }
            }
        });
        mHeroAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (onEnd != null) {
                    onEnd.run();
                }
            }
        });
        mHeroAnimator.start();
    }

    /** 飞行层当前画着的那张图，交给详情页封面直接接管，保证换手时像素完全一致 */
    public android.graphics.drawable.Drawable getHeroDrawable() {
        return mHeroOverlay == null ? null : mHeroOverlay.getDrawable();
    }

    /** 飞行层淡入淡出，用来把「换手」那一下抹平 */
    public void fadeHero(float toAlpha, long duration, final Runnable onEnd) {
        if (mHeroOverlay == null) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }
        mHeroOverlay.animate().cancel();
        mHeroOverlay.animate()
                .alpha(toAlpha)
                .setDuration(duration)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (onEnd != null) {
                            onEnd.run();
                        }
                    }
                })
                .start();
    }

    /** 收起飞行层 */
    public void hideHero() {
        if (mHeroAnimator != null) {
            mHeroAnimator.cancel();
            mHeroAnimator = null;
        }
        if (mHeroOverlay != null) {
            mHeroOverlay.setVisibility(View.GONE);
        }
    }

    //监听返回键事件，进行返回上个事务处理
    @Override
    public void onBackPressed() {
        // 详情页开着时，先播收回动画再退栈
        Fragment detail = getSupportFragmentManager()
                .findFragmentByTag(LifanDetailFragment.TAG_NAME);
        if (detail instanceof LifanDetailFragment) {
            ((LifanDetailFragment) detail).requestClose();
            return;
        }
        // 检查后退栈是否为空
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            // 弹出后退栈中的上一个事务
            getSupportFragmentManager().popBackStack();
        } else {
            // 如果后退栈为空，则执行默认的返回操作
            super.onBackPressed();
        }
    }
}
