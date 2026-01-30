package com.subu.Helper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.R;
import com.subu.weddingcraft.WedCard;

import java.util.HashMap;
import java.util.List;

public class FoldPagerAdapter extends RecyclerView.Adapter<FoldPagerAdapter.FoldViewHolder> {
    private final Context context;
    private final List<WedCard.Fold> folds;
    private final HashMap<String, Bitmap> imageMap;

    // Enhanced color palette
    private final int GOLD_COLOR = Color.parseColor("#D4AF37");
    private final int DARK_RED = Color.parseColor("#8B0000");
    private final int CREAM_TEXT = Color.parseColor("#FFF8DC");
    private final int BURGUNDY = Color.parseColor("#800020");
    private final int ELEGANT_GOLD = Color.parseColor("#FFD700");
    private final int SHADOW_COLOR = Color.parseColor("#80000000");

    public FoldPagerAdapter(Context context, List<WedCard.Fold> folds, HashMap<String, Bitmap> imageMap) {
        this.context = context;
        this.folds = folds;
        this.imageMap = imageMap;
    }

    @NonNull
    @Override
    public FoldViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.fold_page, parent, false);
        return new FoldViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FoldViewHolder holder, int position) {
        WedCard.Fold fold = folds.get(position);

        // Set background image
        Bitmap foldImage = imageMap.get(fold.image);
        if (foldImage != null) {
            holder.imageView.setImageBitmap(foldImage);
            holder.imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        }

        holder.blockContainer.removeAllViews();
        setupBlockContainer(holder.blockContainer);

        if (fold.blocks != null) {
            addSpacerView(holder.blockContainer, 60);

            for (int i = 0; i < fold.blocks.size(); i++) {
                WedCard.Block block = fold.blocks.get(i);

                switch (block.type.toLowerCase()) {
                    case "heading":
                        addHeadingBlock(holder.blockContainer, block, position);
                        break;
                    case "text":
                        addTextBlock(holder.blockContainer, block, position);
                        break;
                    case "quote":
                        addQuoteBlock(holder.blockContainer, block);
                        break;
                    case "event_list":
                        addEventListBlock(holder.blockContainer, block);
                        break;
                }

                if (i < fold.blocks.size() - 1) {
                    addSpacerView(holder.blockContainer, 20);
                }
            }

            addSpacerView(holder.blockContainer, 60);
        }
    }

    private void setupBlockContainer(LinearLayout container) {
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        container.setPadding(40, 80, 40, 80);
        container.setBackground(null); // Remove any background
    }

    private void addHeadingBlock(LinearLayout container, WedCard.Block block, int foldPosition) {
        // Create decorative frame for heading
        LinearLayout headingFrame = new LinearLayout(context);
        headingFrame.setOrientation(LinearLayout.VERTICAL);
        headingFrame.setGravity(Gravity.CENTER);
        headingFrame.setPadding(24, 20, 24, 20);

        // Top decorative elements
        addDecorativeDivider(headingFrame, "✦ ❖ ✦");
        addSpacerView(headingFrame, 12);

        TextView heading = createStyledTextView(
                block.content,
                32,
                Typeface.BOLD,
                Gravity.CENTER,
                foldPosition == 0 ? DARK_RED : ELEGANT_GOLD
        );

        if (block.textStyle != null) {
            if (block.textStyle.size > 0) {
                heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, block.textStyle.size);
            }
            if (block.textStyle.color != null) {
                heading.setTextColor(Color.parseColor(block.textStyle.color));
            }
        }

        heading.setShadowLayer(4, 2, 2, SHADOW_COLOR);
        heading.setLetterSpacing(0.15f);

        headingFrame.addView(heading);

        addSpacerView(headingFrame, 12);
        addDecorativeDivider(headingFrame, "✦ ❖ ✦");

        container.addView(headingFrame);
    }

    private void addTextBlock(LinearLayout container, WedCard.Block block, int foldPosition) {
        String content = block.content;

        // Create structured paragraph based on content
        TextView paragraph = createParagraphTextView(content);
        paragraph.setShadowLayer(2, 1, 1, Color.parseColor("#60000000"));

        container.addView(paragraph);
    }

    private TextView createParagraphTextView(String content) {
        TextView tv = new TextView(context);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tv.setTypeface(null, Typeface.NORMAL);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(CREAM_TEXT);
        tv.setLineSpacing(8, 1.4f);
        tv.setPadding(32, 12, 32, 12);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(16, 8, 16, 8);
        tv.setLayoutParams(params);

        tv.setText(content);

        return tv;
    }

    private void addQuoteBlock(LinearLayout container, WedCard.Block block) {
        LinearLayout quoteFrame = new LinearLayout(context);
        quoteFrame.setOrientation(LinearLayout.VERTICAL);
        quoteFrame.setGravity(Gravity.CENTER);
        quoteFrame.setPadding(32, 24, 32, 24);

        // Top quotation mark decoration
        TextView topQuote = createStyledTextView(
                " \"",
                40,
                Typeface.BOLD,
                Gravity.CENTER,
                GOLD_COLOR
        );
        topQuote.setShadowLayer(3, 1, 1, SHADOW_COLOR);
        quoteFrame.addView(topQuote);

        TextView quote = createStyledTextView(
                block.content,
                20,
                Typeface.ITALIC,
                Gravity.CENTER,
                CREAM_TEXT
        );

        quote.setLineSpacing(8, 1.4f);
        quote.setShadowLayer(3, 2, 2, SHADOW_COLOR);
        quote.setPadding(16, 8, 16, 8);

        quoteFrame.addView(quote);

        // Bottom quotation mark
        TextView bottomQuote = createStyledTextView(
                " \"",
                40,
                Typeface.BOLD,
                Gravity.CENTER,
                GOLD_COLOR
        );
        bottomQuote.setShadowLayer(3, 1, 1, SHADOW_COLOR);
        quoteFrame.addView(bottomQuote);

        container.addView(quoteFrame);
    }

    private void addEventListBlock(LinearLayout container, WedCard.Block block) {
        LinearLayout eventsContainer = new LinearLayout(context);
        eventsContainer.setOrientation(LinearLayout.VERTICAL);
        eventsContainer.setGravity(Gravity.CENTER);
        eventsContainer.setPadding(24, 16, 24, 16);

        // Events header with decoration
        addDecorativeDivider(eventsContainer, "✧ Celebrations ✧");
        addSpacerView(eventsContainer, 16);

        // Add decorative diamond divider
        addDecorativeDivider(eventsContainer, "❖");
        addSpacerView(eventsContainer, 16);

        for (WedCard.Event event : block.events) {
            LinearLayout eventCard = new LinearLayout(context);
            eventCard.setOrientation(LinearLayout.VERTICAL);
            eventCard.setGravity(Gravity.CENTER);
            eventCard.setPadding(20, 16, 20, 16);

            // Event title
            TextView eventTitle = createStyledTextView(
                    event.title,
                    20,
                    Typeface.BOLD,
                    Gravity.CENTER,
                    ELEGANT_GOLD
            );
            eventTitle.setShadowLayer(3, 1, 1, SHADOW_COLOR);
            eventTitle.setLetterSpacing(0.05f);

            // Event time with icon
            TextView eventTime = createStyledTextView(
                    "🕐 " + event.time,
                    16,
                    Typeface.NORMAL,
                    Gravity.CENTER,
                    CREAM_TEXT
            );
            eventTime.setShadowLayer(2, 1, 1, Color.parseColor("#60000000"));
            eventTime.setPadding(0, 4, 0, 0);

            eventCard.addView(eventTitle);
            eventCard.addView(eventTime);
            eventsContainer.addView(eventCard);

            // Add diamond separator between events
            if (block.events.indexOf(event) < block.events.size() - 1) {
                addSpacerView(eventsContainer, 12);
                addDecorativeDivider(eventsContainer, "◆");
                addSpacerView(eventsContainer, 12);
            }
        }

        container.addView(eventsContainer);
    }

    private void addDecorativeDivider(LinearLayout container, String symbol) {
        TextView divider = createStyledTextView(
                symbol,
                18,
                Typeface.NORMAL,
                Gravity.CENTER,
                GOLD_COLOR
        );
        divider.setShadowLayer(2, 1, 1, SHADOW_COLOR);
        divider.setPadding(0, 4, 0, 4);
        container.addView(divider);
    }

    private TextView createStyledTextView(String text, int spSize, int style, int gravity, int color) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, spSize);
        tv.setTypeface(null, style);
        tv.setGravity(gravity);
        tv.setTextColor(color);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(8, 4, 8, 4);
        tv.setLayoutParams(params);

        return tv;
    }

    private void addSpacerView(LinearLayout container, int heightDp) {
        View spacer = new View(context);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(heightDp)
        );
        spacer.setLayoutParams(params);
        container.addView(spacer);
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                context.getResources().getDisplayMetrics()
        ));
    }

    @Override
    public int getItemCount() {
        return folds.size();
    }

    public static class FoldViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        LinearLayout blockContainer;

        public FoldViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.fold_image);
            blockContainer = itemView.findViewById(R.id.block_container);
        }
    }
}