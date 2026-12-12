package com.example.administrator.lztsg.activity;

import android.os.Bundle;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RelativeLayout;

import com.bumptech.glide.Glide;
import com.example.administrator.lztsg.ItemsRoundImageView;
import com.example.administrator.lztsg.MyApplication;
import com.example.administrator.lztsg.R;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class PhotoBigSizeFragment extends Fragment {

    private ItemsRoundImageView mimg;
    private RelativeLayout mMain;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate your fragment layout here
        View rootview = inflater.inflate(R.layout.fragment_photobigsize, container, false);
        initView(rootview);

        mMain.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 这里直接调用返回键的方法，模拟返回
                requireActivity().onBackPressed();
            }
        });
        // 设置共享元素的过渡动画
        setSharedElementEnterTransition(new ChangeBounds());
        setSharedElementReturnTransition(new ChangeBounds());
        setEnterTransition(new Fade());
        setExitTransition(new Fade());
        // 获取传入的参数
        Bundle args = getArguments();
        if (args != null) {
            String photo = args.getString("itemImg");
            //图片
            Glide.with(MyApplication.getContext())
                    .load(photo)
                    .fitCenter()
                    .into(mimg);
        }

        return rootview;
    }

    private void initView(View view) {
        mimg = view.findViewById(R.id.item_image);
        mMain = view.findViewById(R.id.main);
    }

    @Override
    public void onStart() {
        super.onStart();
    }
}
