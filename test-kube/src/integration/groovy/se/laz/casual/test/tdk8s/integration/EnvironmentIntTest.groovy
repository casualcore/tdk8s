/*
 * Copyright (c) 2025 - 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.integration

import io.fabric8.kubernetes.api.model.Pod
import io.fabric8.kubernetes.client.KubernetesClient
import io.fabric8.kubernetes.client.KubernetesClientBuilder
import se.laz.casual.test.tdk8s.TestKube
import se.laz.casual.test.tdk8s.exec.ExecResult
import se.laz.casual.test.tdk8s.resources.EnvironmentUpdater
import se.laz.casual.test.tdk8s.sample.NginxResources
import spock.lang.Shared
import spock.lang.Specification

import static se.laz.casual.test.tdk8s.TestKube.RESOURCE_LABEL_NAME

class EnvironmentIntTest extends Specification
{
    @Shared
    KubernetesClient client = new KubernetesClientBuilder().build()
    @Shared
    String id = EnvironmentIntTest.class.getSimpleName(  )
    @Shared
    TestKube instance
    @Shared
    String podName = NginxResources.SIMPLE_NGINX_POD_NAME
    @Shared
    Pod pod = NginxResources.SIMPLE_NGINX_POD
    @Shared
    Map<String,String> envs = [
            "KEY1":"value1",
            "key2":"value2",
            "key3":""
    ]
    @Shared String env1 = "KEY1=value1"
    @Shared String env2 = "key2=value2"
    @Shared String env3 = "key3="

    def setupSpec()
    {

        List<Pod> pods = client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  )

        assert pods.size(  ) == 0

        pod = EnvironmentUpdater.setEnvs( pod, envs )

        instance = TestKube.newBuilder()
                .label( id )
                .addPod( podName, pod )
                .build()

        instance.init(  )

    }

    def cleanupSpec()
    {
        instance.destroy(  )

        List<Pod> pods = client.pods(  ).withLabel( RESOURCE_LABEL_NAME, id ).list().getItems(  )

        assert pods.size(  ) == 0
    }

    def "Check envs on a pod."()
    {
        given:
        String[] command = ["sh", "-c", "env" ]

        when:
        ExecResult actual = instance.getController().executeCommand( podName, command )

        String output = actual.getOutput(  )

        then:
        actual.getExitCode(  ) == 0
        output.contains( env1 )
        output.contains( env2 )
        output.contains( env3 )
    }
}
