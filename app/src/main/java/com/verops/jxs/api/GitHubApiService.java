package com.verops.jxs.api;

import com.verops.jxs.model.GitModels;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface GitHubApiService {
    @GET("repos/{owner}/{repo}/branches")
    Call<List<GitModels.GitBranchItem>> getBranches(
            @Path("owner") String owner,
            @Path("repo") String repo,
            @Query("per_page") int perPage
    );
}
