/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.resources

import io.fabric8.kubernetes.api.model.Pod
import io.fabric8.kubernetes.api.model.apps.Deployment
import se.laz.casual.test.tdk8s.sample.NginxResources
import se.laz.casual.test.tdk8s.store.ResourceNotFoundException
import spock.lang.Shared
import spock.lang.Specification

class EnvironmentUpdaterTest extends Specification
{
    @Shared String name1 = "ENV_1"
    @Shared String name2 = "ENV_2"
    @Shared String value1 = "VALUE_1"
    @Shared String value2 = "VALUE_2"

    @Shared Map<String,String> envs = [(name1):(value1), (name2):(value2)]

    @Shared String containerName = NginxResources.NGINX_CONTAINER_NAME
    
    @Shared
    Pod pod1 = NginxResources.SIMPLE_NGINX_POD.edit().editSpec(  )
            .addNewContainer(  ).withName( "other" ).endContainer(  ).endSpec(  ).build(  )
    @Shared
    Pod pod2 = pod1.edit().editSpec().editContainer( 0 )
            .addNewEnv().withName( name1 ).withValue( value1 ).endEnv()
            .endContainer().endSpec().build()
    @Shared
    Pod pod3 = pod1.edit().editSpec().editContainer( 0 )
            .addNewEnv().withName( name1 ).withValue( value2 ).endEnv()
            .endContainer().endSpec().build()
    @Shared
    Pod pod4 = pod2.edit().editSpec().editContainer( 0 )
            .addNewEnv().withName( name2 ).withValue( value2 ).endEnv()
            .endContainer().endSpec().build()

    @Shared
    Deployment dep1 = NginxResources.SIMPLE_NGINX_DEPLOYMENT.edit(  ).editSpec(  ).editTemplate(  ).editSpec(  )
            .addNewContainer(  ).withName( "other" ).endContainer(  ).endSpec(  ).endTemplate(  ).endSpec(  ).build(  )
    @Shared
    Deployment dep2 = dep1.edit(  ).editSpec(  ).editTemplate(  ).editSpec(  ).editContainer( 0 )
            .addNewEnv(  ).withName( name1 ).withValue( value1 ).endEnv(  )
            .endContainer(  ).endSpec(  ).endTemplate(  ).endSpec(  ).build(  )
    @Shared
    Deployment dep3 = dep1.edit(  ).editSpec(  ).editTemplate(  ).editSpec(  ).editContainer( 0 )
            .addNewEnv(  ).withName( name1 ).withValue( value2 ).endEnv(  )
            .endContainer(  ).endSpec(  ).endTemplate(  ).endSpec(  ).build(  )
    @Shared
    Deployment dep4 = dep2.edit(  ).editSpec(  ).editTemplate(  ).editSpec(  ).editContainer( 0 )
            .addNewEnv(  ).withName( name2 ).withValue( value2 ).endEnv(  )
            .endContainer(  ).endSpec(  ).endTemplate(  ).endSpec(  ).build(  )

    def "Add environment variable to pod, not previously defined."()
    {
        when:
        Pod actual = EnvironmentUpdater.setEnv( pod1, name1, value1 )

        then:
        actual == pod2
    }

    def "Add environment variable to pod, previously defined."()
    {
        when:
        Pod actual = EnvironmentUpdater.setEnv( pod2, name1, value2 )

        then:
        actual == pod3
    }

    def "Add environment variable to deployment, not previously defined."()
    {
        when:
        Deployment actual = EnvironmentUpdater.setEnv( dep1, name1, value1 )

        then:
        actual == dep2
    }

    def "Add environment variable to deployment, previously defined."()
    {
        when:
        Deployment actual = EnvironmentUpdater.setEnv( dep2, name1, value2 )

        then:
        actual == dep3
    }

    def "Add environment variable to named container in pod."()
    {
        when:
        Pod actual = EnvironmentUpdater.setEnv( pod1, name1, value1, containerName )

        then:
        actual == pod2
    }

    def "Add environment variable to named container in deployment"()
    {
        when:
        Deployment actual = EnvironmentUpdater.setEnv( dep1, name1, value1, containerName )

        then:
        actual == dep2
    }

    def "Remove environment variable from pod, not present."()
    {
        when:
        Pod actual = EnvironmentUpdater.removeEnv( pod1, name1 )

        then:
        actual == pod1

        when:
        actual = EnvironmentUpdater.removeEnv( pod2, "other" )

        then:
        actual == pod2
    }

    def "Remove environment variable from pod, was present."()
    {
        when:
        Pod actual = EnvironmentUpdater.removeEnv( pod2, name1 )
        
        then:
        actual == pod1
    }

    def "Remove environment variable from deployment, not present."()
    {
        when:
        Deployment actual = EnvironmentUpdater.removeEnv( dep1, name1 )
        
        then:
        actual == dep1
        
        when:
        actual = EnvironmentUpdater.removeEnv( dep2, "other" )

        then:
        actual == dep2
    }

    def "Remove environment variable from deployment, was present."()
    {
        when:
        Deployment actual = EnvironmentUpdater.removeEnv( dep2, name1 )
        
        then:
        actual == dep1
    }

    def "Remove environment variable from named container in a pod"()
    {
        when:
        Pod actual = EnvironmentUpdater.removeEnv( pod2, name1, containerName )
        
        then:
        actual == pod1
    }

    def "Remove environment variable from a named container in a deployment"()
    {
        when:
        Deployment actual = EnvironmentUpdater.removeEnv( dep2, name1, containerName )
        
        then:
        actual == dep1
    }

    def "Add environment variable to pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnv( pod as Pod, name, value )

        then:
        thrown NullPointerException

        where:
        pod  | name  | value
        null | name1 | value1
        pod1 | null  | value1
        pod1 | name1 | null
    }

    def "Add environment variable to named container in pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnv( pod as Pod, name, value, container )

        then:
        thrown NullPointerException

        where:
        pod  | name  | value  | container
        null | name1 | value1 | containerName
        pod1 | null  | value1 | containerName
        pod1 | name1 | null   | containerName
        pod1 | name1 | value1 | null
    }

    def "Add environment variable to deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnv( dep as Deployment, name, value )

        then:
        thrown NullPointerException

        where:
        dep  | name  | value
        null | name1 | value1
        dep1 | null  | value1
        dep1 | name1 | null
    }

    def "Add environment variable to named container in deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnv( dep as Deployment, name, value, container )

        then:
        thrown NullPointerException

        where:
        dep  | name  | value  | container
        null | name1 | value1 | containerName
        dep1 | null  | value1 | containerName
        dep1 | name1 | null   | containerName
        dep1 | name1 | value1 | null
    }

    def "Remove environment variable from pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.removeEnv( pod as Pod, name )

        then:
        thrown NullPointerException

        where:
        pod  | name
        null | name1
        pod1 | null
    }

    def "Remove environment variable from named container in pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.removeEnv( pod as Pod, name, container )

        then:
        thrown NullPointerException

        where:
        pod  | name  | container
        null | name1 | containerName
        pod1 | null  | containerName
        pod1 | name1 | null
    }

    def "Remove environment variable from deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.removeEnv( dep as Deployment, name )

        then:
        thrown NullPointerException

        where:
        dep  | name
        null | name1
        dep1 | null
    }

    def "Remove environment variable from named container in deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.removeEnv( dep as Deployment, name, container )

        then:
        thrown NullPointerException

        where:
        dep  | name  | container
        null | name1 | containerName
        dep1 | null  | containerName
        dep1 | name1 | null
    }

    def "Add environment variable to pod, with invalid container name, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.setEnv( pod1, name1, value1, "invalid" )
        
        then:
        thrown ResourceNotFoundException
    }

    def "Add environment variable to deployment, with invalid container name, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.setEnv( dep1, name1, value1, "invalid" )

        then:
        thrown ResourceNotFoundException
    }

    def "Remove environment variable from pod, with invalid container name, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.removeEnv( pod1, name1, "invalid" )
        
        then:
        thrown ResourceNotFoundException
    }

    def "Remove environment variable from deployment, with invalid container name, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.removeEnv( dep1, name1, "invalid" )

        then:
        thrown ResourceNotFoundException
    }

    def "Add multiple environment variables to a pod."()
    {
        when:
        Pod actual = EnvironmentUpdater.setEnvs( pod1, envs )
        
        then:
        actual == pod4
        
        when:
        actual = EnvironmentUpdater.setEnvs( pod3, envs )
        
        then:
        actual == pod4
    }

    def "Add multiple environment variables in a deployment."()
    {
        when:
        Deployment actual = EnvironmentUpdater.setEnvs( dep1, envs )
        
        then:
        actual == dep4
        
        when:
        actual = EnvironmentUpdater.setEnvs( dep3, envs )
        
        then:
        actual == dep4
    }

    def "Add multiple environment variables to a named container in a pod."()
    {
        when:
        Pod actual = EnvironmentUpdater.setEnvs( pod1, envs, containerName )
        
        then:
        actual == pod4
    }

    def "Add multiple environment variables to a named container in a deployment."()
    {
        when:
        Deployment actual = EnvironmentUpdater.setEnvs( dep1, envs, containerName )
        
        then:
        actual == dep4
    }

    def "Add multiple environment variables to pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnvs( pod as Pod, map )

        then:
        thrown NullPointerException

        where:
        pod  | map
        null | envs
        pod1 | null
    }

    def "Add multiple environment variables to named container in pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnvs( pod as Pod, map, container )

        then:
        thrown NullPointerException

        where:
        pod  | map  | container
        null | envs | containerName
        pod1 | null | containerName
        pod1 | envs | null
    }

    def "Add multiple environment variables to deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnvs( dep as Deployment, map )

        then:
        thrown NullPointerException

        where:
        dep  | map
        null | envs
        dep1 | null
    }

    def "Add multiple environment variables to named container in deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.setEnvs( dep as Deployment, map, container )

        then:
        thrown NullPointerException

        where:
        dep  | map  | container
        null | envs | containerName
        dep1 | null | containerName
        dep1 | envs | null
    }

    def "Add multiple environment variables but map contains nulls, throws IllegalArgumentException."()
    {
        when:
        EnvironmentUpdater.setEnvs( pod1, map )

        then:
        thrown IllegalArgumentException

        where:
        map << [
                [( null ): "value", "key2": "value"],
                ["key1": ( null ), "key2": "value"],
                [( null ): ( null ), "key2": "value"]
        ]
    }

    def "Add multiple environment variables to pod, with invalid container, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.setEnvs( pod1, envs, "invalid" )
        
        then:
        thrown ResourceNotFoundException
    }

    def "Add multiple environment variables to deployment, with invalid container, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.setEnvs( dep1, envs, "invalid" )

        then:
        thrown ResourceNotFoundException
    }

    def "Clear environment variables from pod."()
    {
        when:
        Pod actual = EnvironmentUpdater.clearEnvs( pod4 )
        
        then:
        actual == pod1

        when:
        actual = EnvironmentUpdater.clearEnvs( pod1 )

        then:
        actual == pod1
    }

    def "Clear environment variables from deployment."()
    {
        when:
        Deployment actual = EnvironmentUpdater.clearEnvs( dep4 )
        
        then:
        actual == dep1

        when:
        actual = EnvironmentUpdater.clearEnvs( dep1 )

        then:
        actual == dep1
    }

    def "Clear environment variables from named container in pod."()
    {
        when:
        Pod actual = EnvironmentUpdater.clearEnvs( pod4, containerName )

        then:
        actual == pod1
        
    }

    def "Clear environment variables from named container in deployment."()
    {
        when:
        Deployment actual = EnvironmentUpdater.clearEnvs( dep4, containerName )

        then:
        actual == dep1
    }

    def "Clear environment variables from pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.clearEnvs( null as Pod )

        then:
        thrown NullPointerException
    }

    def "Clear environment variables from named container in pod, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.clearEnvs( pod as Pod, container )

        then:
        thrown NullPointerException

        where:
        pod  | container
        null | containerName
        pod1 | null
    }

    def "Clear environment variables from deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.clearEnvs( null as Deployment )

        then:
        thrown NullPointerException
    }

    def "Clear environment variables from named container in deployment, with nulls, throws NullPointerException."()
    {
        when:
        EnvironmentUpdater.clearEnvs( dep as Deployment, container )

        then:
        thrown NullPointerException

        where:
        dep  | container
        null | containerName
        dep1 | null
    }

    def "Clear environment variables from pod, with invalid container name, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.clearEnvs( pod1, "invalid" )

        then:
        thrown ResourceNotFoundException
    }

    def "Clear environment variables from deployment, with invalid container name, throws ResourceNotFoundException."()
    {
        when:
        EnvironmentUpdater.clearEnvs( dep1, "invalid" )

        then:
        thrown ResourceNotFoundException
    }
}
