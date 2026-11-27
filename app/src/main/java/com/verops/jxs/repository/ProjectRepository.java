package com.verops.jxs.repository;

import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiErrorParser;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.model.GitModels;
import com.verops.jxs.model.InfraModels;
import com.verops.jxs.model.VercelProject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import retrofit2.Response;

public class ProjectRepository {
    private final ApiClientFactory apiFactory;
    private final AccountRepository accountRepo;
    private final SettingsStorage settingsStorage;

    public ProjectRepository(ApiClientFactory apiFactory, AccountRepository accountRepo, SettingsStorage settingsStorage) {
        this.apiFactory = apiFactory;
        this.accountRepo = accountRepo;
        this.settingsStorage = settingsStorage;
    }

    public ApiResult<List<VercelProject>> fetchProjects(String search, boolean fetchAllPages) {
        if (settingsStorage.isDemoMode()) {
            List<VercelProject> demo = DemoDataProvider.getDemoProjects();
            if (search == null || search.trim().isEmpty()) return ApiResult.success(demo);
            String q = search.trim().toLowerCase();
            List<VercelProject> filtered = new ArrayList<>();
            for (VercelProject p : demo) {
                if (p.getName().toLowerCase().contains(q)) filtered.add(p);
            }
            return ApiResult.success(filtered);
        }
        String teamId = accountRepo.getActiveTeamId();
        try {
            List<VercelProject> all = new ArrayList<>();
            Long until = null;
            int page = 0;
            do {
                String q = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
                Response<VercelProject.ProjectsResponse> res =
                        apiFactory.vercel().getProjects(teamId, 50, until, q).execute();
                if (!res.isSuccessful() || res.body() == null) {
                    return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
                }
                if (res.body().getProjects() != null) {
                    all.addAll(res.body().getProjects());
                }
                until = res.body().getPagination() != null ? res.body().getPagination().getNext() : null;
                page++;
            } while (fetchAllPages && until != null && page < 10);
            return ApiResult.success(all);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<VercelProject> fetchProjectDetail(String projectIdOrName) {
        if (settingsStorage.isDemoMode()) {
            for (VercelProject p : DemoDataProvider.getDemoProjects()) {
                if (p.getId().equals(projectIdOrName) || p.getName().equals(projectIdOrName)) {
                    return ApiResult.success(p);
                }
            }
            return ApiResult.success(DemoDataProvider.getDemoProjects().get(0));
        }
        try {
            Response<VercelProject> res = apiFactory.vercel().getProject(projectIdOrName, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<VercelProject> createProject(VercelProject.CreateProjectRequest request) {
        if (settingsStorage.isDemoMode()) {
            VercelProject p = new VercelProject();
            p.setId("prj_demo_" + System.currentTimeMillis());
            p.setName(request.getName());
            p.setFramework(request.getFramework());
            return ApiResult.success(p);
        }
        try {
            Response<VercelProject> res = apiFactory.vercel().createProject(accountRepo.getActiveTeamId(), request).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/new");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/new");
        }
    }

    public ApiResult<VercelProject> updateProject(String projectId, VercelProject.UpdateProjectRequest request) {
        if (settingsStorage.isDemoMode()) {
            return fetchProjectDetail(projectId);
        }
        try {
            Response<VercelProject> res = apiFactory.vercel().updateProject(projectId, accountRepo.getActiveTeamId(), request).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<Void> deleteProject(String projectId) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(null);
        }
        try {
            Response<Void> res = apiFactory.vercel().deleteProject(projectId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }

    public ApiResult<List<GitModels.GitRepoItem>> searchGitHubRepos(String query) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoRepos());
        }
        try {
            Response<GitModels.GitReposResponse> res = apiFactory.vercel()
                    .searchGitRepos(accountRepo.getActiveTeamId(), query != null ? query : "", "github").execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/new");
            }
            List<GitModels.GitRepoItem> repos = res.body().getRepos();
            return ApiResult.success(repos != null ? repos : Collections.emptyList());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/new");
        }
    }

    public ApiResult<List<GitModels.GitBranchItem>> fetchGitHubBranches(String owner, String repo) {
        if (settingsStorage.isDemoMode()) {
            GitModels.GitBranchItem main = new GitModels.GitBranchItem();
            main.setName("main");
            GitModels.GitBranchItem dev = new GitModels.GitBranchItem();
            dev.setName("develop");
            return ApiResult.success(java.util.Arrays.asList(main, dev));
        }
        try {
            Response<List<GitModels.GitBranchItem>> res = apiFactory.github().getBranches(owner, repo, 30).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://github.com/" + owner + "/" + repo);
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://github.com/" + owner + "/" + repo);
        }
    }

    public ApiResult<List<InfraModels.ActivityEvent>> fetchActivity(String projectId) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoActivity());
        }
        try {
            Response<InfraModels.EventsResponse> res = apiFactory.vercel()
                    .getActivityEvents(accountRepo.getActiveTeamId(), projectId, 40).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard");
            }
            List<InfraModels.ActivityEvent> evs = res.body().getEvents();
            return ApiResult.success(evs != null ? evs : Collections.emptyList());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard");
        }
    }
}
