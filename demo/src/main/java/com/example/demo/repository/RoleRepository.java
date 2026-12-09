package com.example.demo.repository;

import com.example.demo.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long>, JpaSpecificationExecutor<Role> {

    Optional<Role> findByName(String name);

    @Query("select count(u) from User u join u.roles r where r.id = :roleId")
    long countByRoleId(@Param("roleId") Long roleId);

    @Query("select r.id from User u join u.roles r where u.id = :userId")
    List<Long> findIdsByUserId(@Param("userId") Long userId);

    /** User đang giữ role (để xoá cache profile khi quyền / tên role đổi). */
    @Query("select u.id from User u join u.roles r where r.id = :roleId")
    List<Long> findUserIdsByRoleId(@Param("roleId") Long roleId);
}
