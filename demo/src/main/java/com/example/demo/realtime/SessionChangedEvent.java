package com.example.demo.realtime;

import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.Shift;

import java.time.LocalDate;

/**
 * Phiếu của 1 line trong 1 ngày + ca vừa thay đổi (duyệt tạo mới, chốt ca, sau này: duyệt sửa).
 * Phát trong transaction; {@link SessionUpdatesPublisher} chỉ đẩy đi SAU KHI commit.
 * Chart home ai đăng nhập cũng xem → báo cho mọi màn đang mở.
 */
public record SessionChangedEvent(
        Long sessionId,
        ProductionLine lineCode,
        LocalDate productionDate,
        Shift shift
) {
}
