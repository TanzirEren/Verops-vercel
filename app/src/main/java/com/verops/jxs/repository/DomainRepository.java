package com.verops.jxs.repository;

import com.verops.jxs.api.ApiClientFactory;
import com.verops.jxs.api.ApiErrorParser;
import com.verops.jxs.api.ApiResult;
import com.verops.jxs.data.SettingsStorage;
import com.verops.jxs.model.ProjectDomain;
import java.util.Collections;
import java.util.List;
import retrofit2.Response;

public class DomainRepository {
    private final ApiClientFactory apiFactory;
    private final AccountRepository accountRepo;
    private final SettingsStorage settingsStorage;

    public DomainRepository(ApiClientFactory apiFactory, AccountRepository accountRepo, SettingsStorage settingsStorage) {
        this.apiFactory = apiFactory;
        this.accountRepo = accountRepo;
        this.settingsStorage = settingsStorage;
    }

    public ApiResult<List<ProjectDomain>> fetchProjectDomains(String projectIdOrName) {
        if (settingsStorage.isDemoMode()) {
            return ApiResult.success(DemoDataProvider.getDemoDomains());
        }
        try {
            Response<ProjectDomain.DomainsResponse> res = apiFactory.vercel()
                    .getProjectDomains(projectIdOrName, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            List<ProjectDomain> domains = res.body().getDomains();
            return ApiResult.success(domains != null ? domains : Collections.emptyList());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }

    public ApiResult<ProjectDomain> addDomain(String projectIdOrName, String domainName, String gitBranch, String redirect) {
        if (settingsStorage.isDemoMode()) {
            ProjectDomain d = new ProjectDomain();
            d.setName(domainName);
            d.setVerified(false);
            return ApiResult.success(d);
        }
        try {
            Response<ProjectDomain> res = apiFactory.vercel()
                    .addProjectDomain(projectIdOrName, accountRepo.getActiveTeamId(),
                            new ProjectDomain.AddDomainRequest(domainName, gitBranch, redirect)).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }

    public ApiResult<ProjectDomain> verifyDomain(String projectIdOrName, String domainName) {
        if (settingsStorage.isDemoMode()) {
            ProjectDomain d = new ProjectDomain();
            d.setName(domainName);
            d.setVerified(true);
            return ApiResult.success(d);
        }
        try {
            Response<ProjectDomain> res = apiFactory.vercel()
                    .verifyProjectDomain(projectIdOrName, domainName, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }

    public ApiResult<Void> removeDomain(String projectIdOrName, String domainName) {
        if (settingsStorage.isDemoMode()) return ApiResult.success(null);
        try {
            Response<Void> res = apiFactory.vercel()
                    .removeProjectDomain(projectIdOrName, domainName, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }

    public ApiResult<ProjectDomain.DomainConfig> fetchDomainConfig(String domainName) {
        if (settingsStorage.isDemoMode()) {
            ProjectDomain.DomainConfig cfg = new ProjectDomain.DomainConfig();
            cfg.setConfiguredBy("CNAME");
            cfg.setMisconfigured(false);
            return ApiResult.success(cfg);
        }
        try {
            Response<ProjectDomain.DomainConfig> res = apiFactory.vercel()
                    .getDomainConfig(domainName, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }

    public ApiResult<List<ProjectDomain.DnsRecord>> fetchDnsRecords(String domainName) {
        if (settingsStorage.isDemoMode()) {
            ProjectDomain.DnsRecord r1 = new ProjectDomain.DnsRecord();
            r1.setId("rec_1");
            r1.setName("@");
            r1.setType("A");
            r1.setValue("76.76.21.21");
            r1.setTtl(60);
            ProjectDomain.DnsRecord r2 = new ProjectDomain.DnsRecord();
            r2.setId("rec_2");
            r2.setName("www");
            r2.setType("CNAME");
            r2.setValue("cname.vercel-dns.com");
            r2.setTtl(60);
            return ApiResult.success(java.util.Arrays.asList(r1, r2));
        }
        try {
            Response<ProjectDomain.DnsRecordsResponse> res = apiFactory.vercel()
                    .getDnsRecords(domainName, accountRepo.getActiveTeamId(), 50).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            List<ProjectDomain.DnsRecord> records = res.body().getRecords();
            return ApiResult.success(records != null ? records : Collections.emptyList());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }

    public ApiResult<ProjectDomain.DnsRecord> createDnsRecord(String domainName, String name, String type,
                                                              String value, Integer ttl, Integer mxPriority) {
        if (settingsStorage.isDemoMode()) {
            ProjectDomain.DnsRecord r = new ProjectDomain.DnsRecord();
            r.setId("rec_" + System.currentTimeMillis());
            r.setName(name);
            r.setType(type);
            r.setValue(value);
            r.setTtl(ttl);
            return ApiResult.success(r);
        }
        try {
            Response<ProjectDomain.DnsRecord> res = apiFactory.vercel()
                    .createDnsRecord(domainName, accountRepo.getActiveTeamId(),
                            new ProjectDomain.CreateDnsRecordRequest(name, type, value, ttl, mxPriority)).execute();
            if (!res.isSuccessful() || res.body() == null) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            return ApiResult.success(res.body());
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }

    public ApiResult<Void> deleteDnsRecord(String domainName, String recordId) {
        if (settingsStorage.isDemoMode()) return ApiResult.success(null);
        try {
            Response<Void> res = apiFactory.vercel()
                    .deleteDnsRecord(domainName, recordId, accountRepo.getActiveTeamId()).execute();
            if (!res.isSuccessful()) {
                return ApiErrorParser.fromResponse(res, "https://vercel.com/dashboard/domains");
            }
            return ApiResult.success(null);
        } catch (Exception e) {
            return ApiErrorParser.fromThrowable(e, "https://vercel.com/dashboard/domains");
        }
    }
}
