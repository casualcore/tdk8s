/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.tdk8s.resources;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import se.laz.casual.test.tdk8s.store.ResourceNotFoundException;

import java.util.Map;

/**
 * Update environment variable on k8s resources.
 */
public class EnvironmentUpdater
{

    private EnvironmentUpdater()
    {
    }

    /**
     * Set the environment variable on the first container within the pod.
     * <br/>
     * If the environment variable is already present it will be updated.
     *
     * @param pod to set the environment variable upon.
     * @param name of the environment variable.
     * @param value of the environment variable.
     * @return updated pod definition.
     */
    public static Pod setEnv( Pod pod, String name, String value )
    {
        return null;
    }

    /**
     * Set the environment variable on the container named within the pod.
     *
     * @param pod to set the environment variable upon.
     * @param name of the environment variable.
     * @param value of the environment variable.
     * @param container name of the container to update.
     * @return updated pod definition
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod setEnv( Pod pod, String name, String value, String container )
    {
        return null;
    }

    /**
     * Set the environment variable on the first container within the deployment.
     * <br/>
     * If the environment variable is already present it will be updated.
     *
     * @param deployment to set the environment variable upon.
     * @param name of the environment variable.
     * @param value of the environment variable.
     * @return updated deployment definition.
     */
    public static Deployment setEnv( Deployment deployment, String name, String value )
    {
        return null;
    }

    /**
     * Set the environment variable on the named container within the deployment.
     * <br/>
     * If the environment variable is already present it will be updated.
     *
     * @param deployment to set the environment variable upon.
     * @param name of the environment variable.
     * @param value of the environment variable.
     * @param container name of container to update.
     * @return updated deployment definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment setEnv( Deployment deployment, String name, String value, String container )
    {
        return null;
    }

    /**
     * Set multiple environment variables on the first container within the pod.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param pod to set the environment variables upon.
     * @param envs map of environment variables, key:value pairs.
     * @return update pod definition.
     */
    public static Pod setEnvs( Pod pod, Map<String,String> envs )
    {
        return null;
    }

    /**
     * Set multiple environment variables on the named container for the given pod.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param pod to set the environment variables upon.
     * @param envs map of environment variables, key:value pairs.
     * @param container name of container to update.
     * @return update pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod setEnvs( Pod pod, Map<String,String> envs, String container )
    {
        return null;
    }

    /**
     * Set multiple environment variables on the first container within the deployment.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param deployment to set the environment variables upon.
     * @param envs map of environment variables, key:value pairs.
     * @return update pod definition.
     */
    public static Deployment setEnvs( Deployment deployment, Map<String,String> envs )
    {
        return null;
    }

    /**
     * Set multiple environment variables on the named container within the deployment.
     * <br/>
     * If any of the environment variables are already present they will be updated.
     *
     * @param deployment to set the environment variables upon.
     * @param envs map of environment variables, key:value pairs.
     * @param container name of container to update.
     * @return update pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment setEnvs( Deployment deployment, Map<String,String> envs, String container )
    {
        return null;
    }

    /**
     * Remove environment variable from the first container within the pod.
     *
     * @param pod from which to remove then environment variable.
     * @param name of the environment variable.
     * @return updated pod definition.
     */
    public static Pod removeEnv( Pod pod, String name )
    {
        return null;
    }

    /**
     * Remove environment variable from the named container within the pod.
     *
     * @param pod from which to remove then environment variable.
     * @param name of the environment variable.
     * @param container name of container to update.
     * @return updated pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod removeEnv( Pod pod, String name, String container )
    {
        return null;
    }

    /**
     * Remove environment variable from the first container within the deployment.
     *
     * @param deployment from which to remove then environment variable.
     * @param name of the environment variable.
     * @return updated deployment definition.
     */
    public static Deployment removeEnv( Deployment deployment, String name )
    {


        return null;
    }

    /**
     * Remove environment variable from the named container within the deployment.
     *
     * @param deployment from which to remove the environment variable.
     * @param name of the environment variable.
     * @param container name of container to update.
     * @return updated pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment removeEnv( Deployment deployment, String name, String container )
    {
        return null;
    }


    /**
     * Remove all environment variables from the first container within the pod.
     *
     * @param pod from with to clear the environment variables.
     * @return updated pod definition.
     */
    public static Pod clearEnvs( Pod pod )
    {
        return null;
    }

    /**
     * Remove all environment variables from the named container within the pod.
     *
     * @param pod from which to clear the environment variables.
     * @param container name of container to update.
     * @return updated pod definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Pod clearEnvs( Pod pod, String container )
    {
        return null;
    }

    /**
     * Remove all environment variables from the first container within the deployment.
     *
     * @param deployment from with to clear the environment variables.
     * @return updated deployment definition.
     */
    public static Deployment clearEnvs( Deployment deployment )
    {
        return null;
    }

    /**
     * Remove all environment variables from the named container within the deployment.
     *
     * @param deployment from which to clear the environment variables.
     * @param container name of container to update.
     * @return updated deployment definition.
     * @throws ResourceNotFoundException if container is not found.
     */
    public static Deployment clearEnvs( Deployment deployment, String container )
    {
        return null;
    }
}
