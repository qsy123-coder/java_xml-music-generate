package com.example.wenxin;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class DiscoverFragment extends Fragment {

    private TextView tvCommunity;
    private TextView tvAgents;
    private View indicatorCommunity;
    private View indicatorAgents;
    private View categoryScroll;
    private View communityContent;
    private View agentsContent;
    private View cardChicken;
    private View cardPeony;
    private View cardFreedom;
    private View cardLily;
    private TextView tagHot;
    private TextView tagImage;
    private TextView tagComic;
    private TextView tagVideo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_discover, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindViews(view);
        bindActions(view);
        selectMainTab(true);
        selectCategory(tagHot);
        showHot();
    }

    private void bindViews(View view) {
        tvCommunity = view.findViewById(R.id.tvCommunity);
        tvAgents = view.findViewById(R.id.tvAgents);
        indicatorCommunity = view.findViewById(R.id.indicatorCommunity);
        indicatorAgents = view.findViewById(R.id.indicatorAgents);
        categoryScroll = view.findViewById(R.id.categoryScroll);
        communityContent = view.findViewById(R.id.communityContent);
        agentsContent = view.findViewById(R.id.agentsContent);
        cardChicken = view.findViewById(R.id.cardChicken);
        cardPeony = view.findViewById(R.id.cardPeony);
        cardFreedom = view.findViewById(R.id.cardFreedom);
        cardLily = view.findViewById(R.id.cardLily);
        tagHot = view.findViewById(R.id.tagHot);
        tagImage = view.findViewById(R.id.tagImage);
        tagComic = view.findViewById(R.id.tagComic);
        tagVideo = view.findViewById(R.id.tagVideo);
    }

    private void bindActions(View view) {
        view.findViewById(R.id.tabCommunity).setOnClickListener(v -> selectMainTab(true));
        view.findViewById(R.id.tabAgents).setOnClickListener(v -> selectMainTab(false));
        tagHot.setOnClickListener(v -> {
            selectCategory(tagHot);
            showHot();
        });
        tagImage.setOnClickListener(v -> {
            selectCategory(tagImage);
            showImage();
        });
        tagComic.setOnClickListener(v -> {
            selectCategory(tagComic);
            showComic();
        });
        tagVideo.setOnClickListener(v -> {
            selectCategory(tagVideo);
            showVideo();
        });
        view.findViewById(R.id.btnCreate).setOnClickListener(v -> openCreator());
    }

    private void selectMainTab(boolean communitySelected) {
        tvCommunity.setTextColor(communitySelected ? Color.parseColor("#111111") : Color.parseColor("#8A8A8A"));
        tvCommunity.setTypeface(null, communitySelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        tvAgents.setTextColor(communitySelected ? Color.parseColor("#8A8A8A") : Color.parseColor("#111111"));
        tvAgents.setTypeface(null, communitySelected ? android.graphics.Typeface.NORMAL : android.graphics.Typeface.BOLD);
        indicatorCommunity.setVisibility(communitySelected ? View.VISIBLE : View.INVISIBLE);
        indicatorAgents.setVisibility(communitySelected ? View.INVISIBLE : View.VISIBLE);
        categoryScroll.setVisibility(communitySelected ? View.VISIBLE : View.GONE);
        communityContent.setVisibility(communitySelected ? View.VISIBLE : View.GONE);
        agentsContent.setVisibility(communitySelected ? View.GONE : View.VISIBLE);
    }

    private void selectCategory(TextView selected) {
        TextView[] tags = {tagHot, tagImage, tagComic, tagVideo};
        for (TextView tag : tags) {
            boolean isSelected = tag == selected;
            tag.setBackgroundResource(isSelected ? R.drawable.bg_tag_hot : R.drawable.bg_tag_normal);
            tag.setTextColor(isSelected ? Color.parseColor("#FF6B35") : Color.parseColor("#111111"));
            tag.setTypeface(null, isSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
    }

    private void showHot() {
        setCards(true, true, true, true);
    }

    private void showImage() {
        setCards(true, true, false, true);
    }

    private void showComic() {
        setCards(false, true, false, true);
    }

    private void showVideo() {
        setCards(false, false, true, false);
    }

    private void setCards(boolean chicken, boolean peony, boolean freedom, boolean lily) {
        cardChicken.setVisibility(chicken ? View.VISIBLE : View.GONE);
        cardPeony.setVisibility(peony ? View.VISIBLE : View.GONE);
        cardFreedom.setVisibility(freedom ? View.VISIBLE : View.GONE);
        cardLily.setVisibility(lily ? View.VISIBLE : View.GONE);
    }

    private void openCreator() {
        Intent intent = new Intent(requireContext(), MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_PREFILL_PROMPT, ToolPrompts.forTool("魔法图片"));
        startActivity(intent);
    }
}
