/*
 * Copyright (c) 2025 - 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.controller.provisioning;

import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.StatusDetails;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.dsl.ServiceResource;
import se.laz.casual.test.tdk8s.runtime.ServiceCleanupPolicy;
import se.laz.casual.test.tdk8s.TestKubeException;
import se.laz.casual.test.tdk8s.store.ResourcesStore;
import se.laz.casual.test.tdk8s.watchers.DeleteResourceWatcher;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static java.lang.System.Logger.Level.DEBUG;
import static se.laz.casual.test.tdk8s.TestKube.RESOURCE_LABEL_NAME;
import static se.laz.casual.test.tdk8s.watchers.WatcherStatusChecker.continueWatching;

/**
 * Controls the provisioning of Service resources.
 */
public final class ProvisioningServiceController implements ProvisionableAsync
{
    public static final Duration DEFAULT_SERVICE_SYNC_DELAY = Duration.ofSeconds( 2 );

    private static final System.Logger logger = System.getLogger( ProvisioningServiceController.class.getName() );

    @FunctionalInterface
    interface Sleeper
    {
        void sleep( long millis ) throws InterruptedException;
    }

    private final KubernetesClient client;
    private final ResourcesStore resourcesStore;
    private final String labelValue;
    private final ServiceCleanupPolicy serviceCleanupPolicy;
    private final Duration serviceSyncDelay;
    private final Sleeper sleeper;
    private final List<DeleteResourceWatcher<Service>> deleteWatchers = new ArrayList<>();

    public ProvisioningServiceController( KubernetesClient client, ResourcesStore resourcesStore, String labelValue, ServiceCleanupPolicy serviceCleanupPolicy, Duration serviceSyncDelay )
    {
        this( client, resourcesStore, labelValue, serviceCleanupPolicy, serviceSyncDelay, Thread::sleep );
    }

    ProvisioningServiceController( KubernetesClient client, ResourcesStore resourcesStore, String labelValue, ServiceCleanupPolicy serviceCleanupPolicy, Duration serviceSyncDelay, Sleeper sleeper )
    {
        Objects.requireNonNull( serviceCleanupPolicy, "Service cleanup policy is null." );
        Objects.requireNonNull( serviceSyncDelay, "Service sync delay is null." );
        if( serviceSyncDelay.isNegative() )
        {
            throw new IllegalArgumentException( "Service sync delay must not be negative." );
        }
        this.client = client;
        this.resourcesStore = resourcesStore;
        this.labelValue = labelValue;
        this.serviceCleanupPolicy = serviceCleanupPolicy;
        this.serviceSyncDelay = serviceSyncDelay;
        this.sleeper = sleeper;
    }

    @Override
    public void initAsync()
    {
        boolean anyNeedsSync = false;

        for( Map.Entry<String, Service> entry : resourcesStore.getServices().entrySet() )
        {
            String name = entry.getKey();
            Service s = entry.getValue();
            Service updated = s.edit().editMetadata().addToLabels( RESOURCE_LABEL_NAME, labelValue ).endMetadata().build();

            Service existing = client.services().resource( updated ).get();
            boolean serviceNeedsSync = ServiceChangeDetector.requiresSync( existing, updated );

            updated = client.services().resource( updated ).serverSideApply();
            resourcesStore.putService( name, updated );

            if( shouldRetainServices() )
            {
                RetainedServiceRegistry.register( client, updated );
            }

            anyNeedsSync = anyNeedsSync || serviceNeedsSync;
            logger.log( DEBUG, () -> "Service applied: " + name );
        }

        if( anyNeedsSync && !serviceSyncDelay.isZero() )
        {
            waitForServiceSync();
        }
    }

    @Override
    public void waitUntilReady()
    {
        //no-op
    }

    @Override
    public void destroyAsync()
    {
        if( shouldRetainServices() )
        {
            logger.log( DEBUG, "Retaining Service(s) until end of test session." );
            return;
        }

        for( Map.Entry<String, Service> entry : resourcesStore.getServices().entrySet() )
        {
            RetainedServiceRegistry.recordImmediateDeletion( client, entry.getValue() );
            deleteServiceAsync( client, entry.getKey(), entry.getValue() )
                    .ifPresent( deleteWatchers::add );
        }
    }

    @Override
    public void waitUntilDestroyed()
    {
        waitForDeletions( deleteWatchers );
        deleteWatchers.clear();
    }

    private boolean shouldRetainServices()
    {
        return serviceCleanupPolicy == ServiceCleanupPolicy.DELAYED && RetainedServiceRegistry.isSessionActive();
    }

    private void waitForServiceSync()
    {
        logger.log( DEBUG, () -> "Waiting " + serviceSyncDelay.toMillis() + "ms for new Service(s) to sync." );
        try
        {
            sleeper.sleep( serviceSyncDelay.toMillis() );
        }
        catch( InterruptedException e )
        {
            Thread.currentThread().interrupt();
            throw new TestKubeException( "Interrupted while waiting for Service sync.", e );
        }
    }

    static Optional<DeleteResourceWatcher<Service>> deleteServiceAsync( KubernetesClient client, String name, Service service )
    {
        ServiceResource<Service> serviceResource = client.services().resource( service );
        DeleteResourceWatcher<Service> watcher = new DeleteResourceWatcher<>( serviceResource );

        List<StatusDetails> deleteStatus = serviceResource.delete();
        logger.log( DEBUG, () -> "Service deleted: " + name );

        return continueWatching( deleteStatus, watcher ) ? Optional.of( watcher ) : Optional.empty();
    }

    static void waitForDeletions( List<DeleteResourceWatcher<Service>> watchers )
    {
        for( DeleteResourceWatcher<Service> watcher : watchers )
        {
            watcher.waitUntilDeleted();
        }
    }
}
