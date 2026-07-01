package kr.or.hieating.hi_eating_crawler.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import kr.or.hieating.hi_eating_crawler.model.Category;

public class CategoryCrawlerService {
    private static final Pattern CATEGORY_ID_PATTERN = Pattern.compile("ctgryId=(\\d+)");

    private final String userAgent;
    private final int timeoutMillis;

    public CategoryCrawlerService(String userAgent, int timeoutMillis) {
        this.userAgent = userAgent;
        this.timeoutMillis = timeoutMillis;
    }

    public List<Category> collectAllCategories(String categoryUrl) throws IOException {
        Map<String, Category> m1 = collectDepth1Categories(categoryUrl);
		Map<String, Category> m2 = collectDepth2Categories(categoryUrl);
		m1.putAll(m2);

        return new ArrayList<>(m1.values());
    }

    public Map<String, Category> collectDepth1Categories(String categoryUrl) throws IOException {
    	Document document = connect(categoryUrl);
        Map<String, Category> categories = new LinkedHashMap<>();
        
        for (Element item : document.select("#marketAccordionBox .category__depth1__list")) {
            Element link = item.selectFirst("a[href*=/market/marketList?ctgryId=]");
            if (link == null) {
                continue;
            }
            addCategory(categories, link, null, 1);
        }
        
        return categories;
    }

    public Map<String, Category> collectDepth2Categories(String categoryUrl) throws IOException {
    	Document document = connect(categoryUrl);
        Map<String, Category> categories = new LinkedHashMap<>();

        for (Element item : document.select("#dvCtgry .category__depth3__list")) {
            Element link = item.selectFirst("a[href*=/market/marketList?ctgryId=]");
            if (link == null) {
                continue;
            }

            String parentSourceCategoryId = blankToNull(item.attr("data-parent-depth"));
            addCategory(categories, link, parentSourceCategoryId, 2);
        }
        return categories;
    }

    private void addCategory(
            Map<String, Category> categories,
            Element link,
            String parentSourceCategoryId,
            int depth) {
        String sourceCategoryId = extractCategoryId(link.attr("href"));
        String name = link.text().trim();
        if (sourceCategoryId.isBlank() || name.isBlank()) {
            return;
        }

        categories.putIfAbsent(
                sourceCategoryId,
                new Category(
                        sourceCategoryId,
                        parentSourceCategoryId,
                        name,
                        link.absUrl("href"),
                        depth));
    }

    private Document connect(String url) throws IOException {
        return Jsoup.connect(url)
                .userAgent(userAgent)
                .timeout(timeoutMillis)
                .get();
    }

    private String extractCategoryId(String href) {
        Matcher matcher = CATEGORY_ID_PATTERN.matcher(href);
        if (!matcher.find()) {
            return "";
        }
        return matcher.group(1);
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
