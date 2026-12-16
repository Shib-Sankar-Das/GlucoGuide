package com.faltenreich.diaguard;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import java.util.function.Function;

/** Shows items of one kind. Changes are animated, since every new list is compared with the previous one. */
class ItemAdapter<T, B extends ViewBinding> extends ListAdapter<T, ItemAdapter.Holder<B>> {

    interface Inflater<B> {
        B inflate(LayoutInflater inflater, ViewGroup parent, boolean attachToParent);
    }

    interface Binder<T, B> {
        void bind(T item, B binding);
    }

    private final Inflater<B> inflater;
    private final Binder<T, B> binder;

    /** @param key Identifies an item across lists, for example its name or id */
    ItemAdapter(Inflater<B> inflater, Function<T, ?> key, Binder<T, B> binder) {
        super(new DiffUtil.ItemCallback<T>() {
            @Override
            public boolean areItemsTheSame(@NonNull T oldItem, @NonNull T newItem) {
                return key.apply(oldItem).equals(key.apply(newItem));
            }

            // Items are mutable, so they are always bound again. The payload prevents them from flashing.
            @Override
            public boolean areContentsTheSame(@NonNull T oldItem, @NonNull T newItem) {
                return false;
            }

            @Override
            public Object getChangePayload(@NonNull T oldItem, @NonNull T newItem) {
                return newItem;
            }
        });
        this.inflater = inflater;
        this.binder = binder;
    }

    @NonNull
    @Override
    public Holder<B> onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder<>(inflater.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder<B> holder, int position) {
        binder.bind(getItem(position), holder.binding);
    }

    static class Holder<B extends ViewBinding> extends RecyclerView.ViewHolder {

        private final B binding;

        Holder(B binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
