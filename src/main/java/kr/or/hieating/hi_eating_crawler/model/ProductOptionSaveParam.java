package kr.or.hieating.hi_eating_crawler.model;

public class ProductOptionSaveParam {
    private final Long productId;
    private final int stock;
    private final int expireDays;

    public ProductOptionSaveParam(Long productId, int stock, int expireDays) {
        this.productId = productId;
        this.stock = stock;
        this.expireDays = expireDays;
    }

    public Long getProductId() {
        return productId;
    }

    public int getStock() {
        return stock;
    }

    public int getExpireDays() {
        return expireDays;
    }
}
