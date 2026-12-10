/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.resources;

import io.fabric8.kubernetes.api.model.ContainerFluent;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import se.laz.casual.test.tdk8s.store.ResourceNotFoundException;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

import static se.laz.casual.test.tdk8s.resources.ContainerFinder.findIndexOfContainerWithName;

/**
 * Update environment variable on k8s resources.
 */
public final class EnvironmentUpdater
{

    private EnvironmentUpdater()
    {
    }

    /**
     * Set the environment variable on the first container within the pod.
     * <br/>
     * If the environment variable is already present it will be updated.
     *
     * @param pod   to set the environment variable upon.
     * @param name  of the environment variable.
     * @param value of the environment variable.
     * @return updated pod definition.
     */
    public static Pod setEnv( Pod pod, String name, String value )
    {
        validate( pod, name, value );

        return updateContainer( pod, 0, c -> setEnvVar( c, name, value ) );
    }

    /**
     * Set the environment variable on the container named within the pod.
     *
     * @param pod       to set the environment variable upon.
     * @param name      of the environment variable.
     * @param value     of the environment variable.
     * @param container name of the container to update.
     * @return updated pod definition
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod setEnv( Pod pod, String name, String value, String container )
    {
        validate( pod, name, value );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( pod, container ) );

        return updateContainer( pod, index, c -> setEnvVar( c, name, value ) );
    }

    /**
     * Set the environment variable on the first container within the deployment.
     * <br/>
     * If the environment variable is already present it will be updated.
     *
     * @param deployment to set the environment variable upon.
     * @param name       of the environment variable.
     * @param value      of the environment variable.
     * @return updated deployment definition.
     */
    public static Deployment setEnv( Deployment deployment, String name, String value )
    {
        validate( deployment, name, value );

        return updateContainer( deployment, 0, c -> setEnvVar( c, name, value ) );
    }

    /**
     * Set the environment variable on the named container within the deployment.
     * <br/>
     * If the environment variable is already present it will be updated.
     *
     * @param deployment to set the environment variable upon.
     * @param name       of the environment variable.
     * @param value      of the environment variable.
     * @param container  name of container to update.
     * @return updated deployment definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment setEnv( Deployment deployment, String name, String value, String container )
    {
        validate( deployment, name, value );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( deployment, container ) );

        return updateContainer( deployment, index, c -> setEnvVar( c, name, value ) );
    }

    /**
     * Set multiple environment variables on the first container within the pod.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param pod  to set the environment variables upon.
     * @param envs map of environment variables, key:value pairs.
     * @return update pod definition.
     */
    public static Pod setEnvs( Pod pod, Map<String, String> envs )
    {
        validate( pod, envs );

        return updateContainer( pod, 0, c -> setEnvVars( c, envs ) );
    }

    /**
     * Set multiple environment variables on the named container for the given pod.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param pod       to set the environment variables upon.
     * @param envs      map of environment variables, key:value pairs.
     * @param container name of container to update.
     * @return update pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod setEnvs( Pod pod, Map<String, String> envs, String container )
    {
        validate( pod, envs );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( pod, container ) );

        return updateContainer( pod, index, c -> setEnvVars( c, envs ) );
    }

    /**
     * Set multiple environment variables on the first container within the deployment.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param deployment to set the environment variables upon.
     * @param envs       map of environment variables, key:value pairs.
     * @return update pod definition.
     */
    public static Deployment setEnvs( Deployment deployment, Map<String, String> envs )
    {
        validate( deployment, envs );

        return updateContainer( deployment, 0, c -> setEnvVars( c, envs ) );
    }

    /**
     * Set multiple environment variables on the named container within the deployment.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param deployment to set the environment variables upon.
     * @param envs       map of environment variables, key:value pairs.
     * @param container  name of container to update.
     * @return update pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment setEnvs( Deployment deployment, Map<String, String> envs, String container )
    {
        validate( deployment, envs );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( deployment, container ) );

        return updateContainer( deployment, index, c -> setEnvVars( c, envs ) );
    }

    /**
     * Remove environment variable from the first container within the pod.
     *
     * @param pod  from which to remove then environment variable.
     * @param name of the environment variable.
     * @return updated pod definition.
     */
    public static Pod removeEnv( Pod pod, String name )
    {
        validate( pod, name );

        return updateContainer( pod, 0, c -> removeEnvVar( c, name ) );
    }

    /**
     * Remove environment variable from the named container within the pod.
     *
     * @param pod       from which to remove then environment variable.
     * @param name      of the environment variable.
     * @param container name of container to update.
     * @return updated pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod removeEnv( Pod pod, String name, String container )
    {
        validate( pod, name );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( pod, container ) );

        return updateContainer( pod, index, c -> removeEnvVar( c, name ) );
    }

    /**
     * Remove environment variable from the first container within the deployment.
     *
     * @param deployment from which to remove then environment variable.
     * @param name       of the environment variable.
     * @return updated deployment definition.
     */
    public static Deployment removeEnv( Deployment deployment, String name )
    {
        validate( deployment, name );

        return updateContainer( deployment, 0, c -> removeEnvVar( c, name ) );
    }

    /**
     * Remove environment variable from the named container within the deployment.
     *
     * @param deployment from which to remove the environment variable.
     * @param name       of the environment variable.
     * @param container  name of container to update.
     * @return updated pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment removeEnv( Deployment deployment, String name, String container )
    {
        validate( deployment, name );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( deployment, container ) );

        return updateContainer( deployment, index, c -> removeEnvVar( c, name ) );
    }

    /**
     * Remove all environment variables from the first container within the pod.
     *
     * @param pod from with to clear the environment variables.
     * @return updated pod definition.
     */
    public static Pod clearEnvs( Pod pod )
    {
        validate( pod );

        return updateContainer( pod, 0, EnvironmentUpdater::clearEnvVars );
    }

    /**
     * Remove all environment variables from the named container within the pod.
     *
     * @param pod       from which to clear the environment variables.
     * @param container name of container to update.
     * @return updated pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod clearEnvs( Pod pod, String container )
    {
        validate( pod );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( pod, container ) );

        return updateContainer( pod, index, EnvironmentUpdater::clearEnvVars );
    }

    /**
     * Remove all environment variables from the first container within the deployment.
     *
     * @param deployment from with to clear the environment variables.
     * @return updated deployment definition.
     */
    public static Deployment clearEnvs( Deployment deployment )
    {
        validate( deployment );

        return updateContainer( deployment, 0, EnvironmentUpdater::clearEnvVars );
    }

    /**
     * Remove all environment variables from the named container within the deployment.
     *
     * @param deployment from which to clear the environment variables.
     * @param container  name of container to update.
     * @return updated deployment definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment clearEnvs( Deployment deployment, String container )
    {
        validate( deployment );

        int index = findValidContainer( container, () -> findIndexOfContainerWithName( deployment, container ) );

        return updateContainer( deployment, index, EnvironmentUpdater::clearEnvVars );
    }

    private static void validate( Object resource )
    {
        Objects.requireNonNull( resource, "Resource is null." );
    }

    private static void validate( Object resource, String name )
    {
        validate( resource );
        Objects.requireNonNull( name, "Name is null." );
    }

    private static void validate( Object resource, String name, String value )
    {
        validate( resource, name );
        Objects.requireNonNull( value, "Value is null." );
    }

    private static void validate( Object resource, Map<String, String> envs )
    {
        validate( resource );
        Objects.requireNonNull( envs, "Envs map is null." );
        if( envs.containsKey( null ) || envs.containsValue( null ) )
        {
            throw new IllegalArgumentException( "Envs map contains nulls." );
        }
    }

    private static int findValidContainer( String container, IntSupplier containerFinder )
    {
        Objects.requireNonNull( container, "Container is null." );

        int index = containerFinder.getAsInt();
        if( index == -1 )
        {
            throw new ResourceNotFoundException( "Unable to find container with name: " + container );
        }
        return index;
    }

    private static void setEnvVar( ContainerFluent<?> container, String name, String value )
    {
        if( container.hasMatchingEnv( e -> name.equals( e.getName() ) ) )
        {
            container.editMatchingEnv( e -> name.equals( e.getName() ) )
                    .withValue( value )
                    .endEnv();
            return;
        }

        container.addNewEnv()
                .withName( name )
                .withValue( value )
                .endEnv();

    }

    private static void setEnvVars( ContainerFluent<?> container, Map<String, String> envs )
    {
        for( Map.Entry<String, String> entry : envs.entrySet() )
        {
            setEnvVar( container, entry.getKey(), entry.getValue() );
        }
    }

    private static void removeEnvVar( ContainerFluent<?> container, String name )
    {
        container.removeMatchingFromEnv( e -> name.equals( e.getName() ) );
    }

    private static void clearEnvVars( ContainerFluent<?> container )
    {
        container.withEnv( Collections.emptyList() );
    }

    private static Pod updateContainer( Pod pod, int containerIndex, Consumer<ContainerFluent<?>> updater )
    {
        var containerBuilder = pod.edit()
                .editSpec()
                .editContainer( containerIndex );
        updater.accept( containerBuilder );
        return containerBuilder
                .endContainer()
                .endSpec()
                .build();
    }

    private static Deployment updateContainer( Deployment deployment, int containerIndex, Consumer<ContainerFluent<?>> updater )
    {
        var containerBuilder = deployment.edit()
                .editSpec()
                .editTemplate()
                .editSpec()
                .editContainer( containerIndex );
        updater.accept( containerBuilder );
        return containerBuilder
                .endContainer()
                .endSpec()
                .endTemplate()
                .endSpec()
                .build();
    }
}
