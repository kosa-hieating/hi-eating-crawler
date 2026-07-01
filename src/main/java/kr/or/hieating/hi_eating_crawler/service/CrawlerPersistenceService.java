package kr.or.hieating.hi_eating_crawler.service;

import java.util.List;

import kr.or.hieating.hi_eating_crawler.mapper.CrawlerMapper;
import kr.or.hieating.hi_eating_crawler.model.Category;
import kr.or.hieating.hi_eating_crawler.model.Product;
import kr.or.hieating.hi_eating_crawler.model.ProductOptionSaveParam;
import kr.or.hieating.hi_eating_crawler.model.ProductPictureSaveParam;
import kr.or.hieating.hi_eating_crawler.model.ProductSaveParam;

public class CrawlerPersistenceService {
    private static final int MAIN_PICTURE_ORDER = 1;
    private static final int MAX_CATEGORY_NAME_LENGTH = 100;
    private static final int MAX_PRODUCT_NAME_LENGTH = 255;
    private static final int MAX_PICTURE_LOCATION_LENGTH = 1000;

    private final CrawlerMapper mapper;
    private final int optionStock;
    private final int optionExpireDays;

    public CrawlerPersistenceService(CrawlerMapper mapper, int optionStock, int optionExpireDays) {
        this.mapper = mapper;
        this.optionStock = optionStock;
        this.optionExpireDays = optionExpireDays;
    }

    public void saveCategories(List<Category> categories) {
        for (Category category : categories) {
            if (!isBlank(category.name())) {
                mapper.mergeCategoryByName(truncate(category.name().trim(), MAX_CATEGORY_NAME_LENGTH));
            }
        }
    }

    public void saveProducts(String categoryName, List<Product> products) {
        Long categoryId = ensureCategory(categoryName);
        for (Product product : products) {
            saveProduct(categoryId, product);
        }
    }

    private Long saveProduct(Long categoryId, Product product) {
        ProductSaveParam productParam = toProductSaveParam(categoryId, product);
        Long productId = mapper.selectProductIdByCategoryAndName(categoryId, productParam.getName());

        if (productId == null) {
            mapper.insertProduct(productParam);
        } else {
            mapper.updateProduct(productParam);
        }

        productId = mapper.selectProductIdByCategoryAndName(categoryId, productParam.getName());
        if (productId == null) {
            throw new IllegalStateException("Cannot find saved product: " + productParam.getName());
        }

        saveMainPicture(productId, product.imageUrl());
        saveDefaultOption(productId);
        return productId;
    }

    private Long ensureCategory(String categoryName) {
        if (isBlank(categoryName)) {
            throw new IllegalArgumentException("categoryName is required.");
        }

        String normalizedCategoryName = truncate(categoryName.trim(), MAX_CATEGORY_NAME_LENGTH);
        mapper.mergeCategoryByName(normalizedCategoryName);

        Long categoryId = mapper.selectCategoryIdByName(normalizedCategoryName);
        if (categoryId == null) {
            throw new IllegalStateException("Cannot find saved category: " + normalizedCategoryName);
        }
        return categoryId;
    }

    private ProductSaveParam toProductSaveParam(Long categoryId, Product product) {
        if (isBlank(product.name())) {
            throw new IllegalArgumentException("Product name is required: " + product.sourceUrl());
        }

        int price = product.price() > 0 ? product.price() : product.originalPrice();
        return new ProductSaveParam(
                categoryId,
                truncate(product.name().trim(), MAX_PRODUCT_NAME_LENGTH),
                buildDescription(product),
                Math.max(price, 0));
    }

    private String buildDescription(Product product) {
        StringBuilder description = new StringBuilder();
        appendLine(description, product.description());
        appendLabeledLine(description, "Storage", product.storageType());
        appendLabeledLine(description, "Volume", product.volume());
        appendLabeledLine(description, "Calorie", product.calorie());
        return description.toString().trim();
    }

    private void saveMainPicture(Long productId, String imageUrl) {
        if (isBlank(imageUrl)) {
            return;
        }

        mapper.mergeProductPicture(new ProductPictureSaveParam(
                productId,
                truncate(imageUrl.trim(), MAX_PICTURE_LOCATION_LENGTH),
                MAIN_PICTURE_ORDER));
    }

    private void saveDefaultOption(Long productId) {
        if (mapper.countProductOptionsByProductId(productId) > 0) {
            return;
        }

        mapper.insertProductOption(new ProductOptionSaveParam(
                productId,
                Math.max(optionStock, 0),
                Math.max(optionExpireDays, 1)));
    }

    private void appendLabeledLine(StringBuilder builder, String label, String value) {
        if (!isBlank(value)) {
            appendLine(builder, label + ": " + value.trim());
        }
    }

    private void appendLine(StringBuilder builder, String value) {
        if (isBlank(value)) {
            return;
        }

        if (!builder.isEmpty()) {
            builder.append(System.lineSeparator());
        }
        builder.append(value.trim());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String truncate(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
