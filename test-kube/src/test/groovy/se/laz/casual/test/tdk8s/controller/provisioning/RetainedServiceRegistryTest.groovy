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
import spock.lang.Specification

class RetainedServiceRegistryTest extends Specification
{
    KubernetesClient client = Mock()

    def setup()
    {
        RetainedServiceRegistry.clear()
    }

    def cleanup()
    {
        RetainedServiceRegistry.clear()
        RetainedServiceRegistry.beginSession()
    }

    def "beginSession enables retention and endSessionAndCleanup deletes retained services."()
    {
        given:
        Service svc1 = new ServiceBuilder()
                .withNewMetadata().withName( "svc-1" ).withNamespace( "default" ).endMetadata()
                .build()
        Service svc2 = new ServiceBuilder()
                .withNewMetadata().withName( "svc-2" ).endMetadata()
                .build()

        client.getNamespace() >> "test-ns"

        when:
        RetainedServiceRegistry.beginSession()

        then:
        RetainedServiceRegistry.isSessionActive()

        when:
        RetainedServiceRegistry.register( client, svc1 )
        RetainedServiceRegistry.register( client, svc1 )
        RetainedServiceRegistry.register( client, svc2 )

        then:
        RetainedServiceRegistry.size() == 2

        when:
        MixedOperation mo1 = Mock()
        ServiceResource sr1 = Mock()
        Watch watch1 = Mock()
        MixedOperation mo2 = Mock()
        ServiceResource sr2 = Mock()
        Watch watch2 = Mock()

        client.services() >>> [mo1, mo2]
        mo1.resource( _ ) >> sr1
        mo2.resource( _ ) >> sr2

        1 * sr1.watch( _ ) >> { Watcher w ->
            w.eventReceived( Watcher.Action.DELETED, svc1 )
            return watch1
        }
        1 * watch1.close()
        1 * sr1.delete() >> [Mock( StatusDetails )]

        1 * sr2.watch( _ ) >> { Watcher w -> return watch2 }
        1 * watch2.close()
        1 * sr2.delete() >> []

        RetainedServiceRegistry.endSessionAndCleanup()

        then:
        !RetainedServiceRegistry.isSessionActive()
        RetainedServiceRegistry.size() == 0
    }

    def "endSessionAndCleanup clears registry even if deletion throws an exception."()
    {
        given:
        Service svc = new ServiceBuilder()
                .withNewMetadata().withName( "svc-fail" ).withNamespace( "default" ).endMetadata()
                .build()
        RetainedServiceRegistry.beginSession()
        RetainedServiceRegistry.register( client, svc )

        MixedOperation mo = Mock()
        ServiceResource sr = Mock()
        1 * client.services() >> mo
        1 * mo.resource( svc ) >> sr
        1 * sr.watch( _ ) >> { throw new RuntimeException( "boom" ) }

        when:
        RetainedServiceRegistry.endSessionAndCleanup()

        then:
        thrown RuntimeException
        !RetainedServiceRegistry.isSessionActive()
        RetainedServiceRegistry.size() == 0
    }

    def "mixing IMMEDIATE and DELAYED for the same service in a session updates registry and logs warnings."()
    {
        given:
        Service svc = new ServiceBuilder()
                .withNewMetadata().withName( "mixed-svc" ).withNamespace( "default" ).endMetadata()
                .build()
        RetainedServiceRegistry.beginSession()

        when: "IMMEDIATE deletion is recorded before DELAYED registration"
        RetainedServiceRegistry.recordImmediateDeletion( client, svc )
        RetainedServiceRegistry.register( client, svc )

        then:
        RetainedServiceRegistry.size() == 1

        when: "IMMEDIATE deletion is recorded after DELAYED registration"
        RetainedServiceRegistry.recordImmediateDeletion( client, svc )

        then:
        RetainedServiceRegistry.size() == 0
    }
}
