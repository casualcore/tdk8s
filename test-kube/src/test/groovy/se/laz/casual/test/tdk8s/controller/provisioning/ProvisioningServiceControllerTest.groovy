/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.controller.provisioning

import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.api.model.ServiceBuilder
import io.fabric8.kubernetes.api.model.StatusDetails
import io.fabric8.kubernetes.client.KubernetesClient
import io.fabric8.kubernetes.client.Watch
import io.fabric8.kubernetes.client.Watcher
import io.fabric8.kubernetes.client.dsl.MixedOperation
import io.fabric8.kubernetes.client.dsl.ServiceResource
import se.laz.casual.test.tdk8s.runtime.ServiceCleanupPolicy
import se.laz.casual.test.tdk8s.TestKube
import se.laz.casual.test.tdk8s.TestKubeException
import se.laz.casual.test.tdk8s.store.ResourcesStore
import spock.lang.Specification

import java.time.Duration

class ProvisioningServiceControllerTest extends Specification
{
    KubernetesClient client = Mock()
    ResourcesStore store = new ResourcesStore()
    String label = UUID.randomUUID().toString()
    ProvisioningServiceController.Sleeper sleeper = Mock()

    Service initialSvc = new ServiceBuilder()
            .withNewMetadata()
            .withName( "my-service" )
            .withNamespace( "default" )
            .endMetadata()
            .withNewSpec()
            .addNewPort().withPort( 80 ).withProtocol( "TCP" ).endPort()
            .endSpec()
            .build()

    Service expectedSvc = initialSvc.edit()
            .editMetadata()
            .addToLabels( TestKube.RESOURCE_LABEL_NAME, label )
            .endMetadata()
            .build()

    def setup()
    {
        RetainedServiceRegistry.clear()
        RetainedServiceRegistry.beginSession()
    }

    def cleanup()
    {
        RetainedServiceRegistry.clear()
        RetainedServiceRegistry.beginSession()
    }

    def "constructor rejects invalid serviceCleanupPolicy or serviceSyncDelay."()
    {
        when:
        new ProvisioningServiceController( client, store, label, policy, delay )

        then:
        thrown expected

        where:
        policy                       | delay                    || expected
        null                         | Duration.ZERO            || NullPointerException
        ServiceCleanupPolicy.DELAYED | null                     || NullPointerException
        ServiceCleanupPolicy.DELAYED | Duration.ofSeconds( -1 ) || IllegalArgumentException
    }

    def "initAsync sleeps once when creating a brand-new service with non-zero delay."()
    {
        given:
        store.putService( "svc", initialSvc )
        mockGetAndApplyService( expectedSvc, null )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ofSeconds( 2 ), sleeper )

        when:
        controller.initAsync()

        then:
        1 * sleeper.sleep( 2000L )
        RetainedServiceRegistry.size() == 1
        store.getService( "svc" ) == expectedSvc
    }

    def "initAsync with real sleeper executes brief sleep for brand-new service."()
    {
        given:
        store.putService( "svc", initialSvc )
        mockGetAndApplyService( expectedSvc, null )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.IMMEDIATE, Duration.ofMillis( 1 ) )

        when:
        controller.initAsync()

        then:
        noExceptionThrown()
        RetainedServiceRegistry.size() == 0
    }

    def "initAsync skips sleep when delay is zero."()
    {
        given:
        store.putService( "svc", initialSvc )
        mockGetAndApplyService( expectedSvc, null )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ZERO, sleeper )

        when:
        controller.initAsync()

        then:
        0 * sleeper.sleep( _ )
    }

    def "initAsync skips sleep when no services exist."()
    {
        given:
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ofSeconds( 2 ), sleeper )

        when:
        controller.initAsync()

        then:
        0 * sleeper.sleep( _ )
    }

    def "initAsync skips sleep when service already exists with same ports."()
    {
        given:
        store.putService( "svc", initialSvc )
        mockGetAndApplyService( expectedSvc, expectedSvc )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ofSeconds( 2 ), sleeper )

        when:
        controller.initAsync()

        then:
        0 * sleeper.sleep( _ )
        RetainedServiceRegistry.size() == 1
    }

    def "initAsync sleeps when existing service adds a new port."()
    {
        given:
        Service updatedWithNewPort = initialSvc.edit()
                .editSpec()
                .addNewPort().withPort( 443 ).withProtocol( "TCP" ).endPort()
                .endSpec()
                .build()
        Service expectedWithNewPort = updatedWithNewPort.edit()
                .editMetadata()
                .addToLabels( TestKube.RESOURCE_LABEL_NAME, label )
                .endMetadata()
                .build()

        store.putService( "svc", updatedWithNewPort )
        mockGetAndApplyService( expectedWithNewPort, expectedSvc )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ofSeconds( 2 ), sleeper )

        when:
        controller.initAsync()

        then:
        1 * sleeper.sleep( 2000L )
    }

    def "initAsync sleeps only once when multiple services include both new and existing."()
    {
        given:
        Service secondSvc = new ServiceBuilder()
                .withNewMetadata().withName( "second-service" ).withNamespace( "default" ).endMetadata()
                .withNewSpec()
                .addNewPort().withPort( 8080 ).endPort()
                .endSpec()
                .build()
        Service expectedSecond = secondSvc.edit()
                .editMetadata().addToLabels( TestKube.RESOURCE_LABEL_NAME, label ).endMetadata()
                .build()

        store.putService( "svc1", initialSvc )
        store.putService( "svc2", secondSvc )

        MixedOperation mo1 = Mock()
        MixedOperation mo2 = Mock()
        MixedOperation mo3 = Mock()
        MixedOperation mo4 = Mock()
        ServiceResource sr1 = Mock()
        ServiceResource sr2 = Mock()
        ServiceResource sr3 = Mock()
        ServiceResource sr4 = Mock()

        client.services() >>> [mo1, mo2, mo3, mo4]
        mo1.resource( _ ) >> sr1
        mo2.resource( _ ) >> sr2
        mo3.resource( _ ) >> sr3
        mo4.resource( _ ) >> sr4

        sr1.get() >> null
        sr2.serverSideApply() >> expectedSvc
        sr3.get() >> expectedSecond
        sr4.serverSideApply() >> expectedSecond

        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ofSeconds( 2 ), sleeper )

        when:
        controller.initAsync()

        then:
        1 * sleeper.sleep( 2000L )
        RetainedServiceRegistry.size() == 2
    }

    def "initAsync wraps InterruptedException and preserves interrupt status."()
    {
        given:
        store.putService( "svc", initialSvc )
        mockGetAndApplyService( expectedSvc, null )
        1 * sleeper.sleep( 2000L ) >> { throw new InterruptedException( "interrupted" ) }

        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ofSeconds( 2 ), sleeper )

        when:
        controller.initAsync()

        then:
        thrown TestKubeException
        Thread.currentThread().isInterrupted()

        cleanup:
        Thread.interrupted()
    }

    def "destroyAsync retains service when session is active and policy is DELAYED."()
    {
        given:
        store.putService( "svc", expectedSvc )
        RetainedServiceRegistry.register( client, expectedSvc )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ZERO, sleeper )

        when:
        controller.destroyAsync()
        controller.waitUntilDestroyed()

        then:
        0 * client.services()
        RetainedServiceRegistry.size() == 1
    }

    def "destroyAsync deletes and unregisters service when policy is IMMEDIATE."()
    {
        given:
        store.putService( "svc", expectedSvc )
        RetainedServiceRegistry.register( client, expectedSvc )
        mockDeleteService( expectedSvc )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.IMMEDIATE, Duration.ZERO, sleeper )

        when:
        controller.destroyAsync()
        controller.waitUntilDestroyed()

        then:
        RetainedServiceRegistry.size() == 0
    }

    def "destroyAsync deletes service immediately when no launcher session is active."()
    {
        given:
        RetainedServiceRegistry.endSessionAndCleanup()
        store.putService( "svc", initialSvc )
        mockGetAndApplyService( expectedSvc, null )
        ProvisioningServiceController controller = new ProvisioningServiceController(
                client, store, label, ServiceCleanupPolicy.DELAYED, Duration.ZERO, sleeper )

        when:
        controller.initAsync()

        then:
        RetainedServiceRegistry.size() == 0

        when:
        mockDeleteService( expectedSvc )
        controller.destroyAsync()
        controller.waitUntilDestroyed()

        then:
        noExceptionThrown()
    }

    void mockGetAndApplyService( Service expected, Service existingResult )
    {
        MixedOperation mo1 = Mock()
        ServiceResource sr1 = Mock()
        1 * client.services() >> mo1
        1 * mo1.resource( expected ) >> sr1
        1 * sr1.get() >> existingResult

        MixedOperation mo2 = Mock()
        ServiceResource sr2 = Mock()
        1 * client.services() >> mo2
        1 * mo2.resource( expected ) >> sr2
        1 * sr2.serverSideApply() >> expected
    }

    void mockDeleteService( Service service )
    {
        MixedOperation mo = Mock()
        ServiceResource sr = Mock()
        Watch watch = Mock()
        1 * client.services() >> mo
        1 * mo.resource( service ) >> sr
        1 * sr.watch( _ ) >> { Watcher watcher ->
            watcher.eventReceived( Watcher.Action.DELETED, service )
            return watch
        }
        1 * watch.close()
        1 * sr.delete() >> [Mock( StatusDetails )]
    }
}
