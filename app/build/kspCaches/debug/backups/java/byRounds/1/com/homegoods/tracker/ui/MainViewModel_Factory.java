package com.homegoods.tracker.ui;

import com.homegoods.tracker.data.local.SessionManager;
import com.homegoods.tracker.data.repository.BusinessRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation"
})
public final class MainViewModel_Factory implements Factory<MainViewModel> {
  private final Provider<BusinessRepository> repositoryProvider;

  private final Provider<SessionManager> sessionManagerProvider;

  public MainViewModel_Factory(Provider<BusinessRepository> repositoryProvider,
      Provider<SessionManager> sessionManagerProvider) {
    this.repositoryProvider = repositoryProvider;
    this.sessionManagerProvider = sessionManagerProvider;
  }

  @Override
  public MainViewModel get() {
    return newInstance(repositoryProvider.get(), sessionManagerProvider.get());
  }

  public static MainViewModel_Factory create(Provider<BusinessRepository> repositoryProvider,
      Provider<SessionManager> sessionManagerProvider) {
    return new MainViewModel_Factory(repositoryProvider, sessionManagerProvider);
  }

  public static MainViewModel newInstance(BusinessRepository repository,
      SessionManager sessionManager) {
    return new MainViewModel(repository, sessionManager);
  }
}
