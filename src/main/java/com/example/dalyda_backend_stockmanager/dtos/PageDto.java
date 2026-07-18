package com.example.dalyda_backend_stockmanager.dtos;

import lombok.*;

/** Pagination parameters passed as query params to any paginated endpoint — page index (0-based) and page size. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PageDto {

    @Builder.Default
    private Integer page = 0;

    @Builder.Default
    private Integer size = 10;
}
