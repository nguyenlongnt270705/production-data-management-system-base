package com.example.demo.enums;

/** 5 vị trí nhân sự gắn với 1 phiên sản xuất (chọn khi tạo phiếu, hiện ở khối ảnh màn chart). */
public enum StaffRole {
    LEADER("Trưởng chuyền"),
    MATERIAL("Vật tư"),
    TECHNICIAN("Kỹ thuật"),
    IPQC("IPQC"),
    FOREMAN("Đốc công");

    private final String label;

    StaffRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
