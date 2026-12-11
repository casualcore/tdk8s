/*
 * Copyright (c) 2025 - 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.integration

import io.fabric8.kubernetes.api.model.ConfigMap
import io.fabric8.kubernetes.api.model.Pod
import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.api.model.apps.Deployment
import io.fabric8.kubernetes.client.KubernetesClient
import io.fabric8.kubernetes.client.KubernetesClientBuilder
import io.fabric8.kubernetes.client.KubernetesClientException
import se.laz.casual.test.tdk8s.TestKube
import se.laz.casual.test.tdk8s.resources.ConfigMapFactory
import se.laz.casual.test.tdk8s.sample.NginxResources
import spock.lang.Shared
import spock.lang.Specification

import java.nio.file.Path
import java.nio.file.Paths

import static se.laz.casual.test.tdk8s.TestKube.RESOURCE_LABEL_NAME

class InvalidResourcesIntTest extends Specification
{
    @Shared
    KubernetesClient client = new KubernetesClientBuilder().build()
    @Shared
    String id = InvalidResourcesIntTest.class.getSimpleName(  )

    def setupSpec()
    {
        assertNoResourcesPresent()
    }

    def cleanupSpec()
    {
        assertNoResourcesPresent()
    }

    void assertNoResourcesPresent()
    {
        assert client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0
        assert client.apps(  ).deployments(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size() == 0
        assert client.services(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size() == 0
        assert client.configMaps(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size() == 0
    }

    def "invalid pod definition, throws KubernetesClientException, destroy completes in cleanup."()
    {
        Pod pod = NginxResources.SIMPLE_NGINX_POD
        pod = pod.edit(  ).editSpec(  ).editContainer( 0 )
                .addNewEnv(  ).withName( null ).withValue( "my val" ).endEnv(  )
                .endContainer(  ).endSpec(  ).build(  )

        TestKube instance = TestKube.newBuilder(  ).label( id )
            .addPod( "bad", pod )
            .build(  )

        when:
        instance.init(  )

        then:
        def e = thrown( KubernetesClientException )
        e.getCode(  ) == 422
        e.getMessage(  ).contains( 'Pod "nginx-test" is invalid' )

        cleanup:
        instance.destroy(  )
    }

    def "invalid deployment definition, throws KubernetesClientException, destroy completes in cleanup."()
    {
        given:
        Deployment dep = NginxResources.SIMPLE_NGINX_DEPLOYMENT
        dep = dep.edit(  ).editSpec(  ).editTemplate(  ).editSpec(  ).editContainer( 0 )
                .addNewEnv(  ).withName( null ).withValue( "my val" ).endEnv(  )
                .endContainer(  ).endSpec(  ).endTemplate(  ).endSpec(  ).build(  )

        TestKube instance = TestKube.newBuilder(  ).label( id )
                .addDeployment( "bad", dep )
                .build(  )

        when:
        instance.init(  )

        then:
        def e = thrown( KubernetesClientException )
        e.getCode(  ) == 422
        e.getMessage(  ).contains( 'Deployment.apps "nginx-deployment" is invalid' )

        cleanup:
        instance.destroy(  )
    }

    def "invalid service definition, throws KubernetesClientException, destroy completes in cleanup."()
    {
        given:
        Service service = NginxResources.SIMPLE_NGINX_SERVICE
        service = service.edit(  ).editSpec()
                .editFirstPort(  ).withPort( 100000 ).endPort(  )
                .endSpec( ).build(  )

        TestKube instance = TestKube.newBuilder(  ).label( id )
                .addService( "bad", service )
                .build(  )

        when:
        instance.init(  )

        then:
        def e = thrown( KubernetesClientException )
        e.getCode(  ) == 422
        e.getMessage(  ).contains( 'Service "nginx-service" is invalid' )

        cleanup:
        instance.destroy(  )
    }

    def "invalid configmap definition, throws KubernetesClientException, destroy completes in cleanup."()
    {
        given:
        Path configFile = Paths.get("./src/integration/resources/configFile.txt")
        ConfigMap configMap = ConfigMapFactory.fromFile( "map", configFile )
        configMap = configMap.edit(  )
                .addToData( "#key","value" )
                .build(  )

        TestKube instance = TestKube.newBuilder(  ).label( id )
                .addConfigMap( "bad", configMap )
                .build(  )

        when:
        instance.init(  )

        then:
        def e = thrown( KubernetesClientException )
        e.getCode(  ) == 422
        e.getMessage(  ).contains( 'ConfigMap "map" is invalid' )

        cleanup:
        instance.destroy(  )
    }

    def "multiple resources, one invalid causes init failure, cleanup still works."()
    {
        given:
        Path configFile = Paths.get("./src/integration/resources/configFile.txt")
        ConfigMap configMap = ConfigMapFactory.fromFile( "map", configFile )
        Pod pod = NginxResources.SIMPLE_NGINX_POD
        pod = pod.edit(  ).editSpec(  ).editContainer( 0 )
                .addNewEnv(  ).withName( null ).withValue( "my val" ).endEnv(  )
                .endContainer(  ).endSpec(  ).build(  )

        TestKube instance = TestKube.newBuilder(  ).label( id )
                .addConfigMap( "good", configMap )
                .addPod( "bad", pod )
                .build(  )

        when:
        instance.init()

        then:
        def e = thrown( KubernetesClientException )
        e.getCode(  ) == 422
        e.getMessage(  ).contains( 'Pod "nginx-test" is invalid' )
        assert client.configMaps(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size() == 1
        assert client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  ).size(  ) == 0

        cleanup:
        instance.destroy(  )
    }
}
