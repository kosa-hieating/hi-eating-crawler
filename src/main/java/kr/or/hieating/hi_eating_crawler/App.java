package kr.or.hieating.hi_eating_crawler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;

import kr.or.hieating.hi_eating_crawler.config.CrawlerConfig;
import kr.or.hieating.hi_eating_crawler.config.MyBatisSessionFactory;
import kr.or.hieating.hi_eating_crawler.mapper.CrawlerMapper;
import kr.or.hieating.hi_eating_crawler.model.Category;
import kr.or.hieating.hi_eating_crawler.model.Product;
import kr.or.hieating.hi_eating_crawler.service.CategoryCrawlerService;
import kr.or.hieating.hi_eating_crawler.service.CrawlerPersistenceService;
import kr.or.hieating.hi_eating_crawler.service.ProductCrawlerService;

public class App {
    public static void main(String[] args) {
        CrawlerConfig config = CrawlerConfig.load();
        String categoryUrl = config.getRequired("crawler.category.url");
        List<String> targetCategoryNames = config.getCsv("crawler.category.names");
        int timeoutMillis = config.getInt("crawler.timeout.millis", 10000);
        String userAgent = config.getRequired("crawler.user.agent");
        int optionStock = config.getInt("crawler.product.option.stock", 100);
        int optionExpireDays = config.getInt("crawler.product.option.expire-days", 30);

        try {
            CategoryCrawlerService categoryCrawler = new CategoryCrawlerService(userAgent, timeoutMillis);
            List<Category> categories = collectTargetCategories(categoryCrawler, categoryUrl, targetCategoryNames);

            ProductCrawlerService productCrawler = new ProductCrawlerService(userAgent, timeoutMillis);
            Map<Category, List<Product>> productsByCategory = crawlProductsByCategory(productCrawler, categories);

            save(config, categories, productsByCategory, optionStock, optionExpireDays);

            System.out.println("Saved categories: " + categories.size());
            System.out.println("Saved products: " + countProducts(productsByCategory));
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
    }

    private static List<Category> collectTargetCategories(
            CategoryCrawlerService categoryCrawler,
            String categoryUrl,
            List<String> targetCategoryNames) throws IOException {
        Map<String, Category> categoriesById = categoryCrawler.collectDepth1Categories(categoryUrl);
        Map<String, Category> categoriesByName = new LinkedHashMap<>();
        for (Category category : categoriesById.values()) {
            categoriesByName.putIfAbsent(category.name(), category);
        }

        List<Category> targetCategories = new ArrayList<>();
        for (String categoryName : targetCategoryNames) {
            Category category = categoriesByName.get(categoryName);
            if (category == null) {
                System.out.println("Target category was not found: " + categoryName);
                continue;
            }
            targetCategories.add(category);
        }

        if (targetCategories.isEmpty()) {
            throw new IllegalStateException("No target categories were found.");
        }
        return targetCategories;
    }

    private static Map<Category, List<Product>> crawlProductsByCategory(
            ProductCrawlerService productCrawler,
            List<Category> categories) throws IOException {
        Map<Category, List<Product>> productsByCategory = new LinkedHashMap<>();
        for (Category category : categories) {
            List<Product> products = productCrawler.collectProducts(category.sourceUrl());
            productsByCategory.put(category, products);

            System.out.println("Crawled category: " + category.name() + ", products: " + products.size());
        }
        return productsByCategory;
    }

    private static void save(
            CrawlerConfig config,
            List<Category> categories,
            Map<Category, List<Product>> productsByCategory,
            int optionStock,
            int optionExpireDays) {
        SqlSessionFactory sqlSessionFactory = MyBatisSessionFactory.create(config);

        try (SqlSession session = sqlSessionFactory.openSession(false)) {
            try {
                CrawlerMapper mapper = session.getMapper(CrawlerMapper.class);
                CrawlerPersistenceService persistenceService = new CrawlerPersistenceService(mapper, optionStock, optionExpireDays);

                persistenceService.saveCategories(categories);
                for (Map.Entry<Category, List<Product>> entry : productsByCategory.entrySet()) {
                    persistenceService.saveProducts(entry.getKey().name(), entry.getValue());
                }

                session.commit();
            } catch (RuntimeException e) {
                session.rollback();
                throw e;
            }
        }
    }

    private static int countProducts(Map<Category, List<Product>> productsByCategory) {
        int count = 0;
        for (List<Product> products : productsByCategory.values()) {
            count += products.size();
        }
        return count;
    }
}
