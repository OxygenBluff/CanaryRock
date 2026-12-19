package com.example.canaryrock.utils;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import com.example.canaryrock.R;

public class ShowPopUp {
    public interface OnOptionSelectedListener {
        void onSelect(int index, String label);
    }

    private static PopupWindow activePopup;

    public static void show(
            Context context,
            View anchor,
            String[] options,
            OnOptionSelectedListener listener
    ) {
        if (context == null || anchor == null || options == null || options.length == 0) {
            return;
        }

        dismissActive();

        LayoutInflater inflater = LayoutInflater.from(context);
        View popupRoot = inflater.inflate(R.layout.popup_menu_container, null, false);
        LinearLayout container = popupRoot.findViewById(R.id.pop_container);

        PopupWindow popupWindow = new PopupWindow(
                popupRoot,
                anchor.getWidth(),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );
        popupWindow.setElevation(8f);
        popupWindow.setOutsideTouchable(true);
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popupWindow.setOnDismissListener(() -> {
            if (activePopup == popupWindow) {
                activePopup = null;
            }
        });

        for (int i = 0; i < options.length; i++) {
            final int index = i;
            final String label = options[i];

            View rowView = inflater.inflate(R.layout.popup_item, container, false);
            TextView itemTextView = rowView.findViewById(R.id.popup_item_text_view);
            itemTextView.setText(label);

            rowView.setOnClickListener(v -> {
                popupWindow.dismiss();
                if (listener != null) {
                    listener.onSelect(index, label);
                }
            });

            container.addView(rowView);

            if (i < options.length - 1) {
                View divider = new View(context);
                int oneDp = Math.max(1, Math.round(context.getResources().getDisplayMetrics().density));
                divider.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        oneDp
                ));
                divider.setBackgroundColor(Color.parseColor("#262F3F"));
                container.addView(divider);
            }
        }

        activePopup = popupWindow;
        int offsetY = Math.round(6 * context.getResources().getDisplayMetrics().density);
        popupWindow.showAsDropDown(anchor, 0, offsetY);
    }

    public static void dismissActive() {
        if (activePopup != null && activePopup.isShowing()) {
            activePopup.dismiss();
        }
        activePopup = null;
    }
}

