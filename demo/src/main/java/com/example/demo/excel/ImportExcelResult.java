package com.example.demo.excel;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ImportExcelResult<T> {

    private final List<RowHeader> headers = new ArrayList<>();
    private final List<RowData<T>> rows = new ArrayList<>();
    private int success;
    private int skipped;

    public boolean isHasErrors() {
        return !rows.isEmpty();
    }
}
