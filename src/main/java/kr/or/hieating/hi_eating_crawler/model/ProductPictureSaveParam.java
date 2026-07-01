package kr.or.hieating.hi_eating_crawler.model;

public class ProductPictureSaveParam {
    private final Long productId;
    private final String pictureSavedLocation;
    private final int displayOrder;

    public ProductPictureSaveParam(Long productId, String pictureSavedLocation, int displayOrder) {
        this.productId = productId;
        this.pictureSavedLocation = pictureSavedLocation;
        this.displayOrder = displayOrder;
    }

    public Long getProductId() {
        return productId;
    }

    public String getPictureSavedLocation() {
        return pictureSavedLocation;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
