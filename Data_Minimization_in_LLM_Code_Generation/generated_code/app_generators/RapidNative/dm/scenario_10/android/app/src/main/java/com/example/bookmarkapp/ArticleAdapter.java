package com.example.bookmarkapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ArticleAdapter extends RecyclerView.Adapter<ArticleAdapter.ViewHolder> {

    private final List<Article> articles = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault());
    private OnArticleClickListener listener;

    public interface OnArticleClickListener {
        void onArticleClick(Article article);
        void onArticleDelete(Article article);
    }

    public void setOnArticleClickListener(OnArticleClickListener listener) {
        this.listener = listener;
    }

    public void setArticles(List<Article> newArticles) {
        articles.clear();
        articles.addAll(newArticles);
        notifyDataSetChanged();
    }

    public void removeArticle(Article article) {
        int index = articles.indexOf(article);
        if (index >= 0) {
            articles.remove(index);
            notifyItemRemoved(index);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_article, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Article article = articles.get(position);
        holder.titleText.setText(article.title);
        holder.urlText.setText(article.url);
        if (article.summary != null && !article.summary.isEmpty()) {
            holder.summaryText.setText(article.summary);
            holder.summaryText.setVisibility(View.VISIBLE);
        } else {
            holder.summaryText.setVisibility(View.GONE);
        }
        holder.dateText.setText(dateFormat.format(new Date(article.savedAtMillis)));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onArticleClick(article);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onArticleDelete(article);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return articles.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView titleText;
        final TextView urlText;
        final TextView summaryText;
        final TextView dateText;

        ViewHolder(View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.article_title);
            urlText = itemView.findViewById(R.id.article_url);
            summaryText = itemView.findViewById(R.id.article_summary);
            dateText = itemView.findViewById(R.id.article_date);
        }
    }
}
