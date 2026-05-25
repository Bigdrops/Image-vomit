package com.imagevomit.ui;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.imagevomit.R;
import java.util.List;

/**
 * Adapter for displaying cut thumbnails in the filmstrip.
 */
public class CutThumbnailAdapter extends RecyclerView.Adapter<CutThumbnailAdapter.ViewHolder> {

    private final List<Bitmap> cuts;

    public CutThumbnailAdapter(List<Bitmap> cuts) {
        this.cuts = cuts;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cut_thumbnail, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Bitmap cut = cuts.get(position);
        if (cut != null && !cut.isRecycled()) {
            holder.imageView.setImageBitmap(cut);
        }
    }

    @Override
    public int getItemCount() {
        return cuts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        ViewHolder(View view) {
            super(view);
            imageView = view.findViewById(R.id.imageViewThumbnail);
        }
    }
}