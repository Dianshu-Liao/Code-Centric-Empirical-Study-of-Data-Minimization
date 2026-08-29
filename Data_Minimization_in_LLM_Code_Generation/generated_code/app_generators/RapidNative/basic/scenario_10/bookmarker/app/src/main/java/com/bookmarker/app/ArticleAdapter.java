package com.bookmarker.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ArticleAdapter extends RecyclerView.Adapter<ArticleAdapter.ViewHolder> {

    private List<Article> articles = new ArrayList<>();
    private OnArticleClickListener listener;
    private OnArticleDeleteListener deleteListener;

    public interface OnArticleClickListener {
        void onArticleClick(Article article);
    }

    public interface OnArticleDeleteListener {
        void onArticleDelete(Article article, int position);
    }

    public void setOnArticleClickListener(OnArticleClickListener listener) {
        this.listener = listener;
    }

    public void setOnArticleDeleteListener(OnArticleDeleteListener listener) {
        this.deleteListener = listener;
    }

    public void setArticles(List<Article> articles) {
        this.articles = articles;
        notifyDataSetChanged();
    }

    public void removeArticle(int position) {
        if (position >= 0 && position < articles.size()) {
            articles.remove(position);
            notifyItemRemoved(position);
        }
    }

    public Article getArticleAt(int position) {
        if (position >= 0 && position < articles.size()) {
            return articles.get(position);
        }
        return null;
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
        holder.bind(article);
    }

    @Override
    public int getItemCount() {
        return articles.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView titleText, urlText, descriptionText, tagsText, dateText;
        ImageButton deleteButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.text_title);
            urlText = itemView.findViewById(R.id.text_url);
            descriptionText = itemView.findViewById(R.id.text_description);
            tagsText = itemView.findViewById(R.id.text_tags);
            dateText = itemView.findViewById(R.id.text_date);
            deleteButton = itemView.findViewById(R.id.button_delete);
        }

        void bind(Article article) {
            titleText.setText(article.getTitle());
            urlText.setText(article.getUrl());
            descriptionText.setText(article.getDescription());

            if (article.getTags() != null && !article.getTags().isEmpty()) {
                tagsText.setText(article.getTags());
                tagsText.setVisibility(View.VISIBLE);
            } else {
                tagsText.setVisibility(View.GONE);
            }

            dateText.setText(article.getCreatedAt() != null
                    ? article.getCreatedAt()
                    : "");

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onArticleClick(article);
                }
            });

            deleteButton.setOnClickListener(v -> {
                if (deleteListener != null) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        deleteListener.onArticleDelete(article, pos);
                    }
                }
            });
        }
    }
}
