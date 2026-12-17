/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.controller.provisioning

import io.fabric8.kubernetes.api.model.Service
import io.fabric8.kubernetes.api.model.ServiceBuilder
import spock.lang.Specification

class ServiceChangeDetectorTest extends Specification
{
    def "requiresSync detects new services, added ports, changed protocols, and missing specs or ports."()
    {
        expect:
        ServiceChangeDetector.requiresSync( existing, updated ) == expected

        where:
        existing                                | updated                                 || expected
        null                                    | svcNoSpec()                             || true
        svcNoSpec()                             | svcNoSpec()                             || false
        svcNoPorts()                            | svcNoPorts()                            || false
        svcNoSpec()                             | svcWithPorts( [80: null] )              || true
        svcNoPorts()                            | svcWithPorts( [80: "TCP"] )             || true
        svcWithPorts( [80: null] )              | svcWithPorts( [80: "TCP"] )             || false
        svcWithPorts( [80: "TCP"] )             | svcWithPorts( [80: null] )              || false
        svcWithPorts( [80: "TCP"] )             | svcWithPorts( [80: "UDP"] )             || true
        svcWithPorts( [80: "TCP"] )             | svcWithPorts( [80: "TCP", 443: "TCP"] ) || true
        svcWithPorts( [80: "TCP", 443: "TCP"] ) | svcWithPorts( [80: "TCP"] )             || false
    }

    static Service svcNoSpec()
    {
        return new ServiceBuilder().withNewMetadata().withName( "s" ).endMetadata().build()
    }

    static Service svcNoPorts()
    {
        return new ServiceBuilder().withNewMetadata().withName( "s" ).endMetadata()
                .withNewSpec().withPorts( null ).endSpec().build()
    }

    static Service svcWithPorts( Map<Integer, String> ports )
    {
        ServiceBuilder builder = new ServiceBuilder().withNewMetadata().withName( "s" ).endMetadata()
        def spec = builder.withNewSpec()
        ports.each { port, protocol ->
            spec.addNewPort().withPort( port ).withProtocol( protocol ).endPort()
        }
        return spec.endSpec().build()
    }
}
