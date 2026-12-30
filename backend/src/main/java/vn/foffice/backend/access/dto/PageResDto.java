package vn.foffice.backend.access.dto;

import java.util.List;

import static vn.foffice.backend.access.Errors.check;

public record PageResDto<T>(List<T> items, int page, int size, long total) {
    public static long offset(int page, int size) {
        check(page >= 0 && size >= 1 && size <= 100, 400, "INVALID_INPUT");
        return (long) page * size;
    }
}
