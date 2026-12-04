package com.example.demo.repository;

import com.example.demo.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long>, JpaSpecificationExecutor<Permission> {

    Optional<Permission> findByCode(String code);

    boolean existsByCode(String code);

    @Query("select count(r) from Role r join r.permissions p where p.id = :permissionId")
    long countRolesByPermissionId(@Param("permissionId") Long permissionId);

    @Query("select count(u) from User u join u.grantedPermissions p where p.id = :permissionId")
    long countUsersGrantedByPermissionId(@Param("permissionId") Long permissionId);

    @Query("select count(u) from User u join u.revokedPermissions p where p.id = :permissionId")
    long countUsersRevokedByPermissionId(@Param("permissionId") Long permissionId);

    @Query("""
            select distinct p.code from User u join u.roles r join r.permissions p where u.id = :userId
            """)
    List<String> findCodeByUserId(@Param("userId") Long userId);

    @Query("""
            select p.code from Permission p
            """)
    List<String> findAllCodes();

    @Query("select p.code from User u join u.grantedPermissions p where u.id = :userId")
    List<String> findGrantedCodesByUserId(@Param("userId") Long userId);

    @Query("select p.code from User u join u.revokedPermissions p where u.id = :userId")
    List<String> findRevokedCodesByUserId(@Param("userId") Long userId);

    List<Permission> findByCodeIn(Collection<String> codes);

    @Query("select p.code from Role r join r.permissions p where r.id = :roleId")
    List<String> findCodesByRoleId(@Param("roleId") Long roleId);
}
