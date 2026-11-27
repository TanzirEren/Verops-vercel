package com.verops.jxs.model;

import com.google.gson.annotations.SerializedName;

public class PaginationInfo {
    @SerializedName("count")
    private int count;
    @SerializedName("next")
    private Long next;
    @SerializedName("prev")
    private Long prev;

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
    public Long getNext() { return next; }
    public void setNext(Long next) { this.next = next; }
    public Long getPrev() { return prev; }
    public void setPrev(Long prev) { this.prev = prev; }
}
