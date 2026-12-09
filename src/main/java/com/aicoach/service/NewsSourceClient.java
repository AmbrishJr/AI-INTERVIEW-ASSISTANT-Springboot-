package com.aicoach.service;

import com.aicoach.dto.NewsItem;
import java.util.List;

public interface NewsSourceClient {

    List<NewsItem> fetchHackerNews();

    List<NewsItem> fetchRedditTech();
}
