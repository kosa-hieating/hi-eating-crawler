package kr.or.hieating.hi_eating_crawler.mapper;

import org.apache.ibatis.annotations.Param;

import kr.or.hieating.hi_eating_crawler.model.ProductOptionSaveParam;
import kr.or.hieating.hi_eating_crawler.model.ProductPictureSaveParam;
import kr.or.hieating.hi_eating_crawler.model.ProductSaveParam;

public interface CrawlerMapper {
    void mergeCategoryByName(@Param("name") String name);

    Long selectCategoryIdByName(@Param("name") String name);

    Long selectProductIdByCategoryAndName(
            @Param("categoryId") Long categoryId,
            @Param("name") String name);

    void insertProduct(ProductSaveParam product);

    void updateProduct(ProductSaveParam product);

    void mergeProductPicture(ProductPictureSaveParam picture);

    int countProductOptionsByProductId(@Param("productId") Long productId);

    void insertProductOption(ProductOptionSaveParam option);
}
