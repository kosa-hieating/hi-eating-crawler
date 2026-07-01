package kr.or.hieating.hi_eating_crawler.model;

public record Category(
        String sourceCategoryId,
        String parentSourceCategoryId,
        String name,
        String sourceUrl,
        int depth) {
}
