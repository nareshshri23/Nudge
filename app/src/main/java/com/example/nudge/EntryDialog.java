package com.example.nudge;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

final class EntryDialog {
    private EntryDialog() {
    }

    static LinearLayout createContent(Context context, String category, String description) {
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 20);
        content.setPadding(padding, padding, padding, padding);

        GradientDrawable background = new GradientDrawable();
        background.setColor(context.getColor(R.color.surface));
        background.setCornerRadius(dp(context, 20));
        background.setStroke(dp(context, 1), context.getColor(R.color.border));
        content.setBackground(background);

        TextView badge = new TextView(context);
        badge.setText(category);
        badge.setTextColor(context.getColor(R.color.primary));
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        badge.setTypeface(badge.getTypeface(), android.graphics.Typeface.BOLD);
        badge.setLetterSpacing(0.08f);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(context, 12), dp(context, 6), dp(context, 12), dp(context, 6));
        GradientDrawable badgeBackground = new GradientDrawable();
        badgeBackground.setColor(context.getColor(R.color.background));
        badgeBackground.setCornerRadius(dp(context, 24));
        badge.setBackground(badgeBackground);
        content.addView(badge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView helper = new TextView(context);
        helper.setText(description);
        helper.setTextColor(context.getColor(R.color.text_muted));
        helper.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams helperParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        helperParams.topMargin = dp(context, 10);
        content.addView(helper, helperParams);
        return content;
    }

    static EditText addInput(LinearLayout content, Context context, String hint) {
        TextInputLayout inputLayout = new TextInputLayout(context);
        inputLayout.setHint(hint);
        inputLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        inputLayout.setBoxCornerRadii(
                dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 14));
        inputLayout.setBoxStrokeWidth(dp(context, 1));
        inputLayout.setBoxStrokeWidthFocused(dp(context, 2));
        TextInputEditText input = new TextInputEditText(context);
        inputLayout.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(context, 16);
        content.addView(inputLayout, params);
        return input;
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static void setMutedSurface(View view, Context context) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(context.getColor(R.color.background));
        background.setCornerRadius(dp(context, 14));
        view.setBackground(background);
    }

}
