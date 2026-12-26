package com.homegoods.tracker.di;

import com.homegoods.tracker.data.repository.SyncGateway;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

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
public final class AppModule_ProvideSyncGatewayFactory implements Factory<SyncGateway> {
  @Override
  public SyncGateway get() {
    return provideSyncGateway();
  }

  public static AppModule_ProvideSyncGatewayFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static SyncGateway provideSyncGateway() {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideSyncGateway());
  }

  private static final class InstanceHolder {
    private static final AppModule_ProvideSyncGatewayFactory INSTANCE = new AppModule_ProvideSyncGatewayFactory();
  }
}
