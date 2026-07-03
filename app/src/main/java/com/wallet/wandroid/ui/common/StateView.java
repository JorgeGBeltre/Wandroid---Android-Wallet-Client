package com.wallet.wandroid.ui.common;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import com.google.android.material.button.MaterialButton;
import com.wallet.wandroid.R;

/**
 * Thin binder around an included {@code R.layout.view_state} block (icon + title + message +
 * optional action button). Lets a screen show a single reusable empty / error / offline state
 * instead of hand-rolling one per screen.
 *
 * <pre>{@code
 * StateView state = new StateView(findViewById(R.id.stateContainer));
 * state.showEmpty(R.string.transactions_empty_title, R.string.transactions_empty_message);
 * state.showError(R.string.transactions_error_title, R.string.transactions_error_offline_message,
 *         R.string.action_retry, v -> viewModel.loadTransactions(true));
 * state.hide();
 * }</pre>
 */
public class StateView {
    private final View root;
    private final ImageView icon;
    private final TextView title;
    private final TextView message;
    private final MaterialButton action;

    public StateView(View includedRoot) {
        this.root = includedRoot;
        this.icon = includedRoot.findViewById(R.id.ivStateIcon);
        this.title = includedRoot.findViewById(R.id.tvStateTitle);
        this.message = includedRoot.findViewById(R.id.tvStateMessage);
        this.action = includedRoot.findViewById(R.id.btnStateAction);
    }

    public void hide() {
        root.setVisibility(View.GONE);
    }

    public void showEmpty(@StringRes int titleRes, @StringRes int messageRes) {
        show(R.drawable.ic_history, titleRes, messageRes, 0, null);
    }

    public void showError(@StringRes int titleRes, @StringRes int messageRes,
                           @StringRes int actionRes, View.OnClickListener onRetry) {
        show(R.drawable.ic_history, titleRes, messageRes, actionRes, onRetry);
    }

    public void show(@DrawableRes int iconRes, @StringRes int titleRes, @StringRes int messageRes,
                      @StringRes int actionRes, View.OnClickListener onAction) {
        root.setVisibility(View.VISIBLE);
        icon.setImageResource(iconRes);
        title.setText(titleRes);
        message.setText(messageRes);
        if (actionRes != 0 && onAction != null) {
            action.setText(actionRes);
            action.setVisibility(View.VISIBLE);
            action.setOnClickListener(onAction);
        } else {
            action.setVisibility(View.GONE);
            action.setOnClickListener(null);
        }
    }
}
