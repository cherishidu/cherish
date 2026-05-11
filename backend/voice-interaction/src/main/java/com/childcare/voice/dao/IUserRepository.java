package com.childcare.voice.dao;

import com.childcare.voice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 用户 Repository
 */
@Repository
public interface IUserRepository extends JpaRepository<User, Long> {
    
    /**
     * 根据用户名查询用户
     */
    Optional<User> findByUsername(String username);
    
    /**
     * 根据邮箱查询用户
     */
    Optional<User> findByEmail(String email);
    
    /**
     * 根据用户名和角色查询用户
     */
    Optional<User> findByUsernameAndRole(String username, String role);

    /**
     * 根据姓名和角色查询用户
     */
    Optional<User> findByFullNameAndRole(String fullName, String role);
}
