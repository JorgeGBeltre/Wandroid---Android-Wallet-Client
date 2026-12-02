package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Matches the backend PagedResult<T> payload inside ApiResponse<PagedResponse<T>>.
 */
public class PagedResponse<T> {
    @SerializedName("items")
    public List<T> items;

    @SerializedName("page")
    public int page;

    @SerializedName("pageSize")
    public int pageSize;

    @SerializedName("totalCount")
    public int totalCount;

    @SerializedName("totalPages")
    public int totalPages;
}

