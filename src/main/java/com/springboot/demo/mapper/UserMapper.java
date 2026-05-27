package com.springboot.demo.mapper;
import com.springboot.demo.entity.User;
import org.apache.ibatis.annotations.Param;
public interface UserMapper {
    User selectById(@Param("id") Integer id);
    User selectByUsername(@Param("username") String username);
}
