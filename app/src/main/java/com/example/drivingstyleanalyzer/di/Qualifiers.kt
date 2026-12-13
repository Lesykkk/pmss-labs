package com.example.drivingstyleanalyzer.di

import javax.inject.Qualifier

/** Lives as long as the process; used by singletons (services, repositories). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

/** Stable random id of this installation, sent with telemetry. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DeviceId
