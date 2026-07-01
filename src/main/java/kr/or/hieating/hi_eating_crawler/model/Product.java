package kr.or.hieating.hi_eating_crawler.model;

public record Product(
        String sourceProductId,
        String sourceUrl,
        String name,
        String description,
        int price,
        int originalPrice,
        String imageUrl,
        String storageType,
        String volume,
        String calorie) {
}
