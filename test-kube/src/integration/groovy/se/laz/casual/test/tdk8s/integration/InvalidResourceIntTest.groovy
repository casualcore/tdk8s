/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.integration

import io.fabric8.kubernetes.api.model.ConfigMap
import io.fabric8.kubernetes.api.model.ConfigMapBuilder
import io.fabric8.kubernetes.api.model.Pod
import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.api.model.apps.Deployment
import io.fabric8.kubernetes.client.KubernetesClient
import io.fabric8.kubernetes.client.KubernetesClientBuilder
import io.fabric8.kubernetes.client.KubernetesClientException
import se.laz.casual.test.tdk8s.TestKube
import se.laz.casual.test.tdk8s.sample.NginxResources
import spock.lang.Shared
import spock.lang.Specification
import spock.lang.Timeout

import static se.laz.casual.test.tdk8s.TestKube.RESOURCE_LABEL_NAME

@Timeout( 30 )
class InvalidResourceIntTest extends Specification
{
    @Shared
    KubernetesClient client = new KubernetesClientBuilder().build()
    @Shared
    String id = InvalidResourceIntTest.class.getSimpleName()

    def setupSpec()
    {
        assertNoResourcesExist()
    }

    def cleanupSpec()
    {
        assertNoResourcesExist()
    }

    private void assertNoResourcesExist()
    {
        assert client.pods().withLabel( RESOURCE_LABEL_NAME, id ).list().getItems().size() == 0
        assert client.apps().deployments().withLabel( RESOURCE_LABEL_NAME, id ).list().getItems().size() == 0
        assert client.services().withLabel( RESOURCE_LABEL_NAME, id ).list().getItems().size() == 0
        assert client.configMaps().withLabel( RESOURCE_LABEL_NAME, id ).list().getItems().size() == 0
    }

    def "Invalid pod fails init with KubernetesClientException and destroy completes in cleanup."()
    {
        given:
        Pod invalidPod = NginxResources.SIMPLE_NGINX_POD.edit()
                .editSpec().editContainer( 0 )
                .addNewEnv().withName( "" ).withValue( "value" ).endEnv()
                .endContainer().endSpec().build()

        TestKube instance = TestKube.newBuilder()
                .label( id )
                .addPod( NginxResources.SIMPLE_NGINX_POD_NAME, invalidPod )
                .build()

        when:
        instance.init()

        then:
        KubernetesClientException e = thrown()
        e.getCode() == 422

        cleanup:
        instance?.destroy()
    }

    def "Invalid deployment fails init with KubernetesClientException and destroy completes in cleanup."()
    {
        given:
        Deployment invalidDeployment = NginxResources.SIMPLE_NGINX_DEPLOYMENT.edit()
                .editSpec()
                .withReplicas( -1 )
                .endSpec().build()

        TestKube instance = TestKube.newBuilder()
                .label( id )
                .addDeployment( NginxResources.SIMPLE_NGINX_DEPLOYMENT_NAME, invalidDeployment )
                .build()

        when:
        instance.init()

        then:
        KubernetesClientException e = thrown()
        e.getCode() == 422

        cleanup:
        instance?.destroy()
    }

    def "Invalid service fails init with KubernetesClientException and destroy completes in cleanup."()
    {
        given:
        Service invalidService = NginxResources.SIMPLE_NGINX_SERVICE.edit()
                .editSpec().editPort( 0 )
                .withPort( -1 )
                .endPort().endSpec().build()

        TestKube instance = TestKube.newBuilder()
                .label( id )
                .addService( NginxResources.SIMPLE_NGINX_SERVICE_NAME, invalidService )
                .build()

        when:
        instance.init()

        then:
        KubernetesClientException e = thrown()
        e.getCode() == 422

        cleanup:
        instance?.destroy()
    }

    def "Invalid configMap fails init with KubernetesClientException and destroy completes in cleanup."()
    {
        given:
        ConfigMap invalidConfigMap = new ConfigMapBuilder()
                .withNewMetadata().withName( "invalid-cm" ).endMetadata()
                .addToData( "invalid/key", "value" )
                .build()

        TestKube instance = TestKube.newBuilder()
                .label( id )
                .addConfigMap( "invalid-cm", invalidConfigMap )
                .build()

        when:
        instance.init()

        then:
        KubernetesClientException e = thrown()
        e.getCode() == 422

        cleanup:
        instance?.destroy()
    }

    def "Partial init failure still cleans up already created resources without hanging on uncreated ones."()
    {
        given:
        ConfigMap validConfigMap = new ConfigMapBuilder()
                .withNewMetadata().withName( "valid-cm" ).endMetadata()
                .addToData( "key", "value" )
                .build()

        Pod invalidPod = NginxResources.SIMPLE_NGINX_POD.edit()
                .editSpec().editContainer( 0 )
                .addNewEnv().withName( "" ).withValue( "value" ).endEnv()
                .endContainer().endSpec().build()

        TestKube instance = TestKube.newBuilder()
                .label( id )
                .addConfigMap( "valid-cm", validConfigMap )
                .addPod( NginxResources.SIMPLE_NGINX_POD_NAME, invalidPod )
                .build()

        when:
        instance.init()

        then:
        KubernetesClientException e = thrown()
        e.getCode() == 422
        client.configMaps().withLabel( RESOURCE_LABEL_NAME, id ).list().getItems().size() == 1
        client.pods().withLabel( RESOURCE_LABEL_NAME, id ).list().getItems().size() == 0

        cleanup:
        instance?.destroy()
    }
}
