package com.example.dalyda_backend_stockmanager.services.Impl;

import com.example.dalyda_backend_stockmanager.dtos.PageDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** Converts a PageDto into a Spring Pageable, clamping out-of-range values to safe defaults. */
@Service
public class PageServiceImpl {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final int MAX_SIZE = 100; // cap to prevent accidentally loading thousands of rows

    /**
     * Builds a Pageable from the given PageDto.
     * Negative page numbers are reset to 0; sizes ≤ 0 default to 10; sizes above 100 are capped at 100.
     */
    public Pageable getPageable(PageDto pageDto) {
        int page = pageDto.getPage() != null ? pageDto.getPage() : DEFAULT_PAGE; // fall back to first page if null
        int size = pageDto.getSize() != null ? pageDto.getSize() : DEFAULT_SIZE; // fall back to 10 rows if null

        if (page < 0) page = DEFAULT_PAGE;   // negative page makes no sense — reset to first page
        if (size <= 0) size = DEFAULT_SIZE;  // zero or negative size makes no sense — reset to default
        if (size > MAX_SIZE) size = MAX_SIZE; // cap to prevent oversized queries

        return PageRequest.of(page, size);
    }
}
