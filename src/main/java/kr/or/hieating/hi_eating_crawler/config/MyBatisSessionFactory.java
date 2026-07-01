package kr.or.hieating.hi_eating_crawler.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

public class MyBatisSessionFactory {
    private static final String MYBATIS_CONFIG_FILE = "mybatis-config.xml";

    private MyBatisSessionFactory() {
    }

    public static SqlSessionFactory create(CrawlerConfig config) {
        Properties properties = new Properties();
        properties.setProperty("db.driver", config.getRequired("db.driver"));
        properties.setProperty("db.url", config.getRequired("db.url"));
        properties.setProperty("db.username", config.getRequired("db.username"));
        properties.setProperty("db.password", config.getRequired("db.password"));

        try (InputStream inputStream = Resources.getResourceAsStream(MYBATIS_CONFIG_FILE)) {
            return new SqlSessionFactoryBuilder().build(inputStream, properties);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + MYBATIS_CONFIG_FILE, e);
        }
    }
}
