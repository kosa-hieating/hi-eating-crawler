package kr.or.hieating.hi_eating_crawler.model;

public class ProductSaveParam {
    private final Long categoryId;
    private final String name;
    private final String description;
    private final int price;

    public ProductSaveParam(Long categoryId, String name, String description, int price) {
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
        this.price = price;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getPrice() {
        return price;
    }
}
