package com.example.demo.repository;

import com.example.demo.enums.Status;
import java.util.List;
import com.example.demo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUserCode(String userCode);

    List<User> findAllByStatusOrderByUserCodeAsc(Status status);

    Optional<User> findByPhoneNumber(String phoneNumber);

    @Query("select u from User u left join fetch u.roles where u.id = :id")
    Optional<User> findDetailById(@Param("id") Long id);

    @Query("""
            select case when count(u) > 0 then true else false end
            from User u join u.roles r
            where u.id = :userId and r.systemAdmin = true
            """)
    boolean isSystemAdmin(@Param("userId") Long userId);

    boolean existsByUserCode(String userCode);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);
}
