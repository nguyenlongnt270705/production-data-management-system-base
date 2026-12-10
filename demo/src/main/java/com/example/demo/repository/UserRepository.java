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

    /** User đang là nhân sự (trưởng chuyền / vật tư / kỹ thuật / IPQC / đốc công) của phiếu hoặc yêu cầu duyệt. */
    @Query("""
            select (count(s) > 0) from ProductionSession s
            where s.leaderUserId = :userId or s.materialUserId = :userId or s.technicianUserId = :userId
                or s.ipqcUserId = :userId or s.foremanUserId = :userId
            """)
    boolean isSessionStaff(@Param("userId") Long userId);

    @Query("""
            select (count(r) > 0) from ApprovalRequest r
            where r.leaderUserId = :userId or r.materialUserId = :userId or r.technicianUserId = :userId
                or r.ipqcUserId = :userId or r.foremanUserId = :userId
            """)
    boolean isApprovalStaff(@Param("userId") Long userId);

    boolean existsByUserCode(String userCode);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);
}
