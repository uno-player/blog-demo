package com.springboot.demo.controller;
import com.springboot.demo.entity.Article;
import com.springboot.demo.service.ArticleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {
    @Autowired
    private ArticleService articleService;

    // 查询所有文章
    @GetMapping
    public List<Article> getAll() {
        return articleService.getAllArticles();
    }

    // 查询单篇文章
    @GetMapping("/{id}")
    public Article getById(@PathVariable Integer id) {
        return articleService.getById(id);
    }

    // ★ 动态SQL查询演示：GET /api/articles/search?title=Java&authorId=2&minViewCount=10
    @GetMapping("/search")
    public List<Article> search(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer authorId,
            @RequestParam(required = false) Integer minViewCount) {
        return articleService.searchArticles(title, authorId, minViewCount);
    }

    // 新增文章（测试用）
    @PostMapping
    public String add(@RequestBody Article article) {
        articleService.addArticle(article);
        return "文章添加成功，ID: " + article.getId();
    }

//    @PutMapping("/{id}/view")
//    public String incrementViewCount(@PathVariable Integer id) {
//        int result = articleService.incrementViewCount(id);
//        return result > 0 ? "浏览量+1" : "更新失败";
//    }

    /**
     * 逻辑删除文章接口
     * DELETE /api/articles/1
     */
    @DeleteMapping("/{id}")
    public String logicDelete(@PathVariable Integer id) {
        boolean success = articleService.logicDeleteArticle(id);
        if (success) {
            return "逻辑删除成功，文章ID: " + id;
        } else {
            return "逻辑删除失败，文章不存在或已删除，ID: " + id;
        }
    }

    /**
     * 更新文章
     * PUT /api/articles/1
     * Body: {"title": "新标题", "content": "新内容"}
     */
    @PutMapping("/{id}")
    public String updateArticle(@PathVariable Integer id, @RequestBody Article article) {
        article.setId(id);
        boolean success = articleService.updateArticle(article);
        if (success) {
            return "文章更新成功，ID: " + id;
        } else {
            return "文章更新失败，ID: " + id;
        }
    }

}
