package com.example.administrator.lztsg.activity;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.example.administrator.lztsg.R;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

public class LifanRandomFragment extends Fragment{
    private static final String KEY_POSITION = "position";
    private TabLayout mTabLayout;
    private ViewPager2 mViewPager2;
    private String[] mTitles={"线源1","线源2"};
    public static Context context;

    @Override
    public void onAttach(@NonNull Context ctx) {
        super.onAttach(context);
        context = ctx;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View rootview = inflater.inflate(R.layout.fragment_lifan_random,container,false);
        initView(rootview);
        initData(context);

        return rootview;
    }

    private void initView(View view) {
        mTabLayout = view.findViewById(R.id.tab_layout);
        mViewPager2 = view.findViewById(R.id.v_pager);
    }
    private void initData(Context context) {
        this.context = context;
        LinearRecyclerView();

        //标题
        for (int i=0;i<mTitles.length;i++){
            mTabLayout.addTab(mTabLayout.newTab().setText(mTitles[i]),false);
        }
        mTabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener(){
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                //设置tab选中状态下的文本状态
                TextView textView = new TextView(context);
                float selectedSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PX, 16, getResources().getDisplayMetrics());
                textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, selectedSize);
                textView.setTextColor(getResources().getColor(R.color.colorTextTitle));
                textView.setText(tab.getText());
                textView.setGravity(Gravity.CENTER_HORIZONTAL);
                textView.setTypeface(Typeface.defaultFromStyle(Typeface.BOLD));
                tab.setCustomView(textView);
            }


            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                //设置tab非选中状态下的文本状态
                tab.setCustomView(null);
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }
        });

        //使ViewPager2与Tablayout联动
        new TabLayoutMediator(mTabLayout,mViewPager2, new TabLayoutMediator.TabConfigurationStrategy() {
            @Override
            public void onConfigureTab(@NonNull TabLayout.Tab tab, int position) {
                tab.setText(mTitles[position]);
            }
        }).attach();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(10);
                    getActivity().runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            mTabLayout.getTabAt(0).select();//默认选中第一个
                            mViewPager2.setCurrentItem(0);
                        }
                    });
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    public void LinearRecyclerView() {
        List<Fragment> fragments = new ArrayList<>();
        fragments.add(new BetaTvPagerFragment());
        fragments.add(new BetaTvPagerFragment());
        //禁用预加载
        mViewPager2.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);
//        mViewPager2.setAdapter(new CustomPagerAdapter(getChildFragmentManager(),fragments));
//        mViewPager2.setAdapter(new FragmentStateAdapter(getChildFragmentManager(), getLifecycle()) {
//            @NonNull
//            @Override
//            public Fragment createFragment(int position) {
//                // 创建并返回子 Fragment
//                return BetaTvPagerFragment.newInstance(position);
//            }
//
//            @Override
//            public int getItemCount() {
//                // 返回页面的总数
//                return mTitles.length;
//            }
//
//
//        });
        mViewPager2.setAdapter(new FragmentStateAdapter(getChildFragmentManager(), getLifecycle()) {
            private List<Fragment> fragmentList = new ArrayList<>();

            @NonNull
            @Override
            public Fragment createFragment(int position) {
                // 检查 list 中是否已创建了该 Fragment，避免重复创建
                if (position < fragmentList.size() && fragmentList.get(position) != null) {
                    return fragmentList.get(position);
                } else {
                    Fragment fragment = BetaTvPagerFragment.newInstance(position);
                    if (position >= fragmentList.size()) {
                        fragmentList.add(fragment); // 扩展列表
                    } else {
                        fragmentList.set(position, fragment); // 更新已有 Fragment
                    }
                    return fragment;
                }
            }

            @Override
            public int getItemCount() {
                return mTitles.length; // 返回页面的总数
            }
        });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // 恢复 ViewPager2 的页面位置
        if (savedInstanceState != null) {
            int savedPosition = savedInstanceState.getInt("VIEW_PAGER_POSITION", 0);
            mViewPager2.setCurrentItem(savedPosition, false); // 使用 false 避免动画
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        // 保存 ViewPager2 的当前页面位置
        outState.putInt("VIEW_PAGER_POSITION", mViewPager2.getCurrentItem());
    }
}
