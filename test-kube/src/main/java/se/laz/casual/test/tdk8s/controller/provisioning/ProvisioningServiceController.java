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
import se.laz.casual.test.tdk8s.store.ResourcesStore;
import se.laz.casual.test.tdk8s.watchers.DeleteResourceWatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static java.lang.System.Logger.Level.DEBUG;
import static se.laz.casual.test.tdk8s.TestKube.RESOURCE_LABEL_NAME;

/**
 * Controls the provisioning of Service resources.
 */
public class ProvisioningServiceController implements ProvisionableAsync
{
    private static final System.Logger logger = System.getLogger( ProvisioningServiceController.class.getName() );

    private final KubernetesClient client;
    private final ResourcesStore resourcesStore;
    private final String labelValue;
    private final List<DeleteResourceWatcher<Service>> deleteWatchers = new ArrayList<>();

    public ProvisioningServiceController( KubernetesClient client, ResourcesStore resourcesStore, String labelValue )
    {
        this.client = client;
        this.resourcesStore = resourcesStore;
        this.labelValue = labelValue;
    }

    @Override
    public void initAsync()
    {
        for( Map.Entry<String, Service> entry : resourcesStore.getServices().entrySet() )
        {
            String name = entry.getKey();
            Service s = entry.getValue();
            Service updated = s.edit().editMetadata().addToLabels( RESOURCE_LABEL_NAME, labelValue ).endMetadata().build();
            updated = client.services().resource( updated ).serverSideApply();
            resourcesStore.putService( name, updated );
            logger.log( DEBUG, () -> "Service applied: " + name );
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
        for( Map.Entry<String, Service> entry : resourcesStore.getServices().entrySet() )
        {
            ServiceResource<Service> serviceResource = client.services().resource( entry.getValue() );
            DeleteResourceWatcher<Service> watcher = new DeleteResourceWatcher<>( serviceResource );

            List<StatusDetails> deleted = serviceResource.delete();
            if( deleted != null && !deleted.isEmpty() )
            {
                deleteWatchers.add( watcher );
                logger.log( DEBUG, () -> "Service deleted: " + entry.getKey() );
            }
            else
            {
                watcher.close();
                logger.log( DEBUG, () -> "Service not found for deletion: " + entry.getKey() );
            }
        }
    }

    @Override
    public void waitUntilDestroyed()
    {
        for( DeleteResourceWatcher<Service> watcher : deleteWatchers )
        {
            watcher.waitUntilDeleted();
        }
        deleteWatchers.clear();
    }
}
