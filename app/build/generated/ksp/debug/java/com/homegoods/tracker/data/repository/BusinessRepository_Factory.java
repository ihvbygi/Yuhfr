package com.homegoods.tracker.data.repository;

import com.homegoods.tracker.data.local.AppDatabase;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class BusinessRepository_Factory implements Factory<BusinessRepository> {
  private final Provider<AppDatabase> dbProvider;

  private final Provider<SyncGateway> syncGatewayProvider;

  public BusinessRepository_Factory(Provider<AppDatabase> dbProvider,
      Provider<SyncGateway> syncGatewayProvider) {
    this.dbProvider = dbProvider;
    this.syncGatewayProvider = syncGatewayProvider;
  }

  @Override
  public BusinessRepository get() {
    return newInstance(dbProvider.get(), syncGatewayProvider.get());
  }

  public static BusinessRepository_Factory create(Provider<AppDatabase> dbProvider,
      Provider<SyncGateway> syncGatewayProvider) {
    return new BusinessRepository_Factory(dbProvider, syncGatewayProvider);
  }

  public static BusinessRepository newInstance(AppDatabase db, SyncGateway syncGateway) {
    return new BusinessRepository(db, syncGateway);
  }
}
