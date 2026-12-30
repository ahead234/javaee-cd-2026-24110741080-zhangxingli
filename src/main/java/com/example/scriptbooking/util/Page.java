package com.example.scriptbooking.util;

import java.util.Collections;
import java.util.List;

public class Page<T> {
    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final long total;

    public Page(List<T> items, int page, int pageSize, long total) {
        int size = pageSize <= 0 ? 1 : pageSize;
        long safeTotal = Math.max(0L, total);
        this.items = items == null ? Collections.emptyList() : items;
        this.pageSize = size;
        this.total = safeTotal;
        // 页码越界（如手工输入 page=99）时收敛到最后一页，避免出现“第 99 / 2 页”却列表为空
        this.page = clampPage(page, size, safeTotal);
    }

    /** 计算有效页码：始终落在 [1, 总页数] 内；总数为 0 时固定为第 1 页。 */
    public static int clampPage(int requestedPage, int pageSize, long total) {
        int size = pageSize <= 0 ? 1 : pageSize;
        long safeTotal = Math.max(0L, total);
        int totalPages = safeTotal == 0 ? 1 : (int) Math.ceil(safeTotal / (double) size);
        return Math.max(1, Math.min(requestedPage, totalPages));
    }

    public List<T> getItems() { return items; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
    public long getTotal() { return total; }
    public int getTotalPages() { return total == 0 ? 1 : (int) Math.ceil(total / (double) pageSize); }
    public boolean isHasPrevious() { return page > 1; }
    public boolean isHasNext() { return page < getTotalPages(); }
}
