package com.springboot.demo.service;

import com.springboot.demo.entity.Article;
import com.springboot.demo.mapper.ArticleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class ArticleService {

    @Autowired
    private ArticleMapper articleMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String CACHE_KEY_ARTICLE = "article:";
    private static final String CACHE_KEY_NULL = "null:";  // 空值缓存前缀
    private static final int NULL_CACHE_TTL = 60;          // 空值缓存60秒
    private static final int NORMAL_CACHE_TTL = 5;         // 正常缓存5分钟

    /**
     * 查询文章详情（带缓存穿透防护）
     */
    public Article getById(Integer id) {
        String key = CACHE_KEY_ARTICLE + id;
        String nullKey = CACHE_KEY_NULL + id;

        // 1. 检查是否为空值缓存
        Boolean isNullCached = redisTemplate.hasKey(nullKey);
        if (isNullCached != null && isNullCached) {
            System.out.println(">>> 检测到空值缓存，直接返回空（防护缓存穿透）ID=" + id);
            return null;
        }

        // 2. 从缓存查询
        Article article = (Article) redisTemplate.opsForValue().get(key);
        if (article != null) {
            System.out.println(">>> 从Redis缓存读取文章 ID=" + id);
            // 缓存命中时，异步更新浏览量（或者不更新，因为缓存数据可能不是最新的）
            // 方案：缓存命中时不更新浏览量，只在缓存未命中且数据库查到数据时更新
            return article;
        }

        // 3. 缓存未命中，从数据库查询（先查是否存在）
        System.out.println(">>> 缓存未命中，从MySQL查询文章 ID=" + id);
        article = articleMapper.selectById(id);

        // 4. 文章不存在，缓存空值
        if (article == null) {
            System.out.println(">>> 文章不存在，缓存空值 ID=" + id);
            redisTemplate.opsForValue().set(nullKey, "NULL", NULL_CACHE_TTL, TimeUnit.SECONDS);
            return null;
        }

        // 5. 文章存在，更新浏览量
        articleMapper.incrementViewCount(id);
        // 更新内存中的浏览量（让返回的数据正确）
        article.setViewCount(article.getViewCount() + 1);

        // 6. 存入缓存
        redisTemplate.opsForValue().set(key, article, NORMAL_CACHE_TTL, TimeUnit.MINUTES);
        System.out.println(">>> 文章已存入Redis缓存，过期时间" + NORMAL_CACHE_TTL + "分钟");

        return article;
    }

    /**
     * 逻辑删除文章（与缓存穿透防护对接）
     */
    public boolean logicDeleteArticle(Integer id) {
        String key = CACHE_KEY_ARTICLE + id;
        String nullKey = CACHE_KEY_NULL + id;

        // 1. 检查文章是否存在（查数据库，绕过缓存）
        Article article = articleMapper.selectById(id);
        if (article == null) {
            System.out.println(">>> 逻辑删除失败，文章不存在 ID=" + id);
            return false;
        }

        // 2. 执行逻辑删除（status 设为 0）
        int result = articleMapper.logicDeleteById(id);

        // 3. 清除正常缓存（如果存在）
        Boolean hadNormalCache = redisTemplate.delete(key);
        if (hadNormalCache != null && hadNormalCache) {
            System.out.println(">>> 已删除正常缓存 key=" + key);
        }

        // 4. 清除空值缓存（如果存在）
        Boolean hadNullCache = redisTemplate.delete(nullKey);
        if (hadNullCache != null && hadNullCache) {
            System.out.println(">>> 已删除空值缓存 key=" + nullKey);
        }

        System.out.println(">>> 逻辑删除成功 ID=" + id);
        return result > 0;
    }

    // 其他方法保持不变...
    public List<Article> getAllArticles() {
        return articleMapper.selectAll();
    }

    public List<Article> searchArticles(String title, Integer authorId, Integer minViewCount) {
        Map<String, Object> params = new java.util.HashMap<>();
        params.put("title", title);
        params.put("authorId", authorId);
        params.put("minViewCount", minViewCount);
        params.put("status", 1);
        return articleMapper.selectByCondition(params);
    }

    public void addArticle(Article article) {
        articleMapper.insert(article);
        // 新增后清除可能的空值缓存
        String nullKey = CACHE_KEY_NULL + article.getId();
        redisTemplate.delete(nullKey);
    }

//    public int incrementViewCount(Integer id) {
//        String key = CACHE_KEY_ARTICLE + id;
//        String nullKey = CACHE_KEY_NULL + id;
//        redisTemplate.delete(nullKey);
//        int result = articleMapper.incrementViewCount(id);
//        redisTemplate.delete(key);
//        return result;
//    }

    /**
     * 更新文章（同时清除相关缓存）
     */
    public boolean updateArticle(Article article) {
        if (article.getId() == null) {
            System.out.println(">>> 更新失败，文章ID不能为空");
            return false;
        }

        String key = CACHE_KEY_ARTICLE + article.getId();
        String nullKey = CACHE_KEY_NULL + article.getId();

        // 1. 检查文章是否存在（查数据库，绕过缓存）
        Article existingArticle = articleMapper.selectById(article.getId());
        if (existingArticle == null) {
            System.out.println(">>> 更新失败，文章不存在 ID=" + article.getId());
            return false;
        }

        // 2. 执行更新
        int result = articleMapper.updateById(article);

        // 3. 清除正常缓存（让下次查询重新加载最新数据）
        Boolean hadNormalCache = redisTemplate.delete(key);
        if (hadNormalCache != null && hadNormalCache) {
            System.out.println(">>> 更新文章，已删除正常缓存 key=" + key);
        }

        // 4. 清除空值缓存（如果有）
        Boolean hadNullCache = redisTemplate.delete(nullKey);
        if (hadNullCache != null && hadNullCache) {
            System.out.println(">>> 更新文章，已删除空值缓存 key=" + nullKey);
        }

        System.out.println(">>> 更新文章成功 ID=" + article.getId());
        return result > 0;
    }
}