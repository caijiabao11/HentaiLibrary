package com.example.administrator.lztsg.activity;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.graphics.Rect;
import android.content.Intent;
import android.os.Bundle;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import com.example.administrator.lztsg.Constants;
import com.example.administrator.lztsg.Dao;
import com.example.administrator.lztsg.DatabaseHelper;
import com.example.administrator.lztsg.ItemsRoundImageView;
import com.example.administrator.lztsg.R;
import com.example.administrator.lztsg.items.Item;
import com.example.administrator.lztsg.items.MultipleItem;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import static android.widget.NumberPicker.OnScrollListener.SCROLL_STATE_IDLE;
import static androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING;

public class LifanLiveFragment extends Fragment implements View.OnClickListener  {
    public static LinearAdapter mLinearAdaoter;
    private static LinearAdapter.ItemHolder mItemHolder;
    private static StaggeredGridLayoutManager mStaggeredGridLayoutManager;
    private static RecyclerView mRecyclerView;
    public static Dao dao;
    private static Context context;
    public static boolean mQieHuan = LifanMoreFragment.mQieHuan;
    /** 网格列数：默认 2 列，点箭头切到 3 列，再点回 2 列 */
    public static int mColumns = 2;
    public static List<MultipleItem> mData;
    public static List<MultipleItem> mAllData;
    public static int[] firstStaggeredGridPosition = {0, 0};
    public static int[] lastStaggeredGridPosition = {0, 0};
    private ImageButton imageButton;
    private LinearLayout mTab_main;

    @Override
    public void onAttach(@NonNull Context ctx) {
        super.onAttach(context);
        context = ctx;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootview = inflater.inflate(R.layout.fragment_lifan_more,container,false);
        initView(rootview);
        initData(context);

        return rootview;
    }

    private void initView(View view) {
        mRecyclerView = view.findViewById(R.id.run_main);
        imageButton = getActivity().findViewById(R.id.imgbutton);
        mTab_main = getActivity().findViewById(R.id.tab_main);
        // 按钮是 Activity 的公共控件，切 tab 回来必须重新绑到当前这页，否则点到的是隐藏页
        imageButton.setOnClickListener(this);
        // 同步列数对应的 tab 栏显隐
        mTab_main.setVisibility(mColumns == 3 ? View.GONE : View.VISIBLE);
    }
    private void initData(Context context) {
        this.mData = new ArrayList<>();
        this.mAllData = new ArrayList<>();
        imageButton.setOnClickListener(this);
        DatabaseHelper helper = new DatabaseHelper(context);
        helper.getWritableDatabase();

        dao = new Dao(context);
        dao.query(Constants.TABLE_NAME_MIAN,"preferences","1");
        dao.query(Constants.TABLE_NAME_MASS,"mass_id");
        dao.query(Constants.TABLE_NAME_TAG,"tag_id");
        int indeax = dao.detalist.size();
//        int indeax = LifanDetailpageActivity.mData.size();
        int i = 0;
        while (i < indeax){
            Item a = (Item) dao.detalist.get(i);
//            Item a = (Item) LifanDetailpageActivity.mData.get(i);
            String id = a.getId();
            String title = a.getTitle();
            String introduction = a.getIntroduction();
            int preferences = a.getPreferences();
            String imgurl = a.getImgurl();
            int mass = a.getmMassid();
            String tag = a.getmTag();
            String putmass = getMassname(mass);
            mData.add(new Item(id,title,introduction,preferences,imgurl,putmass,tag));
            i++;
        }
        mAllData.addAll(mData);
        LinearRecyclerView(mQieHuan);
    }

    /**
     * 按数据库重建这一页（只含 preferences = 1 的条目）。
     *
     * <p>这一页的列表是启动时从库里一次性拷出来的副本，详情页里点「追番 / 取消追番」
     * 改的是库里那一条和详情页自己的 Item，跟这里的副本不是一个对象，
     * 所以从详情页回来之后必须重建，否则刚追的不会出现、刚取消的还赖在列表上。
     */
    public void reloadFollowList() {
        if (context == null || mData == null || mAllData == null) {
            return;
        }
        // Dao.query 是往 detalist 里追加的，复用旧 Dao 会越刷越多，这里新建一个
        dao = new Dao(context);
        dao.query(Constants.TABLE_NAME_MIAN, "preferences", "1");
        dao.query(Constants.TABLE_NAME_MASS, "mass_id");
        dao.query(Constants.TABLE_NAME_TAG, "tag_id");

        List<MultipleItem> rebuilt = new ArrayList<>();
        for (int i = 0; i < dao.detalist.size(); i++) {
            Item a = (Item) dao.detalist.get(i);
            rebuilt.add(new Item(a.getId(), a.getTitle(), a.getIntroduction(), a.getPreferences(),
                    a.getImgurl(), getMassname(a.getmMassid()), a.getmTag()));
        }

        // 算一次差异再派发，让下面的条目「补位」时有 DefaultItemAnimator 的位移/淡出动画；
        // 直接 notifyDataSetChanged 是整屏硬跳，看着像刷新了一下
        final List<MultipleItem> old = new ArrayList<>(mData);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return old.size();
            }

            @Override
            public int getNewListSize() {
                return rebuilt.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return ((Item) old.get(oldPos)).getId()
                        .equals(((Item) rebuilt.get(newPos)).getId());
            }

            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                Item a = (Item) old.get(oldPos);
                Item b = (Item) rebuilt.get(newPos);
                return a.getPreferences() == b.getPreferences()
                        && a.getTitle().equals(b.getTitle());
            }
        });

        // 原地替换：适配器持有的是 mData 这个列表本身，不能换引用
        mData.clear();
        mData.addAll(rebuilt);
        mAllData.clear();
        mAllData.addAll(rebuilt);
        if (mLinearAdaoter != null) {
            diff.dispatchUpdatesTo(mLinearAdaoter);
        }
    }

    private String getMassname(int id) {
        String putindex = "" + id;
        for (MultipleItem item :  dao.detaMasslist) {
            final Item value = (Item) item;
            //.startsWith   以指定字符串开头筛选（精准搜索）
            //.contains     以字符串中是否存在筛选（模糊搜索）
            if (value.getId().startsWith(putindex)) {
                return value.getTitle();
            }
        }
        return null;
    }

    public void LinearRecyclerView(boolean mQieHuan) {
        if (mQieHuan) {
            //初始化线性布局管理器
            mStaggeredGridLayoutManager = new StaggeredGridLayoutManager(1, StaggeredGridLayoutManager.VERTICAL);
            //设置布局管理器
            mRecyclerView.setLayoutManager(mStaggeredGridLayoutManager);
        } else if (mQieHuan == false) {
            //初始化线性布局管理器
            mStaggeredGridLayoutManager = new StaggeredGridLayoutManager(mColumns, StaggeredGridLayoutManager.VERTICAL);
            //设置布局管理器
            mRecyclerView.setLayoutManager(mStaggeredGridLayoutManager);
        }

        mRecyclerView.setItemAnimator(new DefaultItemAnimator());
        //初始化适配器
        mLinearAdaoter = new LinearAdapter(mData, mQieHuan, new LinearAdapter.OnItemClickListener() {
            @Override
            public void itemonClick(Context context, int position, List<MultipleItem> mItems) {
                // 防御：列表刚被删过条目、动画还没走完时，旧下标可能已经越界
                if (position < 0 || mItems == null || position >= mItems.size()) {
                    return;
                }
                if (isAdded()){
                    final Intent intent = new Intent(LifanLiveFragment.context, LifanDetailpageActivity.class);
                    //传递图片、标题、喜好、简介、番号信息
                    Bundle bundle = new Bundle();
                    Item item = (Item) mItems.get(position);

                    bundle.putString("itemId", item.getId());
                    bundle.putString("itemTitle", item.getTitle());
                    bundle.putString("itemIntroduction", item.getIntroduction());
                    bundle.putInt("itemPreferences", item.getPreferences());
                    bundle.putString("itemImgurl", item.getImgurl());
                    bundle.putString("itemMasstit", item.getmMassTit());
                    bundle.putString("itemTag", item.getmTag());
                    bundle.putInt("item1Position",position);

                    intent.putExtras(bundle);
//                RecyclerView.LayoutManager layoutManager = mRecyclerView.getLayoutManager();
                    int realFirstPosition = 0;
                    if (mQieHuan) {
                        realFirstPosition = Math.min(firstStaggeredGridPosition[0], lastStaggeredGridPosition[0]);
                    } else if (mQieHuan == false) {
                        realFirstPosition = Math.min(firstStaggeredGridPosition[0], lastStaggeredGridPosition[1]);
                    }
                    // 整张卡片当共享元素，交给 Material 的容器变换撑开成详情页
                    RecyclerView.ViewHolder vh = mRecyclerView.findViewHolderForAdapterPosition(position);
                    View card = vh == null ? null : vh.itemView;
                    if (card != null) {
                        // 把卡片在屏幕上的位置传过去，详情页从这块区域撑开
                        // 量封面图本身的矩形，而不是整张卡片（含下方标题），否则返回落点的尺寸会偏大
                        View cover = card.findViewById(R.id.image_view);
                        if (cover == null) {
                            cover = card;
                        }
                        int[] cardLoc = new int[2];
                        cover.getLocationOnScreen(cardLoc);
                        bundle.putInt("heroLeft", cardLoc[0]);
                        bundle.putInt("heroTop", cardLoc[1]);
                        bundle.putInt("heroWidth", cover.getWidth());
                        bundle.putInt("heroHeight", cover.getHeight());
                    }
                    ((LifanActivity) LifanLiveFragment.context).openDetail(card, bundle);
                }
            }

            @Override
            public void itemonClick(int position, List<MultipleItem> mItems, String url) {

            }

            @Override
            public void itemHoldersonClick(int position) {

            }
        });
        //设置适配器
        mRecyclerView.setAdapter(mLinearAdaoter);
        //设置recycleView的滚动监听
        mRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                //该if判断的是滚动的状态，其意义是放置不断的刷新if内的语句
                if (newState == SCROLL_STATE_IDLE || newState == SCROLL_STATE_DRAGGING) {
                    // DES: 找出当前可视Item位置
                    RecyclerView.LayoutManager layoutManager = recyclerView.getLayoutManager();
                    //我们使用的layoutManager是StaggeredGrid
                    if (layoutManager instanceof StaggeredGridLayoutManager) {
                        StaggeredGridLayoutManager linearManager = (StaggeredGridLayoutManager) layoutManager;
                        //获取绝对坐标
                        //第一个可见位置
                        // 列数会在 2 列/3 列之间切换，传入的数组长度必须不小于当前 spanCount，
                        // 否则 StaggeredGridLayoutManager 会抛 IllegalArgumentException
                        int spanCount = linearManager.getSpanCount();
                        if (firstStaggeredGridPosition == null || firstStaggeredGridPosition.length < spanCount) {
                             firstStaggeredGridPosition = new int[spanCount];
                        }
                        if (lastStaggeredGridPosition == null || lastStaggeredGridPosition.length < spanCount) {
                             lastStaggeredGridPosition = new int[spanCount];
                        }
                        linearManager.findFirstVisibleItemPositions(firstStaggeredGridPosition);
                        //最后一个可见位置
                        linearManager.findLastVisibleItemPositions(lastStaggeredGridPosition);
                    }
                }
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                RecyclerView.LayoutManager layoutManager = recyclerView.getLayoutManager();
//                LinearAdapter.ItemHolder itemHolder = (LinearAdapter.ItemHolder) recyclerView.getChildViewHolder(mRecyclerView);
                if (layoutManager != null && layoutManager instanceof StaggeredGridLayoutManager) {
                    if (!recyclerView.canScrollVertically(1)) {
                        //滑到顶部
                    } else if (!recyclerView.canScrollVertically(-1)) {
                        //滑到底部
                    } else if (dy > 0) {
                        //监听上滑
//                    mItemHolder.itemView.setAnimation();
                    } else if (dy < 0) {
                        //监听下滑
//                        mItemHolder.itemView.setAnimation(AnimationUtils.loadAnimation(mItemHolder.itemView.getContext(),R.anim.alpha));
                    }
                }
            }
        });
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.imgbutton:
                // 2 列 / 3 列 来回切，3 列时收起 tab 栏，把空间让给网格
                mColumns = (mColumns == 2) ? 3 : 2;
                mTab_main.setVisibility(mColumns == 3 ? View.GONE : View.VISIBLE);
                // 只改列数，不重建 adapter，避免整屏重新加载导致的闪白
                if (mStaggeredGridLayoutManager != null && mRecyclerView != null) {
                    mStaggeredGridLayoutManager.setSpanCount(mColumns);
                } else {
                    LinearRecyclerView(mQieHuan);
                }
                break;
        }
    }
}
