package kr.or.hieating.hi_eating_crawler;

import java.util.List;

import org.apache.ibatis.session.SqlSessionFactory;

import kr.or.hieating.hi_eating_crawler.config.CrawlerConfig;
import kr.or.hieating.hi_eating_crawler.config.MyBatisSessionFactory;
import junit.framework.Test;
import junit.framework.TestCase;
import junit.framework.TestSuite;

public class AppTest extends TestCase {
    public AppTest(String testName) {
        super(testName);
    }

    public static Test suite() {
        return new TestSuite(AppTest.class);
    }

    public void testApp() {
        assertTrue(true);
    }

    public void testMyBatisConfigLoads() {
        SqlSessionFactory sqlSessionFactory = MyBatisSessionFactory.create(CrawlerConfig.load());

        assertNotNull(sqlSessionFactory);
        assertNotNull(sqlSessionFactory.getConfiguration()
                .getMappedStatement("kr.or.hieating.hi_eating_crawler.mapper.CrawlerMapper.insertProduct"));
    }

    public void testCategoryNamesConfigLoadsAsUtf8() {
        List<String> categoryNames = CrawlerConfig.load().getCsv("crawler.category.names");

        assertEquals(6, categoryNames.size());
        assertEquals("메인요리/반찬", categoryNames.get(0));
        assertEquals("건강식품", categoryNames.get(5));
    }
}
