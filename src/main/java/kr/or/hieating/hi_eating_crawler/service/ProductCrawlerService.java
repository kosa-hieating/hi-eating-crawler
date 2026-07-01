package kr.or.hieating.hi_eating_crawler.service;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Connection;
import org.jsoup.Jsoup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import kr.or.hieating.hi_eating_crawler.model.Product;

public class ProductCrawlerService {
    private static final Pattern CATEGORY_ID_PATTERN = Pattern.compile("ctgryId=(\\d+)");
    private static final int PAGE_SIZE = 20;

    private final String userAgent;
    private final int timeoutMillis;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ProductCrawlerService(String userAgent, int timeoutMillis) {
        this.userAgent = userAgent;
        this.timeoutMillis = timeoutMillis;
    }

    public List<Product> collectProducts(String categoryUrl) throws IOException {
        List<Product> products = new ArrayList<>();
        String categoryId = extractCategoryId(categoryUrl);

        int page = 1;
        while (true) {
            JsonNode rows = requestGoodsRows(categoryUrl, categoryId, page);
            if (!rows.isArray() || rows.isEmpty()) {
                break;
            }

            for (JsonNode row : rows) {
                products.add(toProduct(categoryUrl, categoryId, row));
            }

            if (rows.size() < PAGE_SIZE) {
                break;
            }
            page++;
        }

        return products;
    }

    private JsonNode requestGoodsRows(String categoryUrl, String categoryId, int page) throws IOException {
        int startPage = ((page - 1) * PAGE_SIZE) + 1;
        int endPage = startPage + PAGE_SIZE - 1;

        Connection.Response response = Jsoup.connect(buildGoodsListApiUrl(categoryUrl))
                .ignoreContentType(true)
                .userAgent(userAgent)
                .timeout(timeoutMillis)
                .referrer(categoryUrl)
                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                .header("X-Requested-With", "XMLHttpRequest")
                .data("page", String.valueOf(page))
                .data("sPage", String.valueOf(startPage))
                .data("ePage", String.valueOf(endPage))
                .data("ctgryId", categoryId)
                .data("IL_CTGRY_ID", categoryId)
                .data("SORT_TYPE", "dvMd")
                .data("SORT_TYPE_P", "dvMd")
                .data("IL_ITEM_FILTER_ID", "")
                .data("IL_ITEM_FILTER_ID2", "")
                .data("AL_FILTER_ID", "")
                .data("IL_ITEM_FILTER_ID4", "")
                .data("SAFETY_SCORE_VAL", "")
                .data("SOLD_OUT_CHECK", "false")
                .data("UseCache", "Y")
                .data("isPersonal", "N")
                .method(Connection.Method.GET)
                .execute();

        return objectMapper.readTree(response.body()).path("rows");
    }

    private Product toProduct(String categoryUrl, String fallbackCategoryId, JsonNode row) {
        String productUrl = buildProductUrl(categoryUrl, fallbackCategoryId, row);
        String sourceProductId = text(row, "IL_ITEM_ID");
        String name = text(row, "ITEM_NAME");
        String description = firstNotBlank(text(row, "SIMPLE_DESC"), text(row, "ATTR01"));
        int price = number(row, "PAID_PRICE");
        int originalPrice = number(row, "MARKET_PRICE");
        String imageUrl = firstNotBlank(text(row, "B_IMG"), text(row, "M_IMG"), text(row, "S_IMG"));
        String storageType = badgeNames(row.path("ITEM_BADGE"));
        String volume = volume(row);
        String calorie = number(row, "CALORIE") > 0 ? number(row, "CALORIE") + "kcal" : "";

        return new Product(
                sourceProductId,
                productUrl,
                name,
                description,
                price,
                originalPrice,
                imageUrl,
                storageType,
                volume,
                calorie);
    }

    private String buildProductUrl(String categoryUrl, String fallbackCategoryId, JsonNode row) {
        String itemId = text(row, "IL_ITEM_ID");
        String itemCategoryId = firstNotBlank(text(row, "IL_CTGRY_ID"), fallbackCategoryId);
        URI uri = URI.create(categoryUrl);
        return uri.getScheme() + "://" + uri.getHost()
                + "/market/marketDetail?ctgryId=" + itemCategoryId
                + "&itemId=" + itemId;
    }

    private String buildGoodsListApiUrl(String categoryUrl) {
        URI uri = URI.create(categoryUrl);
        return uri.getScheme() + "://" + uri.getHost() + "/biz/market/getGoodsList";
    }

    private String extractCategoryId(String categoryUrl) {
        Matcher matcher = CATEGORY_ID_PATTERN.matcher(categoryUrl);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Cannot find ctgryId: " + categoryUrl);
        }
        return matcher.group(1);
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode value = node.path(fieldName);
        if (value.isMissingNode() || value.isNull()) {
            return "";
        }
        return value.asText("").trim();
    }

    private int number(JsonNode node, String fieldName) {
        JsonNode value = node.path(fieldName);
        if (value.isNumber()) {
            return value.asInt();
        }

        String text = value.asText("");
        if (text.isBlank()) {
            return 0;
        }
        return Integer.parseInt(text.replaceAll("[^0-9]", ""));
    }

    private String badgeNames(JsonNode badges) {
        if (!badges.isArray()) {
            return "";
        }

        List<String> names = new ArrayList<>();
        for (JsonNode badge : badges) {
            String name = text(badge, "BADGE_NAME");
            if (!name.isBlank()) {
                names.add(name);
            }
        }
        return String.join(", ", names);
    }

    private String volume(JsonNode row) {
        int weight = number(row, "WEIGHT");
        String unit = firstNotBlank(text(row, "CAPA_CONF"), "g");
        if (weight <= 0) {
            return "";
        }
        return weight + unit;
    }

    private String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}
