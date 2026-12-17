/*
 * Copyright (c) 2025, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.integration

import io.fabric8.kubernetes.api.model.Pod
import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.client.KubernetesClient
import io.fabric8.kubernetes.client.KubernetesClientBuilder
import se.laz.casual.test.tdk8s.runtime.ServiceCleanupPolicy
import se.laz.casual.test.tdk8s.TestKube
import se.laz.casual.test.tdk8s.sample.NginxResources
import spock.lang.Shared
import spock.lang.Specification

import static se.laz.casual.test.tdk8s.TestKube.RESOURCE_LABEL_NAME

class InitDestroyIntTest extends Specification
{
    @Shared
    KubernetesClient client = new KubernetesClientBuilder().build()
    @Shared
    String id = InitDestroyIntTest.class.getSimpleName(  )
    @Shared
    String podName = NginxResources.SIMPLE_NGINX_POD_NAME

    def setupSpec()
    {
        assert client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0
        assert client.services(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0
    }

    def cleanupSpec()
    {
        assert client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0
    }

    def "Create TestKube with a single pod resource."()
    {
        given:
        Pod pod = NginxResources.SIMPLE_NGINX_POD

        TestKube instance = TestKube.newBuilder()
                .label( id )
                .addPod( podName, pod )
                .build()

        when:
        instance.init()

        then:
        client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 1

        when:
        instance.destroy()

        then:
        client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0
    }

    def "Create TestKube with a single pod resource async."()
    {
        given:
        Pod pod = NginxResources.SIMPLE_NGINX_POD

        TestKube instance = TestKube.newBuilder()
                .label( id )
                .addPod( podName, pod )
                .build()

        when:
        instance.getController().initAsync(  )

        then:
        client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 1

        when:
        instance.getController(  ).waitUntilReady(  )

        then:
        client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 1

        when:
        instance.getController().destroyAsync(  )

        then:
        client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 1

        when:
        instance.getController().waitUntilDestroyed(  )

        then:
        client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0
    }

    def "Create and destroy single service immediately when serviceCleanupPolicy is IMMEDIATE."()
    {
        given:
        String serviceName = NginxResources.SIMPLE_NGINX_SERVICE_NAME + "-immediate"
        Service service = NginxResources.SIMPLE_NGINX_SERVICE.edit()
                .editMetadata().withName( serviceName ).endMetadata()
                .build()

        when:
        TestKube instance = TestKube.newBuilder(  )
                .label( id )
                .serviceCleanupPolicy( ServiceCleanupPolicy.IMMEDIATE )
                .addService( serviceName, service ).build(  )
        instance.init(  )

        then:
        client.services(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 1

        when:
        instance.destroy(  )

        then:
        client.services(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0
    }

    def "Create and retain single service across TestKube instances with same ClusterIP."()
    {
        given:
        String serviceName = NginxResources.SIMPLE_NGINX_SERVICE_NAME
        Service service = NginxResources.SIMPLE_NGINX_SERVICE

        when:
        TestKube instance1 = TestKube.newBuilder(  )
                .label( id )
                .addService( serviceName, service ).build(  )
        instance1.init(  )
        String firstClusterIp = instance1.getServices().get( serviceName ).getSpec().getClusterIP()

        then:
        firstClusterIp != null
        client.services(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 1

        when:
        instance1.destroy(  )

        then:
        client.services(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 1

        when:
        TestKube instance2 = TestKube.newBuilder(  )
                .label( id )
                .addService( serviceName, service ).build(  )
        instance2.init(  )
        String secondClusterIp = instance2.getServices().get( serviceName ).getSpec().getClusterIP()

        then:
        secondClusterIp == firstClusterIp

        cleanup:
        instance2?.destroy(  )
    }
}
