package com.bugreport.app.network;

import com.bugreport.app.model.ApiResponse;
import com.bugreport.app.model.BugReport;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/**
 * Retrofit service interface for the bug-report backend API.
 */
public interface BugReportApi {

    @POST("api/v1/bug-reports")
    Call<ApiResponse> submitBugReport(@Body BugReport report);
}
