/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.controller.provisioning;

import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServicePort;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Determines whether applying a {@link Service} introduces a new ClusterIP or new
 * {@code (port, protocol)} rules that require {@code kube-proxy} to sync.
 */
final class ServiceChangeDetector
{
    private ServiceChangeDetector()
    {
    }

    static boolean requiresSync( Service existing, Service updated )
    {
        if( existing == null )
        {
            return true;
        }
        List<ServicePort> updatedPorts = getPorts( updated );
        if( updatedPorts.isEmpty() )
        {
            return false;
        }
        Set<String> existingPorts = getPorts( existing ).stream()
                .map( ServiceChangeDetector::portKey )
                .collect( Collectors.toSet() );
        return updatedPorts.stream()
                .map( ServiceChangeDetector::portKey )
                .anyMatch( key -> !existingPorts.contains( key ) );
    }

    private static List<ServicePort> getPorts( Service service )
    {
        if( service.getSpec() == null || service.getSpec().getPorts() == null )
        {
            return List.of();
        }
        return service.getSpec().getPorts();
    }

    private static String portKey( ServicePort port )
    {
        String protocol = port.getProtocol() != null ? port.getProtocol() : "TCP";
        return port.getPort() + "/" + protocol;
    }
}
