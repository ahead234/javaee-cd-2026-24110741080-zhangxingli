package com.example.scriptbooking.util;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 分页边界：页码越界必须收敛到最后一页，而不是返回空列表却显示越界页码。
 */
class PageTest {

    @Test
    void clampsOutOfRangePageToLastPage() {
        assertEquals(2, Page.clampPage(99, 10, 12));
        Page<String> page = new Page<>(Arrays.asList("R09", "R12"), 99, 10, 12);
        assertEquals(2, page.getPage());
        assertEquals(2, page.getTotalPages());
        assertTrue(page.isHasPrevious());
        assertFalse(page.isHasNext());
    }

    @Test
    void normalizesZeroAndNegativePage() {
        assertEquals(1, Page.clampPage(0, 10, 12));
        assertEquals(1, Page.clampPage(-3, 10, 12));
        assertEquals(1, new Page<String>(Collections.<String>emptyList(), 0, 10, 12).getPage());
    }

    @Test
    void emptyResultStaysOnFirstPage() {
        assertEquals(1, Page.clampPage(5, 10, 0));
        Page<String> page = new Page<>(null, 5, 10, 0);
        assertEquals(1, page.getPage());
        assertEquals(1, page.getTotalPages());
        assertTrue(page.getItems().isEmpty());
        assertFalse(page.isHasPrevious());
        assertFalse(page.isHasNext());
    }

    @Test
    void invalidPageSizeFallsBackToOne() {
        Page<String> page = new Page<>(Arrays.asList("A", "B"), 2, 0, 10);
        assertEquals(1, page.getPageSize());
        assertEquals(10, page.getTotalPages());
        assertEquals(2, page.getPage());
    }
}
