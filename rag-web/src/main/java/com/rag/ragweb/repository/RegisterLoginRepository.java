package com.rag.ragweb.repository;

import com.itheima.ragcommon.pojo.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegisterLoginRepository extends JpaRepository<User, Integer> {

    //Repository会根据名字来生成对应sql
    //检查username是否存在
    boolean existsByUserName(String username);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    //根据username查找对应用户
    Optional<User> findByUserName(String username);

    //根据email查找对应用户
    Optional<User> findByEmail(String email);

    //根据phone查找对应用户
    Optional<User> findByPhone(String phone);

    //根据uuid查找对应用户
    Optional<User> findByUserUUID(UUID uuid);

}
