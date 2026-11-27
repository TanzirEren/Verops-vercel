package com.verops.jxs.ui.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.verops.jxs.AppContainer;
import com.verops.jxs.VeropsApplication;
import com.verops.jxs.model.AppModels;
import com.verops.jxs.model.VercelAccount;
import com.verops.jxs.model.VercelDeployment;
import com.verops.jxs.model.VercelProject;

public class SharedSessionViewModel extends AndroidViewModel {
    private final AppContainer container;
    private final MutableLiveData<VercelAccount> activeAccount = new MutableLiveData<>();
    private final MutableLiveData<VercelProject> selectedProject = new MutableLiveData<>();
    private final MutableLiveData<VercelDeployment> selectedDeployment = new MutableLiveData<>();
    private final MutableLiveData<Boolean> demoMode = new MutableLiveData<>();
    private final MutableLiveData<Integer> sessionGeneration = new MutableLiveData<>(0);

    private AppModels.PreflightConfig pendingPreflight = new AppModels.PreflightConfig();
    private String selectedCompareDeploymentA;
    private String selectedCompareDeploymentB;

    public SharedSessionViewModel(@NonNull Application application) {
        super(application);
        this.container = ((VeropsApplication) application).getContainer();
        refreshSession();
    }

    public void refreshSession() {
        demoMode.setValue(container.settingsStorage.isDemoMode());
        activeAccount.setValue(container.accountRepository.getActiveAccount());
        Integer cur = sessionGeneration.getValue();
        sessionGeneration.setValue((cur != null ? cur : 0) + 1);
    }

    public LiveData<VercelAccount> getActiveAccount() { return activeAccount; }
    public LiveData<VercelProject> getSelectedProject() { return selectedProject; }
    public LiveData<VercelDeployment> getSelectedDeployment() { return selectedDeployment; }
    public LiveData<Boolean> getDemoMode() { return demoMode; }
    public LiveData<Integer> getSessionGeneration() { return sessionGeneration; }

    public void setSelectedProject(VercelProject project) {
        selectedProject.setValue(project);
    }

    public void setSelectedDeployment(VercelDeployment deployment) {
        selectedDeployment.setValue(deployment);
    }

    public AppModels.PreflightConfig getPendingPreflight() {
        return pendingPreflight;
    }

    public void resetPendingPreflight() {
        pendingPreflight = new AppModels.PreflightConfig();
        pendingPreflight.setTarget(container.settingsStorage.getDefaultTarget());
    }

    public String getSelectedCompareDeploymentA() { return selectedCompareDeploymentA; }
    public void setSelectedCompareDeploymentA(String id) { this.selectedCompareDeploymentA = id; }
    public String getSelectedCompareDeploymentB() { return selectedCompareDeploymentB; }
    public void setSelectedCompareDeploymentB(String id) { this.selectedCompareDeploymentB = id; }
}
