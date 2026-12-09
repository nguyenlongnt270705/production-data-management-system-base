package com.example.demo.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Chuẩn hóa tên lỗi trưởng chuyền gõ tay để gom cùng 1 lỗi khi xếp Top 5. */
public final class DefectNames {

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private DefectNames() {
    }

    /** Gộp khoảng trắng thừa; giữ nguyên dấu / hoa thường để hiển thị đúng như người nhập. */
    public static String clean(String name) {
        return name == null ? null : SPACES.matcher(name.trim()).replaceAll(" ");
    }

    /**
     * Khóa so sánh: bỏ dấu tiếng Việt, đ → d, chữ thường, gộp khoảng trắng.
     * "Lỗi PCBA", "lôĩ pcba", "LOI  PCBA" → "loi pcba".
     */
    public static String key(String name) {
        String cleaned = clean(name);
        if (cleaned == null) {
            return null;
        }
        String noMarks = MARKS.matcher(Normalizer.normalize(cleaned, Normalizer.Form.NFD)).replaceAll("");
        return noMarks.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }
}
