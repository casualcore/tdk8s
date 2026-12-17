/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.controller.provisioning;

import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.client.KubernetesClient;
import se.laz.casual.test.tdk8s.watchers.DeleteResourceWatcher;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.lang.System.Logger.Level.DEBUG;
import static java.lang.System.Logger.Level.WARNING;

/**
 * Tracks Kubernetes {@link Service} resources retained across {@code TestKube} instances
 * during a JUnit Platform test session so they are deleted once when the session ends.
 */
public final class RetainedServiceRegistry
{
    private static final System.Logger logger = System.getLogger( RetainedServiceRegistry.class.getName() );

    private record RetainedService(KubernetesClient client, Service service)
    {
    }

    private static final AtomicBoolean SESSION_ACTIVE = new AtomicBoolean( false );
    private static final Map<String, RetainedService> RETAINED_SERVICES = new ConcurrentHashMap<>();
    private static final Set<String> IMMEDIATELY_DELETED_SERVICES = ConcurrentHashMap.newKeySet();

    private RetainedServiceRegistry()
    {
    }

    public static void beginSession()
    {
        SESSION_ACTIVE.set( true );
        logger.log( DEBUG, "TestKube launcher session opened; Service retention enabled." );
    }

    public static boolean isSessionActive()
    {
        return SESSION_ACTIVE.get();
    }

    static void register( KubernetesClient client, Service service )
    {
        String key = serviceKey( client, service );
        if( IMMEDIATELY_DELETED_SERVICES.contains( key ) )
        {
            logger.log( WARNING,
                        "Service ''{0}'' was previously deleted with IMMEDIATE cleanup in this session and is now " +
                                 "registered with DELAYED cleanup. Mixing cleanup policies for the same Service name in a " +
                                 "session may cause stale DNS entries.",
                        key );
        }
        RETAINED_SERVICES.put( key, new RetainedService( client, service ) );
        logger.log( DEBUG, () -> "Service retained for session: " + key );
    }

    static void recordImmediateDeletion( KubernetesClient client, Service service )
    {
        if( !isSessionActive() )
        {
            return;
        }
        String key = serviceKey( client, service );
        if( RETAINED_SERVICES.remove( key ) != null )
        {
            logger.log( WARNING,
                        "Service ''{0}'' was previously retained with DELAYED cleanup in this session and is now " +
                                 "being deleted with IMMEDIATE cleanup. Mixing cleanup policies for the same Service name in " +
                                 "a session may cause stale DNS entries.",
                        key );
        }
        IMMEDIATELY_DELETED_SERVICES.add( key );
    }

    public static void endSessionAndCleanup()
    {
        SESSION_ACTIVE.set( false );
        try
        {
            List<DeleteResourceWatcher<Service>> watchers = RETAINED_SERVICES.entrySet().stream()
                    .map( entry -> ProvisioningServiceController.deleteServiceAsync(
                                                                                     entry.getValue().client(), entry.getKey(), entry
                                                                                             .getValue().service() ) )
                    .flatMap( Optional::stream )
                    .toList();

            ProvisioningServiceController.waitForDeletions( watchers );
        }
        finally
        {
            clear();
        }
    }

    static void clear()
    {
        RETAINED_SERVICES.clear();
        IMMEDIATELY_DELETED_SERVICES.clear();
    }

    static int size()
    {
        return RETAINED_SERVICES.size();
    }

    private static String serviceKey( KubernetesClient client, Service service )
    {
        String namespace = service.getMetadata().getNamespace();
        if( namespace == null )
        {
            namespace = client.getNamespace();
        }
        return namespace + "/" + service.getMetadata().getName();
    }
}
