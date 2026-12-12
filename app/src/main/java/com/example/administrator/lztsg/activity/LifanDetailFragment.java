package com.example.administrator.lztsg.activity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.animation.PathInterpolator;

import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Layout;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.transition.Transition;
import androidx.transition.TransitionListenerAdapter;
import androidx.transition.TransitionManager;

import com.airbnb.lottie.LottieAnimationView;
import com.bumptech.glide.Glide;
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
import com.google.android.material.transition.MaterialContainerTransform;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

import jp.wasabeef.glide.transformations.BlurTransformation;

/**
 * 里番详情页。
 *
 * <p>改成 Fragment 是为了让 Material 的容器变换能正常工作：它要求共享元素两端在同一个
 * 窗口、同一棵真实的视图树里。走 Activity 之间时框架递给变换的是跨窗口的视图副本，
 * 祖先链断掉，库会直接抛「not a valid ancestor」。
 */
public class LifanDetailFragment extends Fragment {

    public static final String TAG_NAME = "lifan_detail";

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
    private View mBtnWatch;
    private TabLayout mTabs;
    private FrameLayout mHeroLayer;
    private CollapsingToolbarLayout mCollapsing;
    private View mHeaderContent;
    private int mStatusBarHeight;
    private int mToolbarHeight;


    private Dao dao = LifanMoreFragment.dao;
    private static int preferences;
    private static int position, position1;
    public static List<MultipleItem> mData = LifanMoreFragment.mData;
    public static List<MultipleItem> mData1 = LifanLiveFragment.mData;
    private Item item, item1;

    /** 进来之前的状态栏配色与沉浸标记，退出时要还回去 */
    private int mSavedStatusBarColor;
    private int mSavedUiFlags;

    /** 卡片当前在屏幕上的位置，用来做封面的飞入/飞回 */
    private Rect mCardScreenRect;
    private String mCoverUrl;
    private FrameLayout mRoot;

    public LifanDetailFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_lifan_detailpage, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mRoot = (FrameLayout) view;
        // 先把整页推到屏幕右侧，第一帧就在屏幕外，避免闪一下原地画面
        mRoot.setTranslationX(getResources().getDisplayMetrics().widthPixels);
        applyImmersive();
        mHeroLayer = view.findViewById(R.id.hero_layer);
        init(view);
        initData();
        startPageSlideIn();
        startHeroFlyIn();
        startWatchButtonFlyIn();
    }

    /** 整页从右侧平移到正确位置，全程只改 translationX，不掺 alpha */
    private void startPageSlideIn() {
        mRoot.post(new Runnable() {
            @Override
            public void run() {
                if (mRoot == null) {
                    return;
                }
                final float fromX = mRoot.getTranslationX();
                ValueAnimator animator = ValueAnimator.ofFloat(fromX, 0f);
                animator.setDuration(LifanActivity.ENTER_DURATION);
                animator.setInterpolator(new PathInterpolator(0.55f, 0f, 0.45f, 1f));
                animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override
                    public void onAnimationUpdate(ValueAnimator animation) {
                        mRoot.setTranslationX((float) animation.getAnimatedValue());
                    }
                });
                animator.start();
            }
        });
    }

    /**
     * 开始观看按钮的进场：交给 Activity 的那层浮层，从列表的回顶方块飞过来。
     *
     * <p>跟封面是同一套做法：两端各把自己那份藏起来，中间这段由内容层上的浮层接管，
     * 所以它是真的在两层之间穿梭，不是先在某个页面上把参数改好看。
     */
    private void startWatchButtonFlyIn() {
        if (mBtnWatch == null) {
            return;
        }
        mBtnWatch.post(new Runnable() {
            @Override
            public void run() {
                if (mBtnWatch == null || !(getActivity() instanceof LifanActivity)) {
                    return;
                }
                if (mBtnWatch.getWidth() <= 0) {
                    mBtnWatch.post(this);
                    return;
                }
                final LifanActivity host = (LifanActivity) getActivity();
                Rect fab = host.getTopFabRect();
                Rect dest = stableScreenRectOf(mBtnWatch);
                if (fab == null) {
                    mBtnWatch.setAlpha(1f);
                    return;
                }
                mBtnWatch.setAlpha(0f);
                host.flyWatchButton(fab, dest, LifanActivity.ENTER_DURATION, true, new Runnable() {
                    @Override
                    public void run() {
                        if (mBtnWatch != null) {
                            mBtnWatch.setAlpha(1f);
                        }
                    }
                });
            }
        });
    }

    /** 返回：浮层从详情页的横条收成方块，落回列表那个位置，再把列表那颗交还出来 */
    private void startWatchButtonFlyOut() {
        if (mBtnWatch == null || !(getActivity() instanceof LifanActivity)) {
            return;
        }
        final LifanActivity host = (LifanActivity) getActivity();
        Rect to = host.getTopFabRect();
        if (to == null) {
            return;
        }
        mBtnWatch.setAlpha(0f);
        host.flyWatchButton(stableScreenRectOf(mBtnWatch), to, LifanActivity.EXIT_DURATION, false,
                new Runnable() {
                    @Override
                    public void run() {
                        host.showTopFab();
                    }
                });
    }

    /** 整页向右平移出屏，结束后再真正退栈 */
    private void slideOutAndClose() {
        if (mRoot == null) {
            close();
            return;
        }
        ValueAnimator animator = ValueAnimator.ofFloat(mRoot.getTranslationX(),
                getResources().getDisplayMetrics().widthPixels);
        animator.setDuration(LifanActivity.EXIT_DURATION);
        animator.setInterpolator(new PathInterpolator(0.55f, 0f, 0.45f, 1f));
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                mRoot.setTranslationX((float) animation.getAnimatedValue());
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // 按钮这会儿已经缩回成方块、停在列表那颗的位置上了，先把列表那颗接回来再退栈，
                // 否则中间会有一帧右下角是空的（showTopFab 里是幂等的，重复调用无害）
                if (getActivity() instanceof LifanActivity) {
                    ((LifanActivity) getActivity()).showTopFab();
                }
                close();
            }
        });
        animator.start();
    }

    /** 封面从卡片位置飞到详情页封面位，同时页面从右侧滑入 */
    private void startHeroFlyIn() {
        final Bundle bundle = getArguments();
        if (bundle == null || !(getActivity() instanceof LifanActivity) || mImageView == null) {
            return;
        }
        int left = bundle.getInt("heroLeft", -1);
        int top = bundle.getInt("heroTop", -1);
        int width = bundle.getInt("heroWidth", 0);
        int height = bundle.getInt("heroHeight", 0);
        if (left < 0 || top < 0 || width <= 0 || height <= 0) {
            return;
        }
        mCardScreenRect = new Rect(left, top, left + width, top + height);

        final LifanActivity host = (LifanActivity) getActivity();
        mImageView.post(new Runnable() {
            @Override
            public void run() {
                if (mImageView == null) {
                    return;
                }
                // 头部高度按标题行数变过之后，这一帧的布局可能还没跑完。
                // 量不到尺寸就别急着起飞，等下一次回调再量，否则落点是旧位置，飞完还要被纠正一下
                if (mImageView.getWidth() <= 0 || mImageView.getHeight() <= 0) {
                    mImageView.post(this);
                    return;
                }
                Rect dest = stableScreenRectOf(mImageView);
                mImageView.setAlpha(0f);
                host.flyHero(mCardScreenRect, dest, mCoverUrl, LifanActivity.ENTER_DURATION, 1f, true, new Runnable() {
                    @Override
                    public void run() {
                        mImageView.setAlpha(1f);
                        host.fadeHero(0f, 90, new Runnable() {
                            @Override
                            public void run() {
                                host.hideHero();
                            }
                        });
                    }
                });
            }
        });
    }

    private Rect screenRectOf(View view) {
        int[] loc = new int[2];
        view.getLocationOnScreen(loc);
        return new Rect(loc[0], loc[1], loc[0] + view.getWidth(), loc[1] + view.getHeight());
    }

    /**
     * 视图「静止时」的屏幕位置。
     *
     * <p>算落点的时候整页可能正被 SharedAxis 往右推着滑进来，直接取 getLocationOnScreen 会拿到
     * 半路的位置，落点就偏了。这里把根视图当前的平移量扣掉，得到它最终停稳的位置。
     */
    private Rect stableScreenRectOf(View view) {
        int[] loc = new int[2];
        view.getLocationOnScreen(loc);
        float dx = mRoot == null ? 0 : mRoot.getTranslationX();
        float dy = mRoot == null ? 0 : mRoot.getTranslationY();
        int left = Math.round(loc[0] - dx);
        int top = Math.round(loc[1] - dy);
        return new Rect(left, top, left + view.getWidth(), top + view.getHeight());
    }

    @Override
    public void onDestroyView() {
        restoreStatusBar();
        super.onDestroyView();
    }

    /** 详情页要把头图铺到状态栏底下，退出时恢复列表页原来的样子 */
    private void applyImmersive() {
        if (getActivity() == null) {
            return;
        }
        Window window = getActivity().getWindow();
        mSavedUiFlags = window.getDecorView().getSystemUiVisibility();
        mSavedStatusBarColor = window.getStatusBarColor();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.getDecorView().setSystemUiVisibility(mSavedUiFlags
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    private void restoreStatusBar() {
        if (getActivity() == null) {
            return;
        }
        Window window = getActivity().getWindow();
        window.setStatusBarColor(mSavedStatusBarColor);
        window.getDecorView().setSystemUiVisibility(mSavedUiFlags);
    }

    private void init(View root) {
        mImageView = root.findViewById(R.id.item_img);
        mBgCover = root.findViewById(R.id.bg_cover);
        mItemTitView = root.findViewById(R.id.item_tit);
        mItemIntroductionView = root.findViewById(R.id.item_introduction);
        mItemIdView = root.findViewById(R.id.item_id);
        mItemMass = root.findViewById(R.id.item_mass);
        mTagGrid = root.findViewById(R.id.tag_grid);
        mLottie = root.findViewById(R.id.like_lottie);
        mBtnLikeArea = root.findViewById(R.id.like_area);
        mFollowText = root.findViewById(R.id.follow_text);
        mBtnWatch = root.findViewById(R.id.btn_watch);
        mBtnMore = root.findViewById(R.id.btn_more);
        mTabs = root.findViewById(R.id.tabs);
        mToolbar = root.findViewById(R.id.toolbar);
        mAppBar = root.findViewById(R.id.app_bar);
        mCollapsing = root.findViewById(R.id.collapsing);

        setupToolbar();

        // 头部整体加高一个状态栏，背景图一起铺上去，状态栏和头图就是一整块
        mStatusBarHeight = getStatusBarHeight();
        ViewGroup.LayoutParams headerParams = mCollapsing.getLayoutParams();
        // 先给一个够用的初值，initData 之后再按内容实际高度收一次
        headerParams.height = dp(400) + mStatusBarHeight;
        mCollapsing.setLayoutParams(headerParams);

        ViewGroup.LayoutParams toolbarParams = mToolbar.getLayoutParams();
        mToolbarHeight = toolbarParams.height > 0 ? toolbarParams.height : dp(56);
        toolbarParams.height = mToolbarHeight + mStatusBarHeight;
        mToolbar.setLayoutParams(toolbarParams);
        mToolbar.setPadding(0, mStatusBarHeight, 0, 0);
        mHeaderContent = root.findViewById(R.id.header_content);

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

        // 折叠到只剩工具栏时，标题交给 CollapsingToolbarLayout
        mAppBar.addOnOffsetChangedListener(new AppBarLayout.OnOffsetChangedListener() {
            @Override
            public void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
                int range = appBarLayout.getTotalScrollRange();
                boolean collapsed = range > 0 && Math.abs(verticalOffset) >= range - 2;
                mCollapsing.setTitle(collapsed ? mItemTitView.getText() : "");
            }
        });
    }

    /** 详情页不要接管 ActionBar，否则返回列表时还得把 ActionBar 还回去 */
    private void setupToolbar() {
        mToolbar.inflateMenu(R.menu.menu_lifan_detail);
        Drawable back = AppCompatResources.getDrawable(requireContext(),
                androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        if (back != null) {
            back.setTint(Color.parseColor("#333333"));
        }
        mToolbar.setNavigationIcon(back);
        mToolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestClose();
            }
        });
        mToolbar.setOnMenuItemClickListener(new Toolbar.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem menuItem) {
                if (menuItem.getItemId() == R.id.action_share) {
                    share();
                    return true;
                }
                return false;
            }
        });
    }

    private void close() {
        // 详情页里可能改过「追番」，回来让追番列表按库重建（等封面飞回卡片之后再刷）
        if (getActivity() instanceof LifanActivity) {
            ((LifanActivity) getActivity()).refreshFollowList(120);
        }
        if (getParentFragmentManager() != null) {
            getParentFragmentManager().popBackStack();
        }
    }

    /** 返回：页面右滑退出的同时，封面飞回卡片位置，列表挪回原位 */
    public void requestClose() {
        if (getActivity() instanceof LifanActivity) {
            final LifanActivity host = (LifanActivity) getActivity();
            // 列表让位要「提前收工」：返回时列表是从左边滑回原位的，如果它跟封面同时到，
            // 封面这一路其实是在往一个空位置飞，最后一下卡片才从左边滑进它身下，看着就是“落地后又对了一下”
            // 页面刚起步时几乎还盖满屏幕（缓入），这段快速归位是藏在页面后面的，看不见
            host.restoreList(Math.round(LifanActivity.EXIT_DURATION * 0.35f));
            if (mCardScreenRect != null && mImageView != null) {
                Rect from = stableScreenRectOf(mImageView);
                // 顺序很关键：先让飞行层用同一张图、不透明地顶在封面现在的位置上，
                // 再把详情页自己的封面藏起来。两步在同一帧完成，中间不会露出白色底
                host.flyHero(from, mCardScreenRect, mCoverUrl, LifanActivity.EXIT_DURATION, 1f, false, new Runnable() {
                    @Override
                    public void run() {
                        // 落点已经和卡片完全重合，直接换手：叠一层淡出反而会让人看见
                        // 「同一张图的两份」在轻微错位，观感就是图片在框里又对了一次
                        host.hideHero();
                    }
                });
                mImageView.setAlpha(0f);
            }
        }
        startWatchButtonFlyOut();
        slideOutAndClose();
    }

    private void initData() {
        Bundle bundle = getArguments();
        if (bundle == null) {
            return;
        }
        String coverUrl = bundle.getString("itemImgurl");
        mCoverUrl = coverUrl;

        // 背景：整张封面（平摊封面也完整保留），缩小后模糊，省内存
        Glide.with(this)
                .load(coverUrl)
                .override(420, 760)
                .transform(new BlurTransformation(25, 3))
                .into(mBgCover);

        // 封面：平摊封面自动只取右半页
        // override 和列表卡、飞行层保持一致，三处共用同一张缓存图，换手时不会有任何缩放/清晰度变化
        Glide.with(this)
                .load(coverUrl)
                .placeholder(R.drawable.none)
                .override(640, 960)
                .transform(new RightHalfCoverTransform())
                .into(mImageView);

        mItemTitView.setText(bundle.getString("itemTitle"));
        mItemIntroductionView.setText(bundle.getString("itemIntroduction"));
        // 只有真的被 6 行截断了才需要「加载更多」
        mBtnMore.setVisibility(View.GONE);
        mItemIntroductionView.post(new Runnable() {
            @Override
            public void run() {
                if (!isAdded() || mItemIntroductionView == null || mBtnMore == null) {
                    return;
                }
                Layout layout = mItemIntroductionView.getLayout();
                boolean truncated = layout != null && layout.getLineCount() > 0
                        && layout.getEllipsisCount(layout.getLineCount() - 1) > 0;
                mBtnMore.setVisibility(truncated ? View.VISIBLE : View.GONE);
            }
        });
        mItemIdView.setText(bundle.getString("itemId"));
        mItemMass.setText(bundle.getString("itemMasstit"));
        preferences = bundle.getInt("itemPreferences");
        // 传进来的只是列表那份副本，可能是旧的（在别的页追过/取消过都不更新），
        // 真正的状态以库为准
        if (getContext() != null) {
            try {
                int dbPreferences = new Dao(getContext())
                        .queryPreferences(bundle.getString("itemTitle"));
                if (dbPreferences >= 0) {
                    preferences = dbPreferences;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        position = bundle.getInt("itemPosition");
        position1 = bundle.getInt("item1Position");

        try {
            JSONArray tagarr = new JSONArray(bundle.getString("itemTag"));
            addTags(mTagGrid, tagarr);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        // 文本都塞完了，量一次内容高度，把头部收到刚好包住内容
        applyHeaderHeight();

        // 进场动画
        mLottie.setVisibility(View.VISIBLE);
        if (getContext() != null) {
            Animation livefabon = AnimationUtils.loadAnimation(getContext(), R.anim.scale);
            mLottie.setAnimation(livefabon);
        }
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
    /** 标签最多先露这么多个，超出的收在「更多+」后面 */
    private static final int TAG_VISIBLE_COUNT = 5;

    private void addTags(ChipGroup group, JSONArray tagarr) {
        if (group == null || tagarr == null) {
            return;
        }
        final List<String> names = new ArrayList<>();
        for (int i = 0; i < tagarr.length(); i++) {
            String raw = tagarr.optString(i);
            String name = getTagname(raw);
            if (TextUtils.isEmpty(name)) {
                name = raw;
            }
            if (TextUtils.isEmpty(name)) {
                continue;
            }
            names.add(name);
        }
        if (names.isEmpty()) {
            return;
        }

        final List<Chip> chips = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            Chip chip = createTagChip(names.get(i));
            if (i >= TAG_VISIBLE_COUNT) {
                chip.setVisibility(View.GONE);
            }
            group.addView(chip);
            chips.add(chip);
        }
        if (names.size() <= TAG_VISIBLE_COUNT) {
            return;
        }

        // 超出的都藏在后面，点一下才全部铺开
        final Chip more = createMoreChip();
        group.addView(more);
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                for (Chip chip : chips) {
                    chip.setVisibility(View.VISIBLE);
                }
                more.setVisibility(View.GONE);
            }
        });
    }

    /** 「更多+」：跟标签同一套描边胶囊，只有文字用主题色（和日期同色） */
    private Chip createMoreChip() {
        Chip chip = new Chip(requireContext());
        chip.setText("更多+");
        chip.setTextSize(14);
        chip.setTextColor(requireContext().getResources().getColor(R.color.colorPrimary));
        chip.setChipBackgroundColor(ColorStateList.valueOf(Color.WHITE));
        chip.setChipStrokeWidth(dp(1));
        chip.setChipStrokeColor(ColorStateList.valueOf(Color.parseColor("#E6E6E6")));
        chip.setChipCornerRadius(dp(12));
        chip.setChipIconVisible(false);
        chip.setCloseIconVisible(false);
        chip.setCheckable(false);
        chip.setEnsureMinTouchTargetSize(false);
        chip.setChipStartPadding(dp(14));
        chip.setChipEndPadding(dp(14));
        chip.setChipMinHeight(dp(40));
        chip.setMinimumHeight(dp(40));
        return chip;
    }

    private Chip createTagChip(String name) {
        Chip chip = new Chip(requireContext());
        chip.setText(name);
        chip.setTextSize(14);
        chip.setTextColor(requireContext().getResources().getColor(R.color.colorTextTitle));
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
        if (getContext() == null) {
            return;
        }
        DatabaseHelper helper = new DatabaseHelper(getContext());
        helper.getWritableDatabase();

        dao = new Dao(getContext());
        String name = (String) mItemTitView.getText();

        if (mData != null && mData.size() > position) {
            item = (Item) mData.get(position);
        }
        if (mData1 != null && mData1.size() > position1) {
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

    private void share() {
        if (getContext() == null) {
            return;
        }
        String text = mItemTitView.getText() + " " + mItemIdView.getText();
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, "分享到"));
    }

    private void toast(String msg) {
        if (getContext() == null) {
            return;
        }
        MyToast.makeText(getContext(), msg, 1000,
                Gravity.FILL_HORIZONTAL | Gravity.BOTTOM).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * 头部高度跟着内容自适应：标题一行就只占一行的高度，折成两行才自动长高。
     *
     * <p>必须在这里同步量、同步改，不能 post：封面的飞行落点是按封面控件当时的屏幕矩形算的，
     * 如果头部高度晚一帧才变，封面就会先飞到一个旧位置、再被「纠正」一下。
     */
    private void applyHeaderHeight() {
        if (mHeaderContent == null || mCollapsing == null) {
            return;
        }
        int width = mHeaderContent.getWidth();
        if (width <= 0) {
            width = getResources().getDisplayMetrics().widthPixels;
        }
        int widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        mHeaderContent.measure(widthSpec, heightSpec);
        int contentHeight = mHeaderContent.getMeasuredHeight();
        if (contentHeight <= 0) {
            return;
        }
        int target = mStatusBarHeight + mToolbarHeight + contentHeight;
        ViewGroup.LayoutParams params = mCollapsing.getLayoutParams();
        if (params.height != target) {
            params.height = target;
            mCollapsing.setLayoutParams(params);
        }
    }

    private int getStatusBarHeight() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resId > 0) {
            return getResources().getDimensionPixelSize(resId);
        }
        return dp(24);
    }
}