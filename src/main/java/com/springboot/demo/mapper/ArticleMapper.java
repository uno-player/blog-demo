package com.springboot.demo.mapper;
import com.springboot.demo.entity.Article;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;
public interface ArticleMapper {
    // 基础查询
    Article selectById(@Param("id") Integer id);
    List<Article> selectAll();

    // ★ 动态SQL示例：多条件查询（标题、作者、状态）
    List<Article> selectByCondition(Map<String, Object> params);

    // 插入
    int insert(Article article);

    // 更新浏览量
    int incrementViewCount(@Param("id") Integer id);

    // 逻辑删除（更新 status = 0）
    int logicDeleteById(@Param("id") Integer id);

    // 更新文章
    int updateById(Article article);
}
