package com.verops.jxs.api;

public class ApiResult<T> {
    private final boolean success;
    private final T data;
    private final String errorMessage;
    private final String errorCode;
    private final int httpStatus;
    private final boolean permissionOrPlanRestricted;
    private final String dashboardFallbackUrl;

    private ApiResult(boolean success, T data, String errorMessage, String errorCode,
                      int httpStatus, boolean permissionOrPlanRestricted, String dashboardFallbackUrl) {
        this.success = success;
        this.data = data;
        this.errorMessage = errorMessage;
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
        this.permissionOrPlanRestricted = permissionOrPlanRestricted;
        this.dashboardFallbackUrl = dashboardFallbackUrl;
    }

    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<>(true, data, null, null, 200, false, null);
    }

    public static <T> ApiResult<T> error(String errorMessage, String errorCode, int httpStatus,
                                         boolean permissionOrPlanRestricted, String dashboardFallbackUrl) {
        return new ApiResult<>(false, null, errorMessage, errorCode, httpStatus,
                permissionOrPlanRestricted, dashboardFallbackUrl);
    }

    public static <T> ApiResult<T> error(String errorMessage) {
        return new ApiResult<>(false, null, errorMessage, "CLIENT_ERROR", 0, false, null);
    }

    public boolean isSuccess() { return success; }
    public T getData() { return data; }
    public String getErrorMessage() { return errorMessage; }
    public String getErrorCode() { return errorCode; }
    public int getHttpStatus() { return httpStatus; }
    public boolean isPermissionOrPlanRestricted() { return permissionOrPlanRestricted; }
    public String getDashboardFallbackUrl() { return dashboardFallbackUrl; }
}
