package com.verops.jxs.repository;

import com.verops.jxs.model.DeploymentEvent;
import com.verops.jxs.model.EdgeConfigModels;
import com.verops.jxs.model.EnvVariable;
import com.verops.jxs.model.GitModels;
import com.verops.jxs.model.InfraModels;
import com.verops.jxs.model.ProjectDomain;
import com.verops.jxs.model.RuntimeLogEntry;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;
import com.verops.jxs.model.VercelTeam;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Strictly isolated Demo Mode dataset. Never returned when Demo Mode is disabled.
 */
public final class DemoDataProvider {
    private DemoDataProvider() {}

    public static VercelAccount createDemoAccount() {
        VercelAccount acc = new VercelAccount("demo_account", "TENIx Demo Workspace", "usr_demo_01",
                "tenix-demo", "ops@tenix.dev", "TENIx Demo Engineer");
        acc.setDemo(true);
        acc.setActiveTeamId("team_demo_tenix");
        acc.setActiveTeamName("TENIx Cloud");
        return acc;
    }

    public static List<VercelTeam> getDemoTeams() {
        VercelTeam t = new VercelTeam();
        t.setId("team_demo_tenix");
        t.setSlug("tenix-cloud");
        t.setName("TENIx Cloud");
        VercelTeam.Membership m = new VercelTeam.Membership();
        m.setRole("OWNER");
        t.setMembership(m);
        VercelTeam.Billing b = new VercelTeam.Billing();
        b.setPlan("pro");
        t.setBilling(b);
        return Collections.singletonList(t);
    }

    public static List<VercelProject> getDemoProjects() {
        long now = System.currentTimeMillis();
        List<VercelProject> list = new ArrayList<>();

        VercelProject p1 = new VercelProject();
        p1.setId("prj_demo_web");
        p1.setName("tenix-portal");
        p1.setFramework("nextjs");
        p1.setNodeVersion("20.x");
        p1.setBuildCommand("npm run build");
        p1.setOutputDirectory(".next");
        p1.setUpdatedAt(now - 900_000L);
        VercelProject.ProjectLink link1 = new VercelProject.ProjectLink();
        link1.setType("github");
        link1.setOrg("tenix-labs");
        link1.setRepo("tenix-portal");
        link1.setProductionBranch("main");
        p1.setLink(link1);
        VercelDeployment d1 = makeDemoDeployment("dpl_demo_1", "tenix-portal", "prj_demo_web",
                "tenix-portal.vercel.app", "READY", "production", now - 900_000L, "main", "feat: olive glass dashboard");
        p1.setLatestDeployments(Collections.singletonList(d1));
        Map<String, VercelDeployment> t1 = new HashMap<>();
        t1.put("production", d1);
        p1.setTargets(t1);
        VercelProject.CronMeta crons = new VercelProject.CronMeta();
        crons.setDefinitions(Collections.singletonList(new VercelProject.CronJobConfig("/api/cron/digest", "0 * * * *", "tenix-portal.vercel.app")));
        p1.setCrons(crons);
        list.add(p1);

        VercelProject p2 = new VercelProject();
        p2.setId("prj_demo_bot");
        p2.setName("verops-telegram-relay");
        p2.setFramework("other");
        p2.setNodeVersion("20.x");
        p2.setUpdatedAt(now - 3_600_000L);
        VercelProject.ProjectLink link2 = new VercelProject.ProjectLink();
        link2.setType("github");
        link2.setOrg("tenix-labs");
        link2.setRepo("telegram-webhook-relay");
        link2.setProductionBranch("main");
        p2.setLink(link2);
        VercelDeployment d2 = makeDemoDeployment("dpl_demo_2", "verops-telegram-relay", "prj_demo_bot",
                "verops-telegram-relay.vercel.app", "READY", "production", now - 3_600_000L, "main", "chore: verify webhook secret header");
        p2.setLatestDeployments(Collections.singletonList(d2));
        Map<String, VercelDeployment> t2 = new HashMap<>();
        t2.put("production", d2);
        p2.setTargets(t2);
        list.add(p2);

        VercelProject p3 = new VercelProject();
        p3.setId("prj_demo_api");
        p3.setName("edge-telemetry-api");
        p3.setFramework("vite");
        p3.setNodeVersion("20.x");
        p3.setUpdatedAt(now - 7_200_000L);
        VercelDeployment d3 = makeDemoDeployment("dpl_demo_3", "edge-telemetry-api", "prj_demo_api",
                "edge-telemetry-api-git-fix.vercel.app", "ERROR", "preview", now - 7_200_000L, "fix/env", "fix: missing DATABASE_URL guard");
        d3.setErrorCode("BUILD_FAILED");
        d3.setErrorMessage("Command \"npm run build\" exited with 1");
        p3.setLatestDeployments(Collections.singletonList(d3));
        list.add(p3);

        return list;
    }

    public static List<VercelDeployment> getDemoDeployments() {
        long now = System.currentTimeMillis();
        List<VercelDeployment> list = new ArrayList<>();
        list.add(makeDemoDeployment("dpl_demo_1", "tenix-portal", "prj_demo_web",
                "tenix-portal.vercel.app", "READY", "production", now - 900_000L, "main", "feat: olive glass dashboard"));
        list.add(makeDemoDeployment("dpl_demo_2", "verops-telegram-relay", "prj_demo_bot",
                "verops-telegram-relay.vercel.app", "READY", "production", now - 3_600_000L, "main", "chore: verify webhook secret header"));
        VercelDeployment err = makeDemoDeployment("dpl_demo_3", "edge-telemetry-api", "prj_demo_api",
                "edge-telemetry-api-git-fix.vercel.app", "ERROR", "preview", now - 7_200_000L, "fix/env", "fix: missing DATABASE_URL guard");
        err.setErrorCode("BUILD_FAILED");
        err.setErrorMessage("Command \"npm run build\" exited with 1");
        list.add(err);
        list.add(makeDemoDeployment("dpl_demo_4", "tenix-portal", "prj_demo_web",
                "tenix-portal-preview-88a.vercel.app", "BUILDING", "preview", now - 120_000L, "feat/mobile-ui", "wip: responsive drawer polish"));
        return list;
    }

    private static VercelDeployment makeDemoDeployment(String uid, String name, String projectId, String url,
                                                       String state, String target, long createdAt,
                                                       String branch, String commitMsg) {
        VercelDeployment d = new VercelDeployment();
        d.setUid(uid);
        d.setName(name);
        d.setProjectId(projectId);
        d.setUrl(url);
        d.setReadyState(state);
        d.setTarget(target);
        d.setCreatedAt(createdAt);
        d.setBuildingAt(createdAt + 4000L);
        if ("READY".equals(state)) d.setReadyAt(createdAt + 34000L);
        d.setRegions(Collections.singletonList("iad1"));
        d.setInspectorUrl("https://vercel.com/tenix-cloud/" + name + "/" + uid);
        Map<String, String> meta = new HashMap<>();
        meta.put("githubCommitRef", branch);
        meta.put("githubCommitMessage", commitMsg);
        meta.put("githubCommitSha", "a7f31c9e4421");
        d.setMeta(meta);
        VercelDeployment.Creator c = new VercelDeployment.Creator();
        c.setUsername("tenix-demo");
        d.setCreator(c);
        return d;
    }

    public static List<EnvVariable> getDemoEnvVars() {
        List<EnvVariable> list = new ArrayList<>();
        EnvVariable e1 = new EnvVariable();
        e1.setId("env_demo_1");
        e1.setKey("NEXT_PUBLIC_SITE_URL");
        e1.setValue("https://tenix-portal.vercel.app");
        e1.setType("plain");
        e1.setTarget(Arrays.asList("production", "preview"));
        list.add(e1);

        EnvVariable e2 = new EnvVariable();
        e2.setId("env_demo_2");
        e2.setKey("TELEGRAM_BOT_TOKEN");
        e2.setValue(null);
        e2.setType("sensitive");
        e2.setTarget(Collections.singletonList("production"));
        list.add(e2);

        EnvVariable e3 = new EnvVariable();
        e3.setId("env_demo_3");
        e3.setKey("DATABASE_URL");
        e3.setValue(null);
        e3.setType("encrypted");
        e3.setTarget(Arrays.asList("production", "preview", "development"));
        list.add(e3);
        return list;
    }

    public static List<DeploymentEvent> getDemoEvents(boolean isError) {
        long base = System.currentTimeMillis() - 60_000L;
        List<DeploymentEvent> list = new ArrayList<>();
        list.add(ev("command", base, "Running \"npm install\"..."));
        list.add(ev("stdout", base + 4000L, "added 142 packages in 3.8s"));
        list.add(ev("command", base + 5000L, "Running \"npm run build\"..."));
        if (isError) {
            list.add(ev("stderr", base + 9000L, "Error: Missing required environment variable DATABASE_URL"));
            list.add(ev("stderr", base + 9200L, "Error: Command \"npm run build\" exited with 1"));
        } else {
            list.add(ev("stdout", base + 12000L, "Compiled successfully in 7.1s"));
            list.add(ev("stdout", base + 18000L, "Build Completed in /vercel/output [22s]"));
        }
        return list;
    }

    private static DeploymentEvent ev(String type, long ts, String text) {
        DeploymentEvent e = new DeploymentEvent();
        e.setType(type);
        e.setCreated(ts);
        e.setText(text);
        return e;
    }

    public static List<RuntimeLogEntry> getDemoRuntimeLogs() {
        RuntimeLogEntry r = new RuntimeLogEntry();
        r.setId("rlog_1");
        r.setTimestampInMs(System.currentTimeMillis() - 120_000L);
        r.setLevel("info");
        r.setRequestMethod("POST");
        r.setRequestPath("/api/webhook");
        r.setResponseStatusCode(200);
        r.setMessage("Telegram update processed in 42ms");
        return Collections.singletonList(r);
    }

    public static List<ProjectDomain> getDemoDomains() {
        ProjectDomain d1 = new ProjectDomain();
        d1.setName("tenix.dev");
        d1.setApexName("tenix.dev");
        d1.setVerified(true);
        ProjectDomain d2 = new ProjectDomain();
        d2.setName("app.tenix.dev");
        d2.setApexName("tenix.dev");
        d2.setVerified(false);
        ProjectDomain.VerificationRecord vr = new ProjectDomain.VerificationRecord();
        vr.setType("TXT");
        vr.setDomain("_vercel.tenix.dev");
        vr.setValue("vc-domain-verify=app.tenix.dev,demo123");
        vr.setReason("Pending DNS TXT verification");
        d2.setVerification(Collections.singletonList(vr));
        return Arrays.asList(d1, d2);
    }

    public static List<GitModels.GitRepoItem> getDemoRepos() {
        GitModels.GitRepoItem r = new GitModels.GitRepoItem();
        r.setId(991001L);
        r.setName("tenix-portal");
        r.setSlug("tenix-labs/tenix-portal");
        r.setDefaultBranch("main");
        r.setPrivate(true);
        return Collections.singletonList(r);
    }

    public static List<EdgeConfigModels.EdgeConfigStore> getDemoEdgeConfigs() {
        EdgeConfigModels.EdgeConfigStore s = new EdgeConfigModels.EdgeConfigStore();
        s.setId("ecfg_demo_1");
        s.setSlug("feature-flags");
        s.setItemCount(2);
        s.setUpdatedAt(System.currentTimeMillis() - 3600_000L);
        return Collections.singletonList(s);
    }

    public static List<InfraModels.WebhookItem> getDemoWebhooks() {
        InfraModels.WebhookItem w = new InfraModels.WebhookItem();
        w.setId("wh_demo_1");
        w.setUrl("https://hooks.tenix.dev/vercel");
        w.setEvents(Arrays.asList("deployment.succeeded", "deployment.error"));
        w.setCreatedAt(System.currentTimeMillis() - 86_400_000L);
        return Collections.singletonList(w);
    }

    public static List<InfraModels.ActivityEvent> getDemoActivity() {
        InfraModels.ActivityEvent a = new InfraModels.ActivityEvent();
        a.setId("evt_demo_1");
        a.setType("deployment-ready");
        a.setText("Deployed tenix-portal to production (tenix-portal.vercel.app)");
        a.setCreatedAt(System.currentTimeMillis() - 900_000L);
        return Collections.singletonList(a);
    }
}
