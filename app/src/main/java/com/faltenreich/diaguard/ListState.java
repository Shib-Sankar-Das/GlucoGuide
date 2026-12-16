package com.faltenreich.diaguard;

import android.content.Context;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.faltenreich.diaguard.databinding.ViewStateBinding;

/** Shows either the content of a screen, or why there is none and what to do about it. */
final class ListState {

    private final ViewStateBinding state;
    private final View content;
    private boolean hasContent;

    /** @param content Can be a SwipeRefreshLayout, which then shows the progress while it has content */
    ListState(ViewStateBinding state, View content) {
        this.state = state;
        this.content = content;
    }

    /** @param onRefresh Loads the list again after it has been pulled down */
    static ListState of(ViewStateBinding state, SwipeRefreshLayout refresh, Runnable onRefresh) {
        refresh.setColorSchemeResources(R.color.care_primary);
        refresh.setProgressBackgroundColorSchemeResource(R.color.care_surface);
        refresh.setOnRefreshListener(onRefresh::run);
        return new ListState(state, refresh);
    }

    void showLoading() {
        if (hasContent) {
            setRefreshing(true);
            return;
        }
        content.setVisibility(View.GONE);
        state.getRoot().setVisibility(View.VISIBLE);
        state.stateProgress.setVisibility(View.VISIBLE);
        state.stateIcon.setVisibility(View.GONE);
        state.stateTitle.setVisibility(View.GONE);
        state.stateText.setVisibility(View.GONE);
        state.stateAction.setVisibility(View.GONE);
    }

    void showContent() {
        hasContent = true;
        setRefreshing(false);
        content.setVisibility(View.VISIBLE);
        state.getRoot().setVisibility(View.GONE);
    }

    void showMessage(@DrawableRes int icon, @StringRes int title, @StringRes int text) {
        showMessage(icon, title, text, 0, null);
    }

    void showMessage(@DrawableRes int icon, @StringRes int title, @StringRes int text, @StringRes int action, @Nullable Runnable onAction) {
        Context context = state.getRoot().getContext();
        showMessage(icon, context.getString(title), context.getString(text), action, onAction);
    }

    void showMessage(@DrawableRes int icon, String title, String text, @StringRes int action, @Nullable Runnable onAction) {
        hasContent = false;
        setRefreshing(false);
        // A list can still be pulled down, since touches pass the message
        content.setVisibility(content instanceof SwipeRefreshLayout ? View.VISIBLE : View.GONE);
        state.getRoot().setVisibility(View.VISIBLE);
        state.stateProgress.setVisibility(View.GONE);
        state.stateIcon.setVisibility(View.VISIBLE);
        state.stateIcon.setImageResource(icon);
        state.stateTitle.setVisibility(View.VISIBLE);
        state.stateTitle.setText(title);
        state.stateText.setVisibility(View.VISIBLE);
        state.stateText.setText(text);
        state.stateAction.setVisibility(onAction != null ? View.VISIBLE : View.GONE);
        if (onAction != null) {
            state.stateAction.setText(action);
            state.stateAction.setOnClickListener(view -> onAction.run());
        }
    }

    void showError(Runnable onRetry) {
        showMessage(R.drawable.care_ic_cloud_off, R.string.error_load_title, R.string.error_load_text, R.string.try_again, onRetry);
    }

    private void setRefreshing(boolean isRefreshing) {
        if (content instanceof SwipeRefreshLayout) {
            ((SwipeRefreshLayout) content).setRefreshing(isRefreshing);
        }
    }
}
