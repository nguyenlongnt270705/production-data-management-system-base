package com.example.demo.repository;

import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import com.example.demo.entity.ProductionSession;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Shift;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductionSessionRepository extends JpaRepository<ProductionSession, Long>,
        JpaSpecificationExecutor<ProductionSession> {

    /** Lấy session kèm luôn các dòng giờ trong 1 query (JOIN FETCH). */
    @EntityGraph(attributePaths = "hours")
    Optional<ProductionSession> findWithHoursById(Long id);

    /** Phiếu của 1 ngày + ca (tối đa 1 / line). */
    List<ProductionSession> findAllByProductionDateAndShift(LocalDate productionDate, Shift shift);

    boolean existsByLineCodeAndProductionDateAndShift(ProductionLine lineCode, LocalDate productionDate, Shift shift);

    /** Phiếu của line trong ngày + ca (tối đa 1 nhờ unique key), kèm hours. */
    @EntityGraph(attributePaths = "hours")
    Optional<ProductionSession> findWithHoursByLineCodeAndProductionDateAndShift(
            ProductionLine lineCode, LocalDate productionDate, Shift shift);

    /**
     * Chốt ca nguyên tử: chỉ ghi khi phiên còn ACTIVE (chưa chốt) → 2 người bấm cùng lúc thì chỉ 1 người thành công.
     * Chốt xong phiên thành INACTIVE. Trả về số dòng cập nhật (0 = đã chốt / không tồn tại).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update ProductionSession s
            set s.tcConfirmedBy = :userCode, s.tcConfirmedName = :fullName,
                s.tcConfirmedEmail = :email, s.tcConfirmedDate = :confirmedAt,
                s.status = com.example.demo.enums.Status.INACTIVE
            where s.id = :id and s.status = com.example.demo.enums.Status.ACTIVE
            """)
    int confirmTc(@Param("id") Long id, @Param("userCode") String userCode, @Param("fullName") String fullName,
                  @Param("email") String email, @Param("confirmedAt") Instant confirmedAt);

    /**
     * ĐC xác nhận nguyên tử: chỉ ghi khi TC đã chốt (INACTIVE), chưa có ĐC xác nhận và người bấm
     * đúng là đốc công được gán. Trả về số dòng cập nhật (0 = không thoả điều kiện).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update ProductionSession s
            set s.dcConfirmedBy = :userCode, s.dcConfirmedName = :fullName,
                s.dcConfirmedEmail = :email, s.dcConfirmedDate = :confirmedAt
            where s.id = :id and s.status = com.example.demo.enums.Status.INACTIVE
                and s.dcConfirmedBy is null and s.foremanUserId = :foremanUserId
            """)
    int confirmDc(@Param("id") Long id, @Param("foremanUserId") Long foremanUserId,
                  @Param("userCode") String userCode, @Param("fullName") String fullName,
                  @Param("email") String email, @Param("confirmedAt") Instant confirmedAt);

    /** Tên lỗi line đã nhập, nhiều lần nhất trước (gợi ý khi gõ). Mỗi dòng: [defectKey, defectName, tổng số lần]. */
    @Query("""
            select d.defectKey, d.defectName, count(d)
            from SessionHourDefect d join d.hour h join h.session s
            where s.lineCode = :lineCode
            group by d.defectKey, d.defectName
            order by count(d) desc
            """)
    List<Object[]> findDefectNameUsage(@Param("lineCode") ProductionLine lineCode);
}
