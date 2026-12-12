package com.example.administrator.lztsg.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.example.administrator.lztsg.LoadingView;
import com.example.administrator.lztsg.R;
import com.example.administrator.lztsg.httpjson.BetaTvHttpJson;
import com.example.administrator.lztsg.httpjson.HttpJsonResolution;
import com.example.administrator.lztsg.items.MultipleItem;
import com.example.administrator.lztsg.items.TestholeItem;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import static android.widget.NumberPicker.OnScrollListener.SCROLL_STATE_IDLE;
import static androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING;

public class BetaTvPagerFragment extends BaseFragment implements BaseFragment.SetInto {
    private static final String KEY_POSITION = "position";
    private RecyclerView mRecyclerView;
    private LoadingView mLoadingView;
    private WebView mWebView;
    public static int[] firstStaggeredGridPosition = {0, 0};
    public static int[] lastStaggeredGridPosition = {0, 0};
    public static int position;
    private static ArrayList<String>
            Line1Tit = new ArrayList<>(),
            Line1Img = new ArrayList<>(),
            Line1Video = new ArrayList<>(),
            Line2Tit = new ArrayList<>(),
            Line2Img = new ArrayList<>(),
            Line2Video = new ArrayList<>();

    private LinearAdapter mLinearAdaoter;
    private GridLayoutManager mGridLayoutManager;
    private static List<MultipleItem> mData = new ArrayList<>(), mAllData = new ArrayList<>();


    public static BetaTvPagerFragment newInstance(int position) {
        BetaTvPagerFragment fragment = new BetaTvPagerFragment();
        Bundle bundle = new Bundle();
        bundle.putInt(KEY_POSITION, position);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setInto(this);
        return super.onCreateView(inflater, container, savedInstanceState);
    }

    public void LinearRecyclerView() {
        //初始化线性布局管理器
        mGridLayoutManager = new GridLayoutManager(getActivity(), 2);
        //设置布局管理器
        mRecyclerView.setLayoutManager(mGridLayoutManager);
        //初始化适配器
        mLinearAdaoter = new LinearAdapter(context,mData, new LinearAdapter.OnItemClickListener() {
            @Override
            public void itemonClick(Context context, int position, List<MultipleItem> mItems) {
                TestholeItem item = (TestholeItem) mItems.get(position);

                if (getArguments().getInt(KEY_POSITION) == 0) {
                    BetaTvHttpJson.indata(item.getmVideoUrl(), new HttpJsonResolution() {
                        @Override
                        public void onFinish(String title, String imageurl, String videourl, String duration) {

                            final Intent intent = new Intent(getActivity(), TestholekilnVideoActivity.class);
                            //传递图片、标题信息
                            Bundle bundle = new Bundle();
                            bundle.putString("itemImageUrl", imageurl);
                            bundle.putString("itemTitle", title);
                            bundle.putString("itemVideo", videourl);
                            intent.putExtras(bundle);
                            startActivity(intent);
                        }
                        @Override
                        public void onError(Exception e) {
                    }
                });
                } else if (getArguments().getInt(KEY_POSITION) == 1) {
                    String imageurl = item.getmImageUrl();
                    String title = item.getTitle();
                    String videourl = item.getmVideoUrl();


                    gettowhentai(title,imageurl,videourl);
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

                }
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                RecyclerView.LayoutManager layoutManager = recyclerView.getLayoutManager();
//                LinearAdapter.ItemHolder itemHolder = (LinearAdapter.ItemHolder) recyclerView.getChildViewHolder(mRecyclerView);
                if (layoutManager != null && layoutManager instanceof GridLayoutManager) {
                    if (!recyclerView.canScrollVertically(1)) {
                        //滑到底部
//                        MyToast.makeText(HpoiDetailpageActivity.this, "已经在谷底了>_<", 1000,
//                                Gravity.FILL_HORIZONTAL | Gravity.BOTTOM).show();

                    } else if (!recyclerView.canScrollVertically(-1)) {
                        //滑到顶部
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
        mLoadingView.init(mLoadingView);
    }

    @Override
    public int setContentLayout() {
        return 0;
    }

    @Override
    protected int initLyout() {
        return R.layout.fragment_betatvpager;
    }

    @Override
    protected void initView(View view) {
        mRecyclerView = view.findViewById(R.id.run_main);
        mLoadingView = view.findViewById(R.id.item_loading);
        mWebView = view.findViewById(R.id.web_gethtml);
    }

    @Override
    public void initData(Context context) {
        this.mData = new ArrayList<>();
//        this.mAllData = new ArrayList<MultipleItem>();
        position = getArguments().getInt(KEY_POSITION);
        LinearRecyclerView();

        if (position == 0) {
            if (Line1Tit.size() > 0) {
                mLoadingView.setVisibility(View.GONE);
                for (int i = 0; i < Line1Tit.size(); i++) {
                    mData.add(new TestholeItem("" + Line1Tit.get(i), "" + Line1Video.get(i), "" + Line1Img.get(i), ""));
                }
            }
        } else if (position == 1) {
            if (Line2Tit.size() > 0) {
                mLoadingView.setVisibility(View.GONE);
                for (int i = 0; i < Line2Tit.size(); i++) {
                    mData.add(new TestholeItem("" + Line2Tit.get(i), "" + Line2Video.get(i), "" + Line2Img.get(i), "" ));
                }
            }
        }

    }

    private void gettowhentai(String tit,String img,String path){
        mWebView.getSettings().setJavaScriptEnabled(true);
//        mWebView.addJavascriptInterface(new HentaiJoiHttpJson(), "HTMLOUT");
        mWebView.setWebViewClient(new WebViewClient(){
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                view.loadUrl(url);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                final Handler handler = new Handler();
                Runnable checkAndClick = new Runnable() {
                    @Override
                    public void run() {
                        // 检查视频的 src 属性是否存在
                        view.evaluateJavascript("document.getElementById('xanimeporn-video').src", new ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                if (value != null && !value.equals("\"\"") && !value.equals("null")) {
                                    // src属性存在，视频加载完成
                                    Log.d("TAG", "视频源已加载: " + value);

                                    // 检查输入是否包含双引号，并提取内容
                                    int firstQuoteIndex = value.indexOf("\"");
                                    int lastQuoteIndex = value.lastIndexOf("\"");

                                    if (firstQuoteIndex != -1 && lastQuoteIndex != -1 && firstQuoteIndex != lastQuoteIndex) {
                                        // 返回双引号之间的内容
                                        String video = value.substring(firstQuoteIndex + 1, lastQuoteIndex);
                                        final Intent intent = new Intent(getActivity(), TestholekilnVideoActivity.class);
                                        //传递图片、标题信息
                                        Bundle bundle = new Bundle();
                                        bundle.putString("itemImageUrl", img);
                                        bundle.putString("itemTitle", tit);
                                        bundle.putString("itemVideo", video);
                                        intent.putExtras(bundle);
                                        startActivity(intent);
                                    }
                                } else {
                                    // 如果还没有超过最大次数，模拟点击
                                    Log.d("TAG", "视频源未加载，模拟点击");
                                    // 假设有一个按钮或需要点击的元素
                                    view.evaluateJavascript("document.querySelector('#xanimeporn-video').click();", null);
                                    run();

                                }
                            }
                        });
                    }
                };
                handler.postDelayed(checkAndClick,3000); // 首次延时检查
            }
        });
        mWebView.loadUrl(path);
    }


    @Override
    public void onDestroyFragment() {

    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    @Override
    public void onCunzhiHellFinish(String title, String imageurl, String videourl, String duration) {

    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    @Override
    public void onHentaiFinish(String title, String imageurl, String videourl, String duration) {

    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    @Override
    public void onFapHeroFinish(final String title, final String imageurl, final String videourl, final String duration) {

    }

    @Override
    public void onBetaTvLine1Finish(String title, String imageurl, String videourl) {
        Line1Tit.add(title);
        Line1Img.add(imageurl);
        Line1Video.add(videourl);
        myDataAddOneTime(title,videourl,imageurl,0);
    }

    @Override
    public void onBetaTvLine2Finish(String title, String imageurl, String videourl) {
        Line2Tit.add(title);
        Line2Img.add(imageurl);
        Line2Video.add(videourl);
        myDataAddOneTime(title,videourl,imageurl,1);
    }

    @Override
    public void onHpoiFinish(String title, String imageurl, String url) {

    }

    @Override
    public void onAsmrFinish(String id, String title, String name, String release, JSONArray vas, JSONArray tags, String CoverUrl) {

    }

    private void myDataAddOneTime(String title, String videourl, String imageurl, int i) {
        Log.e("激活成功" + title, "激活成功");

        if (position == i){
            mData.add(new TestholeItem(title,videourl,imageurl,""));

            if (Line1Tit.size() > 0 || Line2Tit.size() > 0) {
                mLoadingView.setVisibility(View.GONE);
            }
            Handler handler = new Handler(Looper.getMainLooper());
            handler.post(new Runnable() {
                @Override
                public void run() {
                    // 在这里进行UI界面的访问或修改操作
                    mLinearAdaoter.notifyDataSetChanged();
                }
            });
        }
    }

}

